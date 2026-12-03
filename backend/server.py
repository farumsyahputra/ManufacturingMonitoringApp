"""REST API Lokal (Python + SQLite) untuk Manufacturing Production Monitoring.
Jalankan: python backend/server.py
"""
import argparse
import base64
import binascii
from contextlib import closing
from datetime import date, datetime, time, timedelta, timezone
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import json
import os
from pathlib import Path
import re
import socket
import sqlite3
from urllib.parse import parse_qs, urlsplit
from uuid import UUID

HERE = Path(__file__).resolve().parent
JAKARTA = timezone(timedelta(hours=7))
MAX_PHOTO_BYTES = 2_000_000
MAX_BODY_BYTES = 2_800_000

CATEGORIES = ("Electrical", "Mechanical", "Sensor", "Quality", "Other")
IMPACTS = ("Stop Produksi", "Reduced Speed", "Minor")
PROBLEM_STATUSES = ("OPEN", "IN PROGRESS", "RESOLVED")

PRODUCTION_FIELDS = (
    "line_id",
    "machine_id",
    "production_date",
    "production_time",
    "shift",
    "production_ok",
    "reject_qty",
    "operator_name",
    "notes",
)
PROBLEM_FIELDS = (
    "line_id",
    "machine_id",
    "problem_category",
    "description",
    "impact",
    "reported_by",
    "problem_status",
    "reported_at",
    "work_date",
    "shift",
    "resolved_at",
)

PRODUCTION_SELECT = (
    "SELECT p.id, p.line_id, l.line_code, l.line_name, p.machine_id, "
    "m.machine_code, m.machine_name, p.production_date, p.production_time, "
    "p.shift, p.production_ok, p.reject_qty, p.operator_name, p.notes, p.created_at "
    "FROM production_records p "
    "JOIN production_lines l ON l.id = p.line_id "
    "LEFT JOIN machines m ON m.id = p.machine_id"
)

PROBLEM_SELECT = (
    "SELECT p.id, p.line_id, l.line_code, l.line_name, p.machine_id, "
    "m.machine_code, m.machine_name, p.problem_category, p.description, "
    "p.impact, p.reported_by, p.problem_status, p.reported_at, p.work_date, "
    "p.shift, p.resolved_at, "
    "CASE WHEN p.photo IS NOT NULL THEN '/api/problems/' || p.id || '/photo' END AS photo_url "
    "FROM machine_problems p "
    "JOIN production_lines l ON l.id = p.line_id "
    "JOIN machines m ON m.id = p.machine_id"
)


class ApiError(Exception):
    def __init__(self, status: int, message: str):
        super().__init__(message)
        self.status = status


def now_wib() -> datetime:
    return datetime.now(JAKARTA).replace(microsecond=0)


def work_date_for(moment: datetime) -> date:
    return (moment - timedelta(hours=6)).date()


def work_shift_for(moment: datetime) -> int:
    return ((moment.hour - 6) % 24) // 8 + 1


def connect(db_path: Path) -> sqlite3.Connection:
    conn = sqlite3.connect(db_path, timeout=5)
    conn.row_factory = sqlite3.Row
    conn.execute("PRAGMA foreign_keys = ON")
    return conn


def seed_production(conn, day: str, line_id: int, machine_id, ok_count: int):
    conn.execute(
        f"INSERT INTO production_records ({', '.join(PRODUCTION_FIELDS)}, created_at) "
        "VALUES (?, ?, ?, '09:00', 1, ?, ?, 'Operator Simulasi', ?, ?)",
        (
            line_id,
            machine_id,
            day,
            ok_count,
            round(ok_count * 0.035),
            "Data awal praktikum" if machine_id else "Output tambahan tingkat line",
            f"{day}T09:00:00+07:00",
        ),
    )


