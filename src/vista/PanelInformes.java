package vista;

import config.ConexionDB;
import servicio.ReportesService;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.sql.Connection;

public class PanelInformes extends JPanel {

    private final ReportesService reportesService = new ReportesService();
    private final JTextArea txtBitacora;

    public PanelInformes() {
        setLayout(new BorderLayout(15, 15));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel lblEncabezado = new JLabel("Generación de Informes en PDF");
        lblEncabezado.setFont(new Font("Segoe UI", Font.BOLD, 16));
        add(lblEncabezado, BorderLayout.NORTH);

        JPanel panelBotones = new JPanel(new GridLayout(3, 1, 12, 12));

        JButton btnInforme1 = crearBoton("1. Informe de Pedidos por Cliente (PDF)");
        JButton btnInforme2 = crearBoton("2. Informe de Inventario Diario y Alertas de Reorden (PDF)");
        JButton btnInforme3 = crearBoton("3. Informe de Ventas por Categoría (PDF)");

        btnInforme1.addActionListener(e -> generarReporte(
                "Informe de Pedidos por Cliente",
                ReportesService.SQL_INFORME_PEDIDOS,
                "Informe_Pedidos_Clientes.pdf"
        ));

        btnInforme2.addActionListener(e -> generarReporte(
                "Informe de Inventario Diario y Alertas de Reorden",
                ReportesService.SQL_INFORME_INVENTARIO,
                "Informe_Inventario_Alertas.pdf"
        ));

        btnInforme3.addActionListener(e -> generarReporte(
                "Informe de Ventas por Categoría",
                ReportesService.SQL_INFORME_VENTAS_CATEGORIA,
                "Informe_Ventas_Categoria.pdf"
        ));

        panelBotones.add(btnInforme1);
        panelBotones.add(btnInforme2);
        panelBotones.add(btnInforme3);

        add(panelBotones, BorderLayout.CENTER);

        txtBitacora = new JTextArea(6, 40);
        txtBitacora.setEditable(false);
        txtBitacora.setFont(new Font("Consolas", Font.PLAIN, 12));
        txtBitacora.setBorder(BorderFactory.createTitledBorder("Estado de exportación"));
        add(new JScrollPane(txtBitacora), BorderLayout.SOUTH);
    }

    private JButton crearBoton(String texto) {
        JButton btn = new JButton(texto);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setFocusPainted(false);
        return btn;
    }

    private void generarReporte(String titulo, String sql, String nombreArchivo) {
        File destino = new File(System.getProperty("user.home") + File.separator + "Desktop" + File.separator + nombreArchivo);
        try (Connection conn = ConexionDB.getConnection()) {
            reportesService.exportarConsultaAPDF(conn, titulo, sql, destino.getAbsolutePath());
            txtBitacora.append("OK -> Generado: " + destino.getAbsolutePath() + "\n");
            JOptionPane.showMessageDialog(this, "Reporte generado en:\n" + destino.getAbsolutePath());

            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(destino);
            }
        } catch (Exception ex) {
            txtBitacora.append("ERROR -> " + ex.getMessage() + "\n");
            JOptionPane.showMessageDialog(this, "No se pudo generar el PDF:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}