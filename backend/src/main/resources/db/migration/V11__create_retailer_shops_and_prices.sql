CREATE TABLE retailer_shops (
    account_email VARCHAR(254) NOT NULL PRIMARY KEY,
    shop_name VARCHAR(160) NOT NULL,
    phone_number VARCHAR(32) NOT NULL,
    address VARCHAR(240) NOT NULL,
    city VARCHAR(100) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_retailer_shops_account
        FOREIGN KEY (account_email) REFERENCES user_accounts (email) ON DELETE CASCADE
);

CREATE TABLE retailer_prices (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    account_email VARCHAR(254) NOT NULL,
    catalog_product_id VARCHAR(36) NOT NULL,
    price_rwf DECIMAL(19, 2) NOT NULL,
    in_stock BOOLEAN NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT uk_retailer_prices_account_product UNIQUE (account_email, catalog_product_id),
    CONSTRAINT ck_retailer_prices_price_positive CHECK (price_rwf > 0),
    CONSTRAINT fk_retailer_prices_account
        FOREIGN KEY (account_email) REFERENCES user_accounts (email) ON DELETE CASCADE,
    CONSTRAINT fk_retailer_prices_product
        FOREIGN KEY (catalog_product_id) REFERENCES catalog_products (id)
);

CREATE INDEX idx_retailer_prices_product ON retailer_prices (catalog_product_id);
