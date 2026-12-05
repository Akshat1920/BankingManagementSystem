USE banking_system;

-- Sample customers
INSERT INTO customer (name, email, phone)
VALUES
('Rahul Sharma', 'rahul@example.com', '9876543210'),
('Priya Patil', 'priya@example.com', '9876543211'),
('Amit Deshmukh', 'amit@example.com', '9876543212');

-- Sample bank accounts
INSERT INTO account (account_id, customer_id, balance, account_status)
VALUES
('ACC1001', 1, 10000.00, 'ACTIVE'),
('ACC1002', 2, 15000.00, 'ACTIVE'),
('ACC1003', 3, 20000.00, 'ACTIVE');