package consultasVentas;

import caja.CajaService;
import caja.MovimientoCajaDto;
import caja.TipoMovimiento;
import com.formdev.flatlaf.FlatClientProperties;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Autowired;

@org.springframework.stereotype.Component
public class ConsultasVentasInterfice extends JPanel {

    private JTabbedPane tabbedPane;
    private JTable tablaVentas;
    private DefaultTableModel modeloVentas;
    private JTextField txtBuscadorVentas;

    // Componentes de Fecha Interactivos
    private JButton btnSelectorFecha;
    private LocalDate fechaInicioFiltro = null;
    private LocalDate fechaFinFiltro = null;

    // Variables de Estado de Filtros Avanzados (Píldoras)
    private String filtroEstado = "Todos";
    private String filtroCredito = "Todos";
    private String filtroMoneda = "Todos";
    private String filtroFormaPago = "Todos";

    private JLabel lblTotalVentasMonto;
    private JLabel lblCantidadRegistrosVentas;

    private JTable tablaAbonos;
    private DefaultTableModel modeloAbonos;
    private JTextField txtBuscadorAbonos;
    private JLabel lblTotalAbonosMonto;

    private LocalDate tempFechaInicio = LocalDate.now().minusDays(7);
    private LocalDate tempFechaFin = LocalDate.now();
    // Variables de control de filtros para Abonos
    private JButton btnSelectorFechaAbonos;
    private java.time.LocalDate fechaInicioFiltroAbonos = null;
    private java.time.LocalDate fechaFinFiltroAbonos = null;
    private String filtroEstadoAbonos = "Todos";

    private static final int TAMANO_LOTE = 300;

    private int offsetVentas = 0;
    private boolean cargandoVentas = false;
    private boolean hayMasVentas = true;
    private String ultimoFiltroVentas = "";

    private int offsetAbonos = 0;
    private boolean cargandoAbonos = false;
    private boolean hayMasAbonos = true;
    private String ultimoFiltroAbonos = "";

    @Autowired
    private DataSource dataSource;

