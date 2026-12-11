import { NextRequest, NextResponse } from "next/server";
import bcrypt from "bcryptjs";
import { getPool } from "@/lib/server/db";
import { signAccessToken, signRefreshToken } from "@/lib/server/auth";

export async function POST(req: NextRequest) {
  try {
    const body = await req.json().catch(() => null);
    const usernameInput = body?.username ? String(body.username).trim() : "";
    const password = body?.password ? String(body.password) : "";

    if (!usernameInput || !password) {
      return NextResponse.json(
        { success: false, status: 400, message: "Username and password are required." },
        { status: 400 }
      );
    }

    const pool = getPool();
    const userRes = await pool.query(
      `SELECT u.id, u.username, u.password_hash, u.is_active, u.failed_login_attempts, u.locked_until
       FROM users u
       LEFT JOIN employees e ON e.user_id = u.id
       WHERE u.username = $1 OR LOWER(e.employee_code) = LOWER($1)
       LIMIT 1`,
      [usernameInput]
    );

    if (userRes.rows.length === 0) {
      return NextResponse.json(
        { success: false, status: 401, message: "Invalid username or password." },
        { status: 401 }
      );
    }

    const user = userRes.rows[0];
    if (!user.is_active) {
      return NextResponse.json(
        { success: false, status: 403, message: "Account is deactivated." },
        { status: 403 }
      );
    }
    if (user.locked_until && new Date(user.locked_until) > new Date()) {
      return NextResponse.json(
        { success: false, status: 403, message: "Account is temporarily locked. Please try again later." },
        { status: 403 }
      );
    }

    const passwordMatches = await bcrypt.compare(password, user.password_hash);
    if (!passwordMatches) {
      const nextAttempts = (user.failed_login_attempts || 0) + 1;
      const lockUntil = nextAttempts >= 5 ? new Date(Date.now() + 30 * 60 * 1000) : null;
      await pool.query(
        `UPDATE users SET failed_login_attempts = $1, locked_until = COALESCE($2, locked_until), updated_at = NOW() WHERE id = $3`,
        [nextAttempts, lockUntil, user.id]
      );
      return NextResponse.json(
        { success: false, status: 401, message: "Invalid username or password." },
        { status: 401 }
      );
    }

    await pool.query(
      `UPDATE users SET failed_login_attempts = 0, locked_until = NULL, last_login_at = NOW(), updated_at = NOW() WHERE id = $1`,
      [user.id]
    );

    const [permRes, empRes] = await Promise.all([
      pool.query(
        `SELECT p.name FROM user_permissions up
         JOIN permissions p ON p.id = up.permission_id
         WHERE up.user_id = $1`,
        [user.id]
      ),
      pool.query(
        `SELECT id, employee_code, full_name, email FROM employees WHERE user_id = $1 LIMIT 1`,
        [user.id]
      ),
    ]);

    const permissions = permRes.rows.map((r) => r.name);
    const emp = empRes.rows[0] || null;

    const [accessToken, refreshToken] = await Promise.all([
      signAccessToken(user.id, user.username),
      signRefreshToken(user.id),
    ]);

    return NextResponse.json({
      success: true,
      status: 200,
      message: "Login successful",
      data: {
        accessToken,
        refreshToken,
        expiresIn: 900,
        userId: user.id,
        username: user.username,
        fullName: emp ? emp.full_name : user.username,
        permissions,
        employee: emp
          ? {
              id: emp.id,
              employeeCode: emp.employee_code,
              fullName: emp.full_name,
              email: emp.email,
            }
          : null,
      },
    });
  } catch (err: any) {
    console.error("Login error:", err);
    return NextResponse.json(
      { success: false, status: 500, message: "Authentication service error." },
      { status: 500 }
    );
  }
}
