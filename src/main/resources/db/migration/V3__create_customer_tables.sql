CREATE TABLE customer_carts (
    id VARCHAR(36) NOT NULL,
    customer_id VARCHAR(36) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_customer_carts PRIMARY KEY (id),
    CONSTRAINT uk_customer_carts_customer_id UNIQUE (customer_id)
);

CREATE TABLE customer_cart_items (
    id VARCHAR(36) NOT NULL,
    cart_id VARCHAR(36) NOT NULL,
    product_id VARCHAR(36) NOT NULL,
    quantity INT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_customer_cart_items PRIMARY KEY (id),
    CONSTRAINT uk_customer_cart_items_cart_product UNIQUE (cart_id, product_id),
    CONSTRAINT fk_customer_cart_items_cart FOREIGN KEY (cart_id) REFERENCES customer_carts (id) ON DELETE CASCADE,
    CONSTRAINT chk_customer_cart_items_qty_positive CHECK (quantity > 0)
);

CREATE INDEX idx_customer_cart_items_cart_id ON customer_cart_items (cart_id);

CREATE TABLE customer_addresses (
    id VARCHAR(36) NOT NULL,
    customer_id VARCHAR(36) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    phone_number VARCHAR(30) NOT NULL,
    line1 VARCHAR(255) NOT NULL,
    line2 VARCHAR(255) NULL,
    city VARCHAR(100) NOT NULL,
    state VARCHAR(100) NOT NULL,
    postal_code VARCHAR(20) NOT NULL,
    country_code VARCHAR(2) NOT NULL,
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_customer_addresses PRIMARY KEY (id)
);

CREATE INDEX idx_customer_addresses_customer_id ON customer_addresses (customer_id);

CREATE TABLE customer_orders (
    id VARCHAR(36) NOT NULL,
    customer_id VARCHAR(36) NOT NULL,
    address_id VARCHAR(36) NOT NULL,
    status VARCHAR(30) NOT NULL,
    total_amount DECIMAL(14, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    shipping_full_name VARCHAR(150) NOT NULL,
    shipping_line1 VARCHAR(255) NOT NULL,
    shipping_city VARCHAR(100) NOT NULL,
    shipping_state VARCHAR(100) NOT NULL,
    shipping_postal_code VARCHAR(20) NOT NULL,
    shipping_country_code VARCHAR(2) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_customer_orders PRIMARY KEY (id)
);

CREATE INDEX idx_customer_orders_customer_id ON customer_orders (customer_id);

CREATE TABLE customer_order_items (
    id VARCHAR(36) NOT NULL,
    order_id VARCHAR(36) NOT NULL,
    product_id VARCHAR(36) NOT NULL,
    sku VARCHAR(64) NOT NULL,
    product_name VARCHAR(200) NOT NULL,
    unit_price DECIMAL(14, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    quantity INT NOT NULL,
    line_total DECIMAL(14, 2) NOT NULL,
    CONSTRAINT pk_customer_order_items PRIMARY KEY (id),
    CONSTRAINT fk_customer_order_items_order FOREIGN KEY (order_id) REFERENCES customer_orders (id) ON DELETE CASCADE
);

CREATE INDEX idx_customer_order_items_order_id ON customer_order_items (order_id);
