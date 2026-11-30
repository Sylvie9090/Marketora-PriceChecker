CREATE TABLE catalog_products (
    id CHAR(36) NOT NULL PRIMARY KEY,
    name VARCHAR(180) NOT NULL,
    category VARCHAR(24) NOT NULL,
    brand VARCHAR(100) NOT NULL,
    model VARCHAR(120) NOT NULL,
    variant VARCHAR(120) NULL,
    barcode VARCHAR(64) NULL,
    image_url VARCHAR(2048) NULL,
    description VARCHAR(1000) NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT ck_catalog_products_category
        CHECK (category IN ('PHONE', 'LAPTOP', 'HEADPHONES', 'TABLET', 'CAMERA')),
    CONSTRAINT uk_catalog_products_barcode UNIQUE (barcode),
    INDEX idx_catalog_products_category_name (category, name)
);

INSERT INTO catalog_products
    (id, name, category, brand, model, variant, created_at)
VALUES
    ('10000000-0000-4000-8000-000000000001', 'Apple iPhone 16 Pro', 'PHONE', 'Apple', 'iPhone 16 Pro', '256GB', CURRENT_TIMESTAMP(6)),
    ('10000000-0000-4000-8000-000000000002', 'Samsung Galaxy A15', 'PHONE', 'Samsung', 'Galaxy A15', '128GB', CURRENT_TIMESTAMP(6)),
    ('10000000-0000-4000-8000-000000000003', 'Google Pixel 9', 'PHONE', 'Google', 'Pixel 9', '128GB', CURRENT_TIMESTAMP(6)),
    ('20000000-0000-4000-8000-000000000001', 'Apple MacBook Air 13-inch', 'LAPTOP', 'Apple', 'MacBook Air', '13-inch, M3', CURRENT_TIMESTAMP(6)),
    ('20000000-0000-4000-8000-000000000002', 'Dell XPS 13', 'LAPTOP', 'Dell', 'XPS 13', '13-inch', CURRENT_TIMESTAMP(6)),
    ('20000000-0000-4000-8000-000000000003', 'Lenovo ThinkPad E14', 'LAPTOP', 'Lenovo', 'ThinkPad E14', '14-inch', CURRENT_TIMESTAMP(6)),
    ('30000000-0000-4000-8000-000000000001', 'Sony WH-1000XM5', 'HEADPHONES', 'Sony', 'WH-1000XM5', 'Wireless noise cancelling', CURRENT_TIMESTAMP(6)),
    ('30000000-0000-4000-8000-000000000002', 'Apple AirPods Pro 2', 'HEADPHONES', 'Apple', 'AirPods Pro 2', 'USB-C case', CURRENT_TIMESTAMP(6)),
    ('30000000-0000-4000-8000-000000000003', 'JBL Tune 770NC', 'HEADPHONES', 'JBL', 'Tune 770NC', 'Wireless noise cancelling', CURRENT_TIMESTAMP(6)),
    ('40000000-0000-4000-8000-000000000001', 'Apple iPad 10th Generation', 'TABLET', 'Apple', 'iPad 10th Generation', '10.9-inch, 64GB', CURRENT_TIMESTAMP(6)),
    ('40000000-0000-4000-8000-000000000002', 'Samsung Galaxy Tab S9 FE', 'TABLET', 'Samsung', 'Galaxy Tab S9 FE', '10.9-inch, 128GB', CURRENT_TIMESTAMP(6)),
    ('40000000-0000-4000-8000-000000000003', 'Lenovo Tab P12', 'TABLET', 'Lenovo', 'Tab P12', '12.7-inch, 128GB', CURRENT_TIMESTAMP(6)),
    ('50000000-0000-4000-8000-000000000001', 'Canon EOS R50', 'CAMERA', 'Canon', 'EOS R50', 'Mirrorless camera', CURRENT_TIMESTAMP(6)),
    ('50000000-0000-4000-8000-000000000002', 'Sony Alpha a6400', 'CAMERA', 'Sony', 'Alpha a6400', 'Mirrorless camera', CURRENT_TIMESTAMP(6)),
    ('50000000-0000-4000-8000-000000000003', 'Nikon Z50', 'CAMERA', 'Nikon', 'Z50', 'Mirrorless camera', CURRENT_TIMESTAMP(6));
