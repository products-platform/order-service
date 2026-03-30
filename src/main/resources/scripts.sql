
--================Oracle Queries==========
CREATE TABLE orders (
    order_id        NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer_id     NUMBER NOT NULL,
    address_id      NUMBER, -- reference to customer address
    total_amount    NUMBER(10,2),
    status          VARCHAR2(50),
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE order_addresses (
    order_address_id    NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id            NUMBER NOT NULL,
    address_line        VARCHAR2(255),
    city                VARCHAR2(100),
    state               VARCHAR2(100),
    pincode             VARCHAR2(20),
    country             VARCHAR2(100),
    CONSTRAINT fk_order_address
        FOREIGN KEY (order_id)
        REFERENCES orders(order_id)
        ON DELETE CASCADE
);

CREATE TABLE order_products (
    order_item_id   NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id        NUMBER NOT NULL,
    product_id      NUMBER NOT NULL,
    variant_id      NUMBER NOT NULL,
    product_name    VARCHAR2(255),
    variant_name    VARCHAR2(255),
    price           NUMBER(10,2),
    quantity        NUMBER,
    total_price     NUMBER(10,2),
    CONSTRAINT fk_order_products
        FOREIGN KEY (order_id)
        REFERENCES orders(order_id)
        ON DELETE CASCADE
);

--==========================================
CREATE TABLE order_product
(
    id             BIGSERIAL PRIMARY KEY,
    user_id        BIGINT         NOT NULL,
    customer_email VARCHAR(150)   NOT NULL,
    total_amount   NUMERIC(19, 2) NOT NULL,
    status         VARCHAR(30)    NOT NULL,
    version        INTEGER,
    created_at     TIMESTAMP      NOT NULL,
    updated_at     TIMESTAMP
);

CREATE INDEX idx_orders_user_id ON orders (user_id);
CREATE INDEX idx_orders_status ON orders (status);
CREATE INDEX idx_orders_created_at ON orders (created_at);

CREATE TABLE order_items
(
    id           BIGSERIAL PRIMARY KEY,
    order_id     BIGINT         NOT NULL,
    product_id   BIGINT         NOT NULL,
    product_name VARCHAR(200)   NOT NULL,
    price        NUMERIC(19, 2) NOT NULL,
    quantity     INTEGER        NOT NULL,
    line_total   NUMERIC(19, 2) NOT NULL,
    CONSTRAINT fk_order_items_order
        FOREIGN KEY (order_id)
            REFERENCES orders (id)
            ON DELETE CASCADE
);

CREATE INDEX idx_order_items_order_id ON order_items (order_id);
CREATE INDEX idx_order_items_product_id ON order_items (product_id);

CREATE TABLE order_product
(
    id             BIGSERIAL PRIMARY KEY,
    user_id        BIGINT                   NOT NULL,
    customer_email VARCHAR(255)             NOT NULL,
    total_amount   NUMERIC(19, 2)           NOT NULL,
    status         VARCHAR(50)              NOT NULL,
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);


CREATE TABLE orders
(
    id             BIGSERIAL PRIMARY KEY,
    customer_email VARCHAR(255),
    status         VARCHAR(50),
    total_amount   NUMERIC(15, 2),
    created_at     TIMESTAMP,
    updated_at     TIMESTAMP
);

CREATE TABLE order_items
(
    id         BIGSERIAL PRIMARY KEY,
    product_id BIGINT,
    quantity   INT,
    price      NUMERIC(15, 2),
    order_id   BIGINT REFERENCES orders (id)
);

CREATE INDEX idx_order_customer ON orders (customer_email);
CREATE INDEX idx_order_status ON orders (status);

====================================

CREATE TABLE order_product
(
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT         NOT NULL,
    product_id BIGINT         NOT NULL,
    quantity   INTEGER        NOT NULL CHECK (quantity > 0),
    amount     NUMERIC(12, 2) NOT NULL CHECK (amount >= 0),
    status     VARCHAR(20)    NOT NULL
        CHECK (status IN ('CREATED', 'RESERVED', 'CONFIRMED', 'CANCELLED')),
    created_at TIMESTAMPTZ    NOT NULL,
    updated_at TIMESTAMPTZ    NOT NULL
);

CREATE INDEX idx_orders_user_id ON orders (user_id);
CREATE INDEX idx_orders_product_id ON orders (product_id);
CREATE INDEX idx_orders_status ON orders (status);
CREATE INDEX idx_orders_created_at ON orders (created_at);