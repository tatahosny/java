import { Pool, PoolClient } from "pg";

declare global {
  // eslint-disable-next-line no-var
  var __pgPool: Pool | undefined;
}

function resolveConnectionString(): string {
  if (process.env.DATABASE_URL) {
    return process.env.DATABASE_URL;
  }
  const rawUrl = process.env.DB_URL || "";
  const cleanUrl = rawUrl.replace(/^jdbc:/, "");
  if (cleanUrl && process.env.DB_USERNAME && process.env.DB_PASSWORD) {
    const parsed = new URL(cleanUrl);
    parsed.username = process.env.DB_USERNAME;
    parsed.password = process.env.DB_PASSWORD;
    return parsed.toString();
  }
  if (cleanUrl) {
    return cleanUrl;
  }
  throw new Error("Database connection is not configured. Set DATABASE_URL in environment variables.");
}

export function getPool(): Pool {
  if (!global.__pgPool) {
    global.__pgPool = new Pool({
      connectionString: resolveConnectionString(),
      ssl: { rejectUnauthorized: false },
      max: 10,
      idleTimeoutMillis: 30000,
      connectionTimeoutMillis: 15000,
    });
  }
  return global.__pgPool;
}

export async function withTransaction<T>(fn: (client: PoolClient) => Promise<T>): Promise<T> {
  const client = await getPool().connect();
  try {
    await client.query("BEGIN");
    const result = await fn(client);
    await client.query("COMMIT");
    return result;
  } catch (err) {
    await client.query("ROLLBACK").catch(() => {});
    throw err;
  } finally {
    client.release();
  }
}