def initialize_database(db_path: Path, day: str):
    db_path.parent.mkdir(parents=True, exist_ok=True)
    with closing(connect(db_path)) as conn, conn:
        conn.execute("PRAGMA journal_mode = WAL")
        conn.executescript((HERE / "schema.sql").read_text(encoding="utf-8"))
        conn.execute("BEGIN IMMEDIATE")
        if conn.execute("SELECT 1 FROM production_lines LIMIT 1").fetchone():
            return

        ok_by_line = [950, 820, 1020, 900, 750, 980, 870, 1050, 920, 880]
        line_02_machines = [100, 95, 0, 100, 0, 90, 85, 100, 100, 50]

        for line_id, ok_count in enumerate(ok_by_line, start=1):
            conn.execute(
                "INSERT INTO production_lines (id, line_code, line_name, description, is_active, daily_target) "
                "VALUES (?, ?, ?, ?, 1, 1000)",
                (line_id, f"L{line_id:02}", f"Line {line_id:02}", "Area produksi manufaktur"),
            )
            for idx in range(1, 11):
                machine_id = (line_id - 1) * 10 + idx
                base_status = "MAINTENANCE" if machine_id == 63 else "RUNNING"
                conn.execute(
                    "INSERT INTO machines (id, line_id, machine_code, machine_name, status) "
                    "VALUES (?, ?, ?, ?, ?)",
                    (machine_id, line_id, f"M{idx:02}", f"Machine {idx:02}", base_status),
                )
                units = line_02_machines[idx - 1] if line_id == 2 else ok_count // 10
                if units > 0:
                    seed_production(conn, day, line_id, machine_id, units)
            if line_id == 2:
                seed_production(conn, day, line_id, None, ok_count - sum(line_02_machines))

        sample_problems = (
            (2, 13, "Sensor", "Sensor tidak mendeteksi produk", "Stop Produksi", "OPEN"),
            (2, 15, "Mechanical", "Motor conveyor panas", "Stop Produksi", "IN PROGRESS"),
            (4, 37, "Mechanical", "Tekanan pneumatik rendah", "Reduced Speed", "OPEN"),
            (5, 42, "Quality", "Hasil produk tidak sesuai spesifikasi", "Minor", "OPEN"),
            (9, 84, "Mechanical", "Mesin mengalami vibrasi", "Stop Produksi", "RESOLVED"),
        )
        for line_id, machine_id, category, desc, impact, status in sample_problems:
            conn.execute(
                f"INSERT INTO machine_problems ({', '.join(PROBLEM_FIELDS)}) "
                f"VALUES ({','.join('?' * len(PROBLEM_FIELDS))})",
                (
                    line_id,
                    machine_id,
                    category,
                    desc,
                    impact,
                    "Operator Simulasi",
                    status,
                    f"{day}T09:10:00+07:00",
                    day,
                    1,
                    f"{day}T09:40:00+07:00" if status == "RESOLVED" else None,
                ),
            )


def require_int(value, label: str, low: int = 1, high: int = 1_000_000) -> int:
    if type(value) is not int or not (low <= value <= high):
        raise ApiError(422, f"{label} harus bilangan bulat antara {low} dan {high}.")
    return value


def require_text(value, label: str, maximum: int, optional: bool = False) -> str:
    if not isinstance(value, str):
        raise ApiError(422, f"{label} harus berupa teks.")
    clean = value.strip()
    if len(clean) > maximum or (not optional and not clean):
        rule = "maksimal" if optional else "wajib diisi, maksimal"
        raise ApiError(422, f"{label} {rule} {maximum} karakter.")
    return clean


def require_choice(value, choices, label: str):
    if value not in choices:
        raise ApiError(422, f"{label} tidak valid.")
    return value


def parse_date_str(value) -> str:
    try:
        parsed = date.fromisoformat(value)
        if parsed.isoformat() == value:
            return value
    except (ValueError, TypeError):
        pass
    raise ApiError(422, "Tanggal harus berformat YYYY-MM-DD.")


def parse_time_str(value) -> str:
    if isinstance(value, str) and re.fullmatch(r"(?:[01]\d|2[0-3]):[0-5]\d", value):
        return value
    raise ApiError(422, "Jam harus berformat HH:MM.")


def parse_timestamp(value) -> datetime:
    try:
        moment = datetime.fromisoformat(value)
        if moment.tzinfo and isinstance(value, str) and "T" in value:
            return moment.astimezone(JAKARTA).replace(microsecond=0)
    except (ValueError, TypeError, OverflowError):
        pass
    raise ApiError(422, "Waktu kejadian harus format ISO-8601 dengan zona waktu.")


def validate_machine(conn, line_id: int, value, optional: bool):
    if not conn.execute(
        "SELECT 1 FROM production_lines WHERE id = ? AND is_active = 1", (line_id,)
    ).fetchone():
        raise ApiError(422, "Line produksi tidak tersedia.")
    if value is None and optional:
        return None
    machine_id = require_int(value, "Mesin")
    if not conn.execute(
        "SELECT 1 FROM machines WHERE line_id = ? AND id = ?", (line_id, machine_id)
    ).fetchone():
        raise ApiError(422, "Mesin tidak berada pada line yang dipilih.")
    return machine_id


def parse_photo(body: dict, previous=None):
    if "photo_base64" not in body:
        return previous
    raw = body["photo_base64"]
    if raw is None or raw == "":
        return None
    try:
        decoded = base64.b64decode(raw, validate=True)
    except (ValueError, TypeError, binascii.Error):
        raise ApiError(422, "Format Base64 foto tidak valid.") from None
    if (
        len(decoded) > MAX_PHOTO_BYTES
        or not decoded.startswith(b"\xff\xd8\xff")
        or not decoded.endswith(b"\xff\xd9")
    ):
        raise ApiError(422, "Foto harus berformat JPEG dengan ukuran maksimal 2 MB.")
    return decoded


def parse_request_id(body: dict):
    val = body.get("request_id")
    if val is None:
        return None
    try:
        return str(UUID(val))
    except (AttributeError, TypeError, ValueError):
        raise ApiError(422, "ID permintaan tidak valid.") from None


def calc_percent(part: int, total: int) -> float:
    return round(part * 100.0 / total, 2) if total > 0 else 0.0


def get_line_summaries(conn, day: str) -> list[dict]:
    start = datetime.combine(date.fromisoformat(day), time(6, 0), JAKARTA)
    elapsed_ratio = min(max((now_wib() - start).total_seconds() / 86400.0, 0.0), 1.0)
    rows = conn.execute(
        """
        WITH output AS (
            SELECT line_id, SUM(production_ok) AS ok, SUM(reject_qty) AS reject
            FROM production_records
            WHERE production_date = ?
            GROUP BY line_id
        ),
        equipment AS (
            SELECT line_id, COUNT(*) AS machine_count,
                   SUM(status IN ('STOP', 'PROBLEM')) AS issue_count
            FROM current_machines
            GROUP BY line_id
        ),
        reports AS (
            SELECT line_id, COUNT(*) AS problem_count
            FROM machine_problems
            WHERE work_date = ?
            GROUP BY line_id
        )
        SELECT
            l.id, l.line_code, l.line_name, l.description, l.daily_target AS target,
            COALESCE(o.ok, 0) AS production_ok,
            COALESCE(o.reject, 0) AS reject_qty,
            COALESCE(e.machine_count, 0) AS machine_count,
            COALESCE(e.issue_count, 0) AS problem_machines,
            COALESCE(r.problem_count, 0) AS problem_count
        FROM production_lines l
        LEFT JOIN output o ON o.line_id = l.id
        LEFT JOIN equipment e ON e.line_id = l.id
        LEFT JOIN reports r ON r.line_id = l.id
        WHERE l.is_active = 1
        ORDER BY l.id
        """,
        (day, day),
    )
    summaries = []
    for row in rows:
        item = dict(row)
        ok = item["production_ok"]
        rej = item["reject_qty"]
        target = item["target"]
        total_output = ok + rej
        if ok >= target:
            status = "ACHIEVED"
        elif ok < target * elapsed_ratio:
            status = "BEHIND TARGET"
        else:
            status = "ON PROGRESS"
        item.update(
            achievement=calc_percent(ok, target),
            gap=ok - target,
            status=status,
            total_output=total_output,
            reject_rate=calc_percent(rej, total_output),
        )
        summaries.append(item)
    return summaries


def get_dashboard(conn, day: str) -> dict:
    lines = get_line_summaries(conn, day)
    totals = {
        key: sum(line[key] for line in lines)
        for key in ("target", "production_ok", "reject_qty", "total_output", "problem_count", "machine_count")
    }
    problem_lines = sum(1 for line in lines if line["problem_machines"] > 0)
    active_problems = conn.execute(
        "SELECT COUNT(*) FROM machine_problems WHERE problem_status <> 'RESOLVED'"
    ).fetchone()[0]
    return {
        **totals,
        "date": day,
        "total_lines": len(lines),
        "normal_lines": len(lines) - problem_lines,
        "problem_lines": problem_lines,
        "active_problems": active_problems,
        "achievement": calc_percent(totals["production_ok"], totals["target"]),
        "reject_rate": calc_percent(totals["reject_qty"], totals["total_output"]),
        "lines": lines,
    }


def get_machines(conn, line_id: int, day: str) -> list[dict]:
    if not conn.execute(
        "SELECT 1 FROM production_lines WHERE id = ? AND is_active = 1", (line_id,)
    ).fetchone():
        raise ApiError(404, "Line produksi tidak ditemukan.")
    rows = conn.execute(
        """
        SELECT
            m.id, m.line_id, m.machine_code, m.machine_name, m.status,
            COALESCE((
                SELECT SUM(pr.production_ok)
                FROM production_records pr
                WHERE pr.machine_id = m.id AND pr.production_date = ?
            ), 0) AS production_ok,
            (
                SELECT mp.description
                FROM machine_problems mp
                WHERE mp.machine_id = m.id AND mp.problem_status <> 'RESOLVED'
                ORDER BY (mp.problem_status = 'OPEN' AND mp.impact = 'Stop Produksi') DESC,
                         mp.reported_at DESC, mp.id DESC
                LIMIT 1
            ) AS active_description
        FROM current_machines m
        WHERE m.line_id = ?
        ORDER BY m.id
        """,
        (day, line_id),
    )
    return [dict(r) for r in rows]


def list_records(conn, query: dict, is_problem: bool) -> list[dict]:
    select = PROBLEM_SELECT if is_problem else PRODUCTION_SELECT
    date_col = "p.work_date" if is_problem else "p.production_date"
    allowed = {
        "line_id": "p.line_id",
        "machine_id": "p.machine_id",
        "date": date_col,
        "shift": "p.shift",
    }
    if is_problem:
        allowed["status"] = "p.problem_status"

    where_clauses, args = [], []
    for param, col in allowed.items():
        if param not in query or not query[param][0]:
            continue
        raw = query[param][0]
        where_clauses.append(f"{col} = ?")
        if param == "date":
            args.append(parse_date_str(raw))
        elif param == "status":
            args.append(require_choice(raw, PROBLEM_STATUSES, "Status problem"))
        else:
            num = int(raw) if re.fullmatch(r"[0-9]{1,7}", raw) else None
            upper = 3 if param == "shift" else 1_000_000
            args.append(require_int(num, param, 1, upper))

    where_sql = f" WHERE {' AND '.join(where_clauses)}" if where_clauses else ""
    order_sql = (
        "p.reported_at DESC, p.id DESC"
        if is_problem
        else "p.production_date DESC, p.production_time DESC, p.id DESC"
    )
    rows = conn.execute(f"{select}{where_sql} ORDER BY {order_sql}", args)
    return [dict(r) for r in rows]


def write_record(conn, is_problem: bool, method: str, item_id, body: dict):
    table = "machine_problems" if is_problem else "production_records"
    fields = PROBLEM_FIELDS if is_problem else PRODUCTION_FIELDS
    select = PROBLEM_SELECT if is_problem else PRODUCTION_SELECT

    conn.execute("BEGIN IMMEDIATE")
    previous = None
    if item_id is not None:
        previous = conn.execute(f"SELECT * FROM {table} WHERE id = ?", (item_id,)).fetchone()
        if previous is None:
            raise ApiError(404, "Data tidak ditemukan.")

    if method == "DELETE":
        conn.execute(f"DELETE FROM {table} WHERE id = ?", (item_id,))
        return 204, None

    if is_problem and previous is not None:
        merged = dict(previous)
        merged.update(body)
        body = merged

    if is_problem:
        line_id = require_int(body.get("line_id"), "Line")
        machine_id = validate_machine(conn, line_id, body.get("machine_id"), optional=False)
        moment = parse_timestamp(body.get("reported_at"))
        status = require_choice(body.get("problem_status", "OPEN"), PROBLEM_STATUSES, "Status problem")
        resolved_at = (
            ((previous["resolved_at"] if previous else None) or now_wib().isoformat())
            if status == "RESOLVED"
            else None
        )
        values = (
            line_id,
            machine_id,
            require_choice(body.get("problem_category"), CATEGORIES, "Kategori"),
            require_text(body.get("description"), "Deskripsi", 500),
            require_choice(body.get("impact"), IMPACTS, "Dampak"),
            require_text(body.get("reported_by"), "Pelapor", 80),
            status,
            moment.isoformat(),
            work_date_for(moment).isoformat(),
            work_shift_for(moment),
            resolved_at,
            parse_photo(body, previous["photo"] if previous else None),
        )
        fields = fields + ("photo",)
    else:
        line_id = require_int(body.get("line_id"), "Line")
        machine_id = validate_machine(conn, line_id, body.get("machine_id"), optional=True)
        values = (
            line_id,
            machine_id,
            parse_date_str(body.get("production_date")),
            parse_time_str(body.get("production_time")),
            require_int(body.get("shift"), "Shift", 1, 3),
            require_int(body.get("production_ok"), "Produksi OK", 0),
            require_int(body.get("reject_qty"), "Reject", 0),
            require_text(body.get("operator_name"), "Nama Operator", 80),
            require_text(body.get("notes", ""), "Catatan", 400, optional=True),
        )

    if method == "POST":
        token = parse_request_id(body)
        if token:
            existing = conn.execute(
                f"SELECT id FROM {table} WHERE request_id = ?", (token,)
            ).fetchone()
            if existing:
                row = conn.execute(f"{select} WHERE p.id = ?", (existing["id"],)).fetchone()
                return 200, dict(row)
        fields = fields + ("request_id",)
        values = values + (token,)
        if not is_problem:
            fields = fields + ("created_at",)
            values = values + (now_wib().isoformat(),)
        placeholders = ", ".join("?" for _ in values)
        item_id = conn.execute(
            f"INSERT INTO {table} ({', '.join(fields)}) VALUES ({placeholders})", values
        ).lastrowid
        status_code = 201
    else:
        assignments = ", ".join(f"{col} = ?" for col in fields)
        conn.execute(f"UPDATE {table} SET {assignments} WHERE id = ?", (*values, item_id))
        status_code = 200

    row = conn.execute(f"{select} WHERE p.id = ?", (item_id,)).fetchone()
    return status_code, dict(row)


