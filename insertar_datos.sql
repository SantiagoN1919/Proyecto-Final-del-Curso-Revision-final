-- =====================================================================
-- 02_insertar_datos.sql
-- Datos de muestra. Ejecutar DESPUÉS del script 01, sobre tienda_db:
--   psql -U postgres -d tienda_db -f 02_insertar_datos.sql
-- Los datos suponen una tienda de electrónica y hogar; cámbialos al
-- tema que haya elegido tu equipo (respetando el orden de inserción).
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. PRODUCT_TYPES: primero los tipos "raíz", luego los subtipos
-- ---------------------------------------------------------------------
INSERT INTO product_types (product_type_name, product_type_description, parent_product_type_code)
VALUES
    ('Electrónica', 'Dispositivos electrónicos en general', NULL),
    ('Hogar',       'Artículos para el hogar',              NULL);

INSERT INTO product_types (product_type_name, product_type_description, parent_product_type_code)
SELECT v.nombre, v.descr, p.product_type_code
FROM (VALUES
        ('Computadoras',     'Laptops y equipos de escritorio', 'Electrónica'),
        ('Celulares',        'Smartphones',                     'Electrónica'),
        ('Accesorios',       'Periféricos y accesorios',        'Electrónica'),
        ('Electrodomésticos','Pequeños electrodomésticos',      'Hogar')
     ) AS v(nombre, descr, padre)
JOIN product_types p ON p.product_type_name = v.padre;

-- ---------------------------------------------------------------------
-- 2. PRODUCTS
-- ---------------------------------------------------------------------
INSERT INTO products (product_type_code, product_name, unit_price,
                      product_description, reorder_level, reorder_quantity)
SELECT t.product_type_code, v.nombre, v.precio, v.descr, v.nivel, v.cantidad
FROM (VALUES
        ('Computadoras',      'Laptop Lenovo IdeaPad 15',        12499.00, 'Core i5, 8 GB RAM, 512 GB SSD', 5,  10),
        ('Computadoras',      'Laptop HP Pavilion 14',           14999.00, 'Ryzen 7, 16 GB RAM, 512 GB SSD', 5,  10),
        ('Celulares',         'Samsung Galaxy A15',               4599.00, '128 GB, pantalla 6.5"',          10, 20),
        ('Celulares',         'Motorola Moto G54',                3899.00, '256 GB, 5G',                     10, 20),
        ('Accesorios',        'Mouse inalámbrico Logitech M170',   349.00, 'Receptor USB',                   15, 30),
        ('Accesorios',        'Teclado mecánico Redragon',         899.00, 'Switch rojo, retroiluminado',    10, 20),
        ('Accesorios',        'Audífonos Bluetooth JBL',          1199.00, 'Autonomía de 20 horas',          10, 20),
        ('Accesorios',        'Cargador USB-C 65W',                499.00, 'Carga rápida',                   20, 40),
        ('Electrodomésticos', 'Licuadora Oster 600W',             1299.00, 'Vaso de vidrio 1.5 L',            8, 15),
        ('Electrodomésticos', 'Microondas Daewoo 20L',            2199.00, '700 W, 6 niveles de potencia',    5, 10)
     ) AS v(tipo, nombre, precio, descr, nivel, cantidad)
JOIN product_types t ON t.product_type_name = v.tipo;

-- ---------------------------------------------------------------------
-- 3. CUSTOMERS
-- ---------------------------------------------------------------------
INSERT INTO customers (nombre, apellido_p, apellido_m, direccion, numero_telefono)
VALUES
    ('María',   'López',    'Ramírez', 'Blvd. Kino 123, Hermosillo, Son.',   '6621234567'),
    ('Juan',    'Pérez',    'Soto',    'Calle Rosales 45, Hermosillo, Son.', '6629876543'),
    ('Ana',     'Martínez', 'Duarte',  'Av. Universidad 800, Hermosillo, Son.', '6625551122'),
    ('Carlos',  'Gómez',    NULL,      'Calle Sonora 210, Hermosillo, Son.', '6623334455'),
    ('Lucía',   'Hernández','Valdez',  'Col. Pitic 77, Hermosillo, Son.',    '6627778899'),
    ('Roberto', 'Castro',   'Mendoza', 'Calle Guerrero 15, Hermosillo, Son.', NULL);

-- ---------------------------------------------------------------------
-- 4. ORDERS
-- ---------------------------------------------------------------------
INSERT INTO orders (customer_id, date_of_order, metodo_pago, estado_compra, fecha_entrega)
VALUES
    (1, '2026-11-01', 'Tarjeta',       'Entregado', '2026-11-05'),
    (2, '2026-11-03', 'Efectivo',      'Entregado', '2026-11-06'),
    (3, '2026-11-10', 'Transferencia', 'Enviado',   '2026-11-15'),
    (1, '2026-11-12', 'Tarjeta',       'Pagado',    NULL),
    (4, '2026-11-15', 'Efectivo',      'Pendiente', NULL),
    (5, '2026-11-20', 'Tarjeta',       'Cancelado', NULL),
    (6, '2026-11-25', 'Transferencia', 'Pagado',    NULL),
    (2, '2026-11-28', 'Tarjeta',       'Pendiente', NULL);

-- ---------------------------------------------------------------------
-- 5. PRODUCTS_IN_THE_ORDER
-- ---------------------------------------------------------------------
INSERT INTO products_in_the_order (order_id, product_id, product_quantity)
VALUES
    (1, 1, 1), (1, 5, 1),
    (2, 3, 2),
    (3, 2, 1), (3, 7, 1), (3, 8, 2),
    (4, 6, 1), (4, 5, 1),
    (5, 9, 1), (5, 10, 1),
    (6, 4, 1),
    (7, 3, 1), (7, 8, 1),
    (8, 7, 2), (8, 1, 1);

-- ---------------------------------------------------------------------
-- 6. DAILY_INVENTORY_LEVELS: 5 días x 10 productos = 50 registros
-- ---------------------------------------------------------------------
INSERT INTO daily_inventory_levels (date_of_inventory, product_id, level)
SELECT d::date,
       p.product_id,
       10 + ((p.product_id * 7 + (d::date - DATE '2026-11-24') * 3) % 40)
FROM generate_series(DATE '2026-11-24', DATE '2026-11-28', INTERVAL '1 day') AS d
CROSS JOIN products p;
