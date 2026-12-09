import "server-only";
import { prisma } from "./prisma";

const SCHEMA = "public";
const EXCLUDED_TABLES = new Set(["_prisma_migrations"]);
const PAGE_SIZES = [25, 50, 100, 200] as const;

const SECRET_COLUMNS = new Set(["password", "token", "code", "fcmToken"]);

export interface DbTableInfo {
  name: string;
  rowCount: number;
}

export interface DbColumn {
  name: string;
  dataType: string;
  nullable: boolean;
}

export interface DbTableData {
  table: string;
  columns: DbColumn[];
  rows: Record<string, unknown>[];
  total: number;
  page: number;
  pageSize: number;
  pageCount: number;
  search: string;
  sortColumn: string | null;
}

export function isSecretColumn(column: string): boolean {
  return SECRET_COLUMNS.has(column);
}

export function normalizePageSize(value?: number): number {
  return PAGE_SIZES.includes(value as (typeof PAGE_SIZES)[number]) ? (value as number) : 50;
}

function quoteIdent(identifier: string): string {
  return `"${identifier.replace(/"/g, '""')}"`;
}

function quoteLiteral(value: string): string {
  return `'${value.replace(/'/g, "''")}'`;
}

type RawTableRow = { table_name: string };
type RawColumnRow = {
  column_name: string;
  data_type: string;
  is_nullable: string;
};

async function getTableNames(): Promise<string[]> {
  const rows = await prisma.$queryRawUnsafe<RawTableRow[]>(
    `SELECT table_name
       FROM information_schema.tables
      WHERE table_schema = $1 AND table_type = 'BASE TABLE'
      ORDER BY table_name`,
    SCHEMA,
  );
  return rows
    .map((row) => row.table_name)
    .filter((name) => !EXCLUDED_TABLES.has(name));
}

export async function listDbTables(): Promise<DbTableInfo[]> {
  const names = await getTableNames();
  if (names.length === 0) return [];

  const union = names
    .map(
      (name) =>
        `SELECT ${quoteLiteral(name)} AS table_name, COUNT(*)::int AS count FROM ${quoteIdent(name)}`,
    )
    .join(" UNION ALL ");

  const rows = await prisma.$queryRawUnsafe<{ table_name: string; count: number }[]>(union);
  const counts = new Map(rows.map((row) => [row.table_name, Number(row.count)]));

  return names.map((name) => ({ name, rowCount: counts.get(name) ?? 0 }));
}

async function getColumns(table: string): Promise<DbColumn[]> {
  const rows = await prisma.$queryRawUnsafe<RawColumnRow[]>(
    `SELECT column_name, data_type, is_nullable
       FROM information_schema.columns
      WHERE table_schema = $1 AND table_name = $2
      ORDER BY ordinal_position`,
    SCHEMA,
    table,
  );
  return rows.map((row) => ({
    name: row.column_name,
    dataType: row.data_type,
    nullable: row.is_nullable === "YES",
  }));
}

export async function getDbTableData(
  table: string,
  options: { page?: number; pageSize?: number; search?: string } = {},
): Promise<DbTableData | null> {
  const names = await getTableNames();
  if (!names.includes(table)) return null;

  const columns = await getColumns(table);
  if (columns.length === 0) return null;

  const pageSize = normalizePageSize(options.pageSize);
  const requestedPage = options.page ?? 1;
  const page = Number.isFinite(requestedPage) ? Math.max(1, Math.floor(requestedPage)) : 1;
  const search = (options.search ?? "").trim().slice(0, 120);

  const tableIdent = quoteIdent(table);
  const params: string[] = [];
  let where = "";
  if (search) {
    params.push(`%${search}%`);
    const clauses = columns
      .map((column) => `COALESCE(${quoteIdent(column.name)}::text, '') ILIKE $1`)
      .join(" OR ");
    where = ` WHERE (${clauses})`;
  }

  const countRows = await prisma.$queryRawUnsafe<{ count: number }[]>(
    `SELECT COUNT(*)::int AS count FROM ${tableIdent}${where}`,
    ...params,
  );
  const total = Number(countRows[0]?.count ?? 0);
  const pageCount = Math.max(1, Math.ceil(total / pageSize));
  const safePage = Math.min(page, pageCount);

  const sortColumn =
    columns.find((column) => column.name === "createdAt")?.name ??
    columns.find((column) => column.name === "updatedAt")?.name ??
    null;
  const orderBy = sortColumn ? ` ORDER BY ${quoteIdent(sortColumn)} DESC` : "";
  const offset = (safePage - 1) * pageSize;

  const rows = await prisma.$queryRawUnsafe<Record<string, unknown>[]>(
    `SELECT * FROM ${tableIdent}${where}${orderBy} LIMIT ${pageSize} OFFSET ${offset}`,
    ...params,
  );

  return {
    table,
    columns,
    rows,
    total,
    page: safePage,
    pageSize,
    pageCount,
    search,
    sortColumn,
  };
}
