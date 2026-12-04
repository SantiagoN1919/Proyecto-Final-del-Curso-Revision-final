# Proyecto-Final-del-Curso-Revision-final

==============================================================
SISTEMA DE GESTION DE INVENTARIO Y PEDIDOS
==============================================================

Aplicacion de escritorio en Java + Swing respaldada por una base
de datos PostgreSQL (conexion por JDBC). Permite administrar
categorias jerarquicas, productos, clientes, inventario diario y
pedidos, detectar productos en punto de reorden y generar
informes en PDF.

  Materia:  Base de datos 1
  Carrera:  ISI
  Fecha:    02/12/2026

  Integrantes:
    - Santiago Nieblas Galindo
    - Carlos Alejandro Sarmiento Hinojo
    - Christian Jeshua Salinas Cervantes


--------------------------------------------------------------
1. ENTREGABLES
--------------------------------------------------------------

  E01  Documento de diseno de la BD
       -> DocumentoProyectoInventarioPedidos.pdf
  E02  Diagrama entidad-relacion (ERD)
       -> BASEDD-Pagina-1.drawio.pdf (PDF)
       -> BASEDDeditable.drawio.xml (editable)
  E03  Esquema relacional
       -> Seccion 1.3 del documento de diseno (E01)
  E04  Diccionario de datos
       -> Seccion 1.4 del documento de diseno (E01)
  E05  Script de creacion de la BD y sus tablas
       -> BaseTablas.sql
  E06  Script de insercion de datos de prueba
       -> insertar_datos.sql
  E07  Script de pruebas de restricciones de integridad
       -> Verificacion_y_pruebas.sql
  E08  Codigo fuente Java + Swing
       -> carpeta src/ y pom.xml
  E09  Documentacion tecnica
       -> este README
  E10  Evidencias de pruebas funcionales
       -> capturas de pantalla (Captura de pantalla ... .png) e
          imagenes (WhatsApp Image ... .jpeg)
  E11  Evidencias de los tres informes generados
       -> Informe_Pedidos_Clientes.pdf
       -> Informe_Inventario_Alertas.pdf
       -> Informe_Ventas_Categoria.pdf


--------------------------------------------------------------
2. ESTRUCTURA DEL REPOSITORIO
--------------------------------------------------------------

  .
  |-- README.md / README.txt
  |-- pom.xml
  |-- src/
  |   |-- config/    ConexionDB.java
  |   |-- servicio/  InventarioPedidosService.java,
  |   |              ReportesService.java
  |   `-- vista/     VentanaPrincipal.java, PanelCategorias.java,
  |                  PanelProductos.java, PanelClientes.java,
  |                  PanelInventario.java, PanelPedidos.java,
  |                  PanelInformes.java
  |-- BaseTablas.sql
  |-- insertar_datos.sql
  |-- Verificacion_y_pruebas.sql
  |-- DocumentoProyectoInventarioPedidos.pdf
  |-- BASEDD-Pagina-1.drawio.pdf
  |-- BASEDDeditable.drawio.xml
  |-- Informe_Pedidos_Clientes.pdf
  |-- Informe_Inventario_Alertas.pdf
  |-- Informe_Ventas_Categoria.pdf
  |-- Captura de pantalla ... .png
  `-- WhatsApp Image ... .jpeg


--------------------------------------------------------------
3. REQUISITOS
--------------------------------------------------------------

  - Java (JDK) 17 o superior
  - PostgreSQL 13 o superior (usa columnas GENERATED ALWAYS AS
    IDENTITY)
  - Maven 3.8 o superior (opcional si se usa un IDE)
  - IntelliJ IDEA (sugerido)

Dependencias (las descarga Maven, ver pom.xml):
  - org.postgresql:postgresql:42.7.4    (driver JDBC)
  - com.github.librepdf:openpdf:2.0.3   (generacion de PDF)


--------------------------------------------------------------
4. INSTALACION DE LA BASE DE DATOS
--------------------------------------------------------------

