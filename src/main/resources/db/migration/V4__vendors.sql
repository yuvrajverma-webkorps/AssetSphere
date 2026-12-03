CREATE TABLE vendors
(
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    name         VARCHAR(180) NOT NULL UNIQUE,
    contact_name VARCHAR(180),
    email        VARCHAR(255),
    phone        VARCHAR(50),
    address      VARCHAR(500),
    active       BOOLEAN      NOT NULL DEFAULT TRUE
);
