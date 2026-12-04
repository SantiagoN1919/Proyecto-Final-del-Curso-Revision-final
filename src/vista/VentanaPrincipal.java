package vista;

import config.ConexionDB;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;

public class VentanaPrincipal extends JFrame {

    private final JTabbedPane pestanas;

    public VentanaPrincipal() {
        setTitle("Sistema de Gestión de Inventario y Pedidos");
        setSize(1050, 680);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null); // Centra la ventana en pantalla

        // Barra superior informativa
        JPanel panelSuperior = new JPanel(new BorderLayout());
        panelSuperior.setBackground(new Color(27, 54, 93));
        panelSuperior.setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));

        JLabel lblTitulo = new JLabel("Sistema de Gestión de Inventario y Pedidos");
        lblTitulo.setForeground(Color.WHITE);
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 18));
        panelSuperior.add(lblTitulo, BorderLayout.WEST);

        add(panelSuperior, BorderLayout.NORTH);

        // Contenedor de pestañas para cada módulo del proyecto
        pestanas = new JTabbedPane();
        pestanas.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        pestanas.addTab("1. Categorías", new PanelCategorias());
        pestanas.addTab("2. Productos", new PanelProductos());
        pestanas.addTab("3. Clientes", new PanelClientes());
        pestanas.addTab("4. Inventario y Entradas", new PanelInventario());
        pestanas.addTab("5. Gestión de Pedidos", new PanelPedidos());
        pestanas.addTab("6. Informes PDF", new PanelInformes());

        add(pestanas, BorderLayout.CENTER);
    }

    private JPanel crearPanelPlaceholder(String texto) {
        JPanel panel = new JPanel(new GridBagLayout());
        JLabel lbl = new JLabel(texto);
        lbl.setFont(new Font("Segoe UI", Font.ITALIC, 15));
        lbl.setForeground(Color.DARK_GRAY);
        panel.add(lbl);
        return panel;
    }

    private static boolean pedirCredencialesYConectar() {
        JTextField txtUrl = new JTextField("jdbc:postgresql://localhost:5432/data_model_with-customers_and_orders", 32);
        JTextField txtUser = new JTextField(32); // Vacío a propósito
        JPasswordField txtPass = new JPasswordField(32);// Vacío a propósito

        JLabel lblNotaUrl = new JLabel("Cambia la última seccion de la URL por el nombre de tu base de datos.");
        lblNotaUrl.setFont(lblNotaUrl.getFont().deriveFont(Font.ITALIC, 11f));
        lblNotaUrl.setForeground(Color.GRAY);

        JPanel panel = new JPanel(new GridLayout(0, 1, 4, 4));
        panel.add(new JLabel("URL JDBC de PostgreSQL:"));
        panel.add(txtUrl);
        panel.add(lblNotaUrl);
        panel.add(new JLabel("Usuario:"));
        panel.add(txtUser);
        panel.add(new JLabel("Contraseña:"));
        panel.add(txtPass);

        while (true) {
            int opcion = JOptionPane.showConfirmDialog(
                    null,
                    panel,
                    "Conexión a Base de Datos PostgreSQL",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE
            );

            if (opcion != JOptionPane.OK_OPTION) {
                return false;
            }

            String url = txtUrl.getText().trim();
            String user = txtUser.getText().trim();
            String pass = new String(txtPass.getPassword());

            if (url.isEmpty() || user.isEmpty() || pass.isEmpty()) {
                JOptionPane.showMessageDialog(
                        null,
                        "Debes ingresar la URL, el usuario y la contraseña.",
                        "Datos incompletos",
                        JOptionPane.WARNING_MESSAGE
                );
                continue;
            }

            ConexionDB.configurar(url, user, pass);

            try {
                ConexionDB.probarConexion();
                return true;
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(
                        null,
                        "No se pudo conectar a PostgreSQL:\n" + ex.getMessage(),
                        "Error de conexión",
                        JOptionPane.ERROR_MESSAGE
                );
                txtPass.setText("");
            }
        }
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        if (!pedirCredencialesYConectar()) {
            System.exit(0);
        }

        SwingUtilities.invokeLater(() -> {
            new VentanaPrincipal().setVisible(true);
        });
    }
}