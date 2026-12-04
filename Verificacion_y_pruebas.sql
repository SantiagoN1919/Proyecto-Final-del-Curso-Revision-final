-- =====================================================================
-- 03_verificacion_y_pruebas.sql
-- Verifica los datos y demuestra que las restricciones funcionan.
--   psql -U postgres -d tienda_db -f 03_verificacion_y_pruebas.sql
-- Las sentencias de la PARTE B DEBEN fallar (esa es la prueba).
-- Toma capturas de pantalla de cada error para tu documentación.
-- =====================================================================

-- ======================= PARTE A: VERIFICACIÓN =======================

-- A1. Cantidad de registros por tabla
SELECT 'product_types' AS tabla, COUNT(*) FROM product_types
UNION ALL SELECT 'products',               COUNT(*) FROM products
UNION ALL SELECT 'customers',              COUNT(*) FROM customers
UNION ALL SELECT 'orders',                 COUNT(*) FROM orders
UNION ALL SELECT 'products_in_the_order',  COUNT(*) FROM products_in_the_order
UNION ALL SELECT 'daily_inventory_levels', COUNT(*) FROM daily_inventory_levels;

-- A2. Jerarquía de tipos de producto (auto-relación)
SELECT h.product_type_name AS subtipo,
       p.product_type_name AS es_subtipo_de
FROM product_types h
LEFT JOIN product_types p ON p.product_type_code = h.parent_product_type_code
ORDER BY es_subtipo_de NULLS FIRST, subtipo;

-- A3. Detalle de pedidos con totales (prueba de todas las relaciones)
SELECT o.order_id, c.nombre || ' ' || c.apellido_p AS cliente,
       o.date_of_order, o.estado_compra,
       SUM(i.product_quantity * p.unit_price) AS total
FROM orders o
JOIN customers c             ON c.customer_id = o.customer_id
JOIN products_in_the_order i ON i.order_id    = o.order_id
JOIN products p              ON p.product_id  = i.product_id
GROUP BY o.order_id, cliente, o.date_of_order, o.estado_compra
ORDER BY o.order_id;

-- A4. Valores por defecto (DEFAULT): la fila usa los valores predeterminados
INSERT INTO orders (customer_id) VALUES (1) RETURNING *;
-- (fecha = hoy, metodo_pago = 'Efectivo', estado_compra = 'Pendiente')
DELETE FROM orders WHERE order_id = (SELECT MAX(order_id) FROM orders);

-- ================= PARTE B: PRUEBAS QUE DEBEN FALLAR =================

-- B1. FK: cliente inexistente
INSERT INTO orders (customer_id) VALUES (999);

-- B2. FK: producto inexistente en un pedido
INSERT INTO products_in_the_order (order_id, product_id, product_quantity)
VALUES (1, 999, 1);

-- B3. FK con RESTRICT: no se puede borrar un cliente que tiene pedidos
DELETE FROM customers WHERE customer_id = 1;

-- B4. CHECK: precio negativo
INSERT INTO products (product_type_code, product_name, unit_price)
VALUES (1, 'Producto inválido', -50);

-- B5. CHECK: cantidad cero
INSERT INTO products_in_the_order (order_id, product_id, product_quantity)
VALUES (2, 5, 0);

-- B6. CHECK: método de pago no permitido
INSERT INTO orders (customer_id, metodo_pago) VALUES (1, 'Bitcoin');

-- B7. CHECK: fecha de entrega anterior al pedido
INSERT INTO orders (customer_id, date_of_order, fecha_entrega)
VALUES (1, '2026-11-10', '2026-11-01');

-- B8. CHECK: teléfono con letras o longitud incorrecta
INSERT INTO customers (nombre, apellido_p, numero_telefono)
VALUES ('Prueba', 'Error', '12345');

-- B9. UNIQUE: mismo producto dos veces en el mismo pedido
INSERT INTO products_in_the_order (order_id, product_id, product_quantity)
VALUES (1, 1, 1);

-- B10. PK compuesta: inventario duplicado (misma fecha y producto)
INSERT INTO daily_inventory_levels (date_of_inventory, product_id, level)
VALUES ('2026-11-24', 1, 5);

-- B11. CHECK: un tipo de producto no puede ser su propio padre
UPDATE product_types SET parent_product_type_code = product_type_code
WHERE product_type_code = 1;
