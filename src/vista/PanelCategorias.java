package vista;

import config.ConexionDB;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class PanelCategorias extends JPanel {

    private final JTextField txtCodigo = new JTextField();
    private final JTextField txtPadreCodigo = new JTextField();
    private final JTextField txtNombre = new JTextField();
    private final JTextField txtDescripcion = new JTextField();
    private final JCheckBox chkActiva = new JCheckBox("Categoría activa (is_active)", true);

    private final DefaultTableModel modeloTabla;
    private final JTable tablaCategorias;

    public PanelCategorias() {
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        txtCodigo.setEditable(false);

        JPanel panelFormulario = new JPanel(new GridLayout(3, 4, 10, 10));
        panelFormulario.setBorder(BorderFactory.createTitledBorder("Categorías y Subcategorías (product_types)"));

        panelFormulario.add(new JLabel("Código (ID):"));
        panelFormulario.add(txtCodigo);
        panelFormulario.add(new JLabel("ID Categoría Padre (vacío = raíz):"));
        panelFormulario.add(txtPadreCodigo);

        panelFormulario.add(new JLabel("Nombre *:"));
        panelFormulario.add(txtNombre);
        panelFormulario.add(new JLabel("Descripción:"));
        panelFormulario.add(txtDescripcion);

        panelFormulario.add(new JLabel("Estado:"));
        panelFormulario.add(chkActiva);
        panelFormulario.add(new JLabel(""));
        panelFormulario.add(new JLabel(""));

        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 5));
        JButton btnGuardar = new JButton("Guardar");
        JButton btnActualizar = new JButton("Actualizar");
        JButton btnEliminar = new JButton("Eliminar");
        JButton btnLimpiar = new JButton("Limpiar");
        JButton btnRefrescar = new JButton("Refrescar");

        btnGuardar.addActionListener(e -> guardarCategoria());
        btnActualizar.addActionListener(e -> actualizarCategoria());
        btnEliminar.addActionListener(e -> eliminarCategoria());
        btnLimpiar.addActionListener(e -> limpiarCampos());
        btnRefrescar.addActionListener(e -> cargarCategorias());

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
                new String[]{"Código", "Padre ID", "Nombre", "Descripción", "Activa"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tablaCategorias = new JTable(modeloTabla);
        tablaCategorias.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaCategorias.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                cargarFilaSeleccionada();
            }
        });

        add(new JScrollPane(tablaCategorias), BorderLayout.CENTER);
    }

    private void cargarCategorias() {
        modeloTabla.setRowCount(0);
        String sql = "SELECT product_type_code, parent_product_type_code, product_type_name, " +
                "product_type_description, is_active FROM product_types ORDER BY product_type_code ASC";
        try (Connection conn = ConexionDB.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                Object padre = rs.getObject("parent_product_type_code");
                modeloTabla.addRow(new Object[]{
                        rs.getInt("product_type_code"),
                        padre == null ? "" : padre.toString(),
                        rs.getString("product_type_name"),
                        rs.getString("product_type_description"),
                        rs.getBoolean("is_active") ? "Sí" : "No"
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error al cargar categorías:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void guardarCategoria() {
        if (txtNombre.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "El nombre de la categoría es obligatorio.");
            return;
        }

        Integer padreId = parsearEnteroOpcional(txtPadreCodigo.getText());
        if (txtPadreCodigo.getText().trim().length() > 0 && padreId == null) {
            JOptionPane.showMessageDialog(this, "El ID de categoría padre debe ser un número entero válido.");
            return;
        }

        String sql = "INSERT INTO product_types (parent_product_type_code, product_type_name, " +
                "product_type_description, is_active) VALUES (?, ?, ?, ?)";
        try (Connection conn = ConexionDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            if (padreId == null) {
                ps.setNull(1, Types.INTEGER);
            } else {
                ps.setInt(1, padreId);
            }
            ps.setString(2, txtNombre.getText().trim());
            ps.setString(3, nullSiVacio(txtDescripcion.getText()));
            ps.setBoolean(4, chkActiva.isSelected());
            ps.executeUpdate();

            JOptionPane.showMessageDialog(this, "Categoría guardada correctamente.");
            limpiarCampos();
            cargarCategorias();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error al guardar categoría:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void actualizarCategoria() {
        if (txtCodigo.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Selecciona una categoría de la tabla para actualizar.");
            return;
        }

        int codigo = Integer.parseInt(txtCodigo.getText().trim());
        Integer padreId = parsearEnteroOpcional(txtPadreCodigo.getText());
        if (txtPadreCodigo.getText().trim().length() > 0 && padreId == null) {
            JOptionPane.showMessageDialog(this, "El ID de categoría padre debe ser un número entero válido.");
            return;
        }
        if (padreId != null && padreId == codigo) {
            JOptionPane.showMessageDialog(this, "Una categoría no puede ser su propio padre.");
            return;
        }

        String sql = "UPDATE product_types SET parent_product_type_code = ?, product_type_name = ?, " +
                "product_type_description = ?, is_active = ? WHERE product_type_code = ?";
        try (Connection conn = ConexionDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            if (padreId == null) {
                ps.setNull(1, Types.INTEGER);
            } else {
                ps.setInt(1, padreId);
            }
            ps.setString(2, txtNombre.getText().trim());
            ps.setString(3, nullSiVacio(txtDescripcion.getText()));
            ps.setBoolean(4, chkActiva.isSelected());
            ps.setInt(5, codigo);
            ps.executeUpdate();

            JOptionPane.showMessageDialog(this, "Categoría actualizada.");
            limpiarCampos();
            cargarCategorias();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error al actualizar categoría:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void eliminarCategoria() {
        if (txtCodigo.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Selecciona una categoría de la tabla para eliminar.");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "¿Seguro que deseas eliminar esta categoría?", "Confirmar", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        String sql = "DELETE FROM product_types WHERE product_type_code = ?";
        try (Connection conn = ConexionDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, Integer.parseInt(txtCodigo.getText().trim()));
            ps.executeUpdate();

            JOptionPane.showMessageDialog(this, "Categoría eliminada.");
            limpiarCampos();
            cargarCategorias();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "No se pudo eliminar (puede tener subcategorías o productos ligados):\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cargarFilaSeleccionada() {
        int fila = tablaCategorias.getSelectedRow();
        if (fila >= 0) {
            txtCodigo.setText(valorSeguro(modeloTabla.getValueAt(fila, 0)));
            txtPadreCodigo.setText(valorSeguro(modeloTabla.getValueAt(fila, 1)));
            txtNombre.setText(valorSeguro(modeloTabla.getValueAt(fila, 2)));
            txtDescripcion.setText(valorSeguro(modeloTabla.getValueAt(fila, 3)));
            chkActiva.setSelected("Sí".equalsIgnoreCase(valorSeguro(modeloTabla.getValueAt(fila, 4))));
        }
    }

    private void limpiarCampos() {
        txtCodigo.setText("");
        txtPadreCodigo.setText("");
        txtNombre.setText("");
        txtDescripcion.setText("");
        chkActiva.setSelected(true);
        tablaCategorias.clearSelection();
    }

    private Integer parsearEnteroOpcional(String s) {
        if (s == null || s.trim().isEmpty()) return null;
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private String nullSiVacio(String s) {
        return (s == null || s.trim().isEmpty()) ? null : s.trim();
    }

    private String valorSeguro(Object o) {
        return o == null ? "" : o.toString();
    }
}