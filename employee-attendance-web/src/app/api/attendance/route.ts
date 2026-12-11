import { NextRequest, NextResponse } from "next/server";
import { authenticateRequest } from "@/lib/server/auth";
import { getPool } from "@/lib/server/db";

export async function GET(req: NextRequest) {
  const auth = await authenticateRequest(req);
  if (!auth) {
    return NextResponse.json({ success: false, status: 401, message: "Unauthorized" }, { status: 401 });
  }

  try {
    const size = Math.min(100, Math.max(1, Number(req.nextUrl.searchParams.get("size") || 30)));
    const page = Math.max(0, Number(req.nextUrl.searchParams.get("page") || 0));
    const offset = page * size;

    const pool = getPool();
    const empRes = await pool.query(`SELECT id FROM employees WHERE user_id = $1 LIMIT 1`, [auth.userId]);
    if (empRes.rows.length === 0) {
      return NextResponse.json({
        success: true,
        status: 200,
        data: { content: [], page, size, totalElements: 0, totalPages: 0 },
      });
    }

    const employeeId = empRes.rows[0].id;
    const [rowsRes, countRes] = await Promise.all([
      pool.query(
        `SELECT id, attendance_date, check_in_time, check_out_time, status, late_minutes, early_departure_minutes
         FROM attendance_records
         WHERE employee_id = $1
         ORDER BY attendance_date DESC
         LIMIT $2 OFFSET $3`,
        [employeeId, size, offset]
      ),
      pool.query(`SELECT COUNT(*)::int AS total FROM attendance_records WHERE employee_id = $1`, [employeeId]),
    ]);

    const totalElements = countRes.rows[0]?.total || 0;
    const content = rowsRes.rows.map((r) => ({
      id: r.id,
      attendanceDate: r.attendance_date instanceof Date ? r.attendance_date.toISOString().slice(0, 10) : String(r.attendance_date),
      checkInTime: r.check_in_time,
      checkOutTime: r.check_out_time,
      status: r.status,
      lateMinutes: r.late_minutes || 0,
      earlyDepartureMinutes: r.early_departure_minutes || 0,
    }));

    return NextResponse.json({
      success: true,
      status: 200,
      data: {
        content,
        page,
        size,
        totalElements,
        totalPages: Math.ceil(totalElements / size),
      },
    });
  } catch (err: any) {
    console.error("Attendance list error:", err);
    return NextResponse.json({ success: false, status: 500, message: "Failed to load attendance." }, { status: 500 });
  }
}
