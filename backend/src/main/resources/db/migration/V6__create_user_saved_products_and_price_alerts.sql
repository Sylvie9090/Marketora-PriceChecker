CREATE TABLE saved_products (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    account_email VARCHAR(254) NOT NULL,
    product_item_id VARCHAR(128) NOT NULL,
    saved_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT uk_saved_products_account_item UNIQUE (account_email, product_item_id),
    CONSTRAINT fk_saved_products_account
        FOREIGN KEY (account_email) REFERENCES user_accounts (email) ON DELETE CASCADE,
    CONSTRAINT fk_saved_products_listing
        FOREIGN KEY (product_item_id) REFERENCES product_listings (item_id) ON DELETE CASCADE
);

CREATE TABLE price_alerts (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    account_email VARCHAR(254) NOT NULL,
    product_item_id VARCHAR(128) NOT NULL,
    target_price_rwf DECIMAL(19, 2) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT uk_price_alerts_account_item UNIQUE (account_email, product_item_id),
    CONSTRAINT ck_price_alerts_target_positive CHECK (target_price_rwf > 0),
    CONSTRAINT fk_price_alerts_account
        FOREIGN KEY (account_email) REFERENCES user_accounts (email) ON DELETE CASCADE,
    CONSTRAINT fk_price_alerts_listing
        FOREIGN KEY (product_item_id) REFERENCES product_listings (item_id) ON DELETE CASCADE
);