class ApiHandler(BaseHTTPRequestHandler):
    def dispatch(self):
        route = urlsplit(self.path)
        query = parse_qs(route.query, keep_blank_values=True, max_num_fields=16)
        path, method = route.path, self.command

        with closing(connect(self.server.database)) as conn, conn:
            if method == "GET":
                conn.execute("BEGIN")
                if path == "/api/health":
                    conn.execute("SELECT 1 FROM production_lines LIMIT 1").fetchone()
                    return 200, {
                        "status": "ok",
                        "database": "SQLite",
                        "work_date": work_date_for(now_wib()).isoformat(),
                    }
                if path in ("/api/dashboard", "/api/lines"):
                    day = parse_date_str(query.get("date", [work_date_for(now_wib()).isoformat()])[0])
                    data = get_dashboard(conn, day) if path.endswith("/dashboard") else get_line_summaries(conn, day)
                    return 200, data
                if m := re.fullmatch(r"/api/lines/([0-9]{1,6})/machines", path):
                    day = parse_date_str(query.get("date", [work_date_for(now_wib()).isoformat()])[0])
                    return 200, get_machines(conn, int(m[1]), day)
                if m := re.fullmatch(r"/api/problems/([0-9]{1,16})/photo", path):
                    row = conn.execute(
                        "SELECT photo FROM machine_problems WHERE id = ?", (int(m[1]),)
                    ).fetchone()
                    if row and row["photo"]:
                        return 200, row["photo"]
                    raise ApiError(404, "Foto tidak ditemukan.")
                if path in ("/api/production", "/api/problems"):
                    return 200, list_records(conn, query, path.endswith("/problems"))
                if m := re.fullmatch(r"/api/(production|problems)/([0-9]{1,16})", path):
                    select = PROBLEM_SELECT if m[1] == "problems" else PRODUCTION_SELECT
                    row = conn.execute(f"{select} WHERE p.id = ?", (int(m[2]),)).fetchone()
                    if row:
                        return 200, dict(row)
                    raise ApiError(404, "Data tidak ditemukan.")

            if m := re.fullmatch(r"/api/(production|problems)(?:/([0-9]{1,16}))?", path):
                item_id = int(m[2]) if m[2] else None
                if (method == "POST" and item_id is None) or (method in ("PUT", "DELETE") and item_id is not None):
                    body = {} if method == "DELETE" else self.read_json()
                    return write_record(conn, m[1] == "problems", method, item_id, body)
                raise ApiError(405, "Metode HTTP tidak didukung pada endpoint ini.")

        raise ApiError(404, "Endpoint tidak ditemukan.")

    def read_json(self) -> dict:
        if self.headers.get_content_type() != "application/json":
            raise ApiError(415, "Header Content-Type harus application/json.")
        length = int(self.headers.get("Content-Length", "0"))
        if not (0 < length <= MAX_BODY_BYTES):
            raise ApiError(413, "Ukuran body permintaan kosong atau melebihi batas.")
        body = json.loads(self.rfile.read(length))
        if not isinstance(body, dict):
            raise ApiError(400, "Payload JSON harus berupa objek.")
        return body

    def log_message(self, format, *args):
        try:
            super().log_message(format, *args)
        except OSError:
            pass

    def handle_request(self):
        try:
            status, payload = self.dispatch()
        except ApiError as err:
            status, payload = err.status, {"message": str(err)}
        except (ValueError, TimeoutError):
            status, payload = 400, {"message": "Format permintaan tidak valid."}
        except sqlite3.Error as err:
            self.log_error("SQLite error: %s", err)
            status, payload = 503, {"message": "Database sedang sibuk. Coba lagi."}
        except Exception as err:
            self.log_error("Unexpected error: %s", err)
            status, payload = 500, {"message": "Terjadi kesalahan internal server."}

        is_photo = isinstance(payload, bytes)
        body = payload if is_photo else b"" if payload is None else json.dumps(payload, ensure_ascii=False).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "image/jpeg" if is_photo else "application/json; charset=utf-8")
        self.send_header("Cache-Control", "no-store")
        self.send_header("Connection", "close")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        if body:
            try:
                self.wfile.write(body)
            except (ConnectionResetError, BrokenPipeError):
                pass

    do_GET = do_POST = do_PUT = do_DELETE = handle_request


def detect_lan_ip() -> str:
    try:
        with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as s:
            s.connect(("8.8.8.8", 80))
            return s.getsockname()[0]
    except OSError:
        return "127.0.0.1"


class ReusableThreadingHTTPServer(ThreadingHTTPServer):
    allow_reuse_address = os.name != "nt"


def create_server(database: Path, host: str, port: int) -> ThreadingHTTPServer:
    server = ReusableThreadingHTTPServer((host, port), ApiHandler)
    server.database = database
    return server


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="Manufacturing Production Monitoring REST API")
    parser.add_argument("--host", default="0.0.0.0", help="Alamat bind server (default: 0.0.0.0)")
    parser.add_argument("--port", default=8765, type=int, help="Port HTTP server (default: 8765)")
    parser.add_argument("--db", default=HERE / "data" / "manufacturing.sqlite3", type=Path)
    args = parser.parse_args()

    initialize_database(args.db, work_date_for(now_wib()).isoformat())
    lan_ip = detect_lan_ip()
    with create_server(args.db, args.host, args.port) as srv:
        print(f"Server berjalan di : http://127.0.0.1:{srv.server_port}/api/health", flush=True)
        print(f"ADB Reverse (HP)   : http://127.0.0.1:{srv.server_port}/ (jalankan: adb reverse tcp:{srv.server_port} tcp:{srv.server_port})", flush=True)
        print(f"Emulator Android   : http://10.0.2.2:{srv.server_port}/", flush=True)
        print(f"HP Fisik (Wi-Fi)   : http://{lan_ip}:{srv.server_port}/", flush=True)
        print(f"Database SQLite    : {args.db.resolve()}", flush=True)
        try:
            srv.serve_forever()
        except KeyboardInterrupt:
            print("\nServer dihentikan.")
