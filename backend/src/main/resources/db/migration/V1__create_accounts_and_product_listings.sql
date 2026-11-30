CREATE TABLE user_accounts (
    id CHAR(36) NOT NULL PRIMARY KEY,
    email VARCHAR(254) NOT NULL,
    phone_number CHAR(10) NULL,
    password_hash VARCHAR(100) NOT NULL,
    role VARCHAR(32) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT uk_user_accounts_email UNIQUE (email),
    CONSTRAINT ck_user_accounts_role CHECK (role IN ('SHOPPER', 'RETAILER', 'ADMINISTRATOR'))
);

CREATE TABLE product_listings (
    item_id VARCHAR(128) NOT NULL PRIMARY KEY,
    title VARCHAR(512) NOT NULL,
    price DECIMAL(19, 4) NOT NULL,
    currency CHAR(3) NOT NULL,
    source VARCHAR(32) NOT NULL,
    item_url VARCHAR(2048) NOT NULL,
    image_url VARCHAR(2048) NULL,
    condition_name VARCHAR(128) NULL,
    seller_name VARCHAR(255) NULL,
    shipping_price DECIMAL(19, 4) NULL,
    shipping_currency CHAR(3) NULL,
    last_checked_at TIMESTAMP(6) NOT NULL,
    INDEX idx_product_listings_title (title(191)),
    INDEX idx_product_listings_last_checked (last_checked_at)
);
