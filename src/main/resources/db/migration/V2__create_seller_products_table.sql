CREATE TABLE seller_products (
    id VARCHAR(36) NOT NULL,
    seller_id VARCHAR(36) NOT NULL,
    sku VARCHAR(64) NOT NULL,
    name VARCHAR(200) NOT NULL,
    description VARCHAR(2000) NULL,
    category VARCHAR(100) NOT NULL,
    price DECIMAL(14, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    stock_quantity INT NOT NULL,
    image_url VARCHAR(500) NULL,
    status VARCHAR(20) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_seller_products PRIMARY KEY (id),
    CONSTRAINT uk_seller_products_seller_sku UNIQUE (seller_id, sku),
    CONSTRAINT chk_seller_products_price_positive CHECK (price > 0),
    CONSTRAINT chk_seller_products_stock_non_negative CHECK (stock_quantity >= 0)
);

CREATE INDEX idx_seller_products_seller_id ON seller_products (seller_id);
CREATE INDEX idx_seller_products_seller_status ON seller_products (seller_id, status);
CREATE INDEX idx_seller_products_status_category ON seller_products (status, category);