Ejecutar los scripts EN ORDEN con psql (el primero usa el comando
\c, que solo existe en psql):

  psql -U postgres -f BaseTablas.sql
  psql -U postgres -d data_model_with-customers_and_orders -f insertar_datos.sql
  psql -U postgres -d data_model_with-customers_and_orders -f Verificacion_y_pruebas.sql

  BaseTablas.sql
      Elimina (si existe) y crea la base de datos con
      codificacion UTF8, las 6 tablas, sus restricciones y los
      indices sobre las claves foraneas.

  insertar_datos.sql
      Inserta datos de muestra: 6 categorias (2 raiz y 4
      subcategorias), 10 productos, 6 clientes, 8 pedidos con 15
      partidas y 50 registros de inventario (5 dias x 10
      productos, del 24 al 28 de noviembre de 2026).

  Verificacion_y_pruebas.sql
      Parte A: consultas de verificacion (conteo por tabla,
      jerarquia de categorias, pedidos con totales, valores por
      defecto).
      Parte B: 11 sentencias que DEBEN FALLAR para demostrar que
      las restricciones funcionan.

NOTA: los errores de la Parte B son ESPERADOS: cada uno prueba una
restriccion distinta (llave foranea, CHECK, UNIQUE o llave
primaria compuesta).

Modelo de datos (6 tablas, con una relacion recursiva en
product_types para categorias y subcategorias):

  product_types           Categorias y subcategorias, con bandera
                          is_active.
                          PK product_type_code
                          FK parent_product_type_code -> product_types

  products                Catalogo con precio unitario, nivel de
                          reorden y cantidad de reorden.
                          PK product_id
                          FK product_type_code -> product_types

  customers               Clientes (nombre, apellidos, direccion,
                          telefono).
                          PK customer_id

  orders                  Encabezado del pedido: cliente, fecha,
                          metodo de pago, estado y fecha de entrega.
                          PK order_id
                          FK customer_id -> customers

  products_in_the_order   Detalle de cada pedido (producto y
                          cantidad).
                          PK order_item_id
                          FK order_id -> orders
                          FK product_id -> products

  daily_inventory_levels  Nivel de inventario por producto y por dia.
                          PK compuesta (date_of_inventory, product_id)
                          FK product_id -> products

Restricciones de integridad principales:

  ck_tipo_no_es_su_propio_padre   (product_types)
      Una categoria no puede ser su propio padre.
  ck_precio_positivo              (products)
      unit_price > 0.
  ck_reorder_level / ck_reorder_quantity   (products)
      reorder_level >= 0 y reorder_quantity > 0.
  ck_telefono_10_digitos          (customers)
      El telefono, si existe, tiene exactamente 10 digitos.
  ck_metodo_pago                  (orders)
      Solo Efectivo, Tarjeta o Transferencia.
  ck_estado_compra                (orders)
      Solo Pendiente, Pagado, Enviado, Entregado o Cancelado.
  ck_entrega_posterior_al_pedido  (orders)
      fecha_entrega no puede ser anterior a date_of_order.
  ck_cantidad_positiva            (products_in_the_order)
      product_quantity > 0.
  uq_producto_por_orden           (products_in_the_order)
      Un producto no se repite dentro del mismo pedido.
  ck_nivel_no_negativo            (daily_inventory_levels)
      level >= 0.

Las llaves foraneas usan ON DELETE RESTRICT (no se puede borrar un
cliente con pedidos, un producto referenciado ni una categoria con
productos o subcategorias), salvo el detalle del pedido y el
inventario diario, que se eliminan en cascada con su pedido o
producto.

El detalle completo de columnas y tipos de dato esta en el
diccionario de datos (seccion 1.4) del documento de diseno.


--------------------------------------------------------------
5. EJECUCION DE LA APLICACION
--------------------------------------------------------------

Con IntelliJ IDEA:
  1) Abrir la carpeta del repositorio como proyecto Maven.
  2) Esperar a que se descarguen las dependencias.
  3) Ejecutar la clase principal: vista.VentanaPrincipal

Con Maven (linea de comandos):
  mvn compile exec:java -Dexec.mainClass="vista.VentanaPrincipal"

