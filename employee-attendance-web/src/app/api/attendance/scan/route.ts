import { NextRequest, NextResponse } from "next/server";
import { authenticateRequest, verifyQrJwt } from "@/lib/server/auth";
import { getPool, withTransaction } from "@/lib/server/db";

function parseTimeToMinutes(timeStr: string | null): number | null {
  if (!timeStr) return null;
  const parts = timeStr.split(":").map(Number);
  if (parts.length < 2 || Number.isNaN(parts[0]) || Number.isNaN(parts[1])) return null;
  return parts[0] * 60 + parts[1];
}

export async function POST(req: NextRequest) {
  const auth = await authenticateRequest(req);
  if (!auth) {
    return NextResponse.json({ success: false, status: 401, message: "Unauthorized" }, { status: 401 });
  }

  try {
    const body = await req.json().catch(() => null);
    const qrToken = body?.token || body?.tokenPayload;
    if (!qrToken || typeof qrToken !== "string") {
      return NextResponse.json({ success: false, status: 400, message: "QR token is required" }, { status: 400 });
    }

    let decoded: { sessionId: string; nonce: string };
    try {
      decoded = await verifyQrJwt(qrToken.trim());
    } catch {
      return NextResponse.json(
        { success: false, status: 400, message: "Invalid or expired QR code. Please scan the current code." },
        { status: 400 }
      );
    }

    const pool = getPool();
    const empRes = await pool.query(
      `SELECT id, full_name, is_active FROM employees WHERE user_id = $1 LIMIT 1`,
      [auth.userId]
    );
    if (empRes.rows.length === 0) {
      return NextResponse.json(
        { success: false, status: 404, message: "Employee profile not found for this account." },
        { status: 404 }
      );
    }
    const employee = empRes.rows[0];
    if (!employee.is_active) {
      return NextResponse.json(
        { success: false, status: 403, message: "Employee account is inactive." },
        { status: 403 }
      );
    }

    const ipAddress = req.headers.get("x-forwarded-for")?.split(",")[0]?.trim() || null;

    const result = await withTransaction(async (client) => {
      const sessRes = await client.query(
        `SELECT id, status, schedule_id FROM attendance_sessions WHERE id = $1 LIMIT 1`,
        [decoded.sessionId]
      );
      if (sessRes.rows.length === 0 || sessRes.rows[0].status !== "ACTIVE") {
        throw { status: 400, message: "Attendance session is not active." };
      }
      const session = sessRes.rows[0];

      const tokenRes = await client.query(
        `SELECT id, is_invalidated, expires_at FROM qr_tokens WHERE nonce = $1 LIMIT 1`,
        [decoded.nonce]
      );
      if (tokenRes.rows.length > 0) {
        const t = tokenRes.rows[0];
        if (t.is_invalidated || new Date(t.expires_at) < new Date()) {
          throw { status: 400, message: "QR code has expired. Please scan the latest code." };
        }
      }

      const usedRes = await client.query(`SELECT nonce FROM qr_used_nonces WHERE nonce = $1`, [decoded.nonce]);
      if (usedRes.rows.length > 0) {
        throw { status: 409, message: "This QR code has already been used. Wait for the next rotation." };
      }

      await client.query(
        `INSERT INTO qr_used_nonces (nonce, session_id, employee_id) VALUES ($1, $2, $3)`,
        [decoded.nonce, session.id, employee.id]
      );

      const now = new Date();
      const todayStr = now.toISOString().slice(0, 10);
      const dayOfWeek = now.getDay(); // 0=Sun..6=Sat

      let schedStart: string | null = null;
      let schedEnd: string | null = null;
      let graceMinutes = 30;
      const schedRes = await client.query(
        `SELECT sd.start_time, sd.end_time, sd.late_threshold_minutes
         FROM schedule_days sd
         JOIN work_schedules ws ON ws.id = sd.schedule_id
         WHERE ($1::uuid IS NOT NULL AND ws.id = $1::uuid OR ($1::uuid IS NULL AND ws.is_default = TRUE))
           AND sd.day_of_week = $2
         LIMIT 1`,
        [session.schedule_id || null, dayOfWeek]
      );
      if (schedRes.rows.length > 0) {
        schedStart = schedRes.rows[0].start_time;
        schedEnd = schedRes.rows[0].end_time;
        graceMinutes = schedRes.rows[0].late_threshold_minutes ?? 30;
      }

      const recRes = await client.query(
        `SELECT * FROM attendance_records WHERE employee_id = $1 AND attendance_date = $2::date LIMIT 1`,
        [employee.id, todayStr]
      );

      const nowMinutes = now.getUTCHours() * 60 + now.getUTCMinutes();
      const startMins = parseTimeToMinutes(schedStart);
      const endMins = parseTimeToMinutes(schedEnd);

      if (recRes.rows.length === 0 || !recRes.rows[0].check_in_time) {
        let lateMinutes = 0;
        let isLate = false;
        if (startMins !== null && nowMinutes > startMins + graceMinutes) {
          lateMinutes = nowMinutes - startMins;
          isLate = true;
        }
        const status = isLate ? "LATE" : "PRESENT";

        const upsertRes = await client.query(
          `INSERT INTO attendance_records
             (employee_id, attendance_date, session_id, check_in_time, scheduled_start, scheduled_end,
              late_minutes, status, is_late, has_missing_checkout)
           VALUES ($1, $2::date, $3, $4, $5::time, $6::time, $7, $8, $9, TRUE)
           ON CONFLICT (employee_id, attendance_date) DO UPDATE SET
             session_id = EXCLUDED.session_id,
             check_in_time = EXCLUDED.check_in_time,
             late_minutes = EXCLUDED.late_minutes,
             status = EXCLUDED.status,
             is_late = EXCLUDED.is_late,
             has_missing_checkout = TRUE,
             updated_at = NOW()
           RETURNING id`,
          [employee.id, todayStr, session.id, now, schedStart, schedEnd, lateMinutes, status, isLate]
        );

        await client.query(
          `INSERT INTO attendance_events
             (attendance_record_id, employee_id, session_id, event_type, event_time, qr_token_nonce, source, ip_address)
           VALUES ($1, $2, $3, 'CHECK_IN', $4, $5, 'QR', $6)`,
          [upsertRes.rows[0].id, employee.id, session.id, now, decoded.nonce, ipAddress]
        );

        const message = isLate
          ? `Checked in (${lateMinutes} min late).`
          : "Check-in recorded successfully. Welcome!";
        return {
          success: true,
          eventType: "CHECK_IN",
          status,
          eventTime: now.toISOString(),
          lateMinutes,
          employeeId: employee.id,
          employeeName: employee.full_name,
          sessionId: session.id,
          message,
        };
      }

      const existing = recRes.rows[0];
      if (!existing.check_out_time) {
        const checkInTime = new Date(existing.check_in_time);
        const actualMinutesWorked = Math.max(0, Math.round((now.getTime() - checkInTime.getTime()) / 60000));
        let earlyDepMinutes = 0;
        let isEarly = false;
        if (endMins !== null && nowMinutes < endMins) {
          earlyDepMinutes = endMins - nowMinutes;
          isEarly = true;
        }
        const status =
          existing.is_late && isEarly
            ? "LATE_AND_EARLY"
            : existing.is_late
            ? "LATE"
            : isEarly
            ? "EARLY_DEPARTURE"
            : "PRESENT";

        await client.query(
          `UPDATE attendance_records
           SET check_out_time = $1, actual_minutes_worked = $2, early_departure_minutes = $3,
               is_early_departure = $4, has_missing_checkout = FALSE, status = $5, updated_at = NOW()
           WHERE id = $6`,
          [now, actualMinutesWorked, earlyDepMinutes, isEarly, status, existing.id]
        );

        await client.query(
          `INSERT INTO attendance_events
             (attendance_record_id, employee_id, session_id, event_type, event_time, qr_token_nonce, source, ip_address)
           VALUES ($1, $2, $3, 'CHECK_OUT', $4, $5, 'QR', $6)`,
          [existing.id, employee.id, session.id, now, decoded.nonce, ipAddress]
        );

        return {
          success: true,
          eventType: "CHECK_OUT",
          status,
          eventTime: now.toISOString(),
          lateMinutes: existing.late_minutes || 0,
          employeeId: employee.id,
          employeeName: employee.full_name,
          sessionId: session.id,
          message: "Check-out recorded successfully. Have a great day!",
        };
      }

      throw { status: 400, message: "You have already checked in and checked out today." };
    });

    return NextResponse.json({
      success: true,
      status: 200,
      message: result.message,
      data: result,
    });
  } catch (err: any) {
    const status = err?.status || 500;
    const message = err?.message || "Failed to process QR scan.";
    return NextResponse.json({ success: false, status, message }, { status });
  }
}
