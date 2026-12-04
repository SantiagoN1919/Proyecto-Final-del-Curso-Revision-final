package vista;

import config.ConexionDB;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class PanelClientes extends JPanel {

    private final JTextField txtId = new JTextField();
    private final JTextField txtNombre = new JTextField();
    private final JTextField txtApellidoP = new JTextField();
    private final JTextField txtApellidoM = new JTextField();
    private final JTextField txtDireccion = new JTextField();
    private final JTextField txtTelefono = new JTextField();

    private final DefaultTableModel modeloTabla;
    private final JTable tablaClientes;

    public PanelClientes() {
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        txtId.setEditable(false);

        // Formulario superior
        JPanel panelFormulario = new JPanel(new GridLayout(3, 4, 10, 10));
        panelFormulario.setBorder(BorderFactory.createTitledBorder("Datos del Cliente"));

        panelFormulario.add(new JLabel("ID:"));
        panelFormulario.add(txtId);
        panelFormulario.add(new JLabel("Nombre(s) *:"));
        panelFormulario.add(txtNombre);

        panelFormulario.add(new JLabel("Apellido Paterno *:"));
        panelFormulario.add(txtApellidoP);
        panelFormulario.add(new JLabel("Apellido Materno:"));
        panelFormulario.add(txtApellidoM);

        panelFormulario.add(new JLabel("Dirección:"));
        panelFormulario.add(txtDireccion);
        panelFormulario.add(new JLabel("Teléfono:"));
        panelFormulario.add(txtTelefono);

        // Botonera CRUD
        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 5));
        JButton btnGuardar = new JButton("Guardar");
        JButton btnActualizar = new JButton("Actualizar");
        JButton btnEliminar = new JButton("Eliminar");
        JButton btnLimpiar = new JButton("Limpiar");
        JButton btnRefrescar = new JButton("Refrescar");

        btnGuardar.addActionListener(e -> guardarCliente());
        btnActualizar.addActionListener(e -> actualizarCliente());
        btnEliminar.addActionListener(e -> eliminarCliente());
        btnLimpiar.addActionListener(e -> limpiarCampos());
        btnRefrescar.addActionListener(e -> cargarClientes());

        panelBotones.add(btnGuardar);
        panelBotones.add(btnActualizar);
        panelBotones.add(btnEliminar);
        panelBotones.add(btnLimpiar);
        panelBotones.add(btnRefrescar);

        JPanel panelNorte = new JPanel(new BorderLayout(5, 5));
        panelNorte.add(panelFormulario, BorderLayout.CENTER);
        panelNorte.add(panelBotones, BorderLayout.SOUTH);
        add(panelNorte, BorderLayout.NORTH);

        // Tabla inferior
        modeloTabla = new DefaultTableModel(
                new String[]{"ID", "Nombre", "Apellido P.", "Apellido M.", "Dirección", "Teléfono"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tablaClientes = new JTable(modeloTabla);
        tablaClientes.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaClientes.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                cargarFilaSeleccionada();
            }
        });

        add(new JScrollPane(tablaClientes), BorderLayout.CENTER);
    }

    private void cargarClientes() {
        modeloTabla.setRowCount(0);
        String sql = "SELECT customer_id, nombre, apellido_p, apellido_m, direccion, numero_telefono " +
                "FROM customers ORDER BY customer_id ASC";
        try (Connection conn = ConexionDB.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                modeloTabla.addRow(new Object[]{
                        rs.getInt("customer_id"),
                        rs.getString("nombre"),
                        rs.getString("apellido_p"),
                        rs.getString("apellido_m"),
                        rs.getString("direccion"),
                        rs.getString("numero_telefono")
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error al cargar clientes:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void guardarCliente() {
        if (txtNombre.getText().trim().isEmpty() || txtApellidoP.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nombre y Apellido Paterno son obligatorios.");
            return;
        }

        String sql = "INSERT INTO customers (nombre, apellido_p, apellido_m, direccion, numero_telefono) " +
                "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = ConexionDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, txtNombre.getText().trim());
            ps.setString(2, txtApellidoP.getText().trim());
            ps.setString(3, nullSiVacio(txtApellidoM.getText()));
            ps.setString(4, nullSiVacio(txtDireccion.getText()));
            ps.setString(5, nullSiVacio(txtTelefono.getText()));
            ps.executeUpdate();

            JOptionPane.showMessageDialog(this, "Cliente guardado correctamente.");
            limpiarCampos();
            cargarClientes();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error al guardar cliente:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void actualizarCliente() {
        if (txtId.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Selecciona un cliente de la tabla para actualizar.");
            return;
        }

        String sql = "UPDATE customers SET nombre = ?, apellido_p = ?, apellido_m = ?, " +
                "direccion = ?, numero_telefono = ? WHERE customer_id = ?";
        try (Connection conn = ConexionDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, txtNombre.getText().trim());
            ps.setString(2, txtApellidoP.getText().trim());
            ps.setString(3, nullSiVacio(txtApellidoM.getText()));
            ps.setString(4, nullSiVacio(txtDireccion.getText()));
            ps.setString(5, nullSiVacio(txtTelefono.getText()));
            ps.setInt(6, Integer.parseInt(txtId.getText().trim()));
            ps.executeUpdate();

            JOptionPane.showMessageDialog(this, "Cliente actualizado.");
            limpiarCampos();
            cargarClientes();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error al actualizar cliente:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void eliminarCliente() {
        if (txtId.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Selecciona un cliente de la tabla para eliminar.");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "¿Seguro que deseas eliminar este cliente?", "Confirmar", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        String sql = "DELETE FROM customers WHERE customer_id = ?";
        try (Connection conn = ConexionDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, Integer.parseInt(txtId.getText().trim()));
            ps.executeUpdate();

            JOptionPane.showMessageDialog(this, "Cliente eliminado.");
            limpiarCampos();
            cargarClientes();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "No se pudo eliminar (puede tener pedidos asociados):\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cargarFilaSeleccionada() {
        int fila = tablaClientes.getSelectedRow();
        if (fila >= 0) {
            txtId.setText(valorSeguro(modeloTabla.getValueAt(fila, 0)));
            txtNombre.setText(valorSeguro(modeloTabla.getValueAt(fila, 1)));
            txtApellidoP.setText(valorSeguro(modeloTabla.getValueAt(fila, 2)));
            txtApellidoM.setText(valorSeguro(modeloTabla.getValueAt(fila, 3)));
            txtDireccion.setText(valorSeguro(modeloTabla.getValueAt(fila, 4)));
            txtTelefono.setText(valorSeguro(modeloTabla.getValueAt(fila, 5)));
        }
    }

    private void limpiarCampos() {
        txtId.setText("");
        txtNombre.setText("");
        txtApellidoP.setText("");
        txtApellidoM.setText("");
        txtDireccion.setText("");
        txtTelefono.setText("");
        tablaClientes.clearSelection();
    }

    private String nullSiVacio(String s) {
        return (s == null || s.trim().isEmpty()) ? null : s.trim();
    }

    private String valorSeguro(Object o) {
        return o == null ? "" : o.toString();
    }
}