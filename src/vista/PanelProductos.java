package vista;

import config.ConexionDB;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.*;

public class PanelProductos extends JPanel {

    private final JTextField txtId = new JTextField();
    private final JTextField txtTipoCodigo = new JTextField();
    private final JTextField txtNombre = new JTextField();
    private final JTextField txtPrecio = new JTextField();
    private final JTextField txtReorderLevel = new JTextField();
    private final JTextField txtReorderQty = new JTextField();
    private final JTextField txtDescripcion = new JTextField();

    private final DefaultTableModel modeloTabla;
    private final JTable tablaProductos;

    public PanelProductos() {
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        txtId.setEditable(false);

        JPanel panelFormulario = new JPanel(new GridLayout(4, 4, 10, 10));
        panelFormulario.setBorder(BorderFactory.createTitledBorder("Catálogo de Productos (products)"));

        panelFormulario.add(new JLabel("ID Producto:"));
        panelFormulario.add(txtId);
        panelFormulario.add(new JLabel("Código Categoría (product_type_code) *:"));
        panelFormulario.add(txtTipoCodigo);

        panelFormulario.add(new JLabel("Nombre del Producto *:"));
        panelFormulario.add(txtNombre);
        panelFormulario.add(new JLabel("Precio Unitario (> 0) *:"));
        panelFormulario.add(txtPrecio);

        panelFormulario.add(new JLabel("Nivel de Reorden (reorder_level) *:"));
        panelFormulario.add(txtReorderLevel);
        panelFormulario.add(new JLabel("Cant. Reorden (reorder_quantity) *:"));
        panelFormulario.add(txtReorderQty);

        panelFormulario.add(new JLabel("Descripción (product_description):"));
        panelFormulario.add(txtDescripcion);
        panelFormulario.add(new JLabel(""));
        panelFormulario.add(new JLabel(""));

        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 5));
        JButton btnGuardar = new JButton("Guardar");
        JButton btnActualizar = new JButton("Actualizar");
        JButton btnEliminar = new JButton("Eliminar");
        JButton btnLimpiar = new JButton("Limpiar");
        JButton btnRefrescar = new JButton("Refrescar");

        btnGuardar.addActionListener(e -> guardarProducto());
        btnActualizar.addActionListener(e -> actualizarProducto());
        btnEliminar.addActionListener(e -> eliminarProducto());
        btnLimpiar.addActionListener(e -> limpiarCampos());
        btnRefrescar.addActionListener(e -> cargarProductos());

        panelBotones.add(btnGuardar);
        panelBotones.add(btnActualizar);
        panelBotones.add(btnEliminar);
        panelBotones.add(btnLimpiar);
        panelBotones.add(btnRefrescar);

        JPanel panelNorte = new JPanel(new BorderLayout(5, 5));
        panelNorte.add(panelFormulario, BorderLayout.CENTER);
        panelNorte.add(panelBotones, BorderLayout.SOUTH);
        add(panelNorte, BorderLayout.NORTH);

        modeloTabla = new DefaultTableModel(
                new String[]{"ID", "Cat. ID", "Nombre", "Precio Unit.", "Reorden Nivel", "Reorden Cant.", "Descripción"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tablaProductos = new JTable(modeloTabla);
        tablaProductos.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaProductos.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                cargarFilaSeleccionada();
            }
        });

        add(new JScrollPane(tablaProductos), BorderLayout.CENTER);
    }

    private void cargarProductos() {
        modeloTabla.setRowCount(0);
        String sql = "SELECT product_id, product_type_code, product_name, unit_price, " +
                "reorder_level, reorder_quantity, product_description " +
                "FROM products ORDER BY product_id ASC";
        try (Connection conn = ConexionDB.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                modeloTabla.addRow(new Object[]{
                        rs.getInt("product_id"),
                        rs.getInt("product_type_code"),
                        rs.getString("product_name"),
                        rs.getBigDecimal("unit_price"),
                        rs.getInt("reorder_level"),
                        rs.getInt("reorder_quantity"),
                        rs.getString("product_description")
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error al cargar productos:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void guardarProducto() {
        DatosProducto d = leerYValidarFormulario();
        if (d == null) return;

        String sql = "INSERT INTO products (product_type_code, product_name, unit_price, " +
                "reorder_level, reorder_quantity, product_description) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = ConexionDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, d.tipoCodigo);
            ps.setString(2, d.nombre);
            ps.setBigDecimal(3, d.precio);
            ps.setInt(4, d.reorderLevel);
            ps.setInt(5, d.reorderQty);
            ps.setString(6, d.descripcion);
            ps.executeUpdate();

            JOptionPane.showMessageDialog(this, "Producto guardado correctamente.");
            limpiarCampos();
            cargarProductos();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error al guardar producto:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void actualizarProducto() {
        if (txtId.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Selecciona un producto de la tabla para actualizar.");
            return;
        }
        DatosProducto d = leerYValidarFormulario();
        if (d == null) return;

        String sql = "UPDATE products SET product_type_code = ?, product_name = ?, unit_price = ?, " +
                "reorder_level = ?, reorder_quantity = ?, product_description = ? WHERE product_id = ?";
        try (Connection conn = ConexionDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, d.tipoCodigo);
            ps.setString(2, d.nombre);
            ps.setBigDecimal(3, d.precio);
            ps.setInt(4, d.reorderLevel);
            ps.setInt(5, d.reorderQty);
            ps.setString(6, d.descripcion);
            ps.setInt(7, Integer.parseInt(txtId.getText().trim()));
            ps.executeUpdate();

            JOptionPane.showMessageDialog(this, "Producto actualizado.");
            limpiarCampos();
            cargarProductos();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error al actualizar producto:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void eliminarProducto() {
        if (txtId.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Selecciona un producto de la tabla para eliminar.");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "¿Seguro que deseas eliminar este producto?", "Confirmar", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        String sql = "DELETE FROM products WHERE product_id = ?";
        try (Connection conn = ConexionDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, Integer.parseInt(txtId.getText().trim()));
            ps.executeUpdate();

            JOptionPane.showMessageDialog(this, "Producto eliminado.");
            limpiarCampos();
            cargarProductos();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "No se pudo eliminar (puede tener inventario o pedidos asociados):\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private DatosProducto leerYValidarFormulario() {
        String nombre = txtNombre.getText().trim();
        if (nombre.isEmpty()) {
            JOptionPane.showMessageDialog(this, "El nombre del producto es obligatorio.");
            return null;
        }
        try {
            int tipo = Integer.parseInt(txtTipoCodigo.getText().trim());
            BigDecimal precio = new BigDecimal(txtPrecio.getText().trim());
            int nivel = Integer.parseInt(txtReorderLevel.getText().trim());
            int cant = Integer.parseInt(txtReorderQty.getText().trim());

            if (precio.compareTo(BigDecimal.ZERO) <= 0 || nivel < 0 || cant <= 0) {
                JOptionPane.showMessageDialog(this, "El precio debe ser mayor a 0, el nivel >= 0 y la cantidad de reorden > 0.");
                return null;
            }

            String desc = txtDescripcion.getText().trim();
            return new DatosProducto(tipo, nombre, precio, nivel, cant, desc.isEmpty() ? null : desc);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Revisa que categoría, precio y niveles tengan formatos numéricos válidos.");
            return null;
        }
    }

    private void cargarFilaSeleccionada() {
        int fila = tablaProductos.getSelectedRow();
        if (fila >= 0) {
            txtId.setText(valorSeguro(modeloTabla.getValueAt(fila, 0)));
            txtTipoCodigo.setText(valorSeguro(modeloTabla.getValueAt(fila, 1)));
            txtNombre.setText(valorSeguro(modeloTabla.getValueAt(fila, 2)));
            txtPrecio.setText(valorSeguro(modeloTabla.getValueAt(fila, 3)));
            txtReorderLevel.setText(valorSeguro(modeloTabla.getValueAt(fila, 4)));
            txtReorderQty.setText(valorSeguro(modeloTabla.getValueAt(fila, 5)));
            txtDescripcion.setText(valorSeguro(modeloTabla.getValueAt(fila, 6)));
        }
    }

    private void limpiarCampos() {
        txtId.setText("");
        txtTipoCodigo.setText("");
        txtNombre.setText("");
        txtPrecio.setText("");
        txtReorderLevel.setText("");
        txtReorderQty.setText("");
        txtDescripcion.setText("");
        tablaProductos.clearSelection();
    }

    private String valorSeguro(Object o) {
        return o == null ? "" : o.toString();
    }

    private static class DatosProducto {
        final int tipoCodigo;
        final String nombre;
        final BigDecimal precio;
        final int reorderLevel;
        final int reorderQty;
        final String descripcion;

        DatosProducto(int tipoCodigo, String nombre, BigDecimal precio, int reorderLevel, int reorderQty, String descripcion) {
            this.tipoCodigo = tipoCodigo;
            this.nombre = nombre;
            this.precio = precio;
            this.reorderLevel = reorderLevel;
            this.reorderQty = reorderQty;
            this.descripcion = descripcion;
        }
    }
}