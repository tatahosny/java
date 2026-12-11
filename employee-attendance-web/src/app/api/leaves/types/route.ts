import { NextRequest, NextResponse } from "next/server";
import { authenticateRequest } from "@/lib/server/auth";
import { getPool } from "@/lib/server/db";

export async function GET(req: NextRequest) {
  const auth = await authenticateRequest(req);
  if (!auth) {
    return NextResponse.json({ success: false, status: 401, message: "Unauthorized" }, { status: 401 });
  }

  try {
    const pool = getPool();
    const res = await pool.query(
      `SELECT id, name, description, is_paid, max_days_per_year, requires_attachment
       FROM leave_types
       WHERE is_active = TRUE
       ORDER BY name ASC`
    );

    const data = res.rows.map((r) => ({
      id: r.id,
      name: r.name,
      description: r.description,
      isPaid: r.is_paid,
      maxDaysPerYear: r.max_days_per_year,
      requiresAttachment: r.requires_attachment,
    }));

    return NextResponse.json({ success: true, status: 200, data });
  } catch (err: any) {
    console.error("Leave types error:", err);
    return NextResponse.json({ success: false, status: 500, message: "Failed to load leave types." }, { status: 500 });
  }
}
