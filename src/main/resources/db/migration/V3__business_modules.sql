ALTER TABLE departments
    ADD COLUMN description VARCHAR(500), ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE employees
    ADD COLUMN designation VARCHAR(160);
ALTER TABLE assets
    ADD COLUMN useful_life_years INT NOT NULL DEFAULT 5, ADD COLUMN residual_value DECIMAL(12,2) NOT NULL DEFAULT 0;
ALTER TABLE assets
    ADD COLUMN amc_provider VARCHAR(255), ADD COLUMN amc_contract VARCHAR(255), ADD COLUMN amc_end DATE;
ALTER TABLE software_licenses
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE notifications
    ADD COLUMN dedup_key VARCHAR(255), ADD UNIQUE KEY uk_notification_dedup(dedup_key);
CREATE TABLE roles
(
    name        VARCHAR(80) PRIMARY KEY,
    description VARCHAR(255)
);
CREATE TABLE role_permissions
(
    role_name       VARCHAR(80)  NOT NULL,
    permission_name VARCHAR(100) NOT NULL,
    PRIMARY KEY (role_name, permission_name),
    FOREIGN KEY (role_name) REFERENCES roles (name)
);
INSERT INTO roles(name, description)
VALUES ('SUPER_ADMIN', 'Full access'),
       ('IT_ADMIN', 'IT administration'),
       ('ASSET_MANAGER', 'Inventory and lifecycle management'),
       ('IT_SUPPORT', 'Maintenance operations'),
       ('FINANCE_ADMIN', 'Procurement and finance'),
       ('EMPLOYEE', 'Employee self service');
INSERT INTO role_permissions(role_name, permission_name)
VALUES ('SUPER_ADMIN', '*'),
       ('IT_ADMIN', 'ASSET_READ'),
       ('IT_ADMIN', 'ASSET_WRITE'),
       ('IT_ADMIN', 'ALLOCATION_WRITE'),
       ('IT_ADMIN', 'EMPLOYEE_ADMIN'),
       ('IT_ADMIN', 'MAINTENANCE_WRITE'),
       ('IT_ADMIN', 'LICENSE_ADMIN'),
       ('IT_ADMIN', 'PROCUREMENT_REQUEST'),
       ('IT_ADMIN', 'REPORT_READ'),
       ('ASSET_MANAGER', 'ASSET_READ'),
       ('ASSET_MANAGER', 'ASSET_WRITE'),
       ('ASSET_MANAGER', 'ALLOCATION_WRITE'),
       ('IT_SUPPORT', 'ASSET_READ'),
       ('IT_SUPPORT', 'MAINTENANCE_WRITE'),
       ('FINANCE_ADMIN', 'FINANCE_APPROVE'),
       ('FINANCE_ADMIN', 'REPORT_READ'),
       ('FINANCE_ADMIN', 'DEPRECIATION_ADMIN'),
       ('EMPLOYEE', 'PROCUREMENT_REQUEST');
ALTER TABLE user_roles
    ADD CONSTRAINT fk_user_role_name FOREIGN KEY (role_name) REFERENCES roles (name);
CREATE TABLE purchase_orders
(
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    request_id   BIGINT       NOT NULL UNIQUE,
    order_number VARCHAR(40)  NOT NULL UNIQUE,
    vendor       VARCHAR(255),
    status       VARCHAR(40)  NOT NULL DEFAULT 'ORDERED',
    ordered_at   TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    received_at  TIMESTAMP(6),
    FOREIGN KEY (request_id) REFERENCES purchase_requests (id)
);
CREATE TABLE asset_categories
(
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    name        VARCHAR(160) NOT NULL UNIQUE,
    description VARCHAR(500),
    active      BOOLEAN      NOT NULL DEFAULT TRUE
);
CREATE TABLE license_allocations
(
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    license_id    BIGINT       NOT NULL,
    employee_name VARCHAR(255) NOT NULL,
    employee_id   VARCHAR(100) NOT NULL,
    assigned_on   DATE,
    released_on   DATE,
    FOREIGN KEY (license_id) REFERENCES software_licenses (id)
);
