-- =====================================================================
-- EMS - V1__init.sql
-- Place at: api/src/main/resources/db/migration/V1__init.sql
-- MySQL 8.0.16+ (CHECK constraints are enforced from that version)
-- Enums are VARCHAR + CHECK so Hibernate's @Enumerated(EnumType.STRING)
-- works cleanly with spring.jpa.hibernate.ddl-auto=validate
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. Application users (people who log in: ADMIN / MANAGER)
-- ---------------------------------------------------------------------
CREATE TABLE app_users (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    username         VARCHAR(50)   NOT NULL,
    password_hash    VARCHAR(100)  NOT NULL,              -- BCrypt
    full_name        VARCHAR(100)  NOT NULL,
    email            VARCHAR(120)  NOT NULL,
    role             VARCHAR(20)   NOT NULL,
    enabled          BOOLEAN       NOT NULL DEFAULT TRUE,
    failed_attempts  INT           NOT NULL DEFAULT 0,    -- brute-force protection
    locked_until     DATETIME(6)   NULL,
    last_login_at    DATETIME(6)   NULL,
    created_at       DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at       DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_app_users_username UNIQUE (username),
    CONSTRAINT uk_app_users_email    UNIQUE (email),
    CONSTRAINT ck_app_users_role     CHECK (role IN ('ADMIN', 'MANAGER'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- 2. Departments
-- ---------------------------------------------------------------------
CREATE TABLE departments (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    name         VARCHAR(100) NOT NULL,
    description  VARCHAR(255) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_departments_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- 3. Employee code counter (EMP-0001, EMP-0002 ...)
--    Service reads the row with a pessimistic lock, increments, formats.
-- ---------------------------------------------------------------------
CREATE TABLE code_sequences (
    name      VARCHAR(30) NOT NULL,
    next_val  BIGINT      NOT NULL,
    PRIMARY KEY (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- 4. Employees (job + personal + payroll identity details)
-- ---------------------------------------------------------------------
CREATE TABLE employees (
    id                       BIGINT        NOT NULL AUTO_INCREMENT,

    -- Job details
    employee_code            VARCHAR(20)   NOT NULL,
    status                   VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE',
    department_id            BIGINT        NULL,
    designation              VARCHAR(100)  NOT NULL,
    employment_type          VARCHAR(20)   NOT NULL DEFAULT 'FULL_TIME',
    date_of_joining          DATE          NOT NULL,
    date_of_exit             DATE          NULL,
    work_location            VARCHAR(100)  NULL,
    work_email               VARCHAR(120)  NOT NULL,
    reporting_manager_id     BIGINT        NULL,

    -- Personal details
    first_name               VARCHAR(60)   NOT NULL,
    last_name                VARCHAR(60)   NOT NULL,
    date_of_birth            DATE          NOT NULL,
    gender                   VARCHAR(20)   NULL,
    marital_status           VARCHAR(20)   NULL,
    phone                    VARCHAR(20)   NOT NULL,
    personal_email           VARCHAR(120)  NULL,
    current_address          VARCHAR(500)  NULL,
    permanent_address        VARCHAR(500)  NULL,
    emergency_contact_name   VARCHAR(100)  NULL,
    emergency_contact_phone  VARCHAR(20)   NULL,
    emergency_contact_relation VARCHAR(50) NULL,

    -- Payroll identity details (mask in list responses; encrypt at rest if you want extra credit)
    bank_name                VARCHAR(100)  NULL,
    bank_account_number      VARCHAR(64)   NULL,
    bank_ifsc                VARCHAR(20)   NULL,
    pan_number               VARCHAR(64)   NULL,
    uan_number               VARCHAR(64)   NULL,

    -- Soft delete + audit
    deleted                  BOOLEAN       NOT NULL DEFAULT FALSE,
    deleted_at               DATETIME(6)   NULL,
    deleted_by               VARCHAR(50)   NULL,
    created_by               VARCHAR(50)   NOT NULL,
    created_at               DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_by               VARCHAR(50)   NULL,
    updated_at               DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),

    PRIMARY KEY (id),
    CONSTRAINT uk_employees_code        UNIQUE (employee_code),
    CONSTRAINT uk_employees_work_email  UNIQUE (work_email),
    CONSTRAINT fk_employees_department  FOREIGN KEY (department_id)
        REFERENCES departments (id),
    CONSTRAINT fk_employees_manager     FOREIGN KEY (reporting_manager_id)
        REFERENCES employees (id),
    CONSTRAINT ck_employees_status      CHECK (status IN ('ACTIVE', 'ON_LEAVE', 'RESIGNED', 'TERMINATED')),
    CONSTRAINT ck_employees_emp_type    CHECK (employment_type IN ('FULL_TIME', 'PART_TIME', 'CONTRACT', 'INTERN')),
    CONSTRAINT ck_employees_exit_date   CHECK (date_of_exit IS NULL OR date_of_exit >= date_of_joining)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE INDEX idx_employees_name        ON employees (last_name, first_name);
CREATE INDEX idx_employees_department  ON employees (department_id);
CREATE INDEX idx_employees_status      ON employees (status);
CREATE INDEX idx_employees_deleted     ON employees (deleted);
CREATE INDEX idx_employees_manager     ON employees (reporting_manager_id);

-- ---------------------------------------------------------------------
-- 5. Salary history (append-only: one row per revision).
--    Current salary = row with the latest effective_from <= today.
-- ---------------------------------------------------------------------
CREATE TABLE salary_history (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    employee_id     BIGINT         NOT NULL,
    effective_from  DATE           NOT NULL,
    basic           DECIMAL(12,2)  NOT NULL,
    hra             DECIMAL(12,2)  NOT NULL DEFAULT 0.00,
    allowances      DECIMAL(12,2)  NOT NULL DEFAULT 0.00,
    deductions      DECIMAL(12,2)  NOT NULL DEFAULT 0.00,
    gross           DECIMAL(12,2)  NOT NULL,              -- basic + hra + allowances (computed in service)
    net             DECIMAL(12,2)  NOT NULL,              -- gross - deductions (computed in service)
    currency        CHAR(3)        NOT NULL DEFAULT 'INR',
    reason          VARCHAR(30)    NOT NULL,
    remarks         VARCHAR(255)   NULL,
    changed_by      VARCHAR(50)    NOT NULL,
    created_at      DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_salary_history_employee FOREIGN KEY (employee_id)
        REFERENCES employees (id),
    CONSTRAINT uk_salary_history_effective UNIQUE (employee_id, effective_from),
    CONSTRAINT ck_salary_history_reason   CHECK (reason IN ('JOINING', 'INCREMENT', 'PROMOTION', 'CORRECTION', 'OTHER')),
    CONSTRAINT ck_salary_history_amounts  CHECK (basic >= 0 AND hra >= 0 AND allowances >= 0
                                                 AND deductions >= 0 AND gross >= 0 AND net >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE INDEX idx_salary_history_employee ON salary_history (employee_id, effective_from);

-- ---------------------------------------------------------------------
-- 6. Payslips (optional monthly payroll record, one per employee per month)
-- ---------------------------------------------------------------------
CREATE TABLE payslips (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    employee_id     BIGINT         NOT NULL,
    pay_year        SMALLINT       NOT NULL,
    pay_month       TINYINT        NOT NULL,
    basic           DECIMAL(12,2)  NOT NULL,
    hra             DECIMAL(12,2)  NOT NULL DEFAULT 0.00,
    allowances      DECIMAL(12,2)  NOT NULL DEFAULT 0.00,
    deductions      DECIMAL(12,2)  NOT NULL DEFAULT 0.00,
    gross           DECIMAL(12,2)  NOT NULL,
    net_pay         DECIMAL(12,2)  NOT NULL,
    status          VARCHAR(20)    NOT NULL DEFAULT 'PENDING',
    paid_on         DATE           NULL,
    generated_by    VARCHAR(50)    NOT NULL,
    created_at      DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_payslips_employee FOREIGN KEY (employee_id)
        REFERENCES employees (id),
    CONSTRAINT uk_payslips_period   UNIQUE (employee_id, pay_year, pay_month),
    CONSTRAINT ck_payslips_month    CHECK (pay_month BETWEEN 1 AND 12),
    CONSTRAINT ck_payslips_status   CHECK (status IN ('PENDING', 'PAID', 'ON_HOLD'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- 7. Employee documents (metadata only; files live on disk under UUID names)
-- ---------------------------------------------------------------------
CREATE TABLE employee_documents (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    employee_id         BIGINT        NOT NULL,
    doc_type            VARCHAR(30)   NOT NULL,
    original_file_name  VARCHAR(255)  NOT NULL,
    stored_file_name    VARCHAR(100)  NOT NULL,           -- UUID-based, never the user's name
    content_type        VARCHAR(100)  NOT NULL,
    file_size           BIGINT        NOT NULL,
    verified            BOOLEAN       NOT NULL DEFAULT FALSE,
    verified_by         VARCHAR(50)   NULL,
    verified_at         DATETIME(6)   NULL,
    uploaded_by         VARCHAR(50)   NOT NULL,
    uploaded_at         DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_documents_employee FOREIGN KEY (employee_id)
        REFERENCES employees (id),
    CONSTRAINT uk_documents_stored_name UNIQUE (stored_file_name),
    CONSTRAINT ck_documents_type CHECK (doc_type IN
        ('AADHAAR', 'PAN', 'PASSPORT', 'RESUME', 'OFFER_LETTER',
         'EDUCATION_CERTIFICATE', 'EXPERIENCE_LETTER', 'BANK_PROOF', 'OTHER')),
    CONSTRAINT ck_documents_size CHECK (file_size > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE INDEX idx_documents_employee ON employee_documents (employee_id);

-- ---------------------------------------------------------------------
-- 8. Audit log (who did what, when)
-- ---------------------------------------------------------------------
CREATE TABLE audit_logs (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    action        VARCHAR(30)   NOT NULL,                 -- CREATE, UPDATE, DELETE, SALARY_REVISION, DOC_UPLOAD ... (logins go in login_logs)
    entity_type   VARCHAR(50)   NOT NULL,
    entity_id     BIGINT        NULL,
    performed_by  VARCHAR(50)   NOT NULL,
    details       JSON          NULL,                     -- changed fields; never log PAN/bank numbers
    ip_address    VARCHAR(45)   NULL,
    performed_at  DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE INDEX idx_audit_entity ON audit_logs (entity_type, entity_id);
CREATE INDEX idx_audit_user   ON audit_logs (performed_by);
CREATE INDEX idx_audit_time   ON audit_logs (performed_at);

-- ---------------------------------------------------------------------
-- 9. Login logs (every login attempt, success or failure)
--    user_id is NULL when the username does not exist.
--    Never store the password or token here.
-- ---------------------------------------------------------------------
CREATE TABLE login_logs (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    user_id         BIGINT        NULL,
    username        VARCHAR(50)   NOT NULL,               -- as typed in the login form
    success         BOOLEAN       NOT NULL,
    failure_reason  VARCHAR(30)   NULL,                   -- BAD_PASSWORD, UNKNOWN_USER, ACCOUNT_LOCKED, ACCOUNT_DISABLED
    ip_address      VARCHAR(45)   NULL,
    user_agent      VARCHAR(255)  NULL,
    logged_at       DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_login_logs_user FOREIGN KEY (user_id)
        REFERENCES app_users (id) ON DELETE SET NULL,
    CONSTRAINT ck_login_logs_reason CHECK (failure_reason IS NULL OR failure_reason IN
        ('BAD_PASSWORD', 'UNKNOWN_USER', 'ACCOUNT_LOCKED', 'ACCOUNT_DISABLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE INDEX idx_login_logs_user ON login_logs (user_id, logged_at);
CREATE INDEX idx_login_logs_time ON login_logs (logged_at);
CREATE INDEX idx_login_logs_ip   ON login_logs (ip_address, logged_at);

-- ---------------------------------------------------------------------
-- 10. Seed data
--    The ADMIN user is NOT seeded here: a BCrypt hash must be generated
--    by the app. Create it in a CommandLineRunner on first startup.
-- ---------------------------------------------------------------------
INSERT INTO code_sequences (name, next_val) VALUES ('EMPLOYEE', 1);

INSERT INTO departments (name, description) VALUES
    ('Engineering',     'Software development and QA'),
    ('Human Resources', 'Hiring, onboarding and employee relations'),
    ('Finance',         'Accounts and payroll'),
    ('Sales',           'Sales and business development'),
    ('Operations',      'Day-to-day operations and support');
