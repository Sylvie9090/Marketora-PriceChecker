ALTER TABLE user_accounts
    MODIFY phone_number VARCHAR(10) NULL;

ALTER TABLE product_listings
    MODIFY currency VARCHAR(3) NOT NULL,
    MODIFY shipping_currency VARCHAR(3) NULL;
