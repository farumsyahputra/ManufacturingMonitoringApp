-- Skema Database SQLite - Aplikasi Monitoring Proses Produksi Manufaktur
-- Sesuai Praktikum 6: production_lines, machines, production_records, machine_problems

CREATE TABLE IF NOT EXISTS production_lines (
    id INTEGER PRIMARY KEY,
    line_code TEXT NOT NULL UNIQUE,
    line_name TEXT NOT NULL,
    description TEXT NOT NULL,
    is_active INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0, 1)),
    daily_target INTEGER NOT NULL DEFAULT 1000 CHECK (daily_target > 0)
);

CREATE TABLE IF NOT EXISTS machines (
    id INTEGER PRIMARY KEY,
    line_id INTEGER NOT NULL REFERENCES production_lines(id),
    machine_code TEXT NOT NULL,
    machine_name TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'RUNNING' CHECK (status IN ('RUNNING', 'STOP', 'PROBLEM', 'MAINTENANCE')),
    UNIQUE (line_id, machine_code),
    UNIQUE (line_id, id)
);

CREATE TABLE IF NOT EXISTS production_records (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    line_id INTEGER NOT NULL REFERENCES production_lines(id),
    machine_id INTEGER,
    production_date TEXT NOT NULL,
    production_time TEXT NOT NULL,
    shift INTEGER NOT NULL CHECK (shift BETWEEN 1 AND 3),
    production_ok INTEGER NOT NULL CHECK (production_ok BETWEEN 0 AND 1000000),
    reject_qty INTEGER NOT NULL CHECK (reject_qty BETWEEN 0 AND 1000000),
    operator_name TEXT NOT NULL,
    notes TEXT NOT NULL DEFAULT '',
    created_at TEXT NOT NULL,
    request_id TEXT UNIQUE,
    FOREIGN KEY (line_id, machine_id) REFERENCES machines(line_id, id)
);

CREATE TABLE IF NOT EXISTS machine_problems (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    line_id INTEGER NOT NULL,
    machine_id INTEGER NOT NULL,
    problem_category TEXT NOT NULL CHECK (problem_category IN ('Electrical', 'Mechanical', 'Sensor', 'Quality', 'Other')),
    description TEXT NOT NULL,
    impact TEXT NOT NULL CHECK (impact IN ('Stop Produksi', 'Reduced Speed', 'Minor')),
    reported_by TEXT NOT NULL,
    photo BLOB,
    problem_status TEXT NOT NULL DEFAULT 'OPEN' CHECK (problem_status IN ('OPEN', 'IN PROGRESS', 'RESOLVED')),
    reported_at TEXT NOT NULL,
    work_date TEXT NOT NULL,
    shift INTEGER NOT NULL CHECK (shift BETWEEN 1 AND 3),
    resolved_at TEXT,
    request_id TEXT UNIQUE,
    FOREIGN KEY (line_id, machine_id) REFERENCES machines(line_id, id)
);

CREATE INDEX IF NOT EXISTS idx_production_lookup
ON production_records (production_date, line_id, shift, machine_id);

CREATE INDEX IF NOT EXISTS idx_problem_lookup
ON machine_problems (work_date, line_id, shift, machine_id, problem_status);

CREATE INDEX IF NOT EXISTS idx_active_problem
ON machine_problems (machine_id, problem_status);

CREATE VIEW IF NOT EXISTS current_machines AS
SELECT
    m.id,
    m.line_id,
    m.machine_code,
    m.machine_name,
    CASE
        WHEN EXISTS (
            SELECT 1 FROM machine_problems p
            WHERE p.machine_id = m.id
              AND p.problem_status = 'OPEN'
              AND p.impact = 'Stop Produksi'
        ) THEN 'STOP'
        WHEN EXISTS (
            SELECT 1 FROM machine_problems p
            WHERE p.machine_id = m.id
              AND p.problem_status <> 'RESOLVED'
        ) THEN 'PROBLEM'
        ELSE m.status
    END AS status
FROM machines m;
