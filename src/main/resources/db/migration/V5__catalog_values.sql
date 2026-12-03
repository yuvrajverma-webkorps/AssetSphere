CREATE TABLE catalog_values
(
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    catalog_type VARCHAR(40)  NOT NULL,
    name         VARCHAR(160) NOT NULL,
    description  VARCHAR(500),
    active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at   TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    UNIQUE KEY uk_catalog_type_name(catalog_type, name),
    INDEX        idx_catalog_type_active(catalog_type,active)
);
