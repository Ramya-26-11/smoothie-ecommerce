-- SmoothiE Database Schema
-- Run once; IF NOT EXISTS guards make it safe to re-run on startup.

CREATE TABLE IF NOT EXISTS categories (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    description TEXT,
    parent_id   BIGINT,
    image_url   VARCHAR(500),
    is_active   BOOLEAN DEFAULT TRUE,
    CONSTRAINT fk_category_parent FOREIGN KEY (parent_id) REFERENCES categories(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS users (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    name         VARCHAR(100)  NOT NULL,
    email        VARCHAR(100)  NOT NULL UNIQUE,
    password     VARCHAR(255)  NOT NULL,
    phone        VARCHAR(20),
    user_type    ENUM('B2C','B2B','ADMIN') NOT NULL DEFAULT 'B2C',
    company_name VARCHAR(200),
    gst_number   VARCHAR(50),
    credit_limit DECIMAL(12,2) DEFAULT 0.00,
    is_active    BOOLEAN DEFAULT TRUE,
    created_at   DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS addresses (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id       BIGINT        NOT NULL,
    address_line1 VARCHAR(255)  NOT NULL,
    address_line2 VARCHAR(255),
    city          VARCHAR(100)  NOT NULL,
    state         VARCHAR(100)  NOT NULL,
    postal_code   VARCHAR(20)   NOT NULL,
    country       VARCHAR(100)  NOT NULL DEFAULT 'India',
    is_default    BOOLEAN DEFAULT FALSE,
    address_type  ENUM('SHIPPING','BILLING','BOTH') DEFAULT 'BOTH',
    CONSTRAINT fk_address_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS products (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    sku                 VARCHAR(100)  NOT NULL UNIQUE,
    name                VARCHAR(255)  NOT NULL,
    description         TEXT,
    category_id         BIGINT,
    base_price          DECIMAL(10,2) NOT NULL,
    b2b_price           DECIMAL(10,2),
    stock_quantity      INT           NOT NULL DEFAULT 0,
    back_order_allowed  BOOLEAN DEFAULT FALSE,
    back_order_limit    INT DEFAULT 0,
    image_url           VARCHAR(500),
    weight_ml           INT,
    ingredients         TEXT,
    calories_per_serving INT,
    is_active           BOOLEAN DEFAULT TRUE,
    created_at          DATETIME DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_product_category FOREIGN KEY (category_id) REFERENCES categories(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS user_pricing (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id      BIGINT         NOT NULL,
    product_id   BIGINT         NOT NULL,
    custom_price DECIMAL(10,2)  NOT NULL,
    valid_from   DATE,
    valid_to     DATE,
    UNIQUE KEY uk_user_product (user_id, product_id),
    CONSTRAINT fk_up_user    FOREIGN KEY (user_id)    REFERENCES users(id),
    CONSTRAINT fk_up_product FOREIGN KEY (product_id) REFERENCES products(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS tier_pricing (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id   BIGINT        NOT NULL,
    user_type    ENUM('B2C','B2B','ADMIN') NOT NULL,
    min_quantity INT           NOT NULL,
    max_quantity INT,
    price        DECIMAL(10,2) NOT NULL,
    CONSTRAINT fk_tier_product FOREIGN KEY (product_id) REFERENCES products(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS orders (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_number     VARCHAR(50)   NOT NULL UNIQUE,
    user_id          BIGINT        NOT NULL,
    order_type       ENUM('B2C','B2B') NOT NULL,
    status           ENUM('PENDING','PENDING_APPROVAL','APPROVED','PROCESSING','SHIPPED','DELIVERED','CANCELLED','REFUNDED') NOT NULL DEFAULT 'PENDING',
    subtotal         DECIMAL(12,2) NOT NULL,
    tax_amount       DECIMAL(10,2) DEFAULT 0.00,
    discount_amount  DECIMAL(10,2) DEFAULT 0.00,
    total_amount     DECIMAL(12,2) NOT NULL,
    shipping_address TEXT,
    billing_address  TEXT,
    notes            TEXT,
    payment_terms    VARCHAR(50),
    approved_by      BIGINT,
    approved_at      DATETIME,
    created_at       DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_order_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS order_items (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id      BIGINT        NOT NULL,
    product_id    BIGINT        NOT NULL,
    quantity      INT           NOT NULL,
    unit_price    DECIMAL(10,2) NOT NULL,
    total_price   DECIMAL(12,2) NOT NULL,
    is_back_order BOOLEAN DEFAULT FALSE,
    CONSTRAINT fk_item_order   FOREIGN KEY (order_id)   REFERENCES orders(id),
    CONSTRAINT fk_item_product FOREIGN KEY (product_id) REFERENCES products(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS back_orders (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_item_id      BIGINT NOT NULL UNIQUE,
    product_id         BIGINT NOT NULL,
    quantity_ordered   INT    NOT NULL,
    quantity_fulfilled INT    DEFAULT 0,
    expected_date      DATE,
    status             ENUM('PENDING','PARTIALLY_FULFILLED','FULFILLED','CANCELLED') DEFAULT 'PENDING',
    created_at         DATETIME DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_bo_item    FOREIGN KEY (order_item_id) REFERENCES order_items(id),
    CONSTRAINT fk_bo_product FOREIGN KEY (product_id)    REFERENCES products(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS payments (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id            BIGINT        NOT NULL,
    razorpay_order_id   VARCHAR(100),
    razorpay_payment_id VARCHAR(100),
    razorpay_signature  VARCHAR(500),
    amount              DECIMAL(12,2) NOT NULL,
    currency            VARCHAR(10)   DEFAULT 'INR',
    status              ENUM('CREATED','PAID','FAILED','REFUNDED') DEFAULT 'CREATED',
    payment_method      VARCHAR(50),
    created_at          DATETIME DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_payment_order FOREIGN KEY (order_id) REFERENCES orders(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Default admin user (password: Admin@1234)
INSERT IGNORE INTO users (name, email, password, user_type, is_active)
VALUES ('Admin', 'admin@smoothie.in',
        '$2a$12$nP3kOA.1z4GQaFyLiSFcNeRMH4aqpuBBq4NyKjRgAqLHNl.4Rl8Vy',
        'ADMIN', TRUE);

-- Default categories for smoothies
INSERT IGNORE INTO categories (name, description, is_active) VALUES
    ('Fruit Smoothies', 'Fresh fruit blended smoothies', TRUE),
    ('Green Smoothies', 'Vegetable and leafy green smoothies', TRUE),
    ('Protein Smoothies', 'High-protein smoothies for fitness', TRUE),
    ('Detox Smoothies', 'Cleansing and detox blends', TRUE),
    ('Seasonal Specials', 'Seasonal and limited-edition smoothies', TRUE);
