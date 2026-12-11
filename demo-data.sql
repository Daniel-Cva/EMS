-- Run against a local demo database after Flyway has applied the migrations.
START TRANSACTION;

-- Use the same counter lock as the API and advance only for new employees.
SET @demo_next_code = NULL;
SELECT next_val INTO @demo_next_code
FROM code_sequences
WHERE name = 'EMPLOYEE'
FOR UPDATE;

INSERT INTO employees (
    employee_code, first_name, last_name, work_email, phone, date_of_birth,
    date_of_joining, department_id, designation, status, work_location, created_by
)
WITH demo AS (
    SELECT 1 AS sort_order, 'Maya' AS first_name, 'Rao' AS last_name,
           'maya.rao@demo.example.invalid' AS email, '+12025550131' AS phone,
           '1994-05-21' AS birth_date, '2026-10-01' AS joining_date,
           'Engineering' AS department, 'Software Engineer' AS designation, 'ACTIVE' AS status
    UNION ALL
    SELECT 2, 'Rohan', 'Shah', 'rohan.shah@demo.example.invalid', '+12025550132',
           '1991-11-03', '2026-08-17', 'Finance', 'Finance Analyst', 'ON_LEAVE'
    UNION ALL
    SELECT 3, 'Leena', 'Das', 'leena.das@demo.example.invalid', '+12025550133',
           '1996-02-14', '2026-09-07', 'Human Resources', 'People Operations Coordinator', 'ACTIVE'
), missing AS (
    SELECT demo.*, d.id AS department_id,
           @demo_next_code + ROW_NUMBER() OVER (ORDER BY demo.sort_order) - 1 AS code_number
    FROM demo
    JOIN departments d ON d.name = demo.department
    WHERE @demo_next_code IS NOT NULL
      AND NOT EXISTS (SELECT 1 FROM employees e WHERE e.work_email = demo.email)
)
SELECT CONCAT('EMP-', LPAD(code_number, GREATEST(4, CHAR_LENGTH(code_number)), '0')),
       first_name, last_name, email, phone, birth_date, joining_date,
       department_id, designation, status, 'Bengaluru', 'demo-seed'
FROM missing;

SET @demo_inserted = ROW_COUNT();
UPDATE code_sequences
SET next_val = next_val + @demo_inserted
WHERE name = 'EMPLOYEE' AND @demo_inserted > 0;

INSERT INTO salary_history (
    employee_id, effective_from, basic, hra, deductions, gross, net, reason, changed_by
)
WITH revisions AS (
    SELECT 'maya.rao@demo.example.invalid' AS email, '2026-10-01' AS effective_from,
           50000.00 AS basic, 0.00 AS hra, 0.00 AS deductions, 'JOINING' AS reason
    UNION ALL SELECT 'maya.rao@demo.example.invalid', '2026-11-01', 55000.00, 0.00, 0.00, 'INCREMENT'
    UNION ALL SELECT 'rohan.shah@demo.example.invalid', '2026-08-17', 52000.00, 8000.00, 3000.00, 'JOINING'
    UNION ALL SELECT 'leena.das@demo.example.invalid', '2026-09-07', 38000.00, 6000.00, 2200.00, 'JOINING'
)
SELECT e.id, r.effective_from, r.basic, r.hra, r.deductions,
       r.basic + r.hra, r.basic + r.hra - r.deductions, r.reason, 'demo-seed'
FROM revisions r
JOIN employees e ON e.work_email = r.email AND e.created_by = 'demo-seed' AND e.deleted = FALSE
WHERE NOT EXISTS (
    SELECT 1 FROM salary_history s WHERE s.employee_id = e.id AND s.effective_from = r.effective_from
);

INSERT INTO payslips (
    employee_id, pay_year, pay_month, basic, hra, allowances, deductions,
    gross, net_pay, status, paid_on, generated_by
)
WITH periods AS (
    SELECT 'maya.rao@demo.example.invalid' AS email, 10 AS pay_month,
           'PAID' AS status, CAST('2026-11-02' AS DATE) AS paid_on
    UNION ALL SELECT 'maya.rao@demo.example.invalid', 11, 'PAID', CAST('2026-12-01' AS DATE)
    UNION ALL SELECT 'rohan.shah@demo.example.invalid', 11, 'ON_HOLD', NULL
    UNION ALL SELECT 'leena.das@demo.example.invalid', 11, 'PENDING', NULL
)
SELECT e.id, 2026, p.pay_month, s.basic, s.hra, s.allowances, s.deductions,
       s.gross, s.net, p.status, p.paid_on, 'demo-seed'
FROM periods p
JOIN employees e ON e.work_email = p.email AND e.created_by = 'demo-seed' AND e.deleted = FALSE
JOIN salary_history s ON s.employee_id = e.id AND s.effective_from = (
    SELECT MAX(revision.effective_from)
    FROM salary_history revision
    WHERE revision.employee_id = e.id
      AND revision.effective_from <= LAST_DAY(MAKEDATE(2026, 1) + INTERVAL (p.pay_month - 1) MONTH)
)
WHERE NOT EXISTS (
    SELECT 1 FROM payslips existing
    WHERE existing.employee_id = e.id AND existing.pay_year = 2026 AND existing.pay_month = p.pay_month
);

COMMIT;
