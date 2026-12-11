import { NextRequest, NextResponse } from "next/server";
import { authenticateRequest } from "@/lib/server/auth";
import { getPool } from "@/lib/server/db";

export async function GET(req: NextRequest) {
  const auth = await authenticateRequest(req);
  if (!auth) {
    return NextResponse.json({ success: false, status: 401, message: "Unauthorized" }, { status: 401 });
  }

  try {
    const size = Math.min(100, Math.max(1, Number(req.nextUrl.searchParams.get("size") || 50)));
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
        `SELECT lr.id, lr.start_date, lr.end_date, lr.total_days, lr.reason, lr.status, lr.reviewer_comment,
                lt.id AS leave_type_id, lt.name AS leave_type_name
         FROM leave_requests lr
         JOIN leave_types lt ON lt.id = lr.leave_type_id
         WHERE lr.employee_id = $1
         ORDER BY lr.submitted_at DESC
         LIMIT $2 OFFSET $3`,
        [employeeId, size, offset]
      ),
      pool.query(`SELECT COUNT(*)::int AS total FROM leave_requests WHERE employee_id = $1`, [employeeId]),
    ]);

    const totalElements = countRes.rows[0]?.total || 0;
    const content = rowsRes.rows.map((r) => ({
      id: r.id,
      leaveType: { id: r.leave_type_id, name: r.leave_type_name },
      startDate: r.start_date instanceof Date ? r.start_date.toISOString().slice(0, 10) : String(r.start_date),
      endDate: r.end_date instanceof Date ? r.end_date.toISOString().slice(0, 10) : String(r.end_date),
      totalDays: r.total_days,
      reason: r.reason,
      status: r.status,
      reviewerComment: r.reviewer_comment,
    }));

    return NextResponse.json({
      success: true,
      status: 200,
      data: { content, page, size, totalElements, totalPages: Math.ceil(totalElements / size) },
    });
  } catch (err: any) {
    console.error("Leaves list error:", err);
    return NextResponse.json({ success: false, status: 500, message: "Failed to load leaves." }, { status: 500 });
  }
}

export async function POST(req: NextRequest) {
  const auth = await authenticateRequest(req);
  if (!auth) {
    return NextResponse.json({ success: false, status: 401, message: "Unauthorized" }, { status: 401 });
  }

  try {
    const body = await req.json().catch(() => null);
    const leaveTypeId = body?.leaveTypeId;
    const startDate = body?.startDate;
    const endDate = body?.endDate;
    const reason = body?.reason ? String(body.reason).trim() : "";

    if (!leaveTypeId || !startDate || !endDate || !reason) {
      return NextResponse.json(
        { success: false, status: 400, message: "Leave type, start date, end date, and reason are required." },
        { status: 400 }
      );
    }

    const start = new Date(startDate);
    const end = new Date(endDate);
    if (Number.isNaN(start.getTime()) || Number.isNaN(end.getTime()) || end < start) {
      return NextResponse.json(
        { success: false, status: 400, message: "Invalid leave date range." },
        { status: 400 }
      );
    }
    const totalDays = Math.floor((end.getTime() - start.getTime()) / (1000 * 60 * 60 * 24)) + 1;

    const pool = getPool();
    const empRes = await pool.query(`SELECT id FROM employees WHERE user_id = $1 LIMIT 1`, [auth.userId]);
    if (empRes.rows.length === 0) {
      return NextResponse.json(
        { success: false, status: 404, message: "Employee profile not found." },
        { status: 404 }
      );
    }

    const insertRes = await pool.query(
      `INSERT INTO leave_requests (employee_id, leave_type_id, start_date, end_date, total_days, reason, status)
       VALUES ($1, $2, $3::date, $4::date, $5, $6, 'PENDING')
       RETURNING id, start_date, end_date, total_days, reason, status`,
      [empRes.rows[0].id, leaveTypeId, startDate, endDate, totalDays, reason]
    );

    return NextResponse.json(
      { success: true, status: 201, message: "Leave request submitted.", data: insertRes.rows[0] },
      { status: 201 }
    );
  } catch (err: any) {
    console.error("Create leave error:", err);
    return NextResponse.json({ success: false, status: 500, message: "Failed to submit leave request." }, { status: 500 });
  }
}
