package vista;

import config.ConexionDB;
import servicio.InventarioPedidosService;
import servicio.InventarioPedidosService.ItemPedido;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PanelPedidos extends JPanel {

    private final InventarioPedidosService servicio = new InventarioPedidosService();

    private final JTextField txtClienteId = new JTextField();
    private final JComboBox<String> cmbMetodoPago = new JComboBox<>(
            new String[]{"Efectivo", "Tarjeta", "Transferencia"}
    );
    private final JTextField txtFechaEntrega = new JTextField(LocalDate.now().plusDays(1).toString());

    private final JTextField txtProductoId = new JTextField();
    private final JTextField txtCantidad = new JTextField();

    private final List<ItemPedido> carrito = new ArrayList<>();
    private final DefaultTableModel modeloCarrito;
    private final JTable tablaCarrito;

    private final DefaultTableModel modeloPedidos;
    private final JTable tablaPedidos;

    public PanelPedidos() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // Sección superior: Datos del pedido + agregar productos al carrito
        JPanel panelCabecera = new JPanel(new GridLayout(2, 4, 8, 8));
        panelCabecera.setBorder(BorderFactory.createTitledBorder("Nuevo Pedido (orders)"));

        panelCabecera.add(new JLabel("ID Cliente (customer_id) *:"));
        panelCabecera.add(txtClienteId);
        panelCabecera.add(new JLabel("Método de Pago *:"));
        panelCabecera.add(cmbMetodoPago);

        panelCabecera.add(new JLabel("Fecha Entrega (AAAA-MM-DD):"));
        panelCabecera.add(txtFechaEntrega);
        panelCabecera.add(new JLabel(""));
        panelCabecera.add(new JLabel(""));

        JPanel panelItem = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        panelItem.setBorder(BorderFactory.createTitledBorder("Agregar Producto al Pedido"));
        txtProductoId.setColumns(8);
        txtCantidad.setColumns(8);

        JButton btnAgregarItem = new JButton("Agregar al Carrito");
        JButton btnQuitarItem = new JButton("Quitar Seleccionado");
        JButton btnConfirmarPedido = new JButton("Confirmar Pedido");
        JButton btnLimpiarPedido = new JButton("Limpiar Pedido");

        btnAgregarItem.addActionListener(e -> agregarAlCarrito());
        btnQuitarItem.addActionListener(e -> quitarDelCarrito());
        btnConfirmarPedido.addActionListener(e -> confirmarPedido());
        btnLimpiarPedido.addActionListener(e -> limpiarFormularioPedido());

        panelItem.add(new JLabel("ID Producto *:"));
        panelItem.add(txtProductoId);
        panelItem.add(new JLabel("Cantidad *:"));
        panelItem.add(txtCantidad);
        panelItem.add(btnAgregarItem);
        panelItem.add(btnQuitarItem);
        panelItem.add(btnConfirmarPedido);
        panelItem.add(btnLimpiarPedido);

        JPanel panelNorte = new JPanel(new BorderLayout(5, 5));
        panelNorte.add(panelCabecera, BorderLayout.NORTH);
        panelNorte.add(panelItem, BorderLayout.SOUTH);
        add(panelNorte, BorderLayout.NORTH);

        // Sección central: Carrito actual + Pedidos registrados
        modeloCarrito = new DefaultTableModel(new String[]{"ID Producto", "Cantidad"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tablaCarrito = new JTable(modeloCarrito);

        JPanel panelCentroCarrito = new JPanel(new BorderLayout(4, 4));
        panelCentroCarrito.setBorder(BorderFactory.createTitledBorder("Productos en el Pedido Actual"));
        panelCentroCarrito.setPreferredSize(new Dimension(0, 150));
        panelCentroCarrito.add(new JScrollPane(tablaCarrito), BorderLayout.CENTER);

        modeloPedidos = new DefaultTableModel(
                new String[]{"Order ID", "Cliente ID", "Cliente", "Fecha Pedido", "Pago", "Estado", "Entrega"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tablaPedidos = new JTable(modeloPedidos);
        tablaPedidos.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JPanel panelSurPedidos = new JPanel(new BorderLayout(4, 4));
        panelSurPedidos.setBorder(BorderFactory.createTitledBorder("Pedidos Registrados"));
        panelSurPedidos.add(new JScrollPane(tablaPedidos), BorderLayout.CENTER);

        JPanel panelAccionesPedidos = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 5));
        JButton btnRefrescarPedidos = new JButton("Refrescar Pedidos");
        JButton btnCancelarPedido = new JButton("Cancelar Pedido Seleccionado");
        btnRefrescarPedidos.addActionListener(e -> cargarPedidos());
        btnCancelarPedido.addActionListener(e -> cancelarPedidoSeleccionado());
        panelAccionesPedidos.add(btnRefrescarPedidos);
        panelAccionesPedidos.add(btnCancelarPedido);
        panelSurPedidos.add(panelAccionesPedidos, BorderLayout.SOUTH);

        JPanel panelCentro = new JPanel(new BorderLayout(8, 8));
        panelCentro.add(panelCentroCarrito, BorderLayout.NORTH);
        panelCentro.add(panelSurPedidos, BorderLayout.CENTER);
        add(panelCentro, BorderLayout.CENTER);
    }

    private void agregarAlCarrito() {
        try {
            int prodId = Integer.parseInt(txtProductoId.getText().trim());
            int cant = Integer.parseInt(txtCantidad.getText().trim());
            if (cant <= 0) {
                JOptionPane.showMessageDialog(this, "La cantidad debe ser mayor que 0.");
                return;
            }

            carrito.add(new ItemPedido(prodId, cant));
            modeloCarrito.addRow(new Object[]{prodId, cant});
            txtProductoId.setText("");
            txtCantidad.setText("");
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "ID de producto y cantidad deben ser enteros válidos.");
        }
    }

    private void quitarDelCarrito() {
        int fila = tablaCarrito.getSelectedRow();
        if (fila >= 0) {
            carrito.remove(fila);
            modeloCarrito.removeRow(fila);
        } else {
            JOptionPane.showMessageDialog(this, "Selecciona una fila del carrito para quitar.");
        }
    }

    private void confirmarPedido() {
        if (carrito.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Agrega al menos un producto al pedido antes de confirmar.");
            return;
        }

        int customerId;
        try {
            customerId = Integer.parseInt(txtClienteId.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Ingresa un ID de cliente válido.");
            return;
        }

        LocalDate fechaEntrega = null;
        String textoFecha = txtFechaEntrega.getText().trim();
        if (!textoFecha.isEmpty()) {
            try {
                fechaEntrega = LocalDate.parse(textoFecha);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Fecha de entrega inválida (usa AAAA-MM-DD o déjala vacía).");
                return;
            }
        }

        String metodoPago = (String) cmbMetodoPago.getSelectedItem();

        try (Connection conn = ConexionDB.getConnection()) {
            int orderIdCreado = servicio.registrarPedido(
                    conn, customerId, metodoPago, fechaEntrega, new ArrayList<>(carrito)
            );
            JOptionPane.showMessageDialog(this, "Pedido registrado con éxito. Folio / Order ID: " + orderIdCreado);
            limpiarFormularioPedido();
            cargarPedidos();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "No se pudo completar el pedido (se aplicó rollback si hubo error):\n" + ex.getMessage(),
                    "Error en transacción", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cancelarPedidoSeleccionado() {
        int fila = tablaPedidos.getSelectedRow();
        if (fila < 0) {
            JOptionPane.showMessageDialog(this, "Selecciona un pedido de la tabla inferior para cancelarlo.");
            return;
        }

        int orderId = Integer.parseInt(modeloPedidos.getValueAt(fila, 0).toString());
        int confirm = JOptionPane.showConfirmDialog(this,
                "¿Cancelar el pedido #" + orderId + " y reintegrar su stock al inventario diario?",
                "Confirmar cancelación", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        try (Connection conn = ConexionDB.getConnection()) {
            servicio.cancelarPedido(conn, orderId);
            JOptionPane.showMessageDialog(this, "Pedido #" + orderId + " cancelado y stock reintegrado.");
            cargarPedidos();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo cancelar el pedido:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cargarPedidos() {
        modeloPedidos.setRowCount(0);
        String sql = "SELECT o.order_id, o.customer_id, " +
                "c.nombre || ' ' || c.apellido_p || COALESCE(' ' || c.apellido_m, '') AS cliente, " +
                "o.date_of_order, o.metodo_pago, o.estado_compra, o.fecha_entrega " +
                "FROM orders o " +
                "JOIN customers c ON o.customer_id = c.customer_id " +
                "ORDER BY o.order_id DESC";
        try (Connection conn = ConexionDB.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                modeloPedidos.addRow(new Object[]{
                        rs.getInt("order_id"),
                        rs.getInt("customer_id"),
                        rs.getString("cliente"),
                        rs.getTimestamp("date_of_order"),
                        rs.getString("metodo_pago"),
                        rs.getString("estado_compra"),
                        rs.getDate("fecha_entrega")
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error al cargar pedidos:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void limpiarFormularioPedido() {
        txtClienteId.setText("");
        txtProductoId.setText("");
        txtCantidad.setText("");
        txtFechaEntrega.setText(LocalDate.now().plusDays(1).toString());
        cmbMetodoPago.setSelectedIndex(0);
        carrito.clear();
        modeloCarrito.setRowCount(0);
    }
}