    public ConsultasVentasInterfice() {
        Color bgSuave = new Color(244, 246, 248);
        Color headerBg = new Color(235, 239, 243);
        Color headerBorde = new Color(208, 215, 222);
        Color textoOscuro = new Color(31, 41, 55);
        Color acentoTab = new Color(55, 65, 81);

        setLayout(new BorderLayout());
        setBackground(bgSuave);

        // --- CABECERA PRINCIPAL (TEMA SUAVE) ---
        JPanel panelCabecera = new JPanel(new BorderLayout());
        panelCabecera.setBackground(headerBg);
        panelCabecera.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, headerBorde),
                new EmptyBorder(12, 25, 12, 25)
        ));

        JLabel lblTitulo = new JLabel("Ventas");
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 20));
        lblTitulo.setForeground(textoOscuro);
        panelCabecera.add(lblTitulo, BorderLayout.WEST);

        JPanel panelHeaderRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        panelHeaderRight.setOpaque(false);
        panelCabecera.add(panelHeaderRight, BorderLayout.EAST);

        // --- PESTAÑAS (ACENTO LOCAL) ---
        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Segoe UI", Font.BOLD, 14));
        tabbedPane.setBackground(bgSuave);
        tabbedPane.setForeground(textoOscuro);
        tabbedPane.setBorder(BorderFactory.createEmptyBorder());
        tabbedPane.putClientProperty("JTabbedPane.tabType", "underlined");
        tabbedPane.putClientProperty("JTabbedPane.underlineColor", acentoTab);
        tabbedPane.putClientProperty("JTabbedPane.selectedForeground", textoOscuro);
        tabbedPane.addTab("  Consulta de Ventas  ", crearPanelVentas());
        tabbedPane.addTab("  Consulta de Abonos  ", crearPanelAbonos());

        add(panelCabecera, BorderLayout.NORTH);
        add(tabbedPane, BorderLayout.CENTER);
    }

    @jakarta.annotation.PostConstruct
    public void init() {
        dispararFiltroVentas();
        cargarAbonosBD("");
    }

    private JPanel crearPanelVentas() {
        Color bgSuave = new Color(244, 246, 248);

        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBackground(bgSuave);
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        // --- BARRA DE FILTROS SUPERIOR OPTIMIZADA ---
        JPanel panelFiltros = new JPanel(new BorderLayout(15, 0));
        panelFiltros.setBackground(Color.WHITE);
        panelFiltros.putClientProperty(FlatClientProperties.STYLE, "arc:12; border:10,15,10,15,#E5E9F0,1,12");

        // Contenedor Izquierdo: Botón filtros y Botón Actualizar integrados
        JPanel panelIzqAcciones = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        panelIzqAcciones.setOpaque(false);

        JButton btnFiltroMultiple = new JButton("Filtros");
        btnFiltroMultiple.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnFiltroMultiple.setToolTipText("Filtros avanzados");
        btnFiltroMultiple.putClientProperty(FlatClientProperties.STYLE, "arc:8; background:#F1F5F9; foreground:#334155; borderWidth:0; margin:4,10,4,10");
        btnFiltroMultiple.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnFiltroMultiple.addActionListener(e -> mostrarDialogoFiltrosSicar((JFrame) SwingUtilities.getWindowAncestor(panel)));

        // Icono vectorial personalizado de recarga (Flecha circular moderna)
        Icon iconoRecargar = new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(71, 85, 105));
                g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

                g2.drawArc(x + 2, y + 2, 12, 12, 45, 270);

                Path2D arrow = new Path2D.Float();
                arrow.moveTo(x + 11, y + 1);
                arrow.lineTo(x + 15, y + 3);
                arrow.lineTo(x + 12, y + 7);
                g2.draw(arrow);

                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return 16;
            }

            @Override
            public int getIconHeight() {
                return 16;
            }
        };

        JButton btnActualizarVentas = new JButton(iconoRecargar);
        btnActualizarVentas.setToolTipText("Actualizar ventas");
        btnActualizarVentas.putClientProperty(FlatClientProperties.STYLE, "arc:8; borderWidth:0; background:#E2E8F0; margin:6,8,6,8");
        btnActualizarVentas.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnActualizarVentas.addActionListener(e -> dispararFiltroVentas());

        panelIzqAcciones.add(btnFiltroMultiple);
        panelIzqAcciones.add(btnActualizarVentas);

        // Contenedor Central: Buscador LARGO y expansible
        txtBuscadorVentas = new JTextField();
        txtBuscadorVentas.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Buscar por Folio o Cliente...");
        txtBuscadorVentas.putClientProperty(FlatClientProperties.STYLE, "arc:8; margin:4,10,4,10");
        txtBuscadorVentas.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtBuscadorVentas.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyReleased(java.awt.event.KeyEvent e) {
                dispararFiltroVentas();
            }
        });

        JPanel panelPildorasActivas = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        panelPildorasActivas.setOpaque(false);
        panelFiltros.putClientProperty("panelPildorasActivas", panelPildorasActivas);

        JPanel panelBuscadorYPildoras = new JPanel(new BorderLayout(10, 0));
        panelBuscadorYPildoras.setOpaque(false);
        panelBuscadorYPildoras.add(txtBuscadorVentas, BorderLayout.CENTER);
        panelBuscadorYPildoras.add(panelPildorasActivas, BorderLayout.EAST);

        JPanel panelWestUnificado = new JPanel(new BorderLayout(10, 0));
        panelWestUnificado.setOpaque(false);
        panelWestUnificado.add(panelIzqAcciones, BorderLayout.WEST);
        panelWestUnificado.add(panelBuscadorYPildoras, BorderLayout.CENTER);

        JPanel panelDer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        panelDer.setOpaque(false);

        // Botón selector de fechas con Rango (Inicio y Fin) conectado al Calendario Híbrido
        btnSelectorFecha = new JButton("<html><center><font color='#94A3B8' size='2'>Período de consulta</font><br><b>Todo el Historial</b></center></html>");
        btnSelectorFecha.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnSelectorFecha.setHorizontalAlignment(SwingConstants.LEFT);
        btnSelectorFecha.putClientProperty(FlatClientProperties.STYLE, "arc:8; background:#F8FAFC; borderWidth:1; borderColor:#CBD5E1; margin:2,10,2,10");
        btnSelectorFecha.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnSelectorFecha.addActionListener(e -> mostrarSelectorRangoFechasHibrido((JFrame) SwingUtilities.getWindowAncestor(panel)));

        panelDer.add(btnSelectorFecha);

        panelFiltros.add(panelWestUnificado, BorderLayout.CENTER);
        panelFiltros.add(panelDer, BorderLayout.EAST);

        // --- TABLA DE VENTAS ---
        String[] columnas = {"Serie-Folio", "Tipo Pago", "Cliente", "Comentarios", "Total"};
        modeloVentas = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tablaVentas = new JTable(modeloVentas);
        tablaVentas.setRowHeight(52);
        tablaVentas.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tablaVentas.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        tablaVentas.getTableHeader().setForeground(new Color(100, 116, 139));
        tablaVentas.getTableHeader().setPreferredSize(new Dimension(0, 38));
        tablaVentas.setSelectionBackground(new Color(238, 242, 255));
        tablaVentas.setSelectionForeground(new Color(30, 41, 59));
        tablaVentas.setShowVerticalLines(false);
        tablaVentas.setGridColor(new Color(241, 245, 249));

        // Renderizador Columna 0 (Folio, Fecha, Estatus)
        tablaVentas.getColumnModel().getColumn(0).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                if (value instanceof Object[]) {
                    Object[] datos = (Object[]) value;
                    String folio = datos[0] != null ? datos[0].toString() : "";
                    String fecha = datos[1] != null ? datos[1].toString() : "";
                    String status = datos.length > 2 && datos[2] != null ? datos[2].toString() : "ACTIVO";

                    boolean cancelado = "CANCELADO".equalsIgnoreCase(status) || "CANCELADA".equalsIgnoreCase(status);
                    String colorStatus = cancelado ? "#DC2626" : "#16A34A";

                    setText("<html><b>" + folio + "</b><br>"
                            + "<font color='#94A3B8' size='2'>" + fecha + " &nbsp;|&nbsp; </font>"
                            + "<font color='" + colorStatus + "' size='2'><b>[" + status + "]</b></font>"
                            + "</html>");
                } else {
                    setText(value != null ? value.toString() : "");
                }

                setHorizontalAlignment(JLabel.LEFT);
                setBorder(new EmptyBorder(0, 10, 0, 0));

                if (isSelected) {
                    setBackground(table.getSelectionBackground());
                    setForeground(table.getSelectionForeground());
                } else {
                    setBackground(Color.WHITE);
                    setForeground(new Color(15, 23, 42));
                }
                return this;
            }
        });

        // Renderizador Columna 4 (Total con negativo en rojo para canceladas)
        tablaVentas.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Object valCol0 = table.getValueAt(row, 0);
                boolean cancelado = false;

                if (valCol0 instanceof Object[]) {
                    Object[] datos = (Object[]) valCol0;
                    if (datos.length > 2 && datos[2] != null) {
                        String status = datos[2].toString();
                        cancelado = "CANCELADO".equalsIgnoreCase(status) || "CANCELADA".equalsIgnoreCase(status);
                    }
                }

                String montoStr = value != null ? value.toString().replace("$", "").replace("-", "").trim() : "0.00";

                if (cancelado) {
                    setText("-$" + montoStr);
                    setForeground(new Color(220, 38, 38));
                } else {
                    setText("$" + montoStr);
                    setForeground(isSelected ? table.getSelectionForeground() : new Color(15, 23, 42));
                }

                setHorizontalAlignment(JLabel.RIGHT);
                setBorder(new EmptyBorder(0, 0, 0, 15));

                if (isSelected) {
                    setBackground(table.getSelectionBackground());
                } else {
                    setBackground(Color.WHITE);
                }
                return this;
            }
        });

        // Evento de doble clic para ver detalle de venta
        tablaVentas.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int row = tablaVentas.rowAtPoint(e.getPoint());
                    int fila = tablaVentas.convertRowIndexToModel(row);
                    if (fila != -1) {
                        Long ventaId = (Long) tablaVentas.getClientProperty("id_venta_" + fila);
                        if (ventaId == null) {
                            ventaId = (Long) tablaVentas.getClientProperty("id_venta_" + row);
                        }

                        Object valFolio = modeloVentas.getValueAt(fila, 0);
                        String folioStr = valFolio instanceof Object[] ? ((Object[]) valFolio)[0].toString() : valFolio.toString();
                        String cliente = modeloVentas.getValueAt(fila, 2).toString();
                        String total = modeloVentas.getValueAt(fila, 4).toString();

                        mostrarDetalleVenta((JFrame) SwingUtilities.getWindowAncestor(panel), ventaId, folioStr, cliente, total);
                    }
                }
            }
        });

        JScrollPane scrollTabla = new JScrollPane(tablaVentas);
        scrollTabla.setBorder(BorderFactory.createLineBorder(new Color(226, 232, 240)));
        scrollTabla.getViewport().setBackground(Color.WHITE);

        // --- BARRA INFERIOR DE TOTALES ---
        JPanel panelInferior = new JPanel(new FlowLayout(FlowLayout.RIGHT, 20, 10));
        panelInferior.setBackground(Color.WHITE);
        panelInferior.putClientProperty(FlatClientProperties.STYLE, "arc:12; border:10,15,10,15,#E5E9F0,1,12");

        lblCantidadRegistrosVentas = new JLabel("Registros encontrados: 0");
        lblCantidadRegistrosVentas.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblCantidadRegistrosVentas.setForeground(new Color(100, 116, 139));

        lblTotalVentasMonto = new JLabel("Monto Total Filtrado: $0.00");
        lblTotalVentasMonto.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblTotalVentasMonto.setForeground(new Color(16, 185, 129));

        panelInferior.add(lblCantidadRegistrosVentas);
        panelInferior.add(new JLabel(" | "));
        panelInferior.add(lblTotalVentasMonto);

        panel.add(panelFiltros, BorderLayout.NORTH);
        panel.add(scrollTabla, BorderLayout.CENTER);
        panel.add(panelInferior, BorderLayout.SOUTH);

        actualizarPildorasFiltrosActivos(panelPildorasActivas);

        return panel;
    }

    private void mostrarSelectorRangoFechasHibrido(JFrame parent) {
        JDialog dialog = new JDialog(parent, "Seleccionar Rango de Período", true);
        dialog.setSize(680, 440);
        dialog.setLocationRelativeTo(parent);
        dialog.setLayout(new BorderLayout());
        dialog.getRootPane().putClientProperty(FlatClientProperties.STYLE, "border:1,1,1,1,#CBD5E1,16,16");

        // Cabecera superior suave (armoniza con la barra principal)
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(235, 239, 243));
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(208, 215, 222)),
                BorderFactory.createEmptyBorder(14, 20, 14, 20)
        ));
        JLabel title = new JLabel("📅 Seleccionar Rango de Fechas para Consulta");
        title.setFont(new Font("Segoe UI", Font.BOLD, 15));
        title.setForeground(new Color(31, 41, 55));
        header.add(title, BorderLayout.WEST);
        dialog.add(header, BorderLayout.NORTH);

        // Panel central que contiene los dos calendarios híbridos (Inicio y Fin)
        JPanel bodyCalendarios = new JPanel(new GridLayout(1, 2, 15, 0));
        bodyCalendarios.setBackground(new Color(248, 250, 252));
        bodyCalendarios.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        final LocalDate[] tempInicio = {fechaInicioFiltro != null ? fechaInicioFiltro : LocalDate.now().minusDays(30)};
        final LocalDate[] tempFin = {fechaFinFiltro != null ? fechaFinFiltro : LocalDate.now()};

        JPanel cardInicio = construirPanelCalendarioHibrido("Fecha de Inicio", tempInicio[0], fecha -> tempInicio[0] = fecha);
        JPanel cardFin = construirPanelCalendarioHibrido("Fecha de Fin", tempFin[0], fecha -> tempFin[0] = fecha);

        bodyCalendarios.add(cardInicio);
        bodyCalendarios.add(cardFin);
        dialog.add(bodyCalendarios, BorderLayout.CENTER);

        // Barra inferior de acciones
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 14));
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(226, 232, 240)));

        JButton btnLimpiar = new JButton("Ver Todo el Historial");
        btnLimpiar.putClientProperty(FlatClientProperties.STYLE, "arc:10; background:#E2E8F0; foreground:#334155; borderWidth:0; margin:6,14,6,14");
        btnLimpiar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnLimpiar.addActionListener(e -> {
            fechaInicioFiltro = null;
            fechaFinFiltro = null;
            btnSelectorFecha.setText("<html><center><font color='#94A3B8' size='2'>Período de consulta</font><br><b>Todo el Historial</b></center></html>");
            dialog.dispose();
            dispararFiltroVentas();
        });

        JButton btnAplicar = new JButton("Aplicar Filtro");
        btnAplicar.putClientProperty(FlatClientProperties.STYLE, "arc:10; background:#475569; foreground:#FFFFFF; borderWidth:0; margin:6,16,6,16");
        btnAplicar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnAplicar.addActionListener(e -> {
            if (tempInicio[0].isAfter(tempFin[0])) {
                JOptionPane.showMessageDialog(dialog, "La fecha de inicio no puede ser posterior a la fecha fin.", "Rango inválido", JOptionPane.WARNING_MESSAGE);
                return;
            }

            fechaInicioFiltro = tempInicio[0];
            fechaFinFiltro = tempFin[0];

            btnSelectorFecha.setText("<html><center><font color='#94A3B8' size='2'>Del " + fechaInicioFiltro + " al</font><br><b>" + fechaFinFiltro + "</b></center></html>");
            dialog.dispose();
            dispararFiltroVentas();
        });

        footer.add(btnLimpiar);
        footer.add(btnAplicar);
        dialog.add(footer, BorderLayout.SOUTH);

        dialog.setVisible(true);
    }

    private JPanel crearPanelAbonos() {
        Color bgSuave = new Color(244, 246, 248);

        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBackground(bgSuave);
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        // --- PANEL SUPERIOR ---
        JPanel panelFiltros = new JPanel(new BorderLayout(12, 0));
        panelFiltros.setBackground(Color.WHITE);
        panelFiltros.putClientProperty(FlatClientProperties.STYLE, "arc:12; border:10,12,10,12,#E5E9F0,1,12");

        // Panel izquierdo: Botón Filtros, Botón Recargar y Buscador expandible
        JPanel panelIzquierdaFiltros = new JPanel(new BorderLayout(10, 0));
        panelIzquierdaFiltros.setOpaque(false);

        JButton btnFiltrosAbonos = new JButton("Filtros");
        btnFiltrosAbonos.putClientProperty(FlatClientProperties.STYLE, "arc:8; borderWidth:1; borderColor:#CBD5E1; background:#F8FAFC; font:bold 12; foreground:#334155; margin:4,12,4,12");
        btnFiltrosAbonos.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnFiltrosAbonos.addActionListener(e -> abrirModalFiltrosAbonos());

        // Icono vectorial personalizado de recarga (Flecha circular moderna)
        Icon iconoRecargarAbonos = new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(71, 85, 105));
                g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

                g2.drawArc(x + 2, y + 2, 12, 12, 45, 270);

                Path2D arrow = new Path2D.Float();
                arrow.moveTo(x + 11, y + 1);
                arrow.lineTo(x + 15, y + 3);
                arrow.lineTo(x + 12, y + 7);
                g2.draw(arrow);

                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return 16;
            }

            @Override
            public int getIconHeight() {
                return 16;
            }
        };

        JButton btnActualizarAbonos = new JButton(iconoRecargarAbonos);
        btnActualizarAbonos.setToolTipText("Actualizar abonos");
        btnActualizarAbonos.putClientProperty(FlatClientProperties.STYLE, "arc:8; borderWidth:1; borderColor:#CBD5E1; background:#F8FAFC; margin:4,8,4,8");
        btnActualizarAbonos.setCursor(new Cursor(Cursor.HAND_CURSOR));

        // Refresca conservando el texto de búsqueda y el rango de fechas actual
        btnActualizarAbonos.addActionListener(e -> {
            cargarAbonosBD(txtBuscadorAbonos.getText().trim());
        });

        JPanel panelBotonesAccion = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        panelBotonesAccion.setOpaque(false);
        panelBotonesAccion.add(btnFiltrosAbonos);
        panelBotonesAccion.add(btnActualizarAbonos);

        // Buscador central
        txtBuscadorAbonos = new JTextField();
        txtBuscadorAbonos.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Buscar por Folio o Cliente...");
        txtBuscadorAbonos.putClientProperty(FlatClientProperties.STYLE, "arc:8; margin:4,10,4,10");
        txtBuscadorAbonos.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtBuscadorAbonos.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyReleased(java.awt.event.KeyEvent e) {
                cargarAbonosBD(txtBuscadorAbonos.getText().trim());
            }
        });

        panelIzquierdaFiltros.add(panelBotonesAccion, BorderLayout.WEST);
        panelIzquierdaFiltros.add(txtBuscadorAbonos, BorderLayout.CENTER);
        panelFiltros.add(panelIzquierdaFiltros, BorderLayout.CENTER);

        // --- PANEL DERECHO (Selector de Fechas con el Calendario Híbrido) ---
        JPanel panelDerechaFiltros = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        panelDerechaFiltros.setOpaque(false);

        btnSelectorFechaAbonos = new JButton("<html><center><font color='#94A3B8' size='2'>Fecha de creación</font><br><b>Todo el Historial</b></center></html>");
        btnSelectorFechaAbonos.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        btnSelectorFechaAbonos.putClientProperty(FlatClientProperties.STYLE, "arc:8; borderWidth:1; borderColor:#CBD5E1; background:#FFFFFF; margin:2,10,2,10");
        btnSelectorFechaAbonos.setCursor(new Cursor(Cursor.HAND_CURSOR));

        // Conectado al diálogo que utiliza el calendario híbrido de inicio y fin
        btnSelectorFechaAbonos.addActionListener(e -> mostrarSelectorCalendarioAbonos((JFrame) SwingUtilities.getWindowAncestor(panel)));

        panelDerechaFiltros.add(btnSelectorFechaAbonos);
        panelFiltros.add(panelDerechaFiltros, BorderLayout.EAST);

        // --- TABLA DE ABONOS ---
        String[] columnasAbonos = {"ID Abono", "Fecha / Hora", "Cliente", "Ref. Venta ID", "Estatus", "Monto Abonado"};
        modeloAbonos = new DefaultTableModel(columnasAbonos, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tablaAbonos = new JTable(modeloAbonos);
        tablaAbonos.setRowHeight(40);
        tablaAbonos.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tablaAbonos.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        tablaAbonos.getTableHeader().setForeground(new Color(100, 116, 139));
        tablaAbonos.setSelectionBackground(new Color(238, 242, 255));

        // Renderizador Columna 4 (Estatus con color verde o rojo)
        tablaAbonos.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                String status = value != null ? value.toString() : "ACTIVO";
                boolean cancelado = "CANCELADO".equalsIgnoreCase(status) || "CANCELADA".equalsIgnoreCase(status);
                String colorStatus = cancelado ? "#DC2626" : "#16A34A";

                setText("<html><font color='" + colorStatus + "'><b>[" + status + "]</b></font></html>");
                setHorizontalAlignment(JLabel.LEFT);
                setBorder(new EmptyBorder(0, 10, 0, 0));

                if (isSelected) {
                    setBackground(table.getSelectionBackground());
                    setForeground(table.getSelectionForeground());
                } else {
                    setBackground(Color.WHITE);
                    setForeground(new Color(15, 23, 42));
                }
                return this;
            }
        });

        // Renderizador Columna 5 (Monto Abonado con negativo en rojo para cancelados)
        tablaAbonos.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Object valEstatus = table.getValueAt(row, 4);
                boolean cancelado = false;
                if (valEstatus != null) {
                    String status = valEstatus.toString().replaceAll("<[^>]*>", "").replace("[", "").replace("]", "").trim();
                    cancelado = "CANCELADO".equalsIgnoreCase(status) || "CANCELADA".equalsIgnoreCase(status);
                }

                String montoStr = value != null ? value.toString().replace("$", "").replace("-", "").trim() : "0.00";

                if (cancelado) {
                    setText("-$" + montoStr);
                    setForeground(new Color(220, 38, 38));
                } else {
                    setText("$" + montoStr);
                    setForeground(isSelected ? table.getSelectionForeground() : new Color(15, 23, 42));
                }

                setHorizontalAlignment(JLabel.RIGHT);
                setBorder(new EmptyBorder(0, 0, 0, 15));

                if (isSelected) {
                    setBackground(table.getSelectionBackground());
                } else {
                    setBackground(Color.WHITE);
                }
                return this;
            }
        });

        JScrollPane scrollAbonos = new JScrollPane(tablaAbonos);
        scrollAbonos.setBorder(BorderFactory.createLineBorder(new Color(226, 232, 240)));
        scrollAbonos.getViewport().setBackground(Color.WHITE);

        // --- PANEL INFERIOR ---
        JPanel panelInferiorAbonos = new JPanel(new FlowLayout(FlowLayout.RIGHT, 20, 10));
        panelInferiorAbonos.setBackground(Color.WHITE);
        panelInferiorAbonos.putClientProperty(FlatClientProperties.STYLE, "arc:12; border:10,15,10,15,#E5E9F0,1,12");

        lblTotalAbonosMonto = new JLabel("Total Abonos Filtrados: $0.00");
        lblTotalAbonosMonto.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblTotalAbonosMonto.setForeground(new Color(16, 185, 129));
        panelInferiorAbonos.add(lblTotalAbonosMonto);

        panel.add(panelFiltros, BorderLayout.NORTH);
        panel.add(scrollAbonos, BorderLayout.CENTER);
        panel.add(panelInferiorAbonos, BorderLayout.SOUTH);

        return panel;
    }

    private void actualizarPildorasFiltrosActivos(JPanel panelPildoras) {
        if (panelPildoras == null) {
            return;
        }
        panelPildoras.removeAll();

        // Creamos una píldora por cada filtro activo (que sea diferente de "Todos")
        if (!filtroEstado.equals("Todos")) {
            panelPildoras.add(crearPildoraFiltroActivo("Estado: " + filtroEstado, () -> {
                filtroEstado = "Todos";
                dispararFiltroVentas();
                actualizarPildorasFiltrosActivos(panelPildoras);
            }));
        }
        if (!filtroCredito.equals("Todos")) {
            panelPildoras.add(crearPildoraFiltroActivo("Crédito: " + filtroCredito, () -> {
                filtroCredito = "Todos";
                dispararFiltroVentas();
                actualizarPildorasFiltrosActivos(panelPildoras);
            }));
        }
        if (!filtroMoneda.equals("Todos")) {
            panelPildoras.add(crearPildoraFiltroActivo("Moneda: " + filtroMoneda, () -> {
                filtroMoneda = "Todos";
                dispararFiltroVentas();
                actualizarPildorasFiltrosActivos(panelPildoras);
            }));
        }
        if (!filtroFormaPago.equals("Todos")) {
            panelPildoras.add(crearPildoraFiltroActivo("Pago: " + filtroFormaPago, () -> {
                filtroFormaPago = "Todos";
                dispararFiltroVentas();
                actualizarPildorasFiltrosActivos(panelPildoras);
            }));
        }
        if (fechaInicioFiltro != null && fechaFinFiltro != null) {
            panelPildoras.add(crearPildoraFiltroActivo("Rango Fechas", () -> {
                fechaInicioFiltro = null;
                fechaFinFiltro = null;
                btnSelectorFecha.setText("<html><center><font color='#94A3B8' size='2'>Fecha de creación</font><br><b>Todo el Historial</b></center></html>");
                dispararFiltroVentas();
                actualizarPildorasFiltrosActivos(panelPildoras);
            }));
        }

        panelPildoras.revalidate();
        panelPildoras.repaint();
    }

    private JButton crearPildoraFiltroActivo(String texto, Runnable onRemover) {
        JButton btnPildora = new JButton(texto + "  ✕");
        btnPildora.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        btnPildora.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnPildora.putClientProperty(FlatClientProperties.STYLE, "arc:12; background:#EFF6FF; foreground:#1E40AF; borderWidth:1; borderColor:#BFDBFE; margin:2,8,2,8");
        btnPildora.addActionListener(e -> onRemover.run());
        return btnPildora;
    }

    private void mostrarDialogoFiltrosSicar(JFrame parent) {
        JDialog dialogo = new JDialog(parent, "Filtros Avanzados", true);
        dialogo.setSize(540, 520);
        dialogo.setLocationRelativeTo(parent);
        dialogo.setLayout(new BorderLayout());
        dialogo.getContentPane().setBackground(new Color(248, 250, 252));

        // --- CABECERA MODERNA CON ACENTO VISUAL ---
        JPanel panelCabeceraModal = new JPanel(new BorderLayout());
        panelCabeceraModal.setBackground(Color.WHITE);
        panelCabeceraModal.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(226, 232, 240)),
                new EmptyBorder(18, 22, 18, 22)
        ));

        JLabel lblTituloModal = new JLabel("<html><div style='color: #0F172A; font-size: 14px; font-weight: bold;'>Filtros Avanzados de Ventas</div>"
                + "<div style='color: #64748B; font-size: 11px; margin-top: 2px;'>Selecciona los criterios para acotar los resultados</div></html>");
        panelCabeceraModal.add(lblTituloModal, BorderLayout.CENTER);

        // Contenedor principal de tarjetas de filtro
        JPanel panelContenido = new JPanel();
        panelContenido.setLayout(new BoxLayout(panelContenido, BoxLayout.Y_AXIS));
        panelContenido.setBorder(new EmptyBorder(16, 20, 16, 20));
        panelContenido.setBackground(new Color(248, 250, 252));

        final String[] estadoTemp = {filtroEstado};
        final String[] creditoTemp = {filtroCredito};
        final String[] formaPagoTemp = {filtroFormaPago};

        // Creamos referencias para poder limpiar visualmente los botones al hacer clic en "Restablecer"
        List<Runnable> accionesLimpiarVisual = new ArrayList<>();

        // Usamos etiquetas amigables pero mapeamos correctamente al valor de BD para el estado ("ACTIVO" / "CANCELADO")
        JPanel filaEstado = crearFilaFiltroPildoras("Estatus de la Venta", new String[]{"Todos", "ACTIVO", "CANCELADO"}, estadoTemp, accionesLimpiarVisual);
        JPanel filaCredito = crearFilaFiltroPildoras("Tipo de Crédito", new String[]{"Todos", "Sí", "No"}, creditoTemp, accionesLimpiarVisual);
        JPanel filaFormaPago = crearFilaFiltroPildoras("Forma de Pago", new String[]{"Todos", "EFECTIVO", "CREDITO", "TARJETA", "TRANSFERENCIA"}, formaPagoTemp, accionesLimpiarVisual);

        panelContenido.add(filaEstado);
        panelContenido.add(Box.createVerticalStrut(12));
        panelContenido.add(filaCredito);
        panelContenido.add(Box.createVerticalStrut(12));
        panelContenido.add(filaFormaPago);

        JScrollPane scrollFiltros = new JScrollPane(panelContenido);
        scrollFiltros.setBorder(BorderFactory.createEmptyBorder());
        scrollFiltros.getViewport().setBackground(new Color(248, 250, 252));
        scrollFiltros.getVerticalScrollBar().setUnitIncrement(16);

        // --- BOTONES INFERIORES ESTILIZADOS ---
        JButton btnLimpiar = new JButton("Restablecer");
        btnLimpiar.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnLimpiar.putClientProperty(FlatClientProperties.STYLE, "arc:8; background:#F1F5F9; foreground:#475569; borderWidth:0; margin:8,18,8,18");
        btnLimpiar.setCursor(new Cursor(Cursor.HAND_CURSOR));

        // ACCIÓN LIMPIAR REAL: Resetea variables y actualiza los botones visualmente al instante
        btnLimpiar.addActionListener(e -> {
            estadoTemp[0] = "Todos";
            creditoTemp[0] = "Todos";
            formaPagoTemp[0] = "Todos";

            // Ejecuta la limpieza visual de cada grupo de píldoras
            for (Runnable limpiarUI : accionesLimpiarVisual) {
                limpiarUI.run();
            }
        });

        JButton btnBuscar = new JButton("Aplicar Filtros");
        btnBuscar.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnBuscar.putClientProperty(FlatClientProperties.STYLE, "arc:8; background:#186EC9; foreground:#FFFFFF; borderWidth:0; margin:8,22,8,22");
        btnBuscar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnBuscar.addActionListener(e -> {
            filtroEstado = estadoTemp[0];
            filtroCredito = creditoTemp[0];
            filtroFormaPago = formaPagoTemp[0];
            dialogo.dispose();
            dispararFiltroVentas();
        });

        JPanel panelSur = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 14));
        panelSur.setBackground(Color.WHITE);
        panelSur.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(226, 232, 240)));
        panelSur.add(btnLimpiar);
        panelSur.add(btnBuscar);

        dialogo.add(panelCabeceraModal, BorderLayout.NORTH);
        dialogo.add(scrollFiltros, BorderLayout.CENTER);
        dialogo.add(panelSur, BorderLayout.SOUTH);
        dialogo.setVisible(true);
    }

    private JPanel crearFilaFiltroPildoras(String etiquetaTitulo, String[] opciones, final String[] seleccionActual, List<Runnable> listaLimpieza) {
        JPanel panelFila = new JPanel(new BorderLayout(0, 8));
        panelFila.setBackground(Color.WHITE);
        panelFila.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(226, 232, 240), 1, true),
                new EmptyBorder(12, 16, 12, 16)
        ));
        panelFila.putClientProperty(FlatClientProperties.STYLE, "arc:12");

        JLabel lbl = new JLabel(etiquetaTitulo);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lbl.setForeground(new Color(30, 41, 59));
        panelFila.add(lbl, BorderLayout.NORTH);

        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        panelBotones.setOpaque(false);

        List<JButton> botonesPildora = new ArrayList<>();

        for (String opc : opciones) {
            JButton btnOpc = new JButton(opc);
            btnOpc.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            btnOpc.setCursor(new Cursor(Cursor.HAND_CURSOR));

            if (opc.equals(seleccionActual[0])) {
                btnOpc.putClientProperty(FlatClientProperties.STYLE, "arc:18; background:#186EC9; foreground:#FFFFFF; borderWidth:0; margin:5,14,5,14");
            } else {
                btnOpc.putClientProperty(FlatClientProperties.STYLE, "arc:18; background:#F8FAFC; foreground:#475569; borderWidth:1; borderColor:#CBD5E1; margin:5,14,5,14");
            }

            btnOpc.addActionListener(e -> {
                seleccionActual[0] = opc;
                for (JButton b : botonesPildora) {
                    if (b.getText().equals(opc)) {
                        b.putClientProperty(FlatClientProperties.STYLE, "arc:18; background:#186EC9; foreground:#FFFFFF; borderWidth:0; margin:5,14,5,14");
                    } else {
                        b.putClientProperty(FlatClientProperties.STYLE, "arc:18; background:#F8FAFC; foreground:#475569; borderWidth:1; borderColor:#CBD5E1; margin:5,14,5,14");
                    }
                    b.repaint();
                }
            });

            botonesPildora.add(btnOpc);
            panelBotones.add(btnOpc);
        }

        // Añadimos la regla para que el botón "Restablecer" devuelva visualmente la selección a "Todos"
        listaLimpieza.add(() -> {
            seleccionActual[0] = "Todos";
            for (JButton b : botonesPildora) {
                if (b.getText().equals("Todos")) {
                    b.putClientProperty(FlatClientProperties.STYLE, "arc:18; background:#186EC9; foreground:#FFFFFF; borderWidth:0; margin:5,14,5,14");
                } else {
                    b.putClientProperty(FlatClientProperties.STYLE, "arc:18; background:#F8FAFC; foreground:#475569; borderWidth:1; borderColor:#CBD5E1; margin:5,14,5,14");
                }
                b.repaint();
            }
        });

        panelFila.add(panelBotones, BorderLayout.CENTER);
        return panelFila;
    }

    private void mostrarSelectorCalendarioAbonos(JFrame parent) {
        JDialog dialogoCal = new JDialog(parent, "Seleccionar Rango de Fechas (Abonos)", true);
        dialogoCal.setSize(620, 460);
        dialogoCal.setLocationRelativeTo(parent);
        dialogoCal.setLayout(new BorderLayout());
        dialogoCal.getContentPane().setBackground(new Color(248, 250, 252));

        // Inicializamos las fechas temporales basándonos en los filtros de abonos activos
        java.time.LocalDate tempFechaInicio = (fechaInicioFiltroAbonos != null) ? fechaInicioFiltroAbonos : java.time.LocalDate.now();
        java.time.LocalDate tempFechaFin = (fechaFinFiltroAbonos != null) ? fechaFinFiltroAbonos : java.time.LocalDate.now();

        // --- CABECERA ---
        JPanel panelCabecera = new JPanel(new BorderLayout());
        panelCabecera.setBackground(Color.WHITE);
        panelCabecera.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(226, 232, 240)),
                new EmptyBorder(16, 20, 16, 20)
        ));
        JLabel lblTitulo = new JLabel("<html><b style='color: #0F172A; font-size: 14px;'>Selecciona el Rango de Fechas</b><br><font color='#64748B' size='2'>Elige el mes y año directamente o haz clic en el día</font></html>");
        panelCabecera.add(lblTitulo, BorderLayout.CENTER);

        // --- CONTENEDOR DE CALENDARIOS (INICIO Y FIN) ---
        JPanel panelCalendarios = new JPanel(new GridLayout(1, 2, 15, 0));
        panelCalendarios.setBorder(new EmptyBorder(15, 20, 15, 20));
        panelCalendarios.setBackground(new Color(248, 250, 252));

        // Nota: Asegúrate de que los objetos devueltos por construirPanelCalendarioHibrido actualicen las referencias temporales locales
        final java.time.LocalDate[] refInicio = {tempFechaInicio};
        final java.time.LocalDate[] refFin = {tempFechaFin};

        JPanel panelInicioCard = construirPanelCalendarioHibrido("Fecha de Inicio", refInicio[0], fecha -> refInicio[0] = fecha);
        JPanel panelFinCard = construirPanelCalendarioHibrido("Fecha de Fin", refFin[0], fecha -> refFin[0] = fecha);

        panelCalendarios.add(panelInicioCard);
        panelCalendarios.add(panelFinCard);

        // --- BOTÓN INFERIOR ---
        JButton btnAplicar = new JButton("Aplicar Rango");
        btnAplicar.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnAplicar.putClientProperty(FlatClientProperties.STYLE, "arc:8; background:#186EC9; foreground:#FFFFFF; borderWidth:0; margin:8,22,8,22");
        btnAplicar.setCursor(new Cursor(Cursor.HAND_CURSOR));

        btnAplicar.addActionListener(e -> {
            if (refInicio[0].isAfter(refFin[0])) {
                JOptionPane.showMessageDialog(dialogoCal, "La fecha de inicio no puede ser posterior a la fecha fin.", "Advertencia", JOptionPane.WARNING_MESSAGE);
                return;
            }

            fechaInicioFiltroAbonos = refInicio[0];
            fechaFinFiltroAbonos = refFin[0];

            java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy");
            String textoRango = formatter.format(fechaInicioFiltroAbonos) + " - " + formatter.format(fechaFinFiltroAbonos);

            // Actualizamos el botón de fechas exclusivo del módulo de abonos
            if (btnSelectorFechaAbonos != null) {
                btnSelectorFechaAbonos.setText("<html><center><font color='#94A3B8' size='2'>Fecha de creación</font><br><b>📅 " + textoRango + "</b></center></html>");
            }
            dialogoCal.dispose();

            // Recargamos la tabla de abonos aplicando el nuevo filtro de fecha
            cargarAbonosBD(txtBuscadorAbonos != null ? txtBuscadorAbonos.getText().trim() : "");
        });

        JPanel panelSur = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 14));
        panelSur.setBackground(Color.WHITE);
        panelSur.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(226, 232, 240)));
        panelSur.add(btnAplicar);

        dialogoCal.add(panelCabecera, BorderLayout.NORTH);
        dialogoCal.add(panelCalendarios, BorderLayout.CENTER);
        dialogoCal.add(panelSur, BorderLayout.SOUTH);
        dialogoCal.setVisible(true);
    }

    private JPanel construirPanelCalendarioHibrido(String titulo, LocalDate fechaInicial, java.util.function.Consumer<LocalDate> onFechaSeleccionada) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(226, 232, 240), 1, true),
                new EmptyBorder(12, 12, 12, 12)
        ));
        card.putClientProperty(FlatClientProperties.STYLE, "arc:12");

        JLabel lblTitulo = new JLabel(titulo, JLabel.CENTER);
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblTitulo.setForeground(new Color(30, 41, 59));
        card.add(lblTitulo, BorderLayout.NORTH);

        // Contenedor superior con Combos de Mes y Año
        JPanel panelSelectoresFecha = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        panelSelectoresFecha.setOpaque(false);

        ComboItem[] meses = {
            new ComboItem(1, "Ene"), new ComboItem(2, "Feb"), new ComboItem(3, "Mar"),
            new ComboItem(4, "Abr"), new ComboItem(5, "May"), new ComboItem(6, "Jun"),
            new ComboItem(7, "Jul"), new ComboItem(8, "Ago"), new ComboItem(9, "Sep"),
            new ComboItem(10, "Oct"), new ComboItem(11, "Nov"), new ComboItem(12, "Dic")
        };
        JComboBox<ComboItem> cmbMes = new JComboBox<>(meses);
        cmbMes.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cmbMes.setSelectedIndex(fechaInicial.getMonthValue() - 1);
        cmbMes.putClientProperty(FlatClientProperties.STYLE, "arc:6");

        int anioActual = LocalDate.now().getYear();
        Integer[] anios = new Integer[12];
        for (int i = 0; i < 12; i++) {
            anios[i] = (anioActual - 8) + i;
        }
        JComboBox<Integer> cmbAnio = new JComboBox<>(anios);
        cmbAnio.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cmbAnio.setSelectedItem(fechaInicial.getYear());
        cmbAnio.putClientProperty(FlatClientProperties.STYLE, "arc:6");

        panelSelectoresFecha.add(cmbMes);
        panelSelectoresFecha.add(cmbAnio);

        // Cuadrícula de días
        JPanel panelGridDias = new JPanel(new GridLayout(7, 7, 3, 3));
        panelGridDias.setBackground(Color.WHITE);

        final LocalDate[] seleccionLocal = {fechaInicial};
        final Runnable[] actualizarGrid = new Runnable[1];

        actualizarGrid[0] = () -> {
            panelGridDias.removeAll();
            String[] nombresDias = {"Do", "Lu", "Ma", "Mi", "Ju", "Vi", "Sá"};
            for (String d : nombresDias) {
                JLabel lblD = new JLabel(d, JLabel.CENTER);
                lblD.setFont(new Font("Segoe UI", Font.BOLD, 11));
                lblD.setForeground(new Color(148, 163, 184));
                panelGridDias.add(lblD);
            }

            int mesSeleccionado = ((ComboItem) cmbMes.getSelectedItem()).valor;
            int anioSeleccionado = (int) cmbAnio.getSelectedItem();

            LocalDate primerDiaMes = LocalDate.of(anioSeleccionado, mesSeleccionado, 1);
            int primerDiaSemana = primerDiaMes.getDayOfWeek().getValue() % 7;
            int diasEnMes = primerDiaMes.lengthOfMonth();

            for (int i = 0; i < primerDiaSemana; i++) {
                panelGridDias.add(new JLabel(""));
            }

            for (int dia = 1; dia <= diasEnMes; dia++) {
                final LocalDate fechaCelda = LocalDate.of(anioSeleccionado, mesSeleccionado, dia);
                JButton btnDia = new JButton(String.valueOf(dia));
                btnDia.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                btnDia.setCursor(new Cursor(Cursor.HAND_CURSOR));

                if (fechaCelda.equals(seleccionLocal[0])) {
                    btnDia.putClientProperty(FlatClientProperties.STYLE, "arc:6; background:#186EC9; foreground:#FFFFFF; borderWidth:0; margin:0,0,0,0");
                } else {
                    btnDia.putClientProperty(FlatClientProperties.STYLE, "arc:6; background:#F8FAFC; foreground:#334155; borderWidth:0; hoverBackground:#E2E8F0; margin:0,0,0,0");
                }

                btnDia.addActionListener(e -> {
                    seleccionLocal[0] = fechaCelda;
                    onFechaSeleccionada.accept(fechaCelda);
                    actualizarGrid[0].run();
                });

                panelGridDias.add(btnDia);
            }

            int totalCeldasPintadas = primerDiaSemana + diasEnMes;
            int celdasRestantes = (totalCeldasPintadas <= 35 ? 35 : 42) - totalCeldasPintadas;
            for (int i = 0; i < celdasRestantes; i++) {
                panelGridDias.add(new JLabel(""));
            }

            panelGridDias.revalidate();
            panelGridDias.repaint();
        };

        cmbMes.addActionListener(e -> actualizarGrid[0].run());
        cmbAnio.addActionListener(e -> actualizarGrid[0].run());

        actualizarGrid[0].run();

        JPanel panelCentroContenedor = new JPanel(new BorderLayout(0, 10));
        panelCentroContenedor.setOpaque(false);
        panelCentroContenedor.add(panelSelectoresFecha, BorderLayout.NORTH);
        panelCentroContenedor.add(panelGridDias, BorderLayout.CENTER);

        card.add(panelCentroContenedor, BorderLayout.CENTER);
        return card;
    }

    private static class ComboItem {

        int valor;
        String texto;

        public ComboItem(int valor, String texto) {
            this.valor = valor;
            this.texto = texto;
        }

        @Override
        public String toString() {
            return texto;
        }
    }

    private void abrirModalFiltrosAbonos() {
        JDialog dialogo = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Filtros Avanzados de Abonos", true);
        dialogo.setSize(540, 420);
        dialogo.setLocationRelativeTo(this);
        dialogo.setLayout(new BorderLayout());
        dialogo.getContentPane().setBackground(new Color(248, 250, 252));

        // --- CABECERA MODERNA CON ACENTO VISUAL ---
        JPanel panelCabeceraModal = new JPanel(new BorderLayout());
        panelCabeceraModal.setBackground(Color.WHITE);
        panelCabeceraModal.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(226, 232, 240)),
                new EmptyBorder(18, 22, 18, 22)
        ));

        JLabel lblTituloModal = new JLabel("<html><div style='color: #0F172A; font-size: 14px; font-weight: bold;'>Filtros Avanzados de Abonos</div>"
                + "<div style='color: #64748B; font-size: 11px; margin-top: 2px;'>Selecciona el estatus para acotar los resultados de cartera</div></html>");
        panelCabeceraModal.add(lblTituloModal, BorderLayout.CENTER);

        // Contenedor principal de tarjetas de filtro
        JPanel panelContenido = new JPanel();
        panelContenido.setLayout(new BoxLayout(panelContenido, BoxLayout.Y_AXIS));
        panelContenido.setBorder(new EmptyBorder(16, 20, 16, 20));
        panelContenido.setBackground(new Color(248, 250, 252));

        final String[] estadoAbonoTemp = {filtroEstadoAbonos != null ? filtroEstadoAbonos : "Todos"};

        // Creamos lista para manejar la limpieza visual del botón "Restablecer"
        List<Runnable> accionesLimpiarVisual = new ArrayList<>();

        // Fila de Estatus de Abono utilizando las píldoras de filtrado
        JPanel filaEstadoAbono = crearFilaFiltroPildoras("Estatus del Abono", new String[]{"Todos", "ACTIVO", "CANCELADO"}, estadoAbonoTemp, accionesLimpiarVisual);

        panelContenido.add(filaEstadoAbono);

        JScrollPane scrollFiltros = new JScrollPane(panelContenido);
        scrollFiltros.setBorder(BorderFactory.createEmptyBorder());
        scrollFiltros.getViewport().setBackground(new Color(248, 250, 252));
        scrollFiltros.getVerticalScrollBar().setUnitIncrement(16);

        // --- BOTONES INFERIORES ESTILIZADOS ---
        JButton btnLimpiar = new JButton("Restablecer");
        btnLimpiar.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnLimpiar.putClientProperty(FlatClientProperties.STYLE, "arc:8; background:#F1F5F9; foreground:#475569; borderWidth:0; margin:8,18,8,18");
        btnLimpiar.setCursor(new Cursor(Cursor.HAND_CURSOR));

        // ACCIÓN LIMPIAR REAL: Resetea la variable y actualiza los botones visualmente al instante
        btnLimpiar.addActionListener(e -> {
            estadoAbonoTemp[0] = "Todos";
            for (Runnable limpiarUI : accionesLimpiarVisual) {
                limpiarUI.run();
            }
        });

        JButton btnBuscar = new JButton("Aplicar Filtros");
        btnBuscar.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnBuscar.putClientProperty(FlatClientProperties.STYLE, "arc:8; background:#186EC9; foreground:#FFFFFF; borderWidth:0; margin:8,22,8,22");
        btnBuscar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnBuscar.addActionListener(e -> {
            filtroEstadoAbonos = estadoAbonoTemp[0];
            dialogo.dispose();
            cargarAbonosBD(txtBuscadorAbonos != null ? txtBuscadorAbonos.getText().trim() : "");
        });

        JPanel panelSur = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 14));
        panelSur.setBackground(Color.WHITE);
        panelSur.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(226, 232, 240)));
        panelSur.add(btnLimpiar);
        panelSur.add(btnBuscar);

        dialogo.add(panelCabeceraModal, BorderLayout.NORTH);
        dialogo.add(scrollFiltros, BorderLayout.CENTER);
        dialogo.add(panelSur, BorderLayout.SOUTH);
        dialogo.setVisible(true);
    }

    private void dispararFiltroVentas() {
        String texto = txtBuscadorVentas.getText().trim();
        cargarVentasPersonalizado(texto, false);
    }

    private void cargarVentasPersonalizado(String filtro) {
        cargarVentasPersonalizado(filtro, false);
    }

    private void cargarVentasPersonalizado(String filtro, boolean append) {
        if (dataSource == null || cargandoVentas) {
            return;
        }

        cargandoVentas = true;
        String filtroLimpio = filtro != null ? filtro : "";

        if (!append) {
            offsetVentas = 0;
            hayMasVentas = true;
            ultimoFiltroVentas = filtroLimpio;
            modeloVentas.setRowCount(0);
        }

        StringBuilder where = new StringBuilder("WHERE 1=1 ");
        if (!filtroLimpio.isEmpty()) {
            where.append("AND (v.uuid_venta LIKE ? OR c.nombre LIKE ? OR v.id LIKE ?) ");
        }
        if (fechaInicioFiltro != null && fechaFinFiltro != null) {
            where.append("AND v.fecha_venta BETWEEN ? AND ? ");
        }
        if (filtroCredito != null && !filtroCredito.equals("Todos")) {
            if (filtroCredito.equals("Sí")) {
                where.append("AND v.es_credito = 1 ");
            } else {
                where.append("AND (v.es_credito = 0 OR v.es_credito IS NULL) ");
            }
        }
        if (filtroFormaPago != null && !filtroFormaPago.equals("Todos")) {
            where.append("AND v.tipo_pago = ? ");
        }
        if (filtroEstado != null && !filtroEstado.equals("Todos")) {
            where.append("AND v.status = ? ");
        }

        String sqlTotales = "SELECT COUNT(*) AS total_filas, "
                + "COALESCE(SUM(CASE WHEN UPPER(COALESCE(v.status, 'ACTIVO')) IN ('CANCELADO', 'CANCELADA') "
                + "THEN -COALESCE(v.total, 0) ELSE COALESCE(v.total, 0) END), 0) AS monto_neto "
                + "FROM ventas v LEFT JOIN clientes c ON v.cliente_id = c.id " + where;

        String sqlDatos = "SELECT v.id, v.uuid_venta, v.fecha_venta, v.hora_venta, "
                + "COALESCE(c.nombre, 'Público En General') AS cliente_nombre, "
                + "v.tipo_pago, COALESCE(v.comentarios, '-') AS comentarios, v.total, v.status "
                + "FROM ventas v LEFT JOIN clientes c ON v.cliente_id = c.id " + where
                + "ORDER BY v.id DESC LIMIT ? OFFSET ?";

        try (Connection conn = dataSource.getConnection()) {
            if (!append) {
                try (PreparedStatement psTot = conn.prepareStatement(sqlTotales)) {
                    int idx = enlazarParametrosVentas(psTot, filtroLimpio);
                    try (ResultSet rsTot = psTot.executeQuery()) {
                        if (rsTot.next()) {
                            long totalRegistros = rsTot.getLong("total_filas");
                            BigDecimal montoNeto = rsTot.getBigDecimal("monto_neto");
                            lblCantidadRegistrosVentas.setText("Registros encontrados: " + totalRegistros);
                            lblTotalVentasMonto.setText("Monto Total Filtrado: $"
                                    + (montoNeto != null ? montoNeto.toPlainString() : "0.00"));
                        }
                    }
                }
            }

            int filasEnLote = 0;
            try (PreparedStatement pstmt = conn.prepareStatement(sqlDatos)) {
                int idx = enlazarParametrosVentas(pstmt, filtroLimpio);
                pstmt.setInt(idx++, TAMANO_LOTE);
                pstmt.setInt(idx, offsetVentas);

                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        Long idVenta = rs.getLong("id");
                        BigDecimal montoVenta = rs.getBigDecimal("total");
                        String statusVenta = rs.getString("status");
                        if (statusVenta == null || statusVenta.isEmpty()) {
                            statusVenta = "ACTIVO";
                        }

                        String folio = rs.getString("uuid_venta");
                        if (folio == null || folio.isEmpty()) {
                            folio = String.valueOf(idVenta);
                        }

                        String fechaHora = rs.getDate("fecha_venta") + " " + rs.getTime("hora_venta");
                        String tipoPago = rs.getString("tipo_pago");
                        String cliente = rs.getString("cliente_nombre");
                        String comentarios = rs.getString("comentarios");

                        int filaActual = modeloVentas.getRowCount();
                        tablaVentas.putClientProperty("id_venta_" + filaActual, idVenta);

                        modeloVentas.addRow(new Object[]{
                            new Object[]{folio, fechaHora, statusVenta},
                            tipoPago,
                            cliente,
                            comentarios,
                            "$" + (montoVenta != null ? montoVenta.toPlainString() : "0.00")
                        });
                        filasEnLote++;
                    }
                }
            }

            offsetVentas += filasEnLote;
            hayMasVentas = (filasEnLote == TAMANO_LOTE);
        } catch (SQLException e) {
            System.err.println("Error al cargar ventas: " + e.getMessage());
        } finally {
            cargandoVentas = false;
        }
    }

    private void mostrarDetalleVenta(JFrame parent, Long ventaId, String folio, String cliente, String total) {
        // --- 1. OBTENER EL STATUS ACTUAL, MONTO Y CLIENTE_ID DESDE LA BD ---
        String statusVenta = "ACTIVO";
        BigDecimal montoTotalVenta = BigDecimal.ZERO;
        Long clienteIdRelacionado = null;

        String sqlStatus = "SELECT status, total, cliente_id FROM ventas WHERE id = ?";

        try (Connection conn = dataSource.getConnection(); PreparedStatement pstmt = conn.prepareStatement(sqlStatus)) {
            pstmt.setLong(1, ventaId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    statusVenta = rs.getString("status") != null ? rs.getString("status") : "ACTIVO";
                    montoTotalVenta = rs.getBigDecimal("total") != null ? rs.getBigDecimal("total") : BigDecimal.ZERO;
                    clienteIdRelacionado = rs.getObject("cliente_id") != null ? rs.getLong("cliente_id") : null;
                }
            }
        } catch (SQLException e) {
            System.err.println("Error al obtener status de la venta: " + e.getMessage());
        }

        JDialog dialogoDetalle = new JDialog(parent, "Venta " + folio, true);
        dialogoDetalle.setSize(850, 580);
        dialogoDetalle.setLocationRelativeTo(parent);
        dialogoDetalle.setLayout(new BorderLayout());
        dialogoDetalle.getContentPane().setBackground(new Color(245, 247, 250));

        // --- BARRA SUPERIOR DE ACCIONES ---
        JPanel panelToolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 10));
        panelToolbar.setBackground(Color.WHITE);
        panelToolbar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(226, 232, 240)));

        JButton btnFacturar = new JButton("📄 Facturar");
        JButton btnCliente = new JButton("👤 Cliente");
        JButton btnImprimir = new JButton("🖨️ Imprimir");
        JButton btnPdf = new JButton("📥 PDF");

        // Botón de Cancelar Venta estilizado en rojo claro
        JButton btnCancelarVenta = new JButton("🗑️ Cancelar Venta");

        boolean yaCancelada = "CANCELADO".equalsIgnoreCase(statusVenta) || "CANCELADA".equalsIgnoreCase(statusVenta);

        if (yaCancelada) {
            btnCancelarVenta.setEnabled(false);
            btnCancelarVenta.setForeground(new Color(148, 163, 184));
            btnCancelarVenta.putClientProperty(FlatClientProperties.STYLE, "arc:8; background:#F1F5F9; borderWidth:1; borderColor:#CBD5E1; margin:4,10,4,10");
        } else {
            btnCancelarVenta.setForeground(new Color(220, 38, 38));
            btnCancelarVenta.putClientProperty(FlatClientProperties.STYLE, "arc:8; background:#FEF2F2; borderWidth:1; borderColor:#FCA5A5; margin:4,10,4,10");
            btnCancelarVenta.setCursor(new Cursor(Cursor.HAND_CURSOR));
        }

        // Variables auxiliares finales/efectivamente finales para la expresión lambda
        final BigDecimal montoFinal = montoTotalVenta;
        final String folioFinal = folio;
        final Long idClienteFinal = clienteIdRelacionado;

        btnCancelarVenta.addActionListener(e -> {
            // --- DIÁLOGO DE CONFIRMACIÓN MODERNO Y AJUSTADO ---
            JDialog dialogConfirm = new JDialog(dialogoDetalle, "Confirmar Cancelación", true);
            dialogConfirm.setSize(480, 230);
            dialogConfirm.setLocationRelativeTo(dialogoDetalle);
            dialogConfirm.setLayout(new BorderLayout());
            dialogConfirm.getContentPane().setBackground(Color.WHITE);

            // Panel superior con mejor distribución de espacio
            JPanel panelContenido = new JPanel(new BorderLayout(16, 0));
            panelContenido.setBackground(Color.WHITE);
            panelContenido.setBorder(new EmptyBorder(22, 22, 10, 22));

            JLabel lblIcono = new JLabel("⚠️");
            lblIcono.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 32));
            lblIcono.setVerticalAlignment(JLabel.TOP);

            JLabel lblMensaje = new JLabel("<html><div style='color: #0F172A; font-size: 13px; font-weight: bold; margin-bottom: 6px;'>¿Estás seguro de cancelar la venta con folio " + folioFinal + "?</div>"
                    + "<div style='color: #64748B; font-size: 11px; line-height: 1.4;'>Esta acción actualizará el estatus a <b>CANCELADO</b>, cancelará sus abonos relacionados, recalculará la deuda del cliente y registrará la devolución en la caja.</div></html>");

            panelContenido.add(lblIcono, BorderLayout.WEST);
            panelContenido.add(lblMensaje, BorderLayout.CENTER);

            // Botones inferiores estilizados
            JButton btnCancelarModal = new JButton("Regresar");
            btnCancelarModal.setFont(new Font("Segoe UI", Font.BOLD, 12));
            btnCancelarModal.putClientProperty(FlatClientProperties.STYLE, "arc:8; background:#F1F5F9; foreground:#475569; borderWidth:0; margin:6,16,6,16");
            btnCancelarModal.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btnCancelarModal.addActionListener(ev -> dialogConfirm.dispose());

            JButton btnConfirmarModal = new JButton("Sí, Cancelar Venta");
            btnConfirmarModal.setFont(new Font("Segoe UI", Font.BOLD, 12));
            btnConfirmarModal.putClientProperty(FlatClientProperties.STYLE, "arc:8; background:#DC2626; foreground:#FFFFFF; borderWidth:0; margin:6,16,6,16");
            btnConfirmarModal.setCursor(new Cursor(Cursor.HAND_CURSOR));

            final boolean[] confirmado = {false};

            btnConfirmarModal.addActionListener(ev -> {
                confirmado[0] = true;
                dialogConfirm.dispose();
            });

            JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 12));
            panelBotones.setBackground(new Color(248, 250, 252));
            panelBotones.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(226, 232, 240)));
            panelBotones.add(btnCancelarModal);
            panelBotones.add(btnConfirmarModal);

            dialogConfirm.add(panelContenido, BorderLayout.CENTER);
            dialogConfirm.add(panelBotones, BorderLayout.SOUTH);
            dialogConfirm.setVisible(true);

            // --- EJECUCIÓN SI SE CONFIRMÓ ---
            if (confirmado[0]) {
                try {
                    String sqlUpdateVenta = "UPDATE ventas SET status = 'CANCELADO' WHERE id = ?";
                    String sqlUpdateAbonos = "UPDATE abonos SET status = 'CANCELADO' WHERE venta_id = ?";

                    // SENTENCIA CLAVE: Recalcula la deuda del cliente considerando SOLO ventas y abonos ACTIVOS
                    String sqlRecalcularDeudaCliente = "UPDATE clientes SET deuda_actual = "
                            + "(COALESCE((SELECT SUM(v.total) FROM ventas v WHERE v.cliente_id = ? AND v.status != 'CANCELADO'), 0) - "
                            + " COALESCE((SELECT SUM(a.monto) FROM abonos a WHERE a.cliente_id = ? AND a.status != 'CANCELADO'), 0)) "
                            + "WHERE id = ?";

                    try (Connection conn = dataSource.getConnection()) {
                        conn.setAutoCommit(false);
                        try (PreparedStatement pstmtVenta = conn.prepareStatement(sqlUpdateVenta); PreparedStatement pstmtAbonos = conn.prepareStatement(sqlUpdateAbonos)) {

                            // 1. Cancelar venta
                            pstmtVenta.setLong(1, ventaId);
                            pstmtVenta.executeUpdate();

                            // 2. Cancelar abonos asociados
                            pstmtAbonos.setLong(1, ventaId);
                            pstmtAbonos.executeUpdate();

                            // 3. Recalcular y corregir la deuda del cliente en la BD a $0 (o lo que reste de sus otras ventas activas)
                            if (idClienteFinal != null) {
                                try (PreparedStatement pstmtDeuda = conn.prepareStatement(sqlRecalcularDeudaCliente)) {
                                    pstmtDeuda.setLong(1, idClienteFinal);
                                    pstmtDeuda.setLong(2, idClienteFinal);
                                    pstmtDeuda.setLong(3, idClienteFinal);
                                    pstmtDeuda.executeUpdate();
                                }
                            }

                            conn.commit();
                        } catch (SQLException ex) {
                            conn.rollback();
                            throw ex;
                        }
                    }

                    // 4. Registrar la devolución del dinero en la caja general
                    try {
                        MovimientoCajaDto mov = new MovimientoCajaDto();
                        mov.setTipo(TipoMovimiento.DEVOLUCION);
                        mov.setMonto(montoFinal.doubleValue());
                        mov.setConcepto("Cancelación / Devolución de Venta - Folio: " + folioFinal);
                        mov.setUsuario("ADMIN");

                        CajaService.registrarMovimiento(1, mov, montoFinal.doubleValue(), false);
                    } catch (Exception exCaja) {
                        System.err.println("[ADVERTENCIA] No se pudo registrar la devolución en la caja: " + exCaja.getMessage());
                    }

                    JOptionPane.showMessageDialog(dialogoDetalle, "Venta y abonos cancelados. La deuda del cliente ha sido actualizada a $0.00.", "Éxito", JOptionPane.INFORMATION_MESSAGE);
                    dialogoDetalle.dispose();
                    dispararFiltroVentas(); // Refresca la vista principal de ventas

                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(dialogoDetalle, "Error al cancelar la venta: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        for (JButton btn : new JButton[]{btnFacturar, btnCliente, btnImprimir, btnPdf, btnCancelarVenta}) {
            if (btn != btnCancelarVenta) {
                btn.putClientProperty(FlatClientProperties.STYLE, "arc:8; background:#F8FAFC; borderWidth:1; borderColor:#CBD5E1; margin:4,10,4,10");
                btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            }
            panelToolbar.add(btn);
        }

        // --- PANEL DE INFORMACIÓN GENERAL CON STATUS INCLUIDO ---
        JPanel panelInfoCliente = new JPanel(new BorderLayout());
        panelInfoCliente.setBackground(Color.WHITE);
        panelInfoCliente.setBorder(new EmptyBorder(15, 20, 15, 20));

        // Definir color del status dinámicamente
        String colorStatus = yaCancelada ? "#DC2626" : "#16A34A";

        JLabel lblDatosCliente = new JLabel("<html><b>Cliente:</b> " + cliente
                + " &nbsp;&nbsp;|&nbsp;&nbsp; <b>Folio:</b> " + folio
                + " &nbsp;&nbsp;|&nbsp;&nbsp; <b>Total:</b> <font color='#16A34A'><b>" + total + "</b></font>"
                + " &nbsp;&nbsp;|&nbsp;&nbsp; <b>Status:</b> <font color='" + colorStatus + "'><b>" + statusVenta + "</b></font></html>");
        lblDatosCliente.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        panelInfoCliente.add(lblDatosCliente, BorderLayout.CENTER);

        JPanel panelNorteContenedor = new JPanel(new BorderLayout());
        panelNorteContenedor.add(panelToolbar, BorderLayout.NORTH);
        panelNorteContenedor.add(panelInfoCliente, BorderLayout.SOUTH);

        // --- TABLA DE PRODUCTOS DEL DETALLE ---
        String[] colDetalle = {"Cantidad", "Descripción del Producto", "Precio Unitario"};
        DefaultTableModel modeloDetalle = new DefaultTableModel(colDetalle, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable tablaDetalle = new JTable(modeloDetalle);
        tablaDetalle.setRowHeight(56);
        tablaDetalle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tablaDetalle.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        tablaDetalle.getTableHeader().setForeground(new Color(100, 116, 139));
        tablaDetalle.getTableHeader().setPreferredSize(new Dimension(0, 38));
        tablaDetalle.setShowVerticalLines(false);
        tablaDetalle.setGridColor(new Color(241, 245, 249));

        tablaDetalle.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                String nombreProd = value != null ? value.toString() : "";
                setText("<html><div style='display: flex; align-items: center;'>"
                        + "<span style='background-color:#0284C7; color:white; padding:4px 8px; border-radius:4px; font-weight:bold; margin-right:8px;'>SKU</span>"
                        + "<span style='font-weight:500; color:#1E293B;'>" + nombreProd + "</span>"
                        + "</div></html>");
                setBorder(new EmptyBorder(0, 10, 0, 0));
                setBackground(isSelected ? table.getSelectionBackground() : Color.WHITE);
                return this;
            }
        });

        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(JLabel.RIGHT);
        rightRenderer.setBorder(new EmptyBorder(0, 0, 0, 15));
        tablaDetalle.getColumnModel().getColumn(2).setCellRenderer(rightRenderer);

        String sqlDetalle = "SELECT vp.cantidad, p.name AS producto_nombre, p.price FROM venta_productos vp "
                + "JOIN productos p ON vp.producto_id = p.id WHERE vp.registro_venta_id = ?";

        try (Connection conn = dataSource.getConnection(); PreparedStatement pstmt = conn.prepareStatement(sqlDetalle)) {
            pstmt.setLong(1, ventaId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    modeloDetalle.addRow(new Object[]{
                        rs.getBigDecimal("cantidad") + " PZA",
                        rs.getString("producto_nombre"),
                        "$" + rs.getBigDecimal("price")
                    });
                }
            }
        } catch (SQLException e) {
            System.err.println("Error al cargar detalle de venta: " + e.getMessage());
        }

        JScrollPane scrollDetalle = new JScrollPane(tablaDetalle);
        scrollDetalle.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        scrollDetalle.getViewport().setBackground(Color.WHITE);

        JButton btnCerrar = new JButton("Cerrar");
        btnCerrar.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnCerrar.putClientProperty(FlatClientProperties.STYLE, "arc:8; background:#E2E8F0; borderWidth:0; margin:6,16,6,16");
        btnCerrar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnCerrar.addActionListener(e -> dialogoDetalle.dispose());

        JPanel panelSur = new JPanel(new FlowLayout(FlowLayout.RIGHT, 20, 15));
        panelSur.setBackground(new Color(245, 247, 250));
        panelSur.add(btnCerrar);

        dialogoDetalle.add(panelNorteContenedor, BorderLayout.NORTH);
        dialogoDetalle.add(scrollDetalle, BorderLayout.CENTER);
        dialogoDetalle.add(panelSur, BorderLayout.SOUTH);

        dialogoDetalle.setVisible(true);
    }

    private void configurarScrollInfinitoVentas() {
        JScrollPane scroll = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, tablaVentas);
        if (scroll == null) {
            return;
        }
        JScrollBar bar = scroll.getVerticalScrollBar();
        bar.addAdjustmentListener(e -> {
            if (e.getValueIsAdjusting() || cargandoVentas || !hayMasVentas) {
                return;
            }
            int alcance = bar.getValue() + bar.getVisibleAmount();
            if (alcance >= bar.getMaximum() - 80) {
                cargarVentasPersonalizado(ultimoFiltroVentas, true);
            }
        });
    }

    private void configurarScrollInfinitoAbonos() {
        JScrollPane scroll = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, tablaAbonos);
        if (scroll == null) {
            return;
        }
        JScrollBar bar = scroll.getVerticalScrollBar();
        bar.addAdjustmentListener(e -> {
            if (e.getValueIsAdjusting() || cargandoAbonos || !hayMasAbonos) {
                return;
            }
            int alcance = bar.getValue() + bar.getVisibleAmount();
            if (alcance >= bar.getMaximum() - 80) {
                cargarAbonosBD(ultimoFiltroAbonos, true);
            }
        });
    }

    private int enlazarParametrosVentas(PreparedStatement pstmt, String filtro) throws SQLException {
        int index = 1;
        if (!filtro.isEmpty()) {
            pstmt.setString(index++, "%" + filtro + "%");
            pstmt.setString(index++, "%" + filtro + "%");
            pstmt.setString(index++, "%" + filtro + "%");
        }
        if (fechaInicioFiltro != null && fechaFinFiltro != null) {
            pstmt.setDate(index++, java.sql.Date.valueOf(fechaInicioFiltro));
            pstmt.setDate(index++, java.sql.Date.valueOf(fechaFinFiltro));
        }
        if (filtroFormaPago != null && !filtroFormaPago.equals("Todos")) {
            pstmt.setString(index++, filtroFormaPago);
        }
        if (filtroEstado != null && !filtroEstado.equals("Todos")) {
            pstmt.setString(index++, filtroEstado);
        }
        return index;
    }

    private void cargarAbonosBD(String filtro) {
        cargarAbonosBD(filtro, false);
    }

    private void cargarAbonosBD(String filtro, boolean append) {
        if (dataSource == null || cargandoAbonos) {
            return;
        }

        cargandoAbonos = true;
        String filtroLimpio = filtro != null ? filtro : "";

        if (!append) {
            offsetAbonos = 0;
            hayMasAbonos = true;
            ultimoFiltroAbonos = filtroLimpio;
            modeloAbonos.setRowCount(0);
        }

        StringBuilder where = new StringBuilder("WHERE 1=1 ");
        if (filtroEstadoAbonos != null && !filtroEstadoAbonos.equals("Todos")) {
            where.append("AND a.status = ? ");
        }
        if (!filtroLimpio.isEmpty()) {
            where.append("AND (c.nombre LIKE ? OR CAST(a.id AS CHAR) LIKE ? OR v.uuid_venta LIKE ?) ");
        }
        if (fechaInicioFiltroAbonos != null && fechaFinFiltroAbonos != null) {
            where.append("AND DATE(a.fecha_registro) BETWEEN ? AND ? ");
        }

        String sqlTotales = "SELECT COALESCE(SUM(CASE WHEN UPPER(COALESCE(a.status, 'ACTIVO')) IN ('CANCELADO', 'CANCELADA') "
                + "THEN -COALESCE(a.monto, 0) ELSE COALESCE(a.monto, 0) END), 0) AS monto_neto "
                + "FROM abonos a "
                + "LEFT JOIN clientes c ON a.cliente_id = c.id "
                + "LEFT JOIN ventas v ON a.venta_id = v.id " + where;

        String sqlDatos = "SELECT a.id, a.fecha_registro, a.monto, a.status, "
                + "COALESCE(c.nombre, 'Cliente General') AS cliente_nombre, "
                + "COALESCE(v.uuid_venta, 'Sin Venta Asociada') AS folio_venta "
                + "FROM abonos a "
                + "LEFT JOIN clientes c ON a.cliente_id = c.id "
                + "LEFT JOIN ventas v ON a.venta_id = v.id " + where
                + "ORDER BY a.id DESC LIMIT ? OFFSET ?";

        try (Connection conn = dataSource.getConnection()) {
            if (!append) {
                try (PreparedStatement psTot = conn.prepareStatement(sqlTotales)) {
                    enlazarParametrosAbonos(psTot, filtroLimpio);
                    try (ResultSet rsTot = psTot.executeQuery()) {
                        if (rsTot.next()) {
                            BigDecimal montoNeto = rsTot.getBigDecimal("monto_neto");
                            lblTotalAbonosMonto.setText("Total Abonos Filtrados: $"
                                    + (montoNeto != null ? montoNeto.toPlainString() : "0.00"));
                        }
                    }
                }
            }

            int filasEnLote = 0;
            try (PreparedStatement pstmt = conn.prepareStatement(sqlDatos)) {
                int idx = enlazarParametrosAbonos(pstmt, filtroLimpio);
                pstmt.setInt(idx++, TAMANO_LOTE);
                pstmt.setInt(idx, offsetAbonos);

                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        Long idAbono = rs.getLong("id");
                        String fechaRegistro = rs.getString("fecha_registro");
                        BigDecimal montoAbono = rs.getBigDecimal("monto");
                        String statusAbono = rs.getString("status");
                        if (statusAbono == null || statusAbono.isEmpty()) {
                            statusAbono = "ACTIVO";
                        }

                        modeloAbonos.addRow(new Object[]{
                            idAbono,
                            fechaRegistro != null ? fechaRegistro : "",
                            rs.getString("cliente_nombre"),
                            rs.getString("folio_venta"),
                            statusAbono,
                            "$" + (montoAbono != null ? montoAbono.toPlainString() : "0.00")
                        });
                        filasEnLote++;
                    }
                }
            }

            offsetAbonos += filasEnLote;
            hayMasAbonos = (filasEnLote == TAMANO_LOTE);
        } catch (SQLException e) {
            System.err.println("Error al cargar abonos filtrados independientes: " + e.getMessage());
        } finally {
            cargandoAbonos = false;
        }
    }

    private int enlazarParametrosAbonos(PreparedStatement pstmt, String filtro) throws SQLException {
        int index = 1;
        if (filtroEstadoAbonos != null && !filtroEstadoAbonos.equals("Todos")) {
            pstmt.setString(index++, filtroEstadoAbonos);
        }
        if (!filtro.isEmpty()) {
            pstmt.setString(index++, "%" + filtro + "%");
            pstmt.setString(index++, "%" + filtro + "%");
            pstmt.setString(index++, "%" + filtro + "%");
        }
        if (fechaInicioFiltroAbonos != null && fechaFinFiltroAbonos != null) {
            pstmt.setDate(index++, java.sql.Date.valueOf(fechaInicioFiltroAbonos));
            pstmt.setDate(index++, java.sql.Date.valueOf(fechaFinFiltroAbonos));
        }
        return index;
    }

}
