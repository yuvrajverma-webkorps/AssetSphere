CREATE TABLE assets
(
    id             BIGINT PRIMARY KEY AUTO_INCREMENT,
    version        BIGINT         NOT NULL DEFAULT 0,
    asset_tag      VARCHAR(40)    NOT NULL UNIQUE,
    name           VARCHAR(255)   NOT NULL,
    category       VARCHAR(120)   NOT NULL,
    brand          VARCHAR(120),
    model          VARCHAR(120),
    serial_number  VARCHAR(160),
    vendor         VARCHAR(255),
    location       VARCHAR(255),
    purchase_date  DATE,
    purchase_price DECIMAL(12, 2) NOT NULL DEFAULT 0,
    status         VARCHAR(32)    NOT NULL,
    warranty_end   DATE,
    created_at     TIMESTAMP(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX          idx_asset_status(status)
);
CREATE TABLE asset_allocations
(
    id                   BIGINT PRIMARY KEY AUTO_INCREMENT,
    asset_id             BIGINT       NOT NULL,
    employee_name        VARCHAR(255) NOT NULL,
    employee_id          VARCHAR(100),
    allocation_date      DATE,
    expected_return_date DATE,
    actual_return_date   DATE,
    return_condition     VARCHAR(80),
    remarks              TEXT,
    active               BOOLEAN      NOT NULL DEFAULT TRUE,
    acknowledged         BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at           TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX                idx_alloc_asset_active(asset_id,active),
    CONSTRAINT fk_allocation_asset FOREIGN KEY (asset_id) REFERENCES assets (id)
);
CREATE TABLE asset_history
(
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    asset_id    BIGINT       NOT NULL,
    action      VARCHAR(80)  NOT NULL,
    details     VARCHAR(1000),
    actor       VARCHAR(255),
    occurred_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX       idx_history_asset(asset_id,occurred_at),
    CONSTRAINT fk_history_asset FOREIGN KEY (asset_id) REFERENCES assets (id)
);
CREATE TABLE departments
(
    id         BIGINT PRIMARY KEY AUTO_INCREMENT,
    name       VARCHAR(160) NOT NULL UNIQUE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
);
CREATE TABLE employees
(
    id              BIGINT PRIMARY KEY AUTO_INCREMENT,
    employee_number VARCHAR(80)  NOT NULL UNIQUE,
    full_name       VARCHAR(255) NOT NULL,
    email           VARCHAR(255) UNIQUE,
    department_id   BIGINT,
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    FOREIGN KEY (department_id) REFERENCES departments (id)
);
CREATE TABLE maintenance_records
(
    id               BIGINT PRIMARY KEY AUTO_INCREMENT,
    asset_id         BIGINT      NOT NULL,
    maintenance_type VARCHAR(80) NOT NULL,
    description      TEXT,
    service_provider VARCHAR(255),
    cost             DECIMAL(12, 2),
    scheduled_date   DATE,
    completed_date   DATE,
    status           VARCHAR(40) NOT NULL,
    FOREIGN KEY (asset_id) REFERENCES assets (id)
);
CREATE TABLE software_licenses
(
    id              BIGINT PRIMARY KEY AUTO_INCREMENT,
    software_name   VARCHAR(255) NOT NULL,
    vendor          VARCHAR(255),
    license_key_ref VARCHAR(255),
    total_seats     INT          NOT NULL,
    used_seats      INT          NOT NULL DEFAULT 0,
    expiry_date     DATE
);
CREATE TABLE purchase_requests
(
    id             BIGINT PRIMARY KEY AUTO_INCREMENT,
    requested_by   VARCHAR(255) NOT NULL,
    vendor         VARCHAR(255),
    description    TEXT,
    quantity       INT          NOT NULL,
    estimated_cost DECIMAL(12, 2),
    status         VARCHAR(40)  NOT NULL DEFAULT 'PENDING',
    created_at     TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    approved_by    VARCHAR(255),
    approved_at    TIMESTAMP(6)
);
CREATE TABLE asset_disposals
(
    id             BIGINT PRIMARY KEY AUTO_INCREMENT,
    asset_id       BIGINT      NOT NULL,
    reason         TEXT,
    method         VARCHAR(100),
    disposal_date  DATE,
    recovery_value DECIMAL(12, 2),
    status         VARCHAR(40) NOT NULL DEFAULT 'PENDING',
    approved_by    VARCHAR(255),
    FOREIGN KEY (asset_id) REFERENCES assets (id)
);
CREATE TABLE notifications
(
    id         BIGINT PRIMARY KEY AUTO_INCREMENT,
    recipient  VARCHAR(255),
    message    VARCHAR(1000),
    read_flag  BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
);
CREATE TABLE audit_logs
(
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    username    VARCHAR(255),
    action      VARCHAR(255),
    entity_type VARCHAR(100),
    entity_id   VARCHAR(100),
    created_at  TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
);
CREATE TABLE system_settings
(
    setting_key   VARCHAR(100) PRIMARY KEY,
    setting_value VARCHAR(500)
);
CREATE TABLE users
(
    id            VARCHAR(36) PRIMARY KEY,
    username      VARCHAR(255) NOT NULL UNIQUE,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
);
CREATE TABLE user_roles
(
    user_id   VARCHAR(36) NOT NULL,
    role_name VARCHAR(80) NOT NULL,
    PRIMARY KEY (user_id, role_name),
    FOREIGN KEY (user_id) REFERENCES users (id)
);