Conexion a la base de datos:
  Al iniciar, la aplicacion muestra un cuadro de dialogo que pide:
    - URL JDBC de PostgreSQL. Viene precargada con:
        jdbc:postgresql://localhost:5432/data_model_with-customers_and_orders
      (cambiarla si la base de datos tiene otro nombre)
    - Usuario de PostgreSQL
    - Contrasena

  Las credenciales NO estan guardadas en el codigo: se piden cada
  vez que se abre la aplicacion. Si la conexion falla se muestra el
  error y se puede reintentar; si se cancela el dialogo, la
  aplicacion se cierra.


--------------------------------------------------------------
6. FUNCIONALIDADES
--------------------------------------------------------------

La ventana principal tiene seis pestanas:

  1. Categorias
     Alta, modificacion, baja y consulta de categorias y
     subcategorias. Valida que el nombre sea obligatorio y que una
     categoria no sea su propio padre.

  2. Productos
     Alta, modificacion, baja y consulta de productos. Valida
     precio mayor a 0, nivel de reorden mayor o igual a 0 y
     cantidad de reorden mayor a 0.

  3. Clientes
     Alta, modificacion, baja y consulta de clientes. Nombre y
     apellido paterno son obligatorios.

  4. Inventario y Entradas
     Registro de entrada de mercancia por fecha, consulta del
     inventario de una fecha y consulta de alertas de reorden.

  5. Gestion de Pedidos
     Captura de un pedido con carrito de productos, confirmacion,
     consulta de pedidos registrados y cancelacion.

  6. Informes PDF
     Generacion de tres informes en PDF.

Reglas de negocio:

  - Registrar pedido (transaccion): valida que haya al menos un
    producto, que cada producto exista y que su categoria este
    activa, bloquea el registro de inventario del dia
    (FOR UPDATE), verifica que haya stock suficiente, descuenta
    las unidades y guarda el detalle. Si cualquier paso falla se
    hace ROLLBACK completo y no queda ningun dato a medias.

  - Entrada de mercancia: suma la cantidad al nivel de inventario
    de la fecha indicada; si ese dia no tenia registro para el
    producto, lo crea.

  - Cancelar pedido: cambia el estado a "Cancelado" y reintegra al
    inventario del dia las unidades del pedido. No permite
    cancelar un pedido que ya esta cancelado.

  - Alertas de reorden: lista los productos con categoria activa
    cuyo nivel de inventario en la fecha consultada es menor o
    igual a su reorder_level, ordenados de menor a mayor stock.

Informes PDF:

  Pedidos por cliente (cada pedido con cliente, fechas, metodo de
  pago, estado y total calculado)
      -> Informe_Pedidos_Clientes.pdf

  Inventario diario y alertas de reorden (stock por fecha y
  producto, marcando REORDENAR u OK)
      -> Informe_Inventario_Alertas.pdf

  Ventas por categoria (unidades vendidas e ingresos totales)
      -> Informe_Ventas_Categoria.pdf

  Los PDF se guardan en el Escritorio (Desktop) del usuario y se
  abren automaticamente al generarse. Los ejemplos generados por
  el equipo estan en la raiz del repositorio (Informe_*.pdf).


--------------------------------------------------------------
7. ARQUITECTURA DEL CODIGO
--------------------------------------------------------------

  config    ConexionDB: guarda los datos de conexion en memoria y
            entrega conexiones JDBC.

  servicio  InventarioPedidosService: procesos transaccionales
            (registrar pedido, registrar entrega de mercancia,
            cancelar pedido y consultar alertas de reorden).
            ReportesService: ejecuta las consultas de los informes
            y las exporta a PDF.

  vista     Interfaz Swing: VentanaPrincipal (ventana, pestanas y
            dialogo de conexion) y un panel por modulo. Las
            consultas con datos del usuario usan
            PreparedStatement.


--------------------------------------------------------------
8. PRUEBAS
--------------------------------------------------------------

  - Integridad de la base de datos: Verificacion_y_pruebas.sql
    (Parte A de verificacion y Parte B de pruebas que deben
    fallar).
  - Pruebas funcionales de la aplicacion: capturas de pantalla e
    imagenes incluidas en el repositorio (E10).
  - Informes generados: Informe_Pedidos_Clientes.pdf,
    Informe_Inventario_Alertas.pdf e Informe_Ventas_Categoria.pdf
    (E11).
