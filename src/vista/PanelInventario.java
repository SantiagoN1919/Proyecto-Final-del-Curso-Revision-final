package vista;

import config.ConexionDB;
import servicio.InventarioPedidosService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.time.LocalDate;

public class PanelInventario extends JPanel {

    private final InventarioPedidosService servicio = new InventarioPedidosService();

    private final JTextField txtFecha = new JTextField(LocalDate.now().toString());
    private final JTextField txtProductoId = new JTextField();
    private final JTextField txtCantidad = new JTextField();

    private final DefaultTableModel modeloTabla;
    private final JTable tablaInventario;

    public PanelInventario() {
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JPanel panelEntrada = new JPanel(new GridLayout(2, 4, 10, 10));
        panelEntrada.setBorder(BorderFactory.createTitledBorder("Registrar Entrada de Mercancía (daily_inventory_levels)"));

        panelEntrada.add(new JLabel("Fecha (AAAA-MM-DD) *:"));
        panelEntrada.add(txtFecha);
        panelEntrada.add(new JLabel("ID Producto (product_id) *:"));
        panelEntrada.add(txtProductoId);

        panelEntrada.add(new JLabel("Cantidad Entrante *:"));
        panelEntrada.add(txtCantidad);
        panelEntrada.add(new JLabel(""));
        panelEntrada.add(new JLabel(""));

        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 5));
        JButton btnRegistrarEntrada = new JButton("Registrar Entrada");
        JButton btnVerInventario = new JButton("Ver Inventario de la Fecha");
        JButton btnVerAlertas = new JButton("Ver Alertas de Reorden");
        JButton btnLimpiar = new JButton("Limpiar");

        btnRegistrarEntrada.addActionListener(e -> registrarEntrada());
        btnVerInventario.addActionListener(e -> cargarInventarioFecha());
        btnVerAlertas.addActionListener(e -> cargarAlertasReorden());
        btnLimpiar.addActionListener(e -> limpiarCampos());

        panelBotones.add(btnRegistrarEntrada);
        panelBotones.add(btnVerInventario);
        panelBotones.add(btnVerAlertas);
        panelBotones.add(btnLimpiar);

        JPanel panelNorte = new JPanel(new BorderLayout(5, 5));
        panelNorte.add(panelEntrada, BorderLayout.CENTER);
        panelNorte.add(panelBotones, BorderLayout.SOUTH);
        add(panelNorte, BorderLayout.NORTH);

        modeloTabla = new DefaultTableModel(
                new String[]{"ID Producto", "Producto", "Categoría", "Stock Actual", "Nivel Reorden", "Cant. Reorden", "Estado"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tablaInventario = new JTable(modeloTabla);
        tablaInventario.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaInventario.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int fila = tablaInventario.getSelectedRow();
                if (fila >= 0) {
                    Object idObj = modeloTabla.getValueAt(fila, 0);
                    if (idObj != null) {
                        txtProductoId.setText(idObj.toString());
                    }
                }
            }
        });

        add(new JScrollPane(tablaInventario), BorderLayout.CENTER);
    }

    private LocalDate leerFecha() {
        try {
            return LocalDate.parse(txtFecha.getText().trim());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "La fecha debe tener formato AAAA-MM-DD (ej. " + LocalDate.now() + ").");
            return null;
        }
    }

    private void registrarEntrada() {
        LocalDate fecha = leerFecha();
        if (fecha == null) return;

        try {
            int productId = Integer.parseInt(txtProductoId.getText().trim());
            int cantidad = Integer.parseInt(txtCantidad.getText().trim());

            try (Connection conn = ConexionDB.getConnection()) {
                servicio.registrarEntregaMercancia(conn, fecha, productId, cantidad);
            }

            JOptionPane.showMessageDialog(this, "Entrada de mercancía registrada y stock actualizado.");
            txtCantidad.setText("");
            cargarInventarioFecha();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "ID de producto y cantidad deben ser números enteros.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error al registrar entrada:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cargarInventarioFecha() {
        LocalDate fecha = leerFecha();
        if (fecha == null) return;

        modeloTabla.setRowCount(0);
        String sql = "SELECT p.product_id, p.product_name, pt.product_type_name AS categoria, " +
                "d.level AS stock_actual, p.reorder_level, p.reorder_quantity, " +
                "CASE WHEN d.level <= p.reorder_level THEN 'REORDENAR' ELSE 'OK' END AS estado " +
                "FROM daily_inventory_levels d " +
                "JOIN products p ON d.product_id = p.product_id " +
                "JOIN product_types pt ON p.product_type_code = pt.product_type_code " +
                "WHERE d.date_of_inventory = ? " +
                "ORDER BY p.product_id ASC";

        try (Connection conn = ConexionDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setDate(1, Date.valueOf(fecha));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    modeloTabla.addRow(new Object[]{
                            rs.getInt("product_id"),
                            rs.getString("product_name"),
                            rs.getString("categoria"),
                            rs.getInt("stock_actual"),
                            rs.getInt("reorder_level"),
                            rs.getInt("reorder_quantity"),
                            rs.getString("estado")
                    });
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error al consultar inventario:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cargarAlertasReorden() {
        LocalDate fecha = leerFecha();
        if (fecha == null) return;

        modeloTabla.setRowCount(0);
        try (Connection conn = ConexionDB.getConnection();
             ResultSet rs = servicio.consultarAlertasReorden(conn, fecha)) {

            while (rs.next()) {
                modeloTabla.addRow(new Object[]{
                        rs.getInt("product_id"),
                        rs.getString("product_name"),
                        rs.getString("categoria"),
                        rs.getInt("stock_actual"),
                        rs.getInt("reorder_level"),
                        rs.getInt("reorder_quantity"),
                        "REORDENAR"
                });
            }

            if (modeloTabla.getRowCount() == 0) {
                JOptionPane.showMessageDialog(this, "No hay productos en alerta de reorden para la fecha " + fecha + ".");
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error al consultar alertas de reorden:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void limpiarCampos() {
        txtFecha.setText(LocalDate.now().toString());
        txtProductoId.setText("");
        txtCantidad.setText("");
        tablaInventario.clearSelection();
    }
}