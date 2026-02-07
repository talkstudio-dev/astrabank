-- Banking Transfer Service Database Setup
-- MySQL 5.x

-- Create database
CREATE DATABASE IF NOT EXISTS banking_transfer_db
    CHARACTER SET utf8
    COLLATE utf8_unicode_ci;

USE banking_transfer_db;

-- Create user
-- CREATE USER IF NOT EXISTS 'bankuser'@'localhost' IDENTIFIED BY 'bankpass123';
CREATE USER 'bankuser'@'localhost' IDENTIFIED BY 'bankpass123';
CREATE USER 'bankuser'@'%' IDENTIFIED BY 'bankpass123';

-- Grant privileges
GRANT ALL PRIVILEGES ON banking_transfer_db.* TO 'bankuser'@'localhost';
GRANT ALL PRIVILEGES ON banking_transfer_db.* TO 'bankuser'@'%';

FLUSH PRIVILEGES;

-- Accounts table will be created by Hibernate with hbm2ddl.auto=update
-- But here's the expected schema for reference:


DROP TABLE IF EXISTS accounts;

CREATE TABLE accounts (
                          id BIGINT NOT NULL AUTO_INCREMENT,
                          account_number VARCHAR(20) NOT NULL,
                          customer_id BIGINT NOT NULL,
                          customer_name VARCHAR(100) NOT NULL,
                          account_type VARCHAR(20) NOT NULL,
                          balance DECIMAL(15,2) NOT NULL,
                          currency VARCHAR(3) NOT NULL DEFAULT 'USD',
                          status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
                          branch_code VARCHAR(10) NULL,
                          created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                          updated_at TIMESTAMP NULL,
                          version INT DEFAULT 0,
                          PRIMARY KEY (id),
                          UNIQUE KEY uk_account_number (account_number),
                          KEY idx_customer_id (customer_id)
) ENGINE=InnoDB;


SELECT VERSION();
SHOW VARIABLES LIKE 'version_comment';




CREATE TABLE fund_transfers (
                                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                                reference_number VARCHAR(50) UNIQUE NOT NULL,
                                from_account_id BIGINT NOT NULL,
                                to_account_id BIGINT NOT NULL,
                                amount DECIMAL(15,2) NOT NULL,
                                currency VARCHAR(3) NOT NULL DEFAULT 'USD',
                                transfer_type VARCHAR(20) NOT NULL,
                                status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
                                description VARCHAR(500),
                                initiated_by VARCHAR(100) NOT NULL,
                                approved_by VARCHAR(100),
                                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                completed_at TIMESTAMP NULL,
                                failure_reason VARCHAR(500),
                                version INT DEFAULT 0,
                                FOREIGN KEY (from_account_id) REFERENCES accounts(id),
                                FOREIGN KEY (to_account_id) REFERENCES accounts(id),
                                INDEX idx_reference_number (reference_number),
                                INDEX idx_from_account (from_account_id),
                                INDEX idx_to_account (to_account_id),
                                INDEX idx_status (status),
                                INDEX idx_created_at (created_at)
) ENGINE=InnoDB;

-- Sample test data
INSERT INTO banking_transfer_db.accounts (account_number, customer_id, customer_name, account_type, balance, currency, status, branch_code)
VALUES
    ('ACC1001', 1001, 'John Doe', 'CHECKING', 50000.00, 'USD', 'ACTIVE', 'BR001'),
    ('ACC1002', 1002, 'Jane Smith', 'SAVINGS', 75000.00, 'USD', 'ACTIVE', 'BR001'),
    ('ACC1003', 1003, 'Bob Johnson', 'BUSINESS', 100000.00, 'USD', 'ACTIVE', 'BR002'),
    ('ACC1004', 1004, 'Alice Williams', 'CHECKING', 25000.00, 'USD', 'ACTIVE', 'BR002'),
    ('ACC1005', 1005, 'Charlie Brown', 'SAVINGS', 80000.00, 'USD', 'ACTIVE', 'BR003');

SELECT 'Database setup completed successfully!' as status;

select * from banking_transfer_db.accounts
