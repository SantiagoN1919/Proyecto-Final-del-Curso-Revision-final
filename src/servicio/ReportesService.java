package servicio;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import java.awt.Color;
import java.io.FileOutputStream;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;

public class ReportesService {

    public static final String SQL_INFORME_PEDIDOS =
            "SELECT o.order_id, " +
                    "c.nombre || ' ' || c.apellido_p || COALESCE(' ' || c.apellido_m, '') AS cliente, " +
                    "o.date_of_order, o.metodo_pago, o.estado_compra, o.fecha_entrega, " +
                    "COALESCE(SUM(pio.product_quantity * p.unit_price), 0) AS total_calculado " +
                    "FROM orders o " +
                    "JOIN customers c ON o.customer_id = c.customer_id " +
                    "LEFT JOIN products_in_the_order pio ON o.order_id = pio.order_id " +
                    "LEFT JOIN products p ON pio.product_id = p.product_id " +
                    "GROUP BY o.order_id, cliente, o.date_of_order, o.metodo_pago, o.estado_compra, o.fecha_entrega " +
                    "ORDER BY o.date_of_order DESC";

    public static final String SQL_INFORME_INVENTARIO =
            "SELECT d.date_of_inventory, p.product_id, p.product_name, " +
                    "pt.product_type_name AS categoria, d.level AS stock_actual, " +
                    "p.reorder_level, p.reorder_quantity, " +
                    "CASE WHEN d.level <= p.reorder_level THEN 'REORDENAR' ELSE 'OK' END AS estado_stock " +
                    "FROM daily_inventory_levels d " +
                    "JOIN products p ON d.product_id = p.product_id " +
                    "JOIN product_types pt ON p.product_type_code = pt.product_type_code " +
                    "ORDER BY d.date_of_inventory DESC, estado_stock DESC, p.product_name";

    public static final String SQL_INFORME_VENTAS_CATEGORIA =
            "SELECT pt.product_type_name AS categoria, " +
                    "COALESCE(SUM(pio.product_quantity), 0) AS unidades_vendidas, " +
                    "COALESCE(SUM(pio.product_quantity * p.unit_price), 0) AS ingresos_totales " +
                    "FROM product_types pt " +
                    "LEFT JOIN products p ON pt.product_type_code = p.product_type_code " +
                    "LEFT JOIN products_in_the_order pio ON p.product_id = pio.product_id " +
                    "GROUP BY pt.product_type_name " +
                    "ORDER BY ingresos_totales DESC";

    public void exportarConsultaAPDF(Connection conn, String tituloReporte, String sql, String rutaArchivo) throws Exception {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql);
             FileOutputStream fos = new FileOutputStream(rutaArchivo)) {

            ResultSetMetaData meta = rs.getMetaData();
            int columnas = meta.getColumnCount();

            Document doc = new Document(PageSize.LETTER.rotate());
            PdfWriter.getInstance(doc, fos);
            doc.open();

            Font fontTitulo = new Font(Font.HELVETICA, 15, Font.BOLD, new Color(27, 54, 93));
            Paragraph titulo = new Paragraph(tituloReporte + "\n\n", fontTitulo);
            titulo.setAlignment(Element.ALIGN_CENTER);
            doc.add(titulo);

            PdfPTable tabla = new PdfPTable(columnas);
            tabla.setWidthPercentage(100);

            Font fontHeader = new Font(Font.HELVETICA, 9, Font.BOLD, Color.WHITE);
            for (int i = 1; i <= columnas; i++) {
                PdfPCell cell = new PdfPCell(new Phrase(meta.getColumnLabel(i).toUpperCase(), fontHeader));
                cell.setBackgroundColor(new Color(27, 54, 93));
                cell.setPadding(6);
                tabla.addCell(cell);
            }

            Font fontFila = new Font(Font.HELVETICA, 8.5f, Font.NORMAL, Color.BLACK);
            while (rs.next()) {
                for (int i = 1; i <= columnas; i++) {
                    String val = rs.getString(i) != null ? rs.getString(i) : "—";
                    PdfPCell cell = new PdfPCell(new Phrase(val, fontFila));
                    cell.setPadding(5);
                    tabla.addCell(cell);
                }
            }

            doc.add(tabla);
            doc.close();
        }
    }
}