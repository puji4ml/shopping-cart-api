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
  unit_price  DECIMAL(10,2)  NOT NULL,
  created_at  DATETIME(6)    NOT NULL,
  updated_at  DATETIME(6)    NOT NULL,
  -- Optimistic locking: every update checks and bumps this, so concurrent writes fail instead of overwriting.
  version     BIGINT         NOT NULL,
  CONSTRAINT fk_cart_item_cart FOREIGN KEY (cart_id) REFERENCES cart(id),
  -- One row per product per cart. Also serves as the index for "all items in cart X".
  CONSTRAINT uk_cart_product UNIQUE (cart_id, product_id)
);
