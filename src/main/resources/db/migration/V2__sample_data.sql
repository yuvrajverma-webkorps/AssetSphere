INSERT INTO assets(asset_tag, name, category, brand, model, serial_number, vendor, location, purchase_date,
                   purchase_price, status, warranty_end)
VALUES ('AS-LAP-001', 'Engineering Laptop 001', 'Laptop', 'Lenovo', 'ThinkPad T14', 'SN-T14-001', 'Northwind Tech',
        'New York', '2025-04-10', 1499.00, 'AVAILABLE', '2028-04-10'),
       ('AS-MON-001', 'Operations Monitor 001', 'Monitor', 'Dell', 'P2422H', 'SN-P24-001', 'Northwind Tech', 'New York',
        '2024-08-17', 229.00, 'AVAILABLE', '2027-08-17'),
       ('AS-NET-001', 'Core Switch 001', 'Networking', 'Cisco', 'Catalyst 9200', 'SN-C9200-001', 'Acme Systems',
        'Server Room', '2024-02-01', 3200.00, 'UNDER_MAINTENANCE', '2027-02-01');
INSERT INTO departments(name)
VALUES ('Information Technology'),
       ('Finance'),
       ('Operations');
