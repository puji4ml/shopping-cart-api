CREATE TABLE IF NOT EXISTS product (
  id           BIGINT         PRIMARY KEY AUTO_INCREMENT,
  name         VARCHAR(100)   NOT NULL,
  brand        VARCHAR(100),
  price        DECIMAL(10,2)  NOT NULL,
  inventory    INT            NOT NULL,
  description  VARCHAR(500),
  created_at   DATETIME(6)    NOT NULL,
  updated_at   DATETIME(6)    NOT NULL,
  version      BIGINT         NOT NULL
);

CREATE TABLE IF NOT EXISTS cart (
  id          BIGINT       PRIMARY KEY AUTO_INCREMENT,
  created_at  DATETIME(6)  NOT NULL,
  updated_at  DATETIME(6)  NOT NULL
);

CREATE TABLE IF NOT EXISTS cart_item (
  id          BIGINT         PRIMARY KEY AUTO_INCREMENT,
  cart_id     BIGINT         NOT NULL,
  product_id  BIGINT         NOT NULL,
  quantity    INT            NOT NULL,
  -- Copy of product.price, kept in sync when the product price changes.
  unit_price  DECIMAL(10,2)  NOT NULL,
  created_at  DATETIME(6)    NOT NULL,
  updated_at  DATETIME(6)    NOT NULL,
  -- Optimistic locking: every update checks and bumps this, so concurrent writes fail instead of overwriting.
  version     BIGINT         NOT NULL,
  CONSTRAINT fk_cart_item_cart FOREIGN KEY (cart_id) REFERENCES cart(id),
  CONSTRAINT fk_cart_item_product FOREIGN KEY (product_id) REFERENCES product(id),
  -- One row per product per cart. Also serves as the index for "all items in cart X".
  CONSTRAINT uk_cart_product UNIQUE (cart_id, product_id)
);
