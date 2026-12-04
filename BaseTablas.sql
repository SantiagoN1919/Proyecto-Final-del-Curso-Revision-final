DROP DATABASE IF EXISTS data_model_with-customers_and_orders;
CREATE DATABASE data_model_with-customers_and_orders ENCODING 'UTF8';
\c data_model_with-customers_and_orders

-- ---------------------------------------------------------------------
-- 1. PRODUCT_TYPES (auto-relación: un tipo puede ser subtipo de otro)
-- ---------------------------------------------------------------------
CREATE TABLE product_types (
    product_type_code         INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    parent_product_type_code  INTEGER,
    product_type_name         VARCHAR(60)  NOT NULL UNIQUE,
    product_type_description  VARCHAR(200),
    is_active                 BOOLEAN      NOT NULL DEFAULT TRUE,

    CONSTRAINT fk_tipo_padre
        FOREIGN KEY (parent_product_type_code)
        REFERENCES product_types (product_type_code)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT ck_tipo_no_es_su_propio_padre
        CHECK (parent_product_type_code IS NULL
               OR parent_product_type_code <> product_type_code)
);

-- ---------------------------------------------------------------------
-- 2. PRODUCTS
-- ---------------------------------------------------------------------
CREATE TABLE products (
    product_id           INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_type_code    INTEGER        NOT NULL,
    product_name         VARCHAR(100)   NOT NULL,
    unit_price           NUMERIC(10,2)  NOT NULL,
    product_description  VARCHAR(300),
    reorder_level        INTEGER        NOT NULL DEFAULT 10,
    reorder_quantity     INTEGER        NOT NULL DEFAULT 20,

    CONSTRAINT fk_producto_tipo
        FOREIGN KEY (product_type_code)
        REFERENCES product_types (product_type_code)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT ck_precio_positivo     CHECK (unit_price > 0),
    CONSTRAINT ck_reorder_level       CHECK (reorder_level >= 0),
    CONSTRAINT ck_reorder_quantity    CHECK (reorder_quantity > 0)
);

-- ---------------------------------------------------------------------
-- 3. CUSTOMERS
-- ---------------------------------------------------------------------
CREATE TABLE customers (
    customer_id      INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre           VARCHAR(50)  NOT NULL,
    apellido_p       VARCHAR(50)  NOT NULL,
    apellido_m       VARCHAR(50),
    direccion        VARCHAR(150),
    numero_telefono  VARCHAR(10),

    CONSTRAINT ck_telefono_10_digitos
        CHECK (numero_telefono IS NULL OR numero_telefono ~ '^[0-9]{10}$')
);

-- ---------------------------------------------------------------------
-- 4. ORDERS
-- ---------------------------------------------------------------------
CREATE TABLE orders (
    order_id        INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer_id     INTEGER      NOT NULL,
    date_of_order   DATE         NOT NULL DEFAULT CURRENT_DATE,
    metodo_pago     VARCHAR(20)  NOT NULL DEFAULT 'Efectivo',
    estado_compra   VARCHAR(20)  NOT NULL DEFAULT 'Pendiente',
    fecha_entrega   DATE,

    CONSTRAINT fk_orden_cliente
        FOREIGN KEY (customer_id)
        REFERENCES customers (customer_id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT ck_metodo_pago
        CHECK (metodo_pago IN ('Efectivo', 'Tarjeta', 'Transferencia')),
    CONSTRAINT ck_estado_compra
        CHECK (estado_compra IN ('Pendiente', 'Pagado', 'Enviado',
                                 'Entregado', 'Cancelado')),
    CONSTRAINT ck_entrega_posterior_al_pedido
        CHECK (fecha_entrega IS NULL OR fecha_entrega >= date_of_order)
);

-- ---------------------------------------------------------------------
-- 5. PRODUCTS_IN_THE_ORDER (tabla intermedia Orders <-> Products)
-- ---------------------------------------------------------------------
CREATE TABLE products_in_the_order (
    order_item_id     INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id          INTEGER NOT NULL,
    product_id        INTEGER NOT NULL,
    product_quantity  INTEGER NOT NULL DEFAULT 1,

    CONSTRAINT fk_item_orden
        FOREIGN KEY (order_id)
        REFERENCES orders (order_id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_item_producto
        FOREIGN KEY (product_id)
        REFERENCES products (product_id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT ck_cantidad_positiva CHECK (product_quantity > 0),
    CONSTRAINT uq_producto_por_orden UNIQUE (order_id, product_id)
);

-- ---------------------------------------------------------------------
-- 6. DAILY_INVENTORY_LEVELS (PK compuesta: fecha + producto)
-- ---------------------------------------------------------------------
CREATE TABLE daily_inventory_levels (
    date_of_inventory  DATE    NOT NULL,
    product_id         INTEGER NOT NULL,
    level              INTEGER NOT NULL DEFAULT 0,

    CONSTRAINT pk_inventario_diario
        PRIMARY KEY (date_of_inventory, product_id),
    CONSTRAINT fk_inventario_producto
        FOREIGN KEY (product_id)
        REFERENCES products (product_id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT ck_nivel_no_negativo CHECK (level >= 0)
);

-- ---------------------------------------------------------------------
-- Índices en las claves foráneas (mejoran los JOIN de la aplicación)
-- ---------------------------------------------------------------------
CREATE INDEX idx_products_tipo       ON products (product_type_code);
CREATE INDEX idx_orders_cliente      ON orders (customer_id);
CREATE INDEX idx_items_orden         ON products_in_the_order (order_id);
CREATE INDEX idx_items_producto      ON products_in_the_order (product_id);
CREATE INDEX idx_tipos_padre         ON product_types (parent_product_type_code);


