CREATE TABLE IF NOT EXISTS users (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    phone VARCHAR(32) NOT NULL,
    password VARCHAR(100) NOT NULL,
    username VARCHAR(100) NULL,
    auth_token VARCHAR(255) NULL,
    token_issued_at DATETIME NULL,
    created_at DATETIME NULL DEFAULT CURRENT_TIMESTAMP,
    last_login_at DATETIME NULL,
    UNIQUE KEY uk_users_phone (phone),
    UNIQUE KEY uk_users_auth_token (auth_token),
    KEY idx_users_phone (phone),
    KEY idx_users_auth_token (auth_token)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS members (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    account_id BIGINT NOT NULL,
    name VARCHAR(50) NOT NULL,
    relation VARCHAR(30) NULL,
    birth_date VARCHAR(20) NULL,
    gender VARCHAR(10) NULL,
    avatar_path VARCHAR(255) NULL,
    created_at DATETIME NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_members_account FOREIGN KEY (account_id) REFERENCES users(id),
    KEY idx_members_account (account_id),
    KEY idx_members_account_name (account_id, name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS reports (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    member_id BIGINT NOT NULL,
    report_type VARCHAR(50) NOT NULL,
    report_date VARCHAR(20) NULL,
    created_at DATETIME NULL DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(50) NOT NULL,
    report_summary LONGTEXT NULL,
    structured_data LONGTEXT NULL,
    ocr_markdown LONGTEXT NULL,
    hospital_name VARCHAR(120) NULL,
    department VARCHAR(50) NULL,
    diagnosis LONGTEXT NULL,
    CONSTRAINT fk_reports_member FOREIGN KEY (member_id) REFERENCES members(id),
    KEY idx_reports_member_created (member_id, created_at),
    KEY idx_reports_member_status (member_id, status),
    KEY idx_reports_report_date (report_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS report_images (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    report_id BIGINT NOT NULL,
    file_path VARCHAR(255) NOT NULL,
    page_index INT NOT NULL DEFAULT 0,
    created_at DATETIME NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_report_images_report FOREIGN KEY (report_id) REFERENCES reports(id),
    KEY idx_report_images_report_page (report_id, page_index)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS organ_types (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    member_id BIGINT NOT NULL,
    type_name VARCHAR(50) NOT NULL,
    status VARCHAR(20) NOT NULL,
    type_summary LONGTEXT NULL,
    CONSTRAINT fk_organ_types_member FOREIGN KEY (member_id) REFERENCES members(id),
    UNIQUE KEY uk_organ_types_member_type (member_id, type_name),
    KEY idx_organ_types_member (member_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS organ_profiles (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    organ_type_id BIGINT NOT NULL,
    organ_name VARCHAR(50) NOT NULL,
    summary LONGTEXT NULL,
    updated_at DATETIME NULL,
    CONSTRAINT fk_organ_profiles_type FOREIGN KEY (organ_type_id) REFERENCES organ_types(id),
    UNIQUE KEY uk_organ_profiles_type_name (organ_type_id, organ_name),
    KEY idx_organ_profiles_type (organ_type_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS organ_report_refs (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    organ_profile_id BIGINT NOT NULL,
    report_id BIGINT NOT NULL,
    CONSTRAINT fk_organ_report_refs_profile FOREIGN KEY (organ_profile_id) REFERENCES organ_profiles(id),
    CONSTRAINT fk_organ_report_refs_report FOREIGN KEY (report_id) REFERENCES reports(id),
    KEY idx_organ_report_refs_profile (organ_profile_id),
    KEY idx_organ_report_refs_report (report_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS metric_records (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    report_id BIGINT NOT NULL,
    member_id BIGINT NOT NULL,
    metric_name VARCHAR(100) NOT NULL,
    metric_value VARCHAR(100) NULL,
    metric_unit VARCHAR(50) NULL,
    report_created_at DATETIME NOT NULL,
    extracted_at DATETIME NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_metric_records_report FOREIGN KEY (report_id) REFERENCES reports(id),
    CONSTRAINT fk_metric_records_member FOREIGN KEY (member_id) REFERENCES members(id),
    KEY idx_metric_member_name_time (member_id, metric_name, report_created_at),
    KEY idx_metric_report (report_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE users ADD COLUMN auth_token VARCHAR(255) NULL;
ALTER TABLE users ADD COLUMN token_issued_at DATETIME NULL;
ALTER TABLE members ADD COLUMN avatar_path VARCHAR(255) NULL;
