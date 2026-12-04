package servicio;

import java.sql.*;
import java.time.LocalDate;
import java.util.List;

public class InventarioPedidosService {

    public record ItemPedido(int productId, int cantidad) {}

    // PROCESO 1: Registrar pedido, validar categoría activa y stock diario, descontar y guardar detalle
    public int registrarPedido(Connection conn, int customerId, String metodoPago,
                               LocalDate fechaEntrega, List<ItemPedido> items) throws SQLException {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("El pedido debe incluir al menos un producto.");
        }

        boolean autoCommitOriginal = conn.getAutoCommit();
        conn.setAutoCommit(false);

        try {
            String sqlOrder = """
                INSERT INTO orders (customer_id, metodo_pago, estado_compra, fecha_entrega)
                VALUES (?, ?, 'Pendiente', ?)
                RETURNING order_id
                """;
            int orderId;
            try (PreparedStatement ps = conn.prepareStatement(sqlOrder)) {
                ps.setInt(1, customerId);
                ps.setString(2, metodoPago);
                ps.setDate(3, fechaEntrega != null ? Date.valueOf(fechaEntrega) : null);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("No se pudo generar el ID del pedido.");
                    }
                    orderId = rs.getInt(1);
                }
            }

            String sqlCheckCat = """
                SELECT pt.is_active
                FROM products p
                JOIN product_types pt ON p.product_type_code = pt.product_type_code
                WHERE p.product_id = ?
                """;
            String sqlLockStock = """
                SELECT level
                FROM daily_inventory_levels
                WHERE date_of_inventory = CURRENT_DATE AND product_id = ?
                FOR UPDATE
                """;
            String sqlDescStock = """
                UPDATE daily_inventory_levels
                SET level = level - ?
                WHERE date_of_inventory = CURRENT_DATE AND product_id = ?
                """;
            String sqlInsertItem = """
                INSERT INTO products_in_the_order (order_id, product_id, product_quantity)
                VALUES (?, ?, ?)
                """;

            for (ItemPedido item : items) {
                if (item.cantidad() <= 0) {
                    throw new IllegalArgumentException("La cantidad debe ser mayor a 0 para producto ID " + item.productId());
                }

                try (PreparedStatement psCat = conn.prepareStatement(sqlCheckCat)) {
                    psCat.setInt(1, item.productId());
                    try (ResultSet rs = psCat.executeQuery()) {
                        if (!rs.next() || !rs.getBoolean("is_active")) {
                            throw new SQLException("Producto inexistente o categoría inactiva: ID " + item.productId());
                        }
                    }
                }

                int stockActual;
                try (PreparedStatement psStock = conn.prepareStatement(sqlLockStock)) {
                    psStock.setInt(1, item.productId());
                    try (ResultSet rs = psStock.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("No hay registro de inventario hoy para producto ID " + item.productId());
                        }
                        stockActual = rs.getInt("level");
                    }
                }

                if (stockActual < item.cantidad()) {
                    throw new SQLException("Stock insuficiente para producto ID " + item.productId()
                            + " (disponible: " + stockActual + ", solicitado: " + item.cantidad() + ")");
                }

                try (PreparedStatement psUpd = conn.prepareStatement(sqlDescStock)) {
                    psUpd.setInt(1, item.cantidad());
                    psUpd.setInt(2, item.productId());
                    psUpd.executeUpdate();
                }

                try (PreparedStatement psItem = conn.prepareStatement(sqlInsertItem)) {
                    psItem.setInt(1, orderId);
                    psItem.setInt(2, item.productId());
                    psItem.setInt(3, item.cantidad());
                    psItem.executeUpdate();
                }
            }

            conn.commit();
            return orderId;
        } catch (Exception ex) {
            conn.rollback();
            if (ex instanceof SQLException sqlEx) throw sqlEx;
            throw new SQLException("Transacción revertida: " + ex.getMessage(), ex);
        } finally {
            conn.setAutoCommit(autoCommitOriginal);
        }
    }

    // PROCESO 2: Registrar entrega de mercancía en una fecha específica (suma al nivel diario)
    public void registrarEntregaMercancia(Connection conn, LocalDate fecha, int productId, int cantidad) throws SQLException {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad entrante debe ser mayor a 0.");
        }

        boolean autoCommitOriginal = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            String sql = """
                INSERT INTO daily_inventory_levels (date_of_inventory, product_id, level)
                VALUES (?, ?, ?)
                ON CONFLICT (date_of_inventory, product_id)
                DO UPDATE SET level = daily_inventory_levels.level + EXCLUDED.level
                """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setDate(1, Date.valueOf(fecha));
                ps.setInt(2, productId);
                ps.setInt(3, cantidad);
                ps.executeUpdate();
            }
            conn.commit();
        } catch (SQLException ex) {
            conn.rollback();
            throw ex;
        } finally {
            conn.setAutoCommit(autoCommitOriginal);
        }
    }

    // PROCESO 3A: Cancelar pedido y reintegrar unidades al inventario diario
    public void cancelarPedido(Connection conn, int orderId) throws SQLException {
        boolean autoCommitOriginal = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            String sqlEstado = "SELECT estado_compra FROM orders WHERE order_id = ? FOR UPDATE";
            try (PreparedStatement ps = conn.prepareStatement(sqlEstado)) {
                ps.setInt(1, orderId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("Pedido no encontrado: ID " + orderId);
                    }
                    if ("Cancelado".equalsIgnoreCase(rs.getString("estado_compra"))) {
                        throw new SQLException("El pedido ya está cancelado.");
                    }
                }
            }

            String sqlItems = "SELECT product_id, product_quantity FROM products_in_the_order WHERE order_id = ?";
            String sqlReintegrar = """
                INSERT INTO daily_inventory_levels (date_of_inventory, product_id, level)
                VALUES (CURRENT_DATE, ?, ?)
                ON CONFLICT (date_of_inventory, product_id)
                DO UPDATE SET level = daily_inventory_levels.level + EXCLUDED.level
                """;

            try (PreparedStatement psItems = conn.prepareStatement(sqlItems)) {
                psItems.setInt(1, orderId);
                try (ResultSet rs = psItems.executeQuery()) {
                    while (rs.next()) {
                        try (PreparedStatement psReint = conn.prepareStatement(sqlReintegrar)) {
                            psReint.setInt(1, rs.getInt("product_id"));
                            psReint.setInt(2, rs.getInt("product_quantity"));
                            psReint.executeUpdate();
                        }
                    }
                }
            }

            try (PreparedStatement psUpd = conn.prepareStatement(
                    "UPDATE orders SET estado_compra = 'Cancelado' WHERE order_id = ?")) {
                psUpd.setInt(1, orderId);
                psUpd.executeUpdate();
            }

            conn.commit();
        } catch (SQLException ex) {
            conn.rollback();
            throw ex;
        } finally {
            conn.setAutoCommit(autoCommitOriginal);
        }
    }

    // PROCESO 3B: Consultar productos en o por debajo de reorder_level
    public ResultSet consultarAlertasReorden(Connection conn, LocalDate fecha) throws SQLException {
        String sql = """
            SELECT p.product_id,
                   p.product_name,
                   pt.product_type_name AS categoria,
                   d.level AS stock_actual,
                   p.reorder_level,
                   p.reorder_quantity
            FROM products p
            JOIN product_types pt ON p.product_type_code = pt.product_type_code
            JOIN daily_inventory_levels d ON p.product_id = d.product_id
            WHERE d.date_of_inventory = ?
              AND pt.is_active = TRUE
              AND d.level <= p.reorder_level
            ORDER BY d.level ASC, p.product_name ASC
            """;
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setDate(1, Date.valueOf(fecha));
        return ps.executeQuery();
    }
}