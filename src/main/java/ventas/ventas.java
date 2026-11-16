package ventas;

import clientes.clientInterface;
import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.icons.FlatSearchIcon;
import com.mycompany.chancuellarpuntodeventa.services.dtos.CambioDTO;
import com.mycompany.chancuellarpuntodeventa.services.querys.ventaServicio;
import com.mycompany.chancuellarpuntodeventa.services.dtos.ClienteDTO;
import com.mycompany.chancuellarpuntodeventa.services.dtos.EnvasePrestadoDTO;
import com.mycompany.chancuellarpuntodeventa.services.dtos.ProductoDTO;
import com.mycompany.chancuellarpuntodeventa.services.dtos.VentaDTO;
import com.mycompany.chancuellarpuntodeventa.services.querys.ClienteServicio;
import com.mycompany.chancuellarpuntodeventa.services.querys.ventaServicio;
import com.mycompany.chancuellarpuntodeventa.services.repository.ProductoRepository;
import tools.PlaceholderTextField;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.*;
import java.awt.*;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.StringSelection;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import javax.management.Notification;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Autowired;
import productoFrom.DialogoDetalleProducto;
import productoFrom.ItemProductoCarrito;
import productoFrom.productInterface;
import tools.DialogoPago;
import tools.DialogoPago.DialogoExitoVenta;

@org.springframework.stereotype.Component
public class ventas extends JPanel {

    @org.springframework.beans.factory.annotation.Autowired
    private ProductoRepository productoRepository;

    public static JTextField txtBuscador;
    public static JPanel panelCarritoContenedor;
    public static JPanel panelCardsContenedor;
    public static JLabel lblSubtotal, lblIVA;
    public static JButton btnFinalizar;
    public JTextField txtBuscadorDirecto;
    private JScrollPane scrollCatalogo;
    private List<ProductoDTO> listaProductos = new ArrayList<>();
    private final int COLUMNAS = 4;
    private final Color COLOR_SELECCION = new Color(232, 244, 253);

    private List<VentaEnEspera> ventasEnEsperaList = new ArrayList<>();

    private List<Object> itemsCarritoGlobal = new ArrayList<>(); // Tu carrito de compras actual
    private Object clienteSeleccionadoGlobal = null;             // El cliente seleccionado actualmente
    private BigDecimal totalGlobal = BigDecimal.ZERO;            // El total actual de la venta

    @Autowired
    private caja.CajaService cajaService; // Esto "jala" el servicio automáticamente

    @Autowired
    private ClienteServicio clienteServicio;
    @Autowired
    private ventaServicio ventaServicio;
    private JComboBox<clientInterface.ItemClienteCombo> comboClientes;
    private JTextField txtComentarios;

    public ventas() {
        setLayout(new BorderLayout(10, 10));
        setBackground(new Color(242, 244, 247));
        initComponentes();
        this.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                txtBuscador.requestFocusInWindow();
            }
        });
    }

    @jakarta.annotation.PostConstruct
    private void init() {
        initComponentes();
        cargarProductosCompletos();
        this.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                txtBuscador.requestFocusInWindow();
            }
        });
    }

    private void initComponentes() {
        // --- MOTOR DE DISEÑO Y RENDIMIENTO (2026 PRO) ---
        Color bgMain = new Color(248, 250, 253);
        Color white = Color.WHITE;
        Color greenScanner = new Color(34, 197, 94);
        Color textDark = new Color(15, 23, 42);
        Color textMuted = new Color(100, 116, 139);
        Color borderSoft = new Color(230, 235, 245);
        this.setLayout(new BorderLayout(0, 0));

        int columnasFijas = 4;
        panelCardsContenedor = new JPanel(new GridLayout(0, columnasFijas, 15, 15));
        panelCardsContenedor.setBackground(bgMain);
        panelCardsContenedor.setBorder(new EmptyBorder(20, 10, 20, 10));

        // --- 1. CONTENEDOR DEL CATÁLOGO Y SCROLL TÁCTIL SEGURO ---
        JPanel wrapperCatalogo = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        wrapperCatalogo.setBackground(bgMain);
        wrapperCatalogo.add(panelCardsContenedor);

        scrollCatalogo = new JScrollPane(wrapperCatalogo);
        scrollCatalogo.setBorder(null);
        scrollCatalogo.getViewport().setBackground(bgMain);
        scrollCatalogo.getVerticalScrollBar().setUnitIncrement(35);
        scrollCatalogo.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollCatalogo.setWheelScrollingEnabled(true);

        // Habilitar soporte táctil fluido nativo para barras de desplazamiento en FlatLaf / Windows
        scrollCatalogo.getVerticalScrollBar().putClientProperty("JScrollBar.fastScroll", Boolean.TRUE);

        // --- GESTOR TÁCTIL Y DE ARRASTRE FLUIDO ---
        final Point[] pointHolder = new Point[1];

        wrapperCatalogo.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                pointHolder[0] = e.getPoint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                pointHolder[0] = null;
            }
        });

        wrapperCatalogo.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                if (pointHolder[0] != null) {
                    JViewport viewport = scrollCatalogo.getViewport();
                    Point currentPoint = e.getPoint();
                    int deltaY = pointHolder[0].y - currentPoint.y;

                    Rectangle viewRect = viewport.getViewRect();
                    viewRect.y += deltaY;

                    int maxHeight = wrapperCatalogo.getHeight() - viewRect.height;
                    viewRect.y = Math.max(0, Math.min(viewRect.y, maxHeight));

                    viewport.setViewPosition(new Point(viewRect.x, viewRect.y));
                    pointHolder[0] = new Point(currentPoint.x, currentPoint.y + deltaY);
                }
            }
        });

        // --- BOTONES PROFESIONALES DE SCROLL LATERAL CON DESLIZAMIENTO CONTINUO ---
        JButton btnScrollUp = new JButton("▲") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (getModel().isPressed()) {
                    g2.setColor(new Color(203, 213, 225));
                } else if (getModel().isRollover()) {
                    g2.setColor(new Color(226, 232, 240));
                } else {
                    g2.setColor(Color.WHITE);
                }
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btnScrollUp.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnScrollUp.setForeground(new Color(71, 85, 105));
        btnScrollUp.setPreferredSize(new Dimension(42, 50));
        btnScrollUp.setFocusPainted(false);
        btnScrollUp.setBorderPainted(false);
        btnScrollUp.setContentAreaFilled(false);
        btnScrollUp.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnScrollUp.setBorder(BorderFactory.createLineBorder(new Color(203, 213, 225), 1, true));

        JButton btnScrollDown = new JButton("▼") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (getModel().isPressed()) {
                    g2.setColor(new Color(203, 213, 225));
                } else if (getModel().isRollover()) {
                    g2.setColor(new Color(226, 232, 240));
                } else {
                    g2.setColor(Color.WHITE);
                }
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btnScrollDown.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnScrollDown.setForeground(new Color(71, 85, 105));
        btnScrollDown.setPreferredSize(new Dimension(42, 50));
        btnScrollDown.setFocusPainted(false);
        btnScrollDown.setBorderPainted(false);
        btnScrollDown.setContentAreaFilled(false);
        btnScrollDown.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnScrollDown.setBorder(BorderFactory.createLineBorder(new Color(203, 213, 225), 1, true));

        // Velocidad y temporizadores independientes para desplazamiento continuo
        int scrollStep = 30;

        Timer timerUp = new Timer(25, e -> {
            JScrollBar bar = scrollCatalogo.getVerticalScrollBar();
            int newVal = Math.max(bar.getValue() - scrollStep, bar.getMinimum());
            bar.setValue(newVal);
        });

        Timer timerDown = new Timer(25, e -> {
            JScrollBar bar = scrollCatalogo.getVerticalScrollBar();
            int newVal = Math.min(bar.getValue() + scrollStep, bar.getMaximum());
            bar.setValue(newVal);
        });

        btnScrollUp.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mousePressed(java.awt.event.MouseEvent evt) {
                timerUp.start();
            }

            @Override
            public void mouseReleased(java.awt.event.MouseEvent evt) {
                timerUp.stop();
            }
        });

        btnScrollDown.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mousePressed(java.awt.event.MouseEvent evt) {
                timerDown.start();
            }

            @Override
            public void mouseReleased(java.awt.event.MouseEvent evt) {
                timerDown.stop();
            }
        });

        JPanel panelBotonesScroll = new JPanel();
        panelBotonesScroll.setLayout(new BoxLayout(panelBotonesScroll, BoxLayout.Y_AXIS));
        panelBotonesScroll.setOpaque(false);
        panelBotonesScroll.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));

        btnScrollUp.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnScrollDown.setAlignmentX(Component.CENTER_ALIGNMENT);

        panelBotonesScroll.add(Box.createVerticalGlue());
        panelBotonesScroll.add(btnScrollUp);
        panelBotonesScroll.add(Box.createRigidArea(new Dimension(0, 8)));
        panelBotonesScroll.add(btnScrollDown);
        panelBotonesScroll.add(Box.createVerticalGlue());

        // Panel central que agrupa el catálogo con su scroll y los botones laterales profesionales
        JPanel panelCentroConScroll = new JPanel(new BorderLayout());
        panelCentroConScroll.setBackground(bgMain);
        panelCentroConScroll.add(scrollCatalogo, BorderLayout.CENTER);
        panelCentroConScroll.add(panelBotonesScroll, BorderLayout.EAST);

        // --- 2. CABECERA (BUSCADORES) ---
        JPanel panelCabecera = new JPanel(new GridBagLayout());
        panelCabecera.setBackground(white);
        panelCabecera.setPreferredSize(new Dimension(0, 85));
        panelCabecera.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, borderSoft));
        GridBagConstraints gbc = new GridBagConstraints();

        // Botón Actualizar
        JButton btnActualizar = new JButton("\u27F3");
        btnActualizar.setPreferredSize(new Dimension(45, 42));
        btnActualizar.setFont(new Font("Segoe UI Symbol", Font.BOLD, 20));
        btnActualizar.putClientProperty("JButton.buttonType", "roundRect");
        btnActualizar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnActualizar.addActionListener(e -> {
            txtBuscador.setText("");
            cargarProductosCompletos();
        });

        // Buscador General (Catálogo)
        txtBuscador = new tools.PlaceholderTextField("");
        txtBuscador.setPreferredSize(new Dimension(280, 42));
        txtBuscador.setFont(new Font("Segoe UI", Font.PLAIN, 14));

        // Botón de Limpieza (X) Mejorado
        JButton btnClear = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int size = Math.min(getWidth(), getHeight()) - 6;
                int x = (getWidth() - size) / 2;
                int y = (getHeight() - size) / 2;

                if (getModel().isRollover()) {
                    g2.setColor(new Color(226, 232, 240));
                    g2.fillRoundRect(x, y, size, size, 8, 8);
                } else if (getModel().isPressed()) {
                    g2.setColor(new Color(203, 213, 225));
                    g2.fillRoundRect(x, y, size, size, 8, 8);
                }

                g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(new Color(71, 85, 105));

                int padding = size / 4;
                g2.drawLine(x + padding, y + padding, x + size - padding, y + size - padding);
                g2.drawLine(x + size - padding, y + padding, x + padding, y + size - padding);

                g2.dispose();
            }
        };

        btnClear.setPreferredSize(new Dimension(36, 36));
        btnClear.setFocusable(false);
        btnClear.setBorderPainted(false);
        btnClear.setContentAreaFilled(false);
        btnClear.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnClear.setToolTipText("Limpiar búsqueda");

        btnClear.addActionListener(e -> {
            txtBuscador.setText("");
            txtBuscador.requestFocusInWindow();
        });

        txtBuscador.putClientProperty("JTextField.trailingComponent", btnClear);
        txtBuscador.putClientProperty("JTextField.showClearButton", false);
        txtBuscador.putClientProperty("JComponent.roundRect", true);
        txtBuscador.putClientProperty("JTextField.padding", new Insets(0, 12, 0, 10));

        // --- DEFINICIÓN DE COLORES PARA BUSCADOR DIRECTO ---
        Color emeraldBG = new Color(240, 253, 244);
        Color emeraldBorder = new Color(34, 197, 94);
        Color emeraldText = new Color(21, 128, 61);

        // Buscador Directo por SKU
        txtBuscadorDirecto = new PlaceholderTextField("");
        txtBuscadorDirecto.setPreferredSize(new Dimension(260, 42));
        txtBuscadorDirecto.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 14));
        txtBuscadorDirecto.setForeground(emeraldText);
        txtBuscadorDirecto.setBackground(emeraldBG);
        txtBuscadorDirecto.putClientProperty("JTextField.placeholderText", "Ingrese el SKU");
        txtBuscadorDirecto.putClientProperty("JTextField.leadingIcon", new com.formdev.flatlaf.icons.FlatSearchWithHistoryIcon());
        txtBuscadorDirecto.putClientProperty("JComponent.roundRect", true);
        txtBuscadorDirecto.putClientProperty("JTextField.outlineColor", emeraldBorder);
        txtBuscadorDirecto.putClientProperty("JTextField.focusedBackground", Color.WHITE);
        txtBuscadorDirecto.putClientProperty("JTextField.showClearButton", true);
        txtBuscadorDirecto.putClientProperty("JTextField.padding", new Insets(0, 10, 0, 10));
        txtBuscadorDirecto.addActionListener(e -> buscarYAgregarDirecto());

        // Acción de la tecla ESCAPE
        Action finalizarVentaAction = new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (btnFinalizar.isEnabled()) {
                    btnFinalizar.doClick();
                } else {
                    txtBuscador.putClientProperty("JComponent.outline", "error");
                    Timer timer = new Timer(500, ex -> txtBuscador.putClientProperty("JComponent.outline", null));
                    timer.setRepeats(false);
                    timer.start();
                }
            }
        };

        this.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "finalizarVenta"
        );
        this.getActionMap().put("finalizarVenta", finalizarVentaAction);

        // --- DISTRIBUCIÓN EN LA CABECERA (GRIDBAGCONSTRAINTS) ---
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.NONE;

        // 1. Botón Actualizar
        gbc.gridx = 0;
        gbc.weightx = 0.0;
        gbc.insets = new Insets(0, 15, 0, 10);
        panelCabecera.add(btnActualizar, gbc);

        // 2. Buscador General
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(0, 0, 0, 15);
        panelCabecera.add(txtBuscador, gbc);

        // 3. Buscador Directo por SKU
        gbc.gridx = 2;
        gbc.weightx = 0.0;
        gbc.fill = GridBagConstraints.NONE;
        gbc.insets = new Insets(0, 0, 0, 15);
        panelCabecera.add(txtBuscadorDirecto, gbc);

        // --- PANEL DERECHO: PRODUCTO RÁPIDO + ESPERA + MENÚ ---
        JPanel panelAccionesDerecha = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        panelAccionesDerecha.setBackground(white);

        // Botón de Producto Rápido con ícono de rayo
        JButton btnProductoRapidoIcon = new JButton("⚡");
        btnProductoRapidoIcon.setToolTipText("Producto Rápido");
        btnProductoRapidoIcon.setPreferredSize(new Dimension(42, 42));
        btnProductoRapidoIcon.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 15));
        btnProductoRapidoIcon.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnProductoRapidoIcon.putClientProperty("JButton.buttonType", "roundRect");
        btnProductoRapidoIcon.addActionListener(e -> abrirDialogoProductoRapido());

        JButton btnPonerEsperaIcon = new JButton("⏸");
        btnPonerEsperaIcon.setToolTipText("Poner venta en espera");
        btnPonerEsperaIcon.setPreferredSize(new Dimension(42, 42));
        btnPonerEsperaIcon.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 15));
        btnPonerEsperaIcon.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnPonerEsperaIcon.putClientProperty("JButton.buttonType", "roundRect");
        btnPonerEsperaIcon.addActionListener(e -> ponerVentaActualEnEspera());

        JButton btnVerEsperaIcon = new JButton("⏳");
        btnVerEsperaIcon.setToolTipText("Ver ventas en espera");
        btnVerEsperaIcon.setPreferredSize(new Dimension(42, 42));
        btnVerEsperaIcon.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 15));
        btnVerEsperaIcon.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnVerEsperaIcon.putClientProperty("JButton.buttonType", "roundRect");
        btnVerEsperaIcon.addActionListener(e -> abrirDialogoVentasEnEspera());

        panelAccionesDerecha.add(btnProductoRapidoIcon);
        panelAccionesDerecha.add(btnPonerEsperaIcon);
        panelAccionesDerecha.add(btnVerEsperaIcon);

        JPanel panelExtremoDerecho = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        panelExtremoDerecho.setBackground(white);
        panelExtremoDerecho.add(panelAccionesDerecha);

        configurarMenuOpciones(panelExtremoDerecho, new GridBagConstraints());

        // 4. Panel de Acciones Derechos en la cabecera
        gbc.gridx = 3;
        gbc.weightx = 0.0;
        gbc.fill = GridBagConstraints.NONE;
        gbc.insets = new Insets(0, 0, 0, 15);
        panelCabecera.add(panelExtremoDerecho, gbc);

        // --- 3. PANEL CHECKOUT ---
        JPanel panelCheckout = new JPanel(new BorderLayout());
        panelCheckout.setPreferredSize(new Dimension(430, 0));
        panelCheckout.setBackground(white);
        panelCheckout.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, borderSoft));

        comboClientes = new JComboBox<>();
        comboClientes.addItem(new clientInterface.ItemClienteCombo(null, "Público General"));
        cargarClientesBD(comboClientes);

        txtComentarios = new JTextField();

        btnFinalizar = new JButton("$ 0.00 MXN");
        btnFinalizar.setBackground(new Color(200, 200, 200));
        btnFinalizar.setForeground(Color.WHITE);
        btnFinalizar.setFont(new Font("Segoe UI Black", Font.PLAIN, 26));
        btnFinalizar.setPreferredSize(new Dimension(0, 70));
        btnFinalizar.setBorder(null);
        btnFinalizar.setFocusPainted(false);
        btnFinalizar.setEnabled(false);
        btnFinalizar.putClientProperty("JButton.buttonType", "roundRect");
        btnFinalizar.addActionListener(e -> finalizarVenta());

        btnFinalizar.addPropertyChangeListener("text", evt -> {
            String texto = btnFinalizar.getText().replaceAll("[^0-9.]", "");
            try {
                double valor = Double.parseDouble(texto);
                if (valor > 0) {
                    btnFinalizar.setEnabled(true);
                    btnFinalizar.setBackground(new Color(34, 197, 94));
                    btnFinalizar.setCursor(new Cursor(Cursor.HAND_CURSOR));
                } else {
                    btnFinalizar.setEnabled(false);
                    btnFinalizar.setBackground(new Color(200, 200, 200));
                    btnFinalizar.setCursor(new Cursor(Cursor.DEFAULT_CURSOR));
                }
            } catch (Exception ex) {
                btnFinalizar.setEnabled(false);
            }
        });

        panelCarritoContenedor = new JPanel();
        panelCarritoContenedor.setLayout(new BoxLayout(panelCarritoContenedor, BoxLayout.Y_AXIS));
        panelCarritoContenedor.setBackground(white);

        JPanel wrapperCarrito = new JPanel(new BorderLayout());
        wrapperCarrito.setBackground(white);
        wrapperCarrito.add(panelCarritoContenedor, BorderLayout.NORTH);

        JScrollPane scrollCarrito = new JScrollPane(wrapperCarrito);
        scrollCarrito.setBorder(null);
        scrollCarrito.getViewport().setBackground(white);
        scrollCarrito.getVerticalScrollBar().setUnitIncrement(25);
        scrollCarrito.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        // --- 4. PIE DE PAGO ---
        JPanel pPieVenta = new JPanel(new GridBagLayout());
        pPieVenta.setBackground(white);
        pPieVenta.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(2, 0, 0, 0, new Color(235, 238, 242)),
                BorderFactory.createEmptyBorder(20, 40, 20, 40)
        ));

        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1.0;

        lblSubtotal = new JLabel("$ 0.00");
        lblSubtotal.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 19));
        lblSubtotal.setHorizontalAlignment(SwingConstants.RIGHT);

        lblIVA = new JLabel("$ 0.00");
        lblIVA.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 19));
        lblIVA.setHorizontalAlignment(SwingConstants.RIGHT);

        JLabel tSub = new JLabel("Subtotal Neto:");
        tSub.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        tSub.setForeground(textMuted);

        JLabel tIva = new JLabel("Impuestos (16%):");
        tIva.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        tIva.setForeground(textMuted);

        g.gridy = 0;
        pPieVenta.add(tSub, g);
        pPieVenta.add(lblSubtotal, g);
        g.gridy = 1;
        g.insets = new Insets(10, 0, 15, 0);
        pPieVenta.add(tIva, g);
        pPieVenta.add(lblIVA, g);

        panelCheckout.add(scrollCarrito, BorderLayout.CENTER);
        panelCheckout.add(pPieVenta, BorderLayout.SOUTH);
        panelCheckout.add(btnFinalizar, BorderLayout.PAGE_END);

        // --- ENSAMBLAJE FINAL ---
        this.add(panelCabecera, BorderLayout.NORTH);
        this.add(panelCentroConScroll, BorderLayout.CENTER);
        this.add(panelCheckout, BorderLayout.EAST);

        txtBuscador.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                update();
            }

            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                update();
            }

            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                update();
            }

            private void update() {
                SwingUtilities.invokeLater(() -> filtrarCatalogo(txtBuscador.getText()));
            }
        });
    }

    private void abrirDialogoCliente() {
        // 1. Obtener todos los clientes de la BD previamente
        List<ClienteDTO> listaClientesOriginales = new ArrayList<>();
        if (clienteServicio != null) {
            try {
                List<ClienteDTO> clientes = clienteServicio.obtenerTodosLosClientes();
                if (clientes != null) {
                    listaClientesOriginales.add(null); // Público General por defecto
                    for (ClienteDTO c : clientes) {
                        String nombre = c.getNombre() != null ? c.getNombre().trim() : "";
                        if (!nombre.equalsIgnoreCase("público general") && !nombre.equalsIgnoreCase("publico general")) {
                            listaClientesOriginales.add(c);
                        }
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        // Detectar qué ID de cliente está seleccionado actualmente en el combo principal
        Long idClienteActualSeleccionado = null;
        if (comboClientes != null && comboClientes.getSelectedItem() != null) {
            Object seleccionado = comboClientes.getSelectedItem();
            if (seleccionado instanceof clientInterface.ItemClienteCombo itemCombo) {
                idClienteActualSeleccionado = itemCombo.getId(); // Será null si es Público General
            }
        }

        // 2. Creamos y configuramos el diálogo flotante con mayor tamaño (520x420)
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Seleccionar Cliente", true);
        dialog.setSize(520, 420);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout(0, 0));

        JPanel panelPrincipal = new JPanel(new BorderLayout(12, 12));
        panelPrincipal.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        panelPrincipal.setBackground(Color.WHITE);

        // --- ENCABEZADO: Título y Buscador ---
        JPanel panelNorte = new JPanel(new BorderLayout(8, 8));
        panelNorte.setOpaque(false);

        JLabel lblTitulo = new JLabel("Buscar y Seleccionar Cliente:");
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblTitulo.setForeground(new Color(30, 41, 59));

        JTextField txtFiltro = new JTextField();
        txtFiltro.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtFiltro.putClientProperty("JTextField.placeholderText", "Escribe el nombre o teléfono del cliente...");
        txtFiltro.putClientProperty("JTextField.showClearButton", true);
        txtFiltro.setPreferredSize(new Dimension(0, 38));

        panelNorte.add(lblTitulo, BorderLayout.NORTH);
        panelNorte.add(txtFiltro, BorderLayout.CENTER);

        // --- TABLA DE CLIENTES ---
        String[] columnas = {"ID", "Nombre del Cliente", "Teléfono"};
        javax.swing.table.DefaultTableModel modeloTabla = new javax.swing.table.DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        javax.swing.JTable tablaClientes = new javax.swing.JTable(modeloTabla);
        tablaClientes.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tablaClientes.setRowHeight(32);
        tablaClientes.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        tablaClientes.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tablaClientes.getColumnModel().getColumn(0).setMaxWidth(60);

        // Variables empaquetadas para uso seguro dentro de la lambda
        final Long idBusqueda = idClienteActualSeleccionado;
        int[] filaASeleccionar = {0};

        // Función para llenar la tabla dinámicamente
        Runnable actualizarTabla = () -> {
            modeloTabla.setRowCount(0);
            String filtro = txtFiltro.getText().toLowerCase().trim();
            int indexEnTabla = 0;

            for (ClienteDTO c : listaClientesOriginales) {
                if (c == null) {
                    if (filtro.isEmpty() || "público general".contains(filtro)) {
                        modeloTabla.addRow(new Object[]{"-", "Público General", "N/A"});
                        if (idBusqueda == null) {
                            filaASeleccionar[0] = indexEnTabla;
                        }
                        indexEnTabla++;
                    }
                } else {
                    String nombre = c.getNombre() != null ? c.getNombre() : "";
                    String telefono = c.getTelefono() != null ? c.getTelefono() : "";

                    if (filtro.isEmpty() || nombre.toLowerCase().contains(filtro) || telefono.toLowerCase().contains(filtro)) {
                        modeloTabla.addRow(new Object[]{c.getId(), nombre, telefono});
                        if (idBusqueda != null && c.getId().equals(idBusqueda)) {
                            filaASeleccionar[0] = indexEnTabla;
                        }
                        indexEnTabla++;
                    }
                }
            }

            // Seleccionar la fila correspondiente de forma automática
            if (modeloTabla.getRowCount() > 0) {
                int filaDestino = Math.min(filaASeleccionar[0], modeloTabla.getRowCount() - 1);
                tablaClientes.setRowSelectionInterval(filaDestino, filaDestino);
                tablaClientes.scrollRectToVisible(tablaClientes.getCellRect(filaDestino, 0, true));
            }
        };

        // Ejecutar carga inicial
        actualizarTabla.run();

        // Escucha en tiempo real para el buscador
        txtFiltro.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                actualizarTabla.run();
            }

            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                actualizarTabla.run();
            }

            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                actualizarTabla.run();
            }
        });

        javax.swing.JScrollPane scrollPane = new javax.swing.JScrollPane(tablaClientes);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(226, 232, 240), 1));

        // --- BOTÓN DE ACCIÓN ---
        JButton btnAceptar = new JButton("Seleccionar Cliente");
        btnAceptar.setBackground(new Color(16, 185, 129));
        btnAceptar.setForeground(Color.WHITE);
        btnAceptar.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnAceptar.setPreferredSize(new Dimension(0, 42));
        btnAceptar.setCursor(new Cursor(Cursor.HAND_CURSOR));

        Runnable seleccionarYSalir = () -> {
            int filaSeleccionada = tablaClientes.getSelectedRow();
            if (filaSeleccionada != -1) {
                Object idObj = modeloTabla.getValueAt(filaSeleccionada, 0);

                if (idObj instanceof Long idClienteReal) {
                    for (ClienteDTO c : listaClientesOriginales) {
                        if (c != null && c.getId().equals(idClienteReal)) {

                            // ==========================================================
                            // 1. VALIDACIÓN DE DEUDA FINANCIERA
                            // ==========================================================
                            BigDecimal saldoDeudor = BigDecimal.ZERO;
                            try {
                                if (c.getDeudaActual() != null) {
                                    saldoDeudor = c.getDeudaActual();
                                }
                            } catch (Exception ex) {
                                ex.printStackTrace();
                            }

                            // ==========================================================
                            // 2. VALIDACIÓN DE ENVASE(S) PRESTADO(S) USANDO LA MISMA QUERY
                            // ==========================================================
                            int totalEnvasesPrestados = 0;
                            StringBuilder detalleEnvasesHtml = new StringBuilder();
                            try {
                                // Consultamos directamente los detalles pendientes de este cliente desde el servicio
                                List<ventaServicio.DetalleEnvaseDTO> listaDetalleEnvases = ventaServicio.obtenerDetalleEnvasesCliente(c.getId());

                                if (listaDetalleEnvases != null && !listaDetalleEnvases.isEmpty()) {
                                    for (ventaServicio.DetalleEnvaseDTO det : listaDetalleEnvases) {
                                        BigDecimal cantidad = det.getCantidadPendiente() != null ? det.getCantidadPendiente() : BigDecimal.ZERO;
                                        totalEnvasesPrestados += cantidad.intValue();
                                        detalleEnvasesHtml.append("• ").append(cantidad).append(" ").append(det.getNombreProducto()).append(" Prestado<br>");
                                    }
                                }
                            } catch (Exception ex) {
                                ex.printStackTrace();
                            }

                            boolean tieneDeuda = saldoDeudor.compareTo(BigDecimal.ZERO) > 0;
                            boolean tieneEnvases = totalEnvasesPrestados > 0 || detalleEnvasesHtml.length() > 0;

                            // Si tiene adeudos o envases prestados, mostramos la alerta unificada
                            if (tieneDeuda || tieneEnvases) {
                                JDialog dialogoAviso = new JDialog(dialog, "Aviso: Adeudos y Envases Prestados", true);
                                dialogoAviso.setSize(495, 380);
                                dialogoAviso.setLocationRelativeTo(dialog);
                                dialogoAviso.setLayout(new BorderLayout());
                                dialogoAviso.getContentPane().setBackground(Color.WHITE);

                                JPanel panelContenido = new JPanel(new BorderLayout(12, 12));
                                panelContenido.setBackground(Color.WHITE);
                                panelContenido.setBorder(new EmptyBorder(22, 22, 18, 22));

                                JLabel lblMensaje = new JLabel(
                                        "<html><body style='color: #0F172A; font-family: Segoe UI;'>"
                                        + "<b style='font-size: 14px; color: #DC2626;'>⚠️ ¡Atención! Pendientes Activos del Cliente</b><br>"
                                        + "<p style='margin-top: 4px; color: #475569; font-size: 12px;'>El cliente <b>" + c.getNombre() + "</b> registra adeudos o envases sin retornar.</p>"
                                        + "</body></html>"
                                );

                                JPanel panelTarjetasCentro = new JPanel(new GridLayout(tieneDeuda && tieneEnvases ? 2 : 1, 1, 0, 8));
                                panelTarjetasCentro.setOpaque(false);

                                // Tarjeta de Deuda Financiera
                                if (tieneDeuda) {
                                    JPanel panelDeudaCard = new JPanel(new BorderLayout(4, 4));
                                    panelDeudaCard.setBackground(new Color(254, 242, 242));
                                    panelDeudaCard.setBorder(BorderFactory.createCompoundBorder(
                                            BorderFactory.createLineBorder(new Color(254, 202, 202), 1, true),
                                            new EmptyBorder(10, 14, 10, 14)
                                    ));
                                    panelDeudaCard.putClientProperty(FlatClientProperties.STYLE, "arc:10");

                                    JLabel lblDeudaTitulo = new JLabel("DEUDA ACTUAL EN SISTEMA");
                                    lblDeudaTitulo.setFont(new Font("Segoe UI", Font.BOLD, 11));
                                    lblDeudaTitulo.setForeground(new Color(220, 38, 38));

                                    JLabel lblDeudaValor = new JLabel("$" + String.format("%.2f", saldoDeudor) + " MXN");
                                    lblDeudaValor.setFont(new Font("Segoe UI", Font.BOLD, 22));
                                    lblDeudaValor.setForeground(new Color(185, 28, 28));

                                    panelDeudaCard.add(lblDeudaTitulo, BorderLayout.NORTH);
                                    panelDeudaCard.add(lblDeudaValor, BorderLayout.CENTER);
                                    panelTarjetasCentro.add(panelDeudaCard);
                                }

                                // Tarjeta de Envases Prestados con el detalle exacto de la BD en viñetas
                                if (tieneEnvases) {
                                    JPanel panelEnvasesCard = new JPanel(new BorderLayout(4, 4));
                                    panelEnvasesCard.setBackground(new Color(255, 251, 235));
                                    panelEnvasesCard.setBorder(BorderFactory.createCompoundBorder(
                                            BorderFactory.createLineBorder(new Color(253, 230, 138), 1, true),
                                            new EmptyBorder(10, 14, 10, 14)
                                    ));
                                    panelEnvasesCard.putClientProperty(FlatClientProperties.STYLE, "arc:10");

                                    JLabel lblEnvasesTitulo = new JLabel("ENVASES PRESTADOS PENDIENTES");
                                    lblEnvasesTitulo.setFont(new Font("Segoe UI", Font.BOLD, 11));
                                    lblEnvasesTitulo.setForeground(new Color(180, 83, 9));

                                    String htmlEnvases = "<html><body style='color: #92400E; font-family: Segoe UI; font-size: 12px; font-weight: bold;'>"
                                            + totalEnvasesPrestados + " pzas. prestadas<br>"
                                            + "<span style='font-weight: normal; font-size: 11px;'>" + detalleEnvasesHtml.toString() + "</span>"
                                            + "</body></html>";

                                    JLabel lblEnvasesValor = new JLabel(htmlEnvases);

                                    panelEnvasesCard.add(lblEnvasesTitulo, BorderLayout.NORTH);
                                    panelEnvasesCard.add(lblEnvasesValor, BorderLayout.CENTER);
                                    panelTarjetasCentro.add(panelEnvasesCard);
                                }

                                JPanel panelCentroMensaje = new JPanel(new BorderLayout(0, 10));
                                panelCentroMensaje.setOpaque(false);
                                panelCentroMensaje.add(lblMensaje, BorderLayout.NORTH);
                                panelCentroMensaje.add(panelTarjetasCentro, BorderLayout.CENTER);

                                panelContenido.add(panelCentroMensaje, BorderLayout.CENTER);

                                // Botones inferiores profesionales
                                JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
                                panelBotones.setOpaque(false);

                                JButton btnNo = new JButton("Cancelar");
                                btnNo.setFont(new Font("Segoe UI", Font.BOLD, 12));
                                btnNo.putClientProperty(FlatClientProperties.STYLE, "arc:8; background:#F1F5F9; foreground:#475569; borderWidth:0; margin:6,16,6,16; hoverBackground:#E2E8F0");
                                btnNo.setCursor(new Cursor(Cursor.HAND_CURSOR));

                                JButton btnSi = new JButton("Continuar Venta");
                                btnSi.setFont(new Font("Segoe UI", Font.BOLD, 12));
                                btnSi.putClientProperty(FlatClientProperties.STYLE, "arc:8; background:#4F46E5; foreground:#FFFFFF; borderWidth:0; margin:6,16,6,16; hoverBackground:#4338CA");
                                btnSi.setCursor(new Cursor(Cursor.HAND_CURSOR));

                                final boolean[] continuarVenta = {false};

                                btnNo.addActionListener(e -> {
                                    continuarVenta[0] = false;
                                    dialogoAviso.dispose();
                                });

                                btnSi.addActionListener(e -> {
                                    continuarVenta[0] = true;
                                    dialogoAviso.dispose();
                                });

                                panelBotones.add(btnNo);
                                panelBotones.add(btnSi);

                                panelContenido.add(panelBotones, BorderLayout.SOUTH);
                                dialogoAviso.add(panelContenido);
                                dialogoAviso.setVisible(true);

                                if (!continuarVenta[0]) {
                                    return; // Cancela la selección si el usuario decide no continuar
                                }
                            }
                            // ==========================================================

                            comboClientes.removeAllItems();
                            comboClientes.addItem(new clientInterface.ItemClienteCombo(c.getId(), c.getNombre()));
                            break;
                        }
                    }
                } else {
                    comboClientes.removeAllItems();
                    comboClientes.addItem(new clientInterface.ItemClienteCombo(null, "Público General"));
                }
            }
            dialog.dispose();
        };

        btnAceptar.addActionListener(e -> seleccionarYSalir.run());
        tablaClientes.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                if (evt.getClickCount() == 2) {
                    seleccionarYSalir.run();
                }
            }
        });

        panelPrincipal.add(panelNorte, BorderLayout.NORTH);
        panelPrincipal.add(scrollPane, BorderLayout.CENTER);
        panelPrincipal.add(btnAceptar, BorderLayout.SOUTH);

        dialog.add(panelPrincipal);
        dialog.setVisible(true);
    }

    private void abrirDialogoComentario() {
        // 1. Creamos y configuramos el diálogo con mayor tamaño (480x320) para dar comodidad
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Comentarios de Venta", true);
        dialog.setSize(480, 320);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout(0, 0));

        // Panel Principal con diseño limpio y moderno
        JPanel panelPrincipal = new JPanel(new BorderLayout(12, 12));
        panelPrincipal.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        panelPrincipal.setBackground(Color.WHITE);

        // --- ENCABEZADO: Título descriptivo ---
        JLabel lbl = new JLabel("Ingrese notas o referencia para el ticket/venta:");
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lbl.setForeground(new Color(30, 41, 59));

        // --- ÁREA DE TEXTO MULTILÍNEA ---
        JTextArea txtAreaTemp = new JTextArea(txtComentarios.getText());
        txtAreaTemp.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtAreaTemp.setLineWrap(true);          // Ajusta el texto al ancho del cuadro
        txtAreaTemp.setWrapStyleWord(true);     // Evita que corte palabras a la mitad
        txtAreaTemp.setMargin(new Insets(8, 8, 8, 8));

        // Envolvemos el JTextArea en un JScrollPane para que aparezca la barra de desplazamiento si escriben mucho
        JScrollPane scrollPane = new JScrollPane(txtAreaTemp);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(226, 232, 240), 1));

        // --- BOTÓN DE ACCIÓN ---
        JButton btnGuardar = new JButton("Guardar Nota");
        btnGuardar.setBackground(new Color(16, 185, 129)); // Verde moderno
        btnGuardar.setForeground(Color.WHITE);
        btnGuardar.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnGuardar.setPreferredSize(new Dimension(0, 42));
        btnGuardar.setCursor(new Cursor(Cursor.HAND_CURSOR));

        btnGuardar.addActionListener(e -> {
            txtComentarios.setText(txtAreaTemp.getText());
            dialog.dispose();
        });

        // Ensamblaje ordenado en el panel principal
        panelPrincipal.add(lbl, BorderLayout.NORTH);
        panelPrincipal.add(scrollPane, BorderLayout.CENTER);
        panelPrincipal.add(btnGuardar, BorderLayout.SOUTH);

        dialog.add(panelPrincipal);
        dialog.setVisible(true);
    }

    private void cargarClientesBD(JComboBox<clientInterface.ItemClienteCombo> combo) {
        if (clienteServicio == null) {
            return; // Evita el null pointer si Spring aún lo está inyectando
        }
        try {
            // 1. Limpiamos los elementos anteriores para evitar duplicados o datos viejos
            combo.removeAllItems();

            // 2. Opcional: Volvemos a asegurar que "Público General" esté siempre fijo al inicio
            combo.addItem(new clientInterface.ItemClienteCombo(null, "Público General"));

            // 3. Traemos la lista actualizada desde la base de datos
            List<ClienteDTO> clientes = clienteServicio.obtenerTodosLosClientes();
            if (clientes != null) {
                for (ClienteDTO c : clientes) {
                    // Evitamos duplicar "Público General" si ya viene guardado en la BD
                    String nombre = c.getNombre() != null ? c.getNombre().trim() : "";
                    if (!nombre.equalsIgnoreCase("público general") && !nombre.equalsIgnoreCase("publico general")) {
                        combo.addItem(new clientInterface.ItemClienteCombo(c.getId(), c.getNombre()));
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void buscarYAgregarDirecto() {
        String query = txtBuscadorDirecto.getText().trim().toLowerCase();

        if (query.isEmpty()) {
            return;
        }

        ProductoDTO mejorCandidato = null;
        double mayorPuntaje = 0.0;

        for (ProductoDTO p : listaProductos) {
            String sku = p.getSku() != null ? p.getSku().toLowerCase() : "";
            String nombre = p.getName() != null ? p.getName().toLowerCase() : "";

            // 1. Coincidencia exacta de SKU (Prioridad absoluta para códigos de barras)
            if (sku.equals(query)) {
                mejorCandidato = p;
                mayorPuntaje = 100.0;
                break;
            }

            double puntajeActual = 0.0;

            // 2. Coincidencia exacta de nombre
            if (nombre.equals(query)) {
                puntajeActual = 95.0;
            } // 3. Coincidencia parcial (Contiene la frase o letras)
            else if (nombre.contains(query)) {
                puntajeActual = 85.0;
                if (nombre.startsWith(query)) {
                    puntajeActual = 90.0;
                }
            } // 4. Búsqueda avanzada tolerante a faltas de ortografía extremas (Ej: "sigarros" -> "cigarros")
            else {
                String[] palabrasQuery = query.split("\\s+");
                String[] palabrasNombre = nombre.split("\\s+");
                double puntajeTotalPalabras = 0.0;
                int palabrasEvaluadas = 0;

                for (String qWord : palabrasQuery) {
                    if (qWord.length() < 1) {
                        continue; // Permitir evaluar incluso desde una letra
                    }
                    palabrasEvaluadas++;
                    double mejorSimilitudPalabra = 0.0;

                    for (String nWord : palabrasNombre) {
                        // Calculamos la similitud de Levenshtein entre la palabra buscada y las del producto
                        double similitud = calcularSimilitud(qWord, nWord);

                        // Si contiene la subcadena o la similitud es alta (ej. 60% o más, detecta "sigarro" vs "cigarros")
                        if (nWord.contains(qWord) || qWord.contains(nWord) || similitud >= 0.60) {
                            double currentScore = similitud * 100.0;
                            if (currentScore > mejorSimilitudPalabra) {
                                mejorSimilitudPalabra = currentScore;
                            }
                        }
                    }
                    puntajeTotalPalabras += mejorSimilitudPalabra;
                }

                if (palabrasEvaluadas > 0) {
                    puntajeActual = puntajeTotalPalabras / palabrasEvaluadas;
                }
            }

            // Nos quedamos con el producto que obtenga el puntaje más alto
            if (puntajeActual > mayorPuntaje) {
                mayorPuntaje = puntajeActual;
                mejorCandidato = p;
            }
        }

        // Umbral de aceptación flexible (mayor a 55.0 para atrapar errores ortográficos pero evitar basura)
        if (mejorCandidato != null && mayorPuntaje >= 55.0) {
            // Usamos alSeleccionarProducto para respetar la lógica de granel o cantidad
            alSeleccionarProducto(mejorCandidato);

            // Limpieza y enfoque para el próximo escaneo
            txtBuscadorDirecto.setText("");
            txtBuscadorDirecto.requestFocusInWindow();
        } else {
            // Feedback visual si no hay ninguna coincidencia razonable
            JOptionPane.showMessageDialog(this,
                    "No se encontró ningún producto parecido a: " + query,
                    "Producto no encontrado",
                    JOptionPane.ERROR_MESSAGE);
            txtBuscadorDirecto.selectAll();
        }
    }

// Método auxiliar integrado para calcular similitud de palabras (Tolerancia a faltas de ortografía)
    private double calcularSimilitud(String s1, String s2) {
        int longer = s1.length();
        int shorter = s2.length();
        if (longer < shorter) {
            longer = s2.length();
            shorter = s1.length();
        }
        if (longer == 0) {
            return 1.0;
        }
        return (longer - editarDistancia(s1, shorter == s1.length() ? s2 : s1)) / (double) longer;
    }

    private int editarDistancia(String s1, String s2) {
        s1 = s1.toLowerCase();
        s2 = s2.toLowerCase();
        int[] costs = new int[s2.length() + 1];
        for (int i = 0; i <= s1.length(); i++) {
            int lastValue = i;
            for (int j = 0; j <= s2.length(); j++) {
                if (i == 0) {
                    costs[j] = j;
                } else {
                    if (j > 0) {
                        int newValue = costs[j - 1];
                        if (s1.charAt(i - 1) != s2.charAt(j - 1)) {
                            newValue = Math.min(Math.min(newValue, lastValue), costs[j]) + 1;
                        }
                        costs[j - 1] = lastValue;
                        lastValue = newValue;
                    }
                }
            }
            if (i > 0) {
                costs[s2.length()] = lastValue;
            }
        }
        return costs[s2.length()];
    }

    private void configurarMenuOpciones(JPanel panelCabecera, GridBagConstraints gbc) {
        // 1. Botón "Más" con diseño limpio y minimalista
        JButton btnMas = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // Efecto de botón sutil y elegante al pasar el cursor
                if (getModel().isPressed()) {
                    g2.setColor(new Color(203, 213, 225));
                } else if (getModel().isRollover()) {
                    g2.setColor(new Color(226, 232, 240));
                } else {
                    g2.setColor(new Color(248, 250, 252));
                }
                g2.fillRoundRect(4, 4, getWidth() - 8, getHeight() - 8, 12, 12);

                // Dibujar los 3 puntos con un color contrastante y elegante
                g2.setColor(new Color(51, 65, 85));
                int x = getWidth() / 2 - 2;
                int yCenter = getHeight() / 2;

                g2.fillOval(x, yCenter - 7, 4, 4);
                g2.fillOval(x, yCenter - 1, 4, 4);
                g2.fillOval(x, yCenter + 5, 4, 4);
                g2.dispose();
            }
        };

        btnMas.setPreferredSize(new Dimension(44, 44));
        btnMas.setBorderPainted(false);
        btnMas.setContentAreaFilled(false);
        btnMas.setFocusPainted(false);
        btnMas.setCursor(new Cursor(Cursor.HAND_CURSOR));

        // 2. Menú desplegable estilo "Card" moderna (Fondo blanco limpio, sombras y bordes suaves)
        JPopupMenu menu = new JPopupMenu() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // Fondo principal blanco puro
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);

                // Borde exterior fino y elegante
                g2.setColor(new Color(226, 232, 240));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.dispose();
            }
        };

        menu.setOpaque(false);
        menu.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        // Tipografía limpia y legible
        Font fontMenu = new Font("Segoe UI", Font.PLAIN, 14);

        // --- NUEVA OPCIÓN: Producto Rápido ---
        // --- NUEVA OPCIÓN: Producto Rápido con Icono Vectorial Nativo ---
        JMenuItem itemProductoRapido = new JMenuItem("Producto Rápido", new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // Color amarillo/ámbar brillante para el rayo
                g2.setColor(new Color(234, 179, 8));

                // Coordenadas del icono vectorial de rayo (16x16 píxeles)
                int[] xPoints = {x + 9, x + 3, x + 8, x + 6, x + 13, x + 7, x + 10};
                int[] yPoints = {y + 1, y + 8, y + 8, y + 15, y + 7, y + 7, y + 1};
                g2.fillPolygon(xPoints, yPoints, 7);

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
        });

        estilizarItemModoClaro(itemProductoRapido, fontMenu);
        itemProductoRapido.addActionListener(e -> abrirDialogoProductoRapido());

        // --- OPCIÓN 1: Seleccionar Cliente ---
        JMenuItem itemCliente = new JMenuItem("Seleccionar Cliente", new com.formdev.flatlaf.icons.FlatSearchIcon());
        estilizarItemModoClaro(itemCliente, fontMenu);
        itemCliente.addActionListener(e -> abrirDialogoCliente());

        // --- OPCIÓN 2: Agregar Comentario ---
        JMenuItem itemComentario = new JMenuItem("Agregar Comentario", new com.formdev.flatlaf.icons.FlatClearIcon());
        estilizarItemModoClaro(itemComentario, fontMenu);
        itemComentario.addActionListener(e -> abrirDialogoComentario());

        // --- OPCIÓN 3: Gestión de Importes ---
        JMenuItem itemImportes = new JMenuItem("Importes", new com.formdev.flatlaf.icons.FlatFileViewFloppyDriveIcon());
        estilizarItemModoClaro(itemImportes, fontMenu);
        itemImportes.addActionListener(e -> abrirDialogoGestionImportes());

        // --- OPCIÓN: Gestión de Envases Prestados ---
        JMenuItem itemEnvasesPrestados = new JMenuItem("Prestados", new com.formdev.flatlaf.icons.FlatFileViewFloppyDriveIcon());
        estilizarItemModoClaro(itemEnvasesPrestados, fontMenu);
        itemEnvasesPrestados.addActionListener(e -> abrirDialogoGestionEnvasesPrestados());

        // --- OPCIÓN 4: Control de Caja ---
        JMenuItem itemCaja = new JMenuItem("Control de Caja");
        estilizarItemModoClaro(itemCaja, fontMenu);
        itemCaja.addActionListener(e -> {
            try {
                caja.CajaView vc = new caja.CajaView(cajaService);
                vc.setVisible(true);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        });

        // Ensamblaje ordenado
        menu.add(itemProductoRapido);
        menu.addSeparator();
        menu.add(itemCliente);
        menu.add(itemComentario);
        menu.add(itemImportes);
        menu.add(itemEnvasesPrestados);
        menu.addSeparator();
        menu.add(itemCaja);

        // Mostrar menú alineado correctamente
        btnMas.addActionListener(e -> {
            menu.show(btnMas, btnMas.getWidth() - menu.getPreferredSize().width, btnMas.getHeight() + 4);
        });

        // 3. Ubicación final en la cabecera
        gbc.gridx = 3;
        gbc.weightx = 0.0;
        gbc.insets = new Insets(0, 5, 0, 15);
        panelCabecera.add(btnMas, gbc);
    }

    private void abrirDialogoProductoRapido() {
        JDialog dialogo = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "", true);
        dialogo.setSize(520, 580);
        dialogo.setLocationRelativeTo(this);
        dialogo.setLayout(new BorderLayout());
        dialogo.setUndecorated(true);
        dialogo.getRootPane().putClientProperty(FlatClientProperties.STYLE, "border:1,1,1,1,#475569,20,20");

        // --- ENCABEZADO SUPERIOR CON RAYO 100% PROPORCIONAL ---
        JPanel panelSuperior = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                g2.setColor(new Color(250, 204, 21)); // Amarillo neón suave
                int[] xPoints = {20, 15, 19, 17, 23, 18, 21};
                int[] yPoints = {19, 23, 23, 27, 22, 22, 19};
                g2.fillPolygon(xPoints, yPoints, 7);

                g2.dispose();
            }
        };
        panelSuperior.setBackground(new Color(11, 17, 32)); // Azul medianoche ultra profundo
        panelSuperior.setBorder(BorderFactory.createEmptyBorder(18, 36, 18, 20));

        JLabel lblTitulo = new JLabel("Producto Rapido");
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblTitulo.setForeground(new Color(248, 250, 252));
        panelSuperior.add(lblTitulo, BorderLayout.WEST);

        JButton btnCerrarX = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

                if (getModel().isRollover()) {
                    g2.setColor(Color.WHITE);
                } else {
                    g2.setColor(new Color(148, 163, 184));
                }

                int w = getWidth();
                int h = getHeight();
                g2.drawLine(7, 7, w - 7, h - 7);
                g2.drawLine(w - 7, 7, 7, h - 7);
                g2.dispose();
            }
        };
        btnCerrarX.setPreferredSize(new Dimension(32, 32));
        btnCerrarX.setBorderPainted(false);
        btnCerrarX.setContentAreaFilled(false);
        btnCerrarX.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnCerrarX.addActionListener(e -> dialogo.dispose());
        panelSuperior.add(btnCerrarX, BorderLayout.EAST);

        dialogo.add(panelSuperior, BorderLayout.NORTH);

        // --- PANEL CENTRAL CON ESTÉTICA DE TARJETAS FLOTANTES ---
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(new Color(241, 245, 249)); // Fondo gris futurista suave
        formPanel.setBorder(BorderFactory.createEmptyBorder(24, 32, 20, 32));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.gridx = 0;
        gbc.gridy = 0;

        // 1. Nombre de producto
        JLabel lblNombre = new JLabel("Nombre del producto *");
        lblNombre.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblNombre.setForeground(new Color(71, 85, 105));
        formPanel.add(lblNombre, gbc);

        gbc.gridy++;
        gbc.insets = new Insets(6, 0, 18, 0);
        JTextField txtNombre = new JTextField();
        txtNombre.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtNombre.putClientProperty(FlatClientProperties.STYLE, "arc:14; margin:8,12,8,12; borderColor:#CBD5E1; focusedBorderColor:#0284C7; background:#FFFFFF");
        formPanel.add(txtNombre, gbc);

        // 2. Cantidad Inicial con botones de control rápido (− y +)
        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 6, 0);
        JLabel lblCantidad = new JLabel("Cantidad inicial *");
        lblCantidad.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblCantidad.setForeground(new Color(71, 85, 105));
        formPanel.add(lblCantidad, gbc);

        gbc.gridy++;
        gbc.insets = new Insets(6, 0, 18, 0);

        JPanel panelCantidadContenedor = new JPanel(new BorderLayout(10, 0));
        panelCantidadContenedor.setBackground(Color.WHITE);
        panelCantidadContenedor.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(203, 213, 225), 1, true),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)
        ));
        panelCantidadContenedor.putClientProperty(FlatClientProperties.STYLE, "arc:14");

        JTextField txtCantidad = new JTextField("1");
        txtCantidad.setFont(new Font("Segoe UI", Font.BOLD, 15));
        txtCantidad.setHorizontalAlignment(JTextField.LEFT);
        txtCantidad.setBorder(null);
        txtCantidad.setOpaque(false);

        txtCantidad.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent evt) {
                SwingUtilities.invokeLater(txtCantidad::selectAll);
            }
        });

        JPanel panelBotonesCantidad = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        panelBotonesCantidad.setOpaque(false);

        JButton btnMenos = new JButton("−");
        btnMenos.setFont(new Font("Segoe UI", Font.BOLD, 16));
        btnMenos.setForeground(new Color(71, 85, 105));
        btnMenos.setPreferredSize(new Dimension(32, 32));
        btnMenos.putClientProperty(FlatClientProperties.STYLE, "arc:10; background:#F1F5F9; borderWidth:0");
        btnMenos.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnMenos.setFocusPainted(false);

        JButton btnMas = new JButton("+");
        btnMas.setFont(new Font("Segoe UI", Font.BOLD, 16));
        btnMas.setForeground(new Color(71, 85, 105));
        btnMas.setPreferredSize(new Dimension(32, 32));
        btnMas.putClientProperty(FlatClientProperties.STYLE, "arc:10; background:#F1F5F9; borderWidth:0");
        btnMas.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnMas.setFocusPainted(false);

        btnMenos.addActionListener(e -> {
            try {
                double val = Double.parseDouble(txtCantidad.getText().trim());
                if (val > 1) {
                    if (val == (int) val) {
                        txtCantidad.setText(String.valueOf((int) val - 1));
                    } else {
                        txtCantidad.setText(String.format("%.2f", val - 1));
                    }
                }
            } catch (Exception ex) {
                txtCantidad.setText("1");
            }
        });

        btnMas.addActionListener(e -> {
            try {
                double val = Double.parseDouble(txtCantidad.getText().trim());
                if (val == (int) val) {
                    txtCantidad.setText(String.valueOf((int) val + 1));
                } else {
                    txtCantidad.setText(String.format("%.2f", val + 1));
                }
            } catch (Exception ex) {
                txtCantidad.setText("1");
            }
        });

        panelBotonesCantidad.add(btnMenos);
        panelBotonesCantidad.add(btnMas);

        panelCantidadContenedor.add(txtCantidad, BorderLayout.CENTER);
        panelCantidadContenedor.add(panelBotonesCantidad, BorderLayout.EAST);
        formPanel.add(panelCantidadContenedor, gbc);

        // 3. Precio Unitario
        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 6, 0);
        JLabel lblPrecio = new JLabel("Precio unitario ($ MXN) *");
        lblPrecio.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblPrecio.setForeground(new Color(71, 85, 105));
        formPanel.add(lblPrecio, gbc);

        gbc.gridy++;
        gbc.insets = new Insets(6, 0, 22, 0);
        JTextField txtPrecio = new JTextField("0.00");
        txtPrecio.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtPrecio.putClientProperty(FlatClientProperties.STYLE, "arc:14; margin:8,12,8,12; borderColor:#CBD5E1; focusedBorderColor:#0284C7; background:#FFFFFF");

        txtPrecio.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent evt) {
                SwingUtilities.invokeLater(txtPrecio::selectAll);
            }
        });

        formPanel.add(txtPrecio, gbc);

        // 4. Panel Estilizado "A granel" con Switch deslizante (is_granel)
        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 0, 0);
        JPanel panelGranelContainer = new JPanel(new BorderLayout());
        panelGranelContainer.setBackground(Color.WHITE);
        panelGranelContainer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(203, 213, 225), 1, true),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)
        ));
        panelGranelContainer.putClientProperty(FlatClientProperties.STYLE, "arc:14");

        JLabel lblGranelText = new JLabel("<html><b>Venta a granel / decimales</b><br><font color='#64748B' size='2'>Permite fraccionar unidades (is_granel)</font></html>");
        lblGranelText.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblGranelText.setForeground(new Color(30, 41, 59));
        panelGranelContainer.add(lblGranelText, BorderLayout.WEST);

        JToggleButton toggleGranel = new JToggleButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();

                if (isSelected()) {
                    g2.setColor(new Color(2, 132, 199)); // Azul cian neón activo
                    g2.fillRoundRect(0, 0, w, h, h, h);
                    g2.setColor(Color.WHITE);
                    g2.fillOval(w - h + 3, 3, h - 6, h - 6);
                } else {
                    g2.setColor(new Color(203, 213, 225)); // Apagado elegante
                    g2.fillRoundRect(0, 0, w, h, h, h);
                    g2.setColor(Color.WHITE);
                    g2.fillOval(3, 3, h - 6, h - 6);
                }
                g2.dispose();
            }
        };
        toggleGranel.setPreferredSize(new Dimension(48, 26));
        toggleGranel.setBorderPainted(false);
        toggleGranel.setContentAreaFilled(false);
        toggleGranel.setFocusPainted(false);
        toggleGranel.setCursor(new Cursor(Cursor.HAND_CURSOR));

        panelGranelContainer.add(toggleGranel, BorderLayout.EAST);
        formPanel.add(panelGranelContainer, gbc);

        dialogo.add(formPanel, BorderLayout.CENTER);

        // --- PIE DE PÁGINA (BOTONES DE ACCIÓN MODERNOS) ---
        JPanel panelInferior = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 15));
        panelInferior.setBackground(new Color(226, 232, 240));
        panelInferior.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(203, 213, 225)));

        JButton btnCancelar = new JButton("Cancelar");
        btnCancelar.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnCancelar.setPreferredSize(new Dimension(110, 42));
        btnCancelar.putClientProperty(FlatClientProperties.STYLE, "arc:12; background:#CBD5E1; foreground:#334155; borderWidth:0");
        btnCancelar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnCancelar.addActionListener(e -> dialogo.dispose());

        JButton btnGuardarListo = new JButton("Guardar y Agregar");
        btnGuardarListo.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnGuardarListo.setPreferredSize(new Dimension(165, 42));
        btnGuardarListo.putClientProperty(FlatClientProperties.STYLE, "arc:12; background:#0284C7; foreground:#FFFFFF; borderWidth:0");
        btnGuardarListo.setCursor(new Cursor(Cursor.HAND_CURSOR));

        panelInferior.add(btnCancelar);
        panelInferior.add(btnGuardarListo);
        dialogo.add(panelInferior, BorderLayout.SOUTH);

        // --- ACCIÓN Y VALIDACIONES COMPLETAS AL GUARDAR ---
        btnGuardarListo.addActionListener(e -> {
            String nombre = txtNombre.getText().trim();
            String precioStr = txtPrecio.getText().trim().replace("$", "").replace(",", "");
            String cantidadStr = txtCantidad.getText().trim();

            if (nombre.isEmpty()) {
                JOptionPane.showMessageDialog(dialogo, "El nombre del producto es obligatorio.", "Campo requerido", JOptionPane.WARNING_MESSAGE);
                txtNombre.requestFocus();
                return;
            }

            try {
                BigDecimal precio = new BigDecimal(precioStr);
                BigDecimal cantidad = new BigDecimal(cantidadStr);

                if (precio.compareTo(BigDecimal.ZERO) < 0) {
                    JOptionPane.showMessageDialog(dialogo, "El precio no puede ser negativo.", "Error de validación", JOptionPane.ERROR_MESSAGE);
                    txtPrecio.requestFocus();
                    return;
                }

                if (cantidad.compareTo(BigDecimal.ZERO) <= 0) {
                    JOptionPane.showMessageDialog(dialogo, "La cantidad inicial debe ser mayor a cero.", "Error de validación", JOptionPane.ERROR_MESSAGE);
                    txtCantidad.requestFocus();
                    return;
                }

                boolean esGranel = toggleGranel.isSelected();

                // SKU temporal o identificador único para el producto rápido
                String skuGenerado = "RAP-" + (System.currentTimeMillis() % 1000000);

                ProductoDTO p = new ProductoDTO();
                p.setSku(skuGenerado);
                p.setName(nombre);
                p.setPrice(precio);
                p.setCantidad(cantidad);
                p.setGranel(esGranel);
                p.setImagePath(null);

                // 🛑 SE ELIMINÓ productoRepository.save(p); PARA EVITAR GUARDARLO EN LA BASE DE DATOS.
                // Ahora solo se envía de forma directa y temporal al carrito de la venta actual:
                agregarAlCarrito(p, cantidad);

                dialogo.dispose();

            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialogo, "Verifica que el precio y la cantidad contengan formato numérico válido.", "Formato incorrecto", JOptionPane.ERROR_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialogo, "Error crítico al procesar el producto: " + ex.getMessage(), "Error del sistema", JOptionPane.ERROR_MESSAGE);
                ex.printStackTrace();
            }
        });

        dialogo.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowOpened(java.awt.event.WindowEvent evt) {
                txtNombre.requestFocusInWindow();
            }
        });

        dialogo.setVisible(true);
    }

    private void estilizarItemModoClaro(JMenuItem item, Font font) {
        item.setFont(font);
        item.setForeground(new Color(30, 41, 59)); // Texto oscuro de alta legibilidad
        item.setIconTextGap(14);
        item.setOpaque(true);
        item.setBackground(Color.WHITE);
        item.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
    }

    private void abrirDialogoGestionImportes() {
        JDialog dialogo = new JDialog((Frame) null, "Gestión de Clientes con Importes Pendientes", true);
        dialogo.setSize(1000, 550);
        dialogo.setLocationRelativeTo(null);
        dialogo.setLayout(new BorderLayout(10, 10));

        // Panel Superior: Búsqueda de cliente en tiempo real
        JPanel panelFiltro = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        panelFiltro.setBackground(Color.WHITE);
        JLabel lblBuscar = new JLabel("Filtrar por Cliente:");
        lblBuscar.setFont(new Font("Segoe UI", Font.BOLD, 13));
        JTextField txtBuscar = new JTextField(25);
        txtBuscar.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        panelFiltro.add(lblBuscar);
        panelFiltro.add(txtBuscar);

        // Tabla de Importes Pendientes
        String[] columnas = {"ID Cliente", "Cliente", "Teléfono", "Pzas", "Detalle de Importe", "Monto Total ($)"};
        javax.swing.table.DefaultTableModel modeloTabla = new javax.swing.table.DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Solo lectura
            }
        };
        JTable tablaImportes = new JTable(modeloTabla);
        tablaImportes.setRowHeight(28);
        tablaImportes.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tablaImportes.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        JScrollPane scrollTabla = new JScrollPane(tablaImportes);

        // --- EVENTO DE DOBLE CLIC PARA VER EL DETALLE EN FORMATO DE LISTA CON SCROLL ---
        tablaImportes.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int filaSeleccionada = tablaImportes.getSelectedRow();
                    if (filaSeleccionada != -1) {
                        String nombreCliente = (String) modeloTabla.getValueAt(filaSeleccionada, 1);
                        String piezasTotal = modeloTabla.getValueAt(filaSeleccionada, 3).toString();
                        String detalleCompleto = (String) modeloTabla.getValueAt(filaSeleccionada, 4);
                        String montoTotal = modeloTabla.getValueAt(filaSeleccionada, 5).toString();

                        StringBuilder listaFormateada = new StringBuilder();
                        if (detalleCompleto != null && !detalleCompleto.isEmpty()) {
                            String[] items = detalleCompleto.split(",");
                            for (String item : items) {
                                listaFormateada.append(" • ").append(item.trim()).append("\n\n");
                            }
                        } else {
                            listaFormateada.append("Sin detalles registrados.");
                        }

                        JTextArea txtAreaDetalle = new JTextArea(listaFormateada.toString());
                        txtAreaDetalle.setEditable(false);
                        txtAreaDetalle.setFont(new Font("Segoe UI", Font.BOLD, 14));
                        txtAreaDetalle.setForeground(new Color(33, 37, 41));
                        txtAreaDetalle.setBackground(new Color(250, 250, 250));
                        txtAreaDetalle.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

                        JScrollPane scrollDetalle = new JScrollPane(txtAreaDetalle);
                        scrollDetalle.setPreferredSize(new Dimension(480, 220));
                        scrollDetalle.setBorder(BorderFactory.createLineBorder(new Color(220, 225, 230), 1));

                        JPanel panelContenedor = new JPanel(new BorderLayout(10, 10));
                        panelContenedor.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

                        JLabel lblHeader = new JLabel("<html><b>Cliente:</b> " + nombreCliente + " &nbsp;|&nbsp; <b>Pzas:</b> " + piezasTotal + " &nbsp;|&nbsp; <b>Total:</b> " + montoTotal + "</html>");
                        lblHeader.setFont(new Font("Segoe UI", Font.PLAIN, 13));
                        lblHeader.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));

                        panelContenedor.add(lblHeader, BorderLayout.NORTH);
                        panelContenedor.add(scrollDetalle, BorderLayout.CENTER);

                        JOptionPane.showMessageDialog(
                                dialogo,
                                panelContenedor,
                                "Detalle Completo de Importes",
                                JOptionPane.PLAIN_MESSAGE
                        );
                    }
                }
            }
        });

        // Método para cargar y filtrar los datos usando tu servicio
        Runnable cargarDatosImportes = () -> {
            modeloTabla.setRowCount(0);
            String filtro = txtBuscar.getText().trim();

            try {
                List<ventaServicio.ImporteClienteDTO> listaImportes = ventaServicio.obtenerClientesConImportes(filtro);

                for (ventaServicio.ImporteClienteDTO imp : listaImportes) {
                    modeloTabla.addRow(new Object[]{
                        imp.getClienteId(),
                        imp.getNombre(),
                        imp.getTelefono(),
                        imp.getPiezas() + " pzas",
                        imp.getDetalle(),
                        "$" + imp.getMontoTotal()
                    });
                }
            } catch (Exception ex) {
                System.err.println("Error al cargar importes en la tabla: " + ex.getMessage());
            }
        };

        // Carga inicial y automática al abrir
        cargarDatosImportes.run();

        // Evento de búsqueda en tiempo real al escribir en el JTextField
        txtBuscar.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyReleased(java.awt.event.KeyEvent e) {
                cargarDatosImportes.run();
            }
        });

        // Panel Inferior: Botones de acción
        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 10));
        panelBotones.setBackground(Color.WHITE);

        JButton btnAbonarLiquidar = new JButton("Abonar / Liquidar Importe");
        btnAbonarLiquidar.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnAbonarLiquidar.setBackground(new Color(13, 148, 136)); // Color verde/azulado elegante
        btnAbonarLiquidar.setForeground(Color.WHITE);
        btnAbonarLiquidar.setFocusPainted(false);

        // Acción al presionar Abonar / Liquidar (Abre ventana interactiva por piezas/productos)
        btnAbonarLiquidar.addActionListener(e -> {
            int filaSeleccionada = tablaImportes.getSelectedRow();
            if (filaSeleccionada == -1) {
                JOptionPane.showMessageDialog(dialogo, "Por favor, seleccione un cliente de la lista.", "Aviso", JOptionPane.WARNING_MESSAGE);
                return;
            }

            Long clienteId = (Long) modeloTabla.getValueAt(filaSeleccionada, 0);
            String nombreCliente = (String) modeloTabla.getValueAt(filaSeleccionada, 1);

            // Crear diálogo interactivo de devolución de importes por producto
            JDialog dialogoDevolucion = new JDialog(dialogo, "Abonar o Liquidar Importe - " + nombreCliente, true);
            dialogoDevolucion.setSize(650, 400);
            dialogoDevolucion.setLocationRelativeTo(dialogo);
            dialogoDevolucion.setLayout(new BorderLayout(10, 10));

            List<ventaServicio.DetalleImporteDTO> listaDetalle = ventaServicio.obtenerDetalleImportesCliente(clienteId);

            if (listaDetalle.isEmpty()) {
                JOptionPane.showMessageDialog(dialogo, "Este cliente no tiene importes pendientes registrados.", "Aviso", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            String[] colDev = {"ID Prod", "Producto", "Pendientes", "Monto Unit.", "Cantidad a Devolver"};
            javax.swing.table.DefaultTableModel modeloDev = new javax.swing.table.DefaultTableModel(colDev, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return column == 4; // Solo la columna "Cantidad a Devolver" es editable
                }
            };

            for (ventaServicio.DetalleImporteDTO det : listaDetalle) {
                BigDecimal unitario = det.getCantidadPendiente().compareTo(BigDecimal.ZERO) > 0
                        ? det.getMontoTotal().divide(det.getCantidadPendiente(), 2, java.math.RoundingMode.HALF_UP)
                        : BigDecimal.ZERO;

                modeloDev.addRow(new Object[]{
                    det.getProductoId(),
                    det.getNombreProducto(),
                    det.getCantidadPendiente(),
                    "$" + unitario,
                    BigDecimal.ZERO // Valor inicial
                });
            }

            JTable tablaDev = new JTable(modeloDev);
            tablaDev.setRowHeight(30);
            tablaDev.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            tablaDev.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
            JScrollPane scrollDev = new JScrollPane(tablaDev);

            JPanel pnlBotonesDev = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
            pnlBotonesDev.setBackground(Color.WHITE);

            JButton btnLiquidarTodo = new JButton("Liquidar Todo");
            btnLiquidarTodo.setBackground(new Color(220, 53, 69));
            btnLiquidarTodo.setForeground(Color.WHITE);
            btnLiquidarTodo.setFocusPainted(false);

            JButton btnConfirmarDev = new JButton("Confirmar Abono / Salida");
            btnConfirmarDev.setBackground(new Color(13, 148, 136));
            btnConfirmarDev.setForeground(Color.WHITE);
            btnConfirmarDev.setFocusPainted(false);

            btnLiquidarTodo.addActionListener(ev -> {
                int confirm = JOptionPane.showConfirmDialog(dialogoDevolucion, "¿Desea liquidar TODOS los importes y retirar el efectivo completo de caja para este cliente?", "Confirmar Liquidación Total", JOptionPane.YES_NO_OPTION);
                if (confirm == JOptionPane.YES_OPTION) {
                    try {
                        Map<Long, BigDecimal> devolucionesMap = new java.util.HashMap<>();
                        for (int i = 0; i < modeloDev.getRowCount(); i++) {
                            Long prodId = (Long) modeloDev.getValueAt(i, 0);
                            BigDecimal pendiente = (BigDecimal) modeloDev.getValueAt(i, 2);
                            devolucionesMap.put(prodId, pendiente);
                        }

                        ventaServicio.abonarOLiquidarImportePorProducto(clienteId, devolucionesMap);
                        JOptionPane.showMessageDialog(dialogoDevolucion, "¡Importes liquidados con éxito y salida registrada en caja!", "Éxito", JOptionPane.INFORMATION_MESSAGE);
                        dialogoDevolucion.dispose();
                        cargarDatosImportes.run();
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(dialogoDevolucion, "Error al liquidar: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            });

            btnConfirmarDev.addActionListener(ev -> {
                if (tablaDev.isEditing()) {
                    tablaDev.getCellEditor().stopCellEditing();
                }

                try {
                    Map<Long, BigDecimal> devolucionesMap = new java.util.HashMap<>();
                    for (int i = 0; i < modeloDev.getRowCount(); i++) {
                        Long prodId = (Long) modeloDev.getValueAt(i, 0);
                        BigDecimal pendiente = (BigDecimal) modeloDev.getValueAt(i, 2);

                        Object valDev = modeloDev.getValueAt(i, 4);
                        BigDecimal aDevolver = BigDecimal.ZERO;
                        if (valDev != null && !valDev.toString().trim().isEmpty()) {
                            aDevolver = new BigDecimal(valDev.toString().trim());
                        }

                        if (aDevolver.compareTo(BigDecimal.ZERO) > 0) {
                            if (aDevolver.compareTo(pendiente) > 0) {
                                JOptionPane.showMessageDialog(dialogoDevolucion, "No puede abonar más de las piezas pendientes en la fila " + (i + 1), "Error", JOptionPane.ERROR_MESSAGE);
                                return;
                            }
                            devolucionesMap.put(prodId, aDevolver);
                        }
                    }

                    if (devolucionesMap.isEmpty()) {
                        JOptionPane.showMessageDialog(dialogoDevolucion, "Ingrese al menos una cantidad mayor a 0 para abonar.", "Aviso", JOptionPane.WARNING_MESSAGE);
                        return;
                    }

                    // Registra el abono, actualiza las piezas y genera la salida de dinero en caja automáticamente
                    ventaServicio.abonarOLiquidarImportePorProducto(clienteId, devolucionesMap);

                    JOptionPane.showMessageDialog(dialogoDevolucion, "¡Abono registrado con éxito y salida reflejada en caja!", "Éxito", JOptionPane.INFORMATION_MESSAGE);
                    dialogoDevolucion.dispose();
                    cargarDatosImportes.run();

                } catch (NumberFormatException nfe) {
                    JOptionPane.showMessageDialog(dialogoDevolucion, "Por favor, ingrese números válidos en las cantidades.", "Formato Inválido", JOptionPane.ERROR_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(dialogoDevolucion, "Error al procesar el abono: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            });

            pnlBotonesDev.add(btnLiquidarTodo);
            pnlBotonesDev.add(btnConfirmarDev);

            JPanel pnlNorteDev = new JPanel(new FlowLayout(FlowLayout.LEFT));
            pnlNorteDev.setBackground(Color.WHITE);
            pnlNorteDev.add(new JLabel("<html><b>Edite la columna 'Cantidad a Devolver' para abonar por piezas:</b></html>"));

            dialogoDevolucion.add(pnlNorteDev, BorderLayout.NORTH);
            dialogoDevolucion.add(scrollDev, BorderLayout.CENTER);
            dialogoDevolucion.add(pnlBotonesDev, BorderLayout.SOUTH);

            dialogoDevolucion.setVisible(true);
        });

        JButton btnCerrar = new JButton("Cerrar");
        btnCerrar.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        btnCerrar.addActionListener(e -> dialogo.dispose());

        panelBotones.add(btnAbonarLiquidar);
        panelBotones.add(btnCerrar);

        dialogo.add(panelFiltro, BorderLayout.NORTH);
        dialogo.add(scrollTabla, BorderLayout.CENTER);
        dialogo.add(panelBotones, BorderLayout.SOUTH);

        dialogo.setVisible(true);
    }

    private void abrirDialogoGestionEnvasesPrestados() {
        JDialog dialogo = new JDialog((Frame) null, "Control y Devolución de Envases Prestados", true);
        dialogo.setSize(1000, 550);
        dialogo.setLocationRelativeTo(null);
        dialogo.setLayout(new BorderLayout(10, 10));

        // Panel Superior: Búsqueda de cliente en tiempo real
        JPanel panelFiltro = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        panelFiltro.setBackground(Color.WHITE);
        JLabel lblBuscar = new JLabel("Filtrar por Cliente:");
        lblBuscar.setFont(new Font("Segoe UI", Font.BOLD, 13));
        JTextField txtBuscar = new JTextField(25);
        txtBuscar.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        panelFiltro.add(lblBuscar);
        panelFiltro.add(txtBuscar);

        // Tabla principal de Envases Prestados Pendientes
        String[] columnas = {"ID Cliente", "Cliente", "Teléfono", "Pzas Prestadas", "Detalle de Envases", "Estado"};
        javax.swing.table.DefaultTableModel modeloTabla = new javax.swing.table.DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Solo lectura
            }
        };
        JTable tablaEnvases = new JTable(modeloTabla);
        tablaEnvases.setRowHeight(28);
        tablaEnvases.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tablaEnvases.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        JScrollPane scrollTabla = new JScrollPane(tablaEnvases);

        // --- EVENTO DE DOBLE CLIC FORMATO LISTA CON SCROLL PARA VER DETALLES ---
        tablaEnvases.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int filaSeleccionada = tablaEnvases.getSelectedRow();
                    if (filaSeleccionada != -1) {
                        String nombreCliente = (String) modeloTabla.getValueAt(filaSeleccionada, 1);
                        String piezasTotal = modeloTabla.getValueAt(filaSeleccionada, 3).toString();
                        String detalleCompleto = (String) modeloTabla.getValueAt(filaSeleccionada, 4);

                        StringBuilder listaFormateada = new StringBuilder();
                        if (detalleCompleto != null && !detalleCompleto.isEmpty()) {
                            String[] items = detalleCompleto.split(",");
                            for (String item : items) {
                                listaFormateada.append(" • ").append(item.trim()).append("\n\n");
                            }
                        } else {
                            listaFormateada.append("Sin detalles registrados.");
                        }

                        JTextArea txtAreaDetalle = new JTextArea(listaFormateada.toString());
                        txtAreaDetalle.setEditable(false);
                        txtAreaDetalle.setFont(new Font("Segoe UI", Font.BOLD, 14));
                        txtAreaDetalle.setForeground(new Color(33, 37, 41));
                        txtAreaDetalle.setBackground(new Color(250, 250, 250));
                        txtAreaDetalle.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

                        JScrollPane scrollDetalle = new JScrollPane(txtAreaDetalle);
                        scrollDetalle.setPreferredSize(new Dimension(480, 220));
                        scrollDetalle.setBorder(BorderFactory.createLineBorder(new Color(220, 225, 230), 1));

                        JPanel panelContenedor = new JPanel(new BorderLayout(10, 10));
                        panelContenedor.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

                        JLabel lblHeader = new JLabel("<html><b>Cliente:</b> " + nombreCliente + " &nbsp;&nbsp;|&nbsp;&nbsp; <b>Total prestado:</b> " + piezasTotal + "</html>");
                        lblHeader.setFont(new Font("Segoe UI", Font.PLAIN, 13));
                        lblHeader.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));

                        panelContenedor.add(lblHeader, BorderLayout.NORTH);
                        panelContenedor.add(scrollDetalle, BorderLayout.CENTER);

                        JOptionPane.showMessageDialog(
                                dialogo,
                                panelContenedor,
                                "Detalle de Envases Prestados",
                                JOptionPane.PLAIN_MESSAGE
                        );
                    }
                }
            }
        });

        // Método para cargar y actualizar los datos al instante
        Runnable cargarDatosEnvases = () -> {
            modeloTabla.setRowCount(0);
            String filtro = txtBuscar.getText().trim();

            try {
                List<EnvasePrestadoDTO> listaEnvases = ventaServicio.obtenerClientesConEnvasesPrestados(filtro);

                for (EnvasePrestadoDTO env : listaEnvases) {
                    modeloTabla.addRow(new Object[]{
                        env.getClienteId(),
                        env.getNombre(),
                        env.getTelefono(),
                        env.getPiezasPendientes() + " pzas",
                        env.getDetalleEnvases(),
                        "Pendiente de devolución"
                    });
                }
            } catch (Exception ex) {
                System.err.println("Error al cargar envases en la tabla: " + ex.getMessage());
            }
        };

        // Carga inicial y automática al abrir la ventana
        cargarDatosEnvases.run();

        // Evento de búsqueda en tiempo real al escribir
        txtBuscar.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyReleased(java.awt.event.KeyEvent e) {
                cargarDatosEnvases.run();
            }
        });

        // Panel Inferior: Botones de acción
        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 10));
        panelBotones.setBackground(Color.WHITE);

        JButton btnRegistrarDevolucion = new JButton("Registrar Devolución / Liberar");
        btnRegistrarDevolucion.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnRegistrarDevolucion.setBackground(new Color(40, 167, 69));
        btnRegistrarDevolucion.setForeground(Color.WHITE);
        btnRegistrarDevolucion.setFocusPainted(false);

        // --- ACCIÓN DE DEVOLUCIÓN MEDIANTE VENTANA DE SELECCIÓN DE PRODUCTOS ---
        btnRegistrarDevolucion.addActionListener(e -> {
            int filaSeleccionada = tablaEnvases.getSelectedRow();
            if (filaSeleccionada == -1) {
                JOptionPane.showMessageDialog(dialogo, "Por favor, seleccione un cliente de la lista.", "Aviso", JOptionPane.WARNING_MESSAGE);
                return;
            }

            Long clienteId = (Long) modeloTabla.getValueAt(filaSeleccionada, 0);
            String nombreCliente = (String) modeloTabla.getValueAt(filaSeleccionada, 1);

            // Crear diálogo personalizado con tabla de productos a devolver
            JDialog dialogoDevolucion = new JDialog(dialogo, "Control de Devolución - " + nombreCliente, true);
            dialogoDevolucion.setSize(600, 400);
            dialogoDevolucion.setLocationRelativeTo(dialogo);
            dialogoDevolucion.setLayout(new BorderLayout(10, 10));

            List<ventaServicio.DetalleEnvaseDTO> listaDetalle = ventaServicio.obtenerDetalleEnvasesCliente(clienteId);

            if (listaDetalle.isEmpty()) {
                JOptionPane.showMessageDialog(dialogo, "Este cliente no tiene envases pendientes registrados.", "Aviso", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            String[] colDev = {"ID Prod", "Producto", "Pendientes", "Cantidad a Devolver"};
            javax.swing.table.DefaultTableModel modeloDev = new javax.swing.table.DefaultTableModel(colDev, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return column == 3; // Solo la columna "Cantidad a Devolver" es editable
                }
            };

            for (ventaServicio.DetalleEnvaseDTO det : listaDetalle) {
                modeloDev.addRow(new Object[]{
                    det.getProductoId(),
                    det.getNombreProducto(),
                    det.getCantidadPendiente(),
                    BigDecimal.ZERO // Valor inicial a devolver
                });
            }

            JTable tablaDev = new JTable(modeloDev);
            tablaDev.setRowHeight(30);
            tablaDev.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            tablaDev.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
            JScrollPane scrollDev = new JScrollPane(tablaDev);

            JPanel pnlBotonesDev = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
            pnlBotonesDev.setBackground(Color.WHITE);

            JButton btnLiberarTodo = new JButton("Liberar Todo");
            btnLiberarTodo.setBackground(new Color(220, 53, 69));
            btnLiberarTodo.setForeground(Color.WHITE);
            btnLiberarTodo.setFocusPainted(false);

            JButton btnConfirmarDev = new JButton("Confirmar Devolución");
            btnConfirmarDev.setBackground(new Color(40, 167, 69));
            btnConfirmarDev.setForeground(Color.WHITE);
            btnConfirmarDev.setFocusPainted(false);

            btnLiberarTodo.addActionListener(ev -> {
                int confirm = JOptionPane.showConfirmDialog(dialogoDevolucion, "¿Desea liberar TODOS los envases pendientes de este cliente?", "Confirmar Liberación Total", JOptionPane.YES_NO_OPTION);
                if (confirm == JOptionPane.YES_OPTION) {
                    try {
                        ventaServicio.registrarDevolucionEnvases(clienteId, "TODO");
                        JOptionPane.showMessageDialog(dialogoDevolucion, "¡Todos los envases han sido liberados con éxito!", "Éxito", JOptionPane.INFORMATION_MESSAGE);
                        dialogoDevolucion.dispose();
                        cargarDatosEnvases.run();
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(dialogoDevolucion, "Error al liberar: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            });

            btnConfirmarDev.addActionListener(ev -> {
                // --- CORRECCIÓN CLAVE: Detener edición de la celda activa para tomar el valor recién escrito ---
                if (tablaDev.isEditing()) {
                    tablaDev.getCellEditor().stopCellEditing();
                }

                try {
                    Map<Long, BigDecimal> devolucionesMap = new java.util.HashMap<>();
                    for (int i = 0; i < modeloDev.getRowCount(); i++) {
                        Long prodId = (Long) modeloDev.getValueAt(i, 0);
                        BigDecimal pendiente = new BigDecimal(modeloDev.getValueAt(i, 2).toString());

                        Object valDev = modeloDev.getValueAt(i, 3);
                        BigDecimal aDevolver = BigDecimal.ZERO;

                        if (valDev != null && !valDev.toString().trim().isEmpty()) {
                            aDevolver = new BigDecimal(valDev.toString().trim());
                        }

                        if (aDevolver.compareTo(BigDecimal.ZERO) > 0) {
                            if (aDevolver.compareTo(pendiente) > 0) {
                                JOptionPane.showMessageDialog(dialogoDevolucion,
                                        "No puede devolver más de lo pendiente (" + pendiente + ") en el producto de la fila " + (i + 1),
                                        "Cantidad Excedida", JOptionPane.ERROR_MESSAGE);
                                return;
                            }
                            devolucionesMap.put(prodId, aDevolver);
                        }
                    }

                    if (devolucionesMap.isEmpty()) {
                        JOptionPane.showMessageDialog(dialogoDevolucion, "Ingrese al menos una cantidad mayor a 0 para devolver.", "Aviso", JOptionPane.WARNING_MESSAGE);
                        return;
                    }

                    // Guardar devolución parcial
                    ventaServicio.registrarDevolucionEnvasesPorProducto(clienteId, devolucionesMap);

                    JOptionPane.showMessageDialog(dialogoDevolucion, "¡Devolución registrada con éxito! Se actualizaron las piezas pendientes.", "Éxito", JOptionPane.INFORMATION_MESSAGE);

                    dialogoDevolucion.dispose();

                    // Refrescar la tabla principal para que Ronaldo ahora muestre 3 pzas (1 Galón + 2 Caguamas)
                    cargarDatosEnvases.run();

                } catch (NumberFormatException nfe) {
                    JOptionPane.showMessageDialog(dialogoDevolucion, "Por favor, ingrese números válidos en las cantidades a devolver.", "Formato Inválido", JOptionPane.ERROR_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(dialogoDevolucion, "Error al registrar la devolución: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            });

            pnlBotonesDev.add(btnLiberarTodo);
            pnlBotonesDev.add(btnConfirmarDev);

            JPanel pnlNorteDev = new JPanel(new FlowLayout(FlowLayout.LEFT));
            pnlNorteDev.setBackground(Color.WHITE);
            pnlNorteDev.add(new JLabel("<html><b>Edite la columna 'Cantidad a Devolver' según lo que trajo el cliente:</b></html>"));

            dialogoDevolucion.add(pnlNorteDev, BorderLayout.NORTH);
            dialogoDevolucion.add(scrollDev, BorderLayout.CENTER);
            dialogoDevolucion.add(pnlBotonesDev, BorderLayout.SOUTH);

            dialogoDevolucion.setVisible(true);
        });

        JButton btnCerrar = new JButton("Cerrar");
        btnCerrar.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        btnCerrar.addActionListener(e -> dialogo.dispose());

        panelBotones.add(btnRegistrarDevolucion);
        panelBotones.add(btnCerrar);

        dialogo.add(panelFiltro, BorderLayout.NORTH);
        dialogo.add(scrollTabla, BorderLayout.CENTER);
        dialogo.add(panelBotones, BorderLayout.SOUTH);

        dialogo.setVisible(true);
    }

    private JMenuItem crearItemModerno(String texto, String icono, java.awt.event.ActionListener accion) {
        JMenuItem item = new JMenuItem();
        item.setLayout(new GridBagLayout()); // Usamos Layout para control total
        item.setPreferredSize(new Dimension(240, 48)); // Más ancho y alto
        item.setBackground(Color.WHITE);
        item.setOpaque(true);
        item.setBorder(BorderFactory.createEmptyBorder(0, 15, 0, 15)); // Margen interno lateral
        item.setCursor(new Cursor(Cursor.HAND_CURSOR));

        GridBagConstraints c = new GridBagConstraints();

        // --- ICONO ---
        JLabel lblIcono = new JLabel(icono);
        lblIcono.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
        c.gridx = 0;
        c.weightx = 0.0;
        c.insets = new Insets(0, 0, 0, 15); // ESPACIO FIJO entre icono y texto
        item.add(lblIcono, c);

        // --- TEXTO ---
        JLabel lblTexto = new JLabel(texto);
        lblTexto.setFont(new Font("Segoe UI", Font.BOLD, 13)); // Semibold para modernidad
        lblTexto.setForeground(new Color(51, 65, 85)); // Color Slate 700
        c.gridx = 1;
        c.weightx = 1.0;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(0, 0, 0, 0);
        item.add(lblTexto, c);

        // --- ACCIÓN ---
        // Importante: quitamos cualquier listener previo y agregamos el nuevo
        for (java.awt.event.ActionListener al : item.getActionListeners()) {
            item.removeActionListener(al);
        }
        item.addActionListener(accion);

        // --- EFECTOS VISUALES CORREGIDOS ---
        item.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent e) {
                // Un azul moderno y vibrante (estilo Microsoft/Google)
                item.setBackground(new Color(37, 99, 235));
                lblTexto.setForeground(Color.WHITE); // Texto en blanco para contraste total
                lblIcono.setForeground(Color.WHITE); // Si el icono es texto/emoji, también cambia
            }

            public void mouseExited(java.awt.event.MouseEvent e) {
                // Volvemos al estado limpio
                item.setBackground(Color.WHITE);
                lblTexto.setForeground(new Color(51, 65, 85)); // Slate 700
                lblIcono.setForeground(new Color(51, 65, 85));
            }
        });

// ESTO ES CLAVE: Evita que Swing pinte su propio fondo azul encima del nuestro
        item.setContentAreaFilled(false);
        item.setOpaque(true);

        return item;
    }

    public void alSeleccionarProducto(ProductoDTO p) {
        if (p.isGranel()) {
            // --- PALETA DE COLORES "CYBER-CLEAN" ---
            Color COLOR_FONDO = new Color(248, 250, 252);
            Color COLOR_PRIMARIO = new Color(79, 70, 229); // Indigo moderno
            Color COLOR_EXITO = new Color(16, 185, 129);   // Esmeralda
            Color COLOR_TEXTO = new Color(15, 23, 42);
            Color COLOR_GRADIENTE = new Color(238, 242, 255);

            // Crear JDialog con estilo Custom
            JDialog win = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), true);
            win.setUndecorated(true); // Quitamos la barra de Windows fea
            win.getRootPane().setBorder(BorderFactory.createLineBorder(new Color(226, 232, 240), 1));

            JPanel layout = new JPanel(new BorderLayout());
            layout.setBackground(COLOR_FONDO);

            // 1. HEADER CON GRADIENTE (Nombre y Precio)
            JPanel header = new JPanel(new GridLayout(2, 1));
            header.setBackground(COLOR_GRADIENTE);
            header.setBorder(new EmptyBorder(25, 40, 25, 40));

            JLabel name = new JLabel(p.getName().toUpperCase());
            name.setFont(new Font("Inter", Font.BOLD, 32));
            name.setForeground(COLOR_TEXTO);

            JLabel priceInfo = new JLabel("Tasa de mercado: $" + p.getPrice() + " MXN / Kilogramo");
            priceInfo.setFont(new Font("Inter", Font.ITALIC, 14));
            priceInfo.setForeground(new Color(71, 85, 105));

            header.add(name);
            header.add(priceInfo);

            // 2. CUERPO DE ENTRADA (Diseño Horizontal Minimalista)
            JPanel body = new JPanel(new GridBagLayout());
            body.setBackground(COLOR_FONDO);
            body.setBorder(new EmptyBorder(40, 40, 40, 40));
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.fill = GridBagConstraints.HORIZONTAL; // Cambia BOTH por HORIZONTAL
            gbc.anchor = GridBagConstraints.CENTER;   // Centra los elementos verticalmente
            gbc.weightx = 1.0;

            // Estilizamos los campos con un método dedicado
            JTextField fieldGramos = crearFieldModerno(COLOR_PRIMARIO, "0");
            JTextField fieldTotal = crearFieldModerno(COLOR_EXITO, "0.00");

            gbc.gridx = 0;
            body.add(crearModuloInput("CANTIDAD (GRAMOS)", fieldGramos, "Báscula en tiempo real"), gbc);

            gbc.gridx = 1;
            gbc.insets = new Insets(0, 30, 0, 0);
            body.add(crearModuloInput("IMPORTE ($)", fieldTotal, "Monto final"), gbc);

            // --- LÓGICA DE INTERCONEXIÓN (Segura) ---
            fieldGramos.addKeyListener(new KeyAdapter() {
                public void keyReleased(KeyEvent e) {
                    try {
                        BigDecimal g = new BigDecimal(fieldGramos.getText().replaceAll("[^0-9.]", ""));
                        BigDecimal res = p.getPrice().multiply(g.divide(new BigDecimal("1000"))).setScale(2, RoundingMode.HALF_UP);
                        fieldTotal.setText(res.toString());
                    } catch (Exception ex) {
                        fieldTotal.setText("0.00");
                    }
                }
            });

            fieldTotal.addKeyListener(new KeyAdapter() {
                public void keyReleased(KeyEvent e) {
                    try {
                        BigDecimal d = new BigDecimal(fieldTotal.getText().replaceAll("[^0-9.]", ""));
                        BigDecimal g = d.divide(p.getPrice(), 4, RoundingMode.HALF_UP).multiply(new BigDecimal("1000")).setScale(0, RoundingMode.HALF_UP);
                        fieldGramos.setText(g.toString());
                    } catch (Exception ex) {
                        fieldGramos.setText("0");
                    }
                }
            });

            // 3. BOTONERA INNOVADORA (Diseño "Edge-to-Edge")
            JPanel footer = new JPanel(new GridLayout(1, 2));

            JButton btnAdd = new JButton("CONFIRMAR OPERACIÓN");
            btnAdd.setFont(new Font("Inter", Font.BOLD, 15));
            btnAdd.setBackground(COLOR_PRIMARIO);
            btnAdd.setForeground(Color.WHITE);
            btnAdd.setFocusPainted(false);
            btnAdd.setBorder(new EmptyBorder(20, 0, 20, 0));
            btnAdd.setCursor(new Cursor(Cursor.HAND_CURSOR));

            JButton btnClose = new JButton("CANCELAR");
            btnClose.setFont(new Font("Inter", Font.BOLD, 14));
            btnClose.setBackground(new Color(241, 245, 249));
            btnClose.setForeground(new Color(100, 116, 139));
            btnClose.setFocusPainted(false);
            btnClose.setBorder(new EmptyBorder(20, 0, 20, 0));

            footer.add(btnClose);
            footer.add(btnAdd);

            // --- ACCIONES DE BOTONES ---
            btnAdd.addActionListener(e -> {
                try {
                    BigDecimal g = new BigDecimal(fieldGramos.getText());
                    BigDecimal kg = g.divide(new BigDecimal("1000"), 3, RoundingMode.HALF_UP);
                    // ESTA ES LA CLAVE: Llamada directa
                    if (kg.compareTo(BigDecimal.ZERO) > 0) {
                        agregarAlCarrito(p, kg);
                    }
                    win.dispose();
                } catch (Exception ex) {
                }
            });

            btnClose.addActionListener(e -> win.dispose());

            // Armar el JDialog
            layout.add(header, BorderLayout.NORTH);
            layout.add(body, BorderLayout.CENTER);
            layout.add(footer, BorderLayout.SOUTH);

            win.add(layout);
            win.pack();
            win.setLocationRelativeTo(this);
            win.setVisible(true);

        } else {
            agregarAlCarrito(p, BigDecimal.ONE);
        }
    }

    private JPanel crearModuloInput(String tag, JTextField f, String hint) {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setOpaque(false);

        JLabel lblTag = new JLabel(tag);
        lblTag.setFont(new Font("Inter", Font.BOLD, 12));
        lblTag.setForeground(new Color(100, 116, 139));

        JLabel lblHint = new JLabel(hint);
        lblHint.setFont(new Font("Inter", Font.PLAIN, 11));
        lblHint.setForeground(new Color(148, 163, 184));
        lblHint.setHorizontalAlignment(SwingConstants.CENTER);

        p.add(lblTag, BorderLayout.NORTH);
        p.add(f, BorderLayout.CENTER);
        p.add(lblHint, BorderLayout.SOUTH);
        return p;
    }

    private JTextField crearFieldModerno(Color accent, String placeholder) {
        JTextField f = new JTextField(placeholder);
        f.setFont(new Font("Inter", Font.BOLD, 42)); // TAMAÑO IMPACTANTE
        f.setHorizontalAlignment(JTextField.CENTER);
        f.setPreferredSize(new Dimension(240, 85));
        f.setBackground(Color.WHITE);
        f.setForeground(new Color(30, 41, 59));

        // Borde Neumórfico Suave
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(226, 232, 240), 2, true),
                new EmptyBorder(10, 10, 10, 10)
        ));

        f.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) {
                f.setBorder(BorderFactory.createLineBorder(accent, 2, true));
                f.selectAll();
            }

            public void focusLost(FocusEvent e) {
                f.setBorder(BorderFactory.createLineBorder(new Color(226, 232, 240), 2, true));
            }
        });
        return f;
    }

    public void mostrarNotificacion(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Sistema de Ventas", JOptionPane.INFORMATION_MESSAGE);
    }

    private void cargarProductosCompletos() {
        listaProductos.clear();
        if (panelCardsContenedor != null) {
            panelCardsContenedor.removeAll();
        }
        try {
            List<ProductoDTO> productosBD = productoRepository.findAll();
            for (ProductoDTO p : productosBD) {
                // Obtenemos el precio directamente como BigDecimal
                BigDecimal precioBD = p.getPrice();

                // Si por alguna razón el precio viene nulo de la base de datos, le ponemos CERO
                if (precioBD == null) {
                    precioBD = BigDecimal.ZERO;
                }

                ProductoDTO item = new ProductoDTO(
                        p.getId(), // Asegúrate de pasar el ID primero
                        p.getSku(),
                        p.getName() != null ? p.getName() : "Sin nombre",
                        precioBD,
                        p.getImagePath(),
                        p.isGranel()
                );

                // Importante: Si tu ProductoDTO tiene el booleano isGranel, asegúrate de pasarlo también
                item.setGranel(p.isGranel());

                // Aseguramos que la ruta de la imagen se mantenga asignada en el DTO del item
                item.setImagePath(p.getImagePath());

                listaProductos.add(item);
            }
            renderizarCards(listaProductos);
        } catch (Exception e) {
            System.err.println("Error al cargar productos: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void renderizarCards(List<ProductoDTO> productos) {
        panelCardsContenedor.removeAll();
        for (int i = 0; i < productos.size(); i++) {
            panelCardsContenedor.add(new CardProducto(productos.get(i), i));
        }
        panelCardsContenedor.revalidate();
        panelCardsContenedor.repaint();
    }

    private void filtrarCatalogo(String t) {
        // PROTECCIÓN TOTAL: Si t es nulo, lo tratamos como cadena vacía de forma segura
        String query = (t != null) ? t.trim().toLowerCase() : "";

        // 🛑 DEPURACIÓN EN CONSOLA: Mira tu consola de Java para ver qué está recibiendo realmente el buscador
        System.out.println(">>> BUSCANDO TEXTO: [" + query + "] (Largo: " + query.length() + ")");

        List<ProductoDTO> filtrados = new ArrayList<>();

        // 1. SI EL BUSCADOR ESTÁ VACÍO:
        if (query.isEmpty()) {
            System.out.println("-> El buscador está vacío. Mostrando primeros 40 productos.");
            List<ProductoDTO> todosOrdenados = new ArrayList<>(listaProductos);
            todosOrdenados.sort((a, b) -> {
                boolean aTieneImg = (a.getImagePath() != null && !a.getImagePath().trim().isEmpty());
                boolean bTieneImg = (b.getImagePath() != null && !b.getImagePath().trim().isEmpty());
                if (aTieneImg && !bTieneImg) {
                    return -1;
                }
                if (!aTieneImg && bTieneImg) {
                    return 1;
                }
                String nameA = a.getName() != null ? a.getName() : "";
                String nameB = b.getName() != null ? b.getName() : "";
                return nameA.compareToIgnoreCase(nameB);
            });

            int limiteInicial = Math.min(40, todosOrdenados.size());
            for (int i = 0; i < limiteInicial; i++) {
                filtrados.add(todosOrdenados.get(i));
            }

            renderizarCards(filtrados);
            return;
        }

        // 2. BUSCADOR ACTIVO (Si escribiste "gomitas" o cualquier cosa)
        for (ProductoDTO p : listaProductos) {
            String nombre = p.getName() != null ? p.getName().toLowerCase() : "";
            String sku = p.getSku() != null ? p.getSku().toLowerCase() : "";
            boolean tieneImg = (p.getImagePath() != null && !p.getImagePath().trim().isEmpty());

            // CONDICIÓN DIRECTA DE ACIERTO: Si el nombre o el SKU contienen lo que escribiste
            if (nombre.contains(query) || sku.contains(query)) {
                filtrados.add(p);
            }
        }

        System.out.println("-> Resultados encontrados para [" + query + "]: " + filtrados.size());

        // 3. ORDENAMIENTO: Primero con imagen
        filtrados.sort((a, b) -> {
            boolean aTieneImg = (a.getImagePath() != null && !a.getImagePath().trim().isEmpty());
            boolean bTieneImg = (b.getImagePath() != null && !b.getImagePath().trim().isEmpty());
            if (aTieneImg && !bTieneImg) {
                return -1;
            }
            if (!aTieneImg && bTieneImg) {
                return 1;
            }
            return 0;
        });

        // Si no encontró nada, 'filtrados' estará vacío (tamaño 0) y limpiará la pantalla por completo
        renderizarCards(filtrados);
    }

    public void agregarAlCarrito(ProductoDTO p, BigDecimal cantidad) {
        if (p == null || cantidad == null || cantidad.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        if (!p.isGranel()) {
            cantidad = cantidad.setScale(0, RoundingMode.DOWN);
            if (cantidad.compareTo(BigDecimal.ZERO) <= 0) {
                cantidad = BigDecimal.ONE;
            }
        }

        boolean existe = false;

        for (Component c : panelCarritoContenedor.getComponents()) {
            if (c instanceof ItemProductoCarrito icv) {
                if (icv.getProducto().getSku().equals(p.getSku())) {
                    BigDecimal nuevaCantidad = icv.getCantidad().add(cantidad);
                    icv.setCantidad(nuevaCantidad);
                    icv.revalidate();
                    icv.repaint();
                    existe = true;
                    break;
                }
            }
        }

        if (!existe) {
            ItemProductoCarrito nuevo = new ItemProductoCarrito(p);
            nuevo.setCantidad(cantidad);
            panelCarritoContenedor.add(nuevo, 0);
            panelCarritoContenedor.revalidate();
            panelCarritoContenedor.repaint();
            nuevo.requestFocusInWindow();
        }
        calcularTotales();
        BigDecimal importeParaNotificar = p.getPrice().multiply(cantidad).setScale(2, RoundingMode.HALF_UP);
        mostrarNotificacion(p, importeParaNotificar);
    }

    private void mostrarNotificacion(ProductoDTO p, BigDecimal importeReal) {
        Window win = SwingUtilities.getWindowAncestor(this);
        if (win != null) {
            ProductoDTO pTemporal = new ProductoDTO();
            pTemporal.setName(p.getName());
            pTemporal.setPrice(importeReal);
            pTemporal.setImagePath(p.getImagePath());
            productoFrom.NotificationInterfice toast
                    = new productoFrom.NotificationInterfice(win, "Agregado: " + p.getName(), pTemporal);
            toast.setVisible(true);
        }
    }

    public static void calcularTotales() {
        BigDecimal total = BigDecimal.ZERO;

        // 1. Recorremos el carrito y sumamos
        for (Component c : panelCarritoContenedor.getComponents()) {
            if (c instanceof ItemProductoCarrito icv) {
                BigDecimal precio = icv.getProducto().getPrice();
                BigDecimal cantidad = icv.getCantidad();

                if (precio != null && cantidad != null) {
                    // REDONDEO CRUCIAL: Calculamos el importe del renglón y lo redondeamos a 2 decimales
                    // Esto hace que 19.98222 se convierta en 20.00 antes de sumarse al total general
                    BigDecimal importe = precio.multiply(cantidad).setScale(2, RoundingMode.HALF_UP);
                    total = total.add(importe);
                }
            }
        }

        // 2. Cálculos de impuestos (IVA 16%)
        BigDecimal divisorIVA = new BigDecimal("1.16");
        // El subtotal se saca del total ya redondeado
        BigDecimal subtotal = total.divide(divisorIVA, 2, RoundingMode.HALF_UP);
        BigDecimal iva = total.subtract(subtotal);

        // 3. Actualizamos la interfaz (Labels)
        lblSubtotal.setText(String.format("$ %.2f", subtotal));
        lblIVA.setText(String.format("$ %.2f", iva));

        // 4. ACTUALIZACIÓN DEL BOTÓN
        // Usamos compareTo para verificar si hay dinero mayor a cero
        if (total.compareTo(BigDecimal.ZERO) > 0) {
            // Formateamos el total para que el botón muestre exactamente lo mismo que los items
            btnFinalizar.setText(String.format("PAGAR: $ %.2f MXN", total));
            btnFinalizar.setEnabled(true);
            btnFinalizar.setBackground(new Color(34, 197, 94)); // Verde
            btnFinalizar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        } else {
            btnFinalizar.setText("$ 0.00 MXN");
            btnFinalizar.setEnabled(false);
            btnFinalizar.setBackground(new Color(200, 200, 200)); // Gris
            btnFinalizar.setCursor(new Cursor(Cursor.DEFAULT_CURSOR));
        }

        // Refrescar componentes para asegurar que el cambio se vea
        btnFinalizar.revalidate();
        btnFinalizar.repaint();
    }

    private void finalizarVenta() {
        if (panelCarritoContenedor.getComponentCount() == 0) {
            JOptionPane.showMessageDialog(this, "El carrito está vacío.");
            return;
        }

        BigDecimal totalVentaActual = BigDecimal.ZERO;
        List<ProductoDTO> productosEnCarrito = new java.util.ArrayList<>();

        for (Component c : panelCarritoContenedor.getComponents()) {
            if (c instanceof ItemProductoCarrito icv) {
                totalVentaActual = totalVentaActual.add(
                        icv.getProducto().getPrice().multiply(icv.getCantidad())
                );

                // --- CORRECCIÓN AQUÍ ---
                // Obtenemos el producto y le asignamos explícitamente su cantidad real
                ProductoDTO productoConCantidad = icv.getProducto();
                productoConCantidad.setCantidad(icv.getCantidad());

                productosEnCarrito.add(productoConCantidad);
            }
        }

        Window parentWindow = SwingUtilities.getWindowAncestor(this);

        // --- OBTENCIÓN Y VALIDACIÓN REAL DEL CLIENTE SELECCIONADO ---
        ClienteDTO clienteActual = null;
        boolean esPublicoGeneral = true;
        BigDecimal creditoDisponible = BigDecimal.ZERO;

        try {
            clientInterface.ItemClienteCombo itemSeleccionado
                    = (clientInterface.ItemClienteCombo) comboClientes.getSelectedItem();

            if (itemSeleccionado != null && itemSeleccionado.getId() != null) {
                // Consulta a la BD por ID
                clienteActual = clienteServicio.obtenerClientePorId(itemSeleccionado.getId());

                if (clienteActual != null) {
                    BigDecimal limite = clienteActual.getLimiteCredito() != null ? clienteActual.getLimiteCredito() : BigDecimal.ZERO;
                    BigDecimal deuda = clienteActual.getDeudaActual() != null ? clienteActual.getDeudaActual() : BigDecimal.ZERO;
                    creditoDisponible = limite.subtract(deuda);

                    // Validamos SOLO por nombre para que el ID 1 no se bloquee como público general
                    String nombreCliente = clienteActual.getNombre() != null ? clienteActual.getNombre().toLowerCase().trim() : "";
                    esPublicoGeneral = nombreCliente.contains("público general")
                            || nombreCliente.contains("publico general")
                            || nombreCliente.isEmpty();
                }
            }
        } catch (Exception ex) {
            esPublicoGeneral = true;
            creditoDisponible = BigDecimal.ZERO;
        }

        // Instancias el diálogo con los datos listos
        DialogoPago dialogo = new DialogoPago(parentWindow, totalVentaActual, (List<?>) productosEnCarrito);

        // Pasas el estado real una sola vez
        dialogo.setClienteActual(esPublicoGeneral, creditoDisponible);

        dialogo.setVisible(true);

        if (dialogo.isVentaConfirmada()) {
            try {
                String comentariosVenta = txtComentarios.getText().isEmpty() ? "Venta en mostrador" : txtComentarios.getText();
                Map<String, BigDecimal> desglosePagos = dialogo.obtenerDesglosePagos();

                if (txtComentarios != null) {
                    txtComentarios.setText("");
                }

                // Generamos el UUID / Folio único
                String uuidGenerado = "NV-" + System.currentTimeMillis();

                // --- 1. OBTENER Y VALIDAR EL MONTO A CRÉDITO (CORREGIDO PARA LIMITAR AL TOTAL) ---
                BigDecimal montoCredito = desglosePagos.getOrDefault("CREDITO", BigDecimal.ZERO);

                // Si el monto a crédito ingresado es mayor al total de la venta, lo ajustamos al total exacto
                if (montoCredito.compareTo(totalVentaActual) > 0) {
                    montoCredito = totalVentaActual;
                    desglosePagos.put("CREDITO", montoCredito); // Actualizamos el mapa de pagos
                }

                // Validación A: ¿Intenta comprar a crédito el Público General?
                if (montoCredito.compareTo(BigDecimal.ZERO) > 0 && esPublicoGeneral) {
                    JOptionPane.showMessageDialog(parentWindow,
                            "No se puede registrar saldo a crédito para 'Público General'. Por favor, selecciona un cliente válido.",
                            "Restricción de Crédito", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                // Validación B: ¿El monto a crédito supera el crédito disponible del cliente?
                if (montoCredito.compareTo(BigDecimal.ZERO) > 0) {
                    if (montoCredito.compareTo(creditoDisponible) > 0) {
                        JOptionPane.showMessageDialog(parentWindow,
                                "El monto a crédito ($" + montoCredito + ") supera el límite disponible del cliente ($" + creditoDisponible + ").",
                                "Crédito Insuficiente", JOptionPane.WARNING_MESSAGE);
                        return;
                    }
                }
                // ------------------------------------------------------------------

                // --- CÁLCULO PRECISO Y CORREGIDO DEL EFECTIVO Y CAMBIO ---
                BigDecimal efectivoRecibido = desglosePagos.getOrDefault("EFECTIVO", BigDecimal.ZERO);

                // Si el cliente pagó en efectivo un monto mayor al total (o al resto que no fue a crédito)
                BigDecimal cambioFinal = BigDecimal.ZERO;
                if (efectivoRecibido.compareTo(totalVentaActual) > 0) {
                    cambioFinal = efectivoRecibido.subtract(totalVentaActual);
                } else if (dialogo.getCambio() != null && dialogo.getCambio().compareTo(BigDecimal.ZERO) > 0) {
                    cambioFinal = dialogo.getCambio();
                }

                CambioDTO nodoCambio = new CambioDTO();
                nodoCambio.setEfectivoRecibido(efectivoRecibido);
                nodoCambio.setCambioDevuelto(cambioFinal);

                VentaDTO ventaDto = new VentaDTO();
                ventaDto.setUuidVenta(uuidGenerado);
                ventaDto.setFechaVenta(LocalDate.now());
                ventaDto.setHoraVenta(LocalTime.now());

                ventaDto.setCambio(nodoCambio);
                ventaDto.setCliente(clienteActual);
                ventaDto.setProductos(productosEnCarrito);
                ventaDto.setFormasPagoMap(desglosePagos);
                ventaDto.setComentarios(comentariosVenta);
                ventaDto.setTotalVenta(totalVentaActual);

                // --- CONFIGURAR SI LA VENTA ES A CRÉDITO (Si lleva parte o todo en crédito) ---
                boolean esCreditoVenta = montoCredito.compareTo(BigDecimal.ZERO) > 0 || dialogo.isEsCredito();
                ventaDto.setEsCredito(esCreditoVenta);
                // -----------------------------------------------------------------------------

                if (clienteActual != null && clienteActual.getId() != null) {
                    ventaDto.setClienteId(clienteActual.getId());
                }

                String folioGenerado = ventaServicio.registrarVentaCompleta(ventaDto);

                // Limpieza visual de la pantalla
                panelCarritoContenedor.removeAll();
                panelCarritoContenedor.revalidate();
                panelCarritoContenedor.repaint();
                calcularTotales();
                txtBuscador.setText("");

                // --- RESTABLECER CLIENTE A PÚBLICO GENERAL ÚNICAMENTE TRAS VENTA EXITOSA ---
                if (comboClientes != null) {
                    comboClientes.removeAllItems();
                    comboClientes.addItem(new clientInterface.ItemClienteCombo(null, "Público General"));
                    comboClientes.setSelectedIndex(0);
                }
                txtBuscador.requestFocusInWindow();

                // Mostramos el diálogo con el folio registrado y el cambio exacto
                DialogoExitoVenta exito = new DialogoExitoVenta(parentWindow, folioGenerado, cambioFinal);
                exito.setVisible(true);

            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error al guardar la venta: " + ex.getMessage(), "Error Crítico", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    class CardProducto extends JPanel {

        private void finalizarVenta() {
            if (panelCarritoContenedor.getComponentCount() == 0) {
                JOptionPane.showMessageDialog(this, "El carrito está vacío.");
                return;
            }

            BigDecimal totalVentaActual = BigDecimal.ZERO;
            List<ProductoDTO> productosEnCarrito = new java.util.ArrayList<>();

            for (Component c : panelCarritoContenedor.getComponents()) {
                if (c instanceof ItemProductoCarrito icv) {
                    // Sustituimos: totalVentaActual += precio * cantidad;
                    totalVentaActual = totalVentaActual.add(
                            icv.getProducto().getPrice().multiply(icv.getCantidad())
                    );
                    productosEnCarrito.add(icv.getProducto());
                }
            }

            Window parentWindow = SwingUtilities.getWindowAncestor(this);
            DialogoPago dialogo = new DialogoPago(parentWindow, totalVentaActual, (List<?>) productosEnCarrito);
            dialogo.setVisible(true);

            if (dialogo.isVentaConfirmada()) {
                // Aquí puedes poner tu lógica real de base de datos
                String folioGenerado = "NV-" + System.currentTimeMillis() / 1000;
                BigDecimal cambioFinal = dialogo.getCambio();

                panelCarritoContenedor.removeAll();
                panelCarritoContenedor.revalidate();
                panelCarritoContenedor.repaint();
                calcularTotales();
                txtBuscador.setText("");
                txtBuscador.requestFocusInWindow();

                // FORMA CORRECTA:
                DialogoExitoVenta exito = new DialogoExitoVenta(parentWindow, folioGenerado, cambioFinal);
                exito.setVisible(true);
            }
        }

        private void buscarYAgregarDirecto() {
            String query = txtBuscadorDirecto.getText().trim().toLowerCase();

            if (query.isEmpty()) {
                return;
            }

            ProductoDTO encontrado = null;

            // 1. Buscamos en la lista maestra por SKU o por Nombre exacto
            for (ProductoDTO p : listaProductos) {
                if (p.getSku().toLowerCase().equals(query) || p.getName().toLowerCase().equals(query)) {
                    encontrado = p;
                    break;
                }
            }

            if (encontrado != null) {
                // 2. CORRECCIÓN: Usamos alSeleccionarProducto para que si es a granel, 
                // abra el modal de monto en dinero en lugar de agregar 1 unidad automáticamente.
                alSeleccionarProducto(encontrado);

                // 3. Limpieza y enfoque para el siguiente escaneo
                txtBuscadorDirecto.setText("");
                txtBuscadorDirecto.requestFocusInWindow();
            } else {
                // 4. Feedback si el SKU no existe
                JOptionPane.showMessageDialog(this,
                        "No se encontró ningún producto con el nombre o SKU: " + query,
                        "Producto no encontrado",
                        JOptionPane.ERROR_MESSAGE);
                txtBuscadorDirecto.selectAll();
            }
        }

        int index;

        CardProducto(ProductoDTO p, int idx) {
            this.index = idx;
            setLayout(new BorderLayout(5, 5));
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createLineBorder(new Color(230, 230, 230)));
            setPreferredSize(new Dimension(180, 240)); // Un poco más alto
            setFocusable(true);

            // --- BOTÓN DE INFO (Arriba a la derecha) ---
            JButton btnInfo = new JButton("\u24D8"); // Código Unicode para ⓘ
            btnInfo.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 14));
            btnInfo.setForeground(new Color(0, 102, 204));
            btnInfo.setBorderPainted(false);
            btnInfo.setContentAreaFilled(false);
            btnInfo.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btnInfo.setToolTipText("Ver detalles completos");

            btnInfo.addActionListener(e -> {
                Window parent = SwingUtilities.getWindowAncestor(this);
                new DialogoDetalleProducto(parent, p).setVisible(true);
            });

            JPanel pSuperior = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            pSuperior.setOpaque(false);
            pSuperior.add(btnInfo);
            add(pSuperior, BorderLayout.NORTH);

            // --- IMAGEN ---
            JLabel img = new JLabel(cargarImagen(p.getImagePath(), 85, 85, p.getName()));
            img.setHorizontalAlignment(JLabel.CENTER);
            add(img, BorderLayout.CENTER);

            // --- INFO INFERIOR (SKU, Nombre, Precio) ---
            JPanel pInfo = new JPanel(new GridLayout(3, 1, 2, 2));
            pInfo.setOpaque(false);
            pInfo.setBorder(BorderFactory.createEmptyBorder(0, 5, 5, 5));

            JLabel lblSku = new JLabel("SKU: " + p.getSku(), SwingConstants.CENTER);
            lblSku.setFont(new Font("Arial", Font.ITALIC, 11));
            lblSku.setForeground(Color.GRAY);

            JLabel lblN = new JLabel(p.getName(), SwingConstants.CENTER);
            lblN.setFont(new Font("Arial", Font.BOLD, 14));

            JLabel lblP = new JLabel("$" + String.format("%.2f", p.getPrice()), SwingConstants.CENTER);
            lblP.setFont(new Font("Arial", Font.BOLD, 16));
            lblP.setForeground(new Color(0, 102, 204));

            pInfo.add(lblSku);
            pInfo.add(lblN);
            pInfo.add(lblP);
            add(pInfo, BorderLayout.SOUTH);

            // Resto de tus listeners (Mouse, Focus, Key) se quedan igual...
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    requestFocusInWindow();
                    alSeleccionarProducto(p);
                }
            });
        }
    }

    public static ImageIcon cargarImagen(String ruta, int w, int h, String t) {
        ImageIcon iconoCargado = null;

        try {
            // 1. Intentar buscar en disco duro (Ruta directa o carpetas del sistema/proyecto)
            File archivo = null;
            if (ruta != null && !ruta.trim().isEmpty()) {
                String rutaLimpia = ruta.trim().replace("\"", "");
                File fDirecto = new File(rutaLimpia);
                if (fDirecto.exists() && fDirecto.isFile()) {
                    archivo = fDirecto;
                }
            }

            // Si no está por ruta directa, buscar por SKU/nombre en carpetas relativas y del sistema
            if (archivo == null && t != null && !t.trim().isEmpty()) {
                String nombreBuscado = new File(ruta != null && !ruta.isEmpty() ? ruta : t).getName();
                String[] extensiones = {".png", ".jpg", ".jpeg", ".webp", ".jfif", ".PNG", ".JPG", ".JPEG"};

                String userHome = System.getProperty("user.home");
                File directorioActual = new File(System.getProperty("user.dir"));

                // Directorios posibles incluyendo la carpeta de imágenes del sistema y del proyecto
                File[] carpetasPosibles = {
                    new File(userHome, "Pictures" + File.separator + "imagenes"),
                    new File(userHome, "Imágenes" + File.separator + "imagenes"),
                    new File(userHome, "Pictures"),
                    new File(userHome, "Imágenes"),
                    new File(directorioActual, "imagenes"),
                    new File(directorioActual, "src/main/resources/images"),
                    new File("imagenes")
                };

                for (File carpeta : carpetasPosibles) {
                    if (carpeta.exists() && carpeta.isDirectory()) {
                        for (String ext : extensiones) {
                            File fPrueba = new File(carpeta, nombreBuscado.contains(".") ? nombreBuscado : nombreBuscado + ext);
                            if (fPrueba.exists() && fPrueba.isFile()) {
                                archivo = fPrueba;
                                break;
                            }
                        }
                    }
                    if (archivo != null) {
                        break;
                    }
                }
            }

            // Si se encontró el archivo físico en disco, lo cargamos
            if (archivo != null && archivo.exists() && archivo.isFile()) {
                ImageIcon iconOriginal = new ImageIcon(archivo.getAbsolutePath());
                if (iconOriginal.getIconWidth() > 0) {
                    iconoCargado = iconOriginal;
                }
            }

            // 2. PLAN B PORTABLE (CLASSPATH): Si en disco no existe, buscamos en los recursos compilados
            if (iconoCargado == null && t != null && !t.trim().isEmpty()) {
                String nombreBuscado = new File(t).getName();
                String[] extensiones = {".png", ".jpg", ".jpeg", ".webp"};

                for (String ext : extensiones) {
                    String resourcePath = "/images/" + (nombreBuscado.contains(".") ? nombreBuscado : nombreBuscado + ext);
                    java.net.URL imgUrl = productInterface.class.getResource(resourcePath);
                    if (imgUrl != null) {
                        iconoCargado = new ImageIcon(imgUrl);
                        break;
                    }
                }
            }

            // 3. Escalado de alta calidad si se logró cargar la imagen
            if (iconoCargado != null && iconoCargado.getIconWidth() > 0) {
                Image imgOriginal = iconoCargado.getImage();
                BufferedImage imgEscalada = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g2d = imgEscalada.createGraphics();

                g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                g2d.drawImage(imgOriginal, 0, 0, w, h, null);
                g2d.dispose();

                return new ImageIcon(imgEscalada);
            }

        } catch (Exception e) {
            System.err.println("Error procesando imagen: " + e.getMessage());
        }

        // Si de plano no existe en ningún lado, regresa el placeholder vectorial
        return generarImagenPlaceholder(w, h, t);
    }

    private static ImageIcon generarImagenPlaceholder(int w, int h, String t) {
        BufferedImage bi = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = bi.createGraphics();

        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(230, 235, 240)); // Gris suave moderno
        g.fillRoundRect(0, 0, w, h, 15, 15);

        g.setColor(new Color(110, 116, 125));
        g.setFont(new Font("Segoe UI", Font.BOLD, w / 2));

        String inicial = (t != null && !t.isEmpty()) ? t.substring(0, 1).toUpperCase() : "?";

        FontMetrics fm = g.getFontMetrics();
        int x = (w - fm.stringWidth(inicial)) / 2;
        int y = (h + fm.getAscent() - fm.getDescent()) / 2;

        g.drawString(inicial, x, y);
        g.dispose();

        return new ImageIcon(bi);
    }

    public void ponerVentaActualEnEspera() {
        if (panelCarritoContenedor.getComponentCount() == 0) {
            JOptionPane.showMessageDialog(this, "El carrito está vacío, no se puede poner en espera.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }

        BigDecimal totalVentaActual = BigDecimal.ZERO;
        List<ProductoDTO> productosEnCarrito = new java.util.ArrayList<>();

        for (Component c : panelCarritoContenedor.getComponents()) {
            if (c instanceof ItemProductoCarrito icv) {
                totalVentaActual = totalVentaActual.add(
                        icv.getProducto().getPrice().multiply(icv.getCantidad())
                );
                ProductoDTO productoConCantidad = icv.getProducto();
                productoConCantidad.setCantidad(icv.getCantidad());
                productosEnCarrito.add(productoConCantidad);
            }
        }

        Object clienteSeleccionadoObj = null;
        String nombreCliente = "Público General";
        Long clienteIdReal = null; // Declarado como Long para evitar conflictos de tipos

        try {
            clientInterface.ItemClienteCombo itemSeleccionado
                    = (clientInterface.ItemClienteCombo) comboClientes.getSelectedItem();
            if (itemSeleccionado != null) {
                clienteSeleccionadoObj = itemSeleccionado;
                nombreCliente = itemSeleccionado.toString();

                // Conversión segura a Long por si el ID es de tipo primitivo o Long
                if (itemSeleccionado.getId() != null) {
                    clienteIdReal = Long.valueOf(itemSeleccionado.getId().toString());
                }
            }
        } catch (Exception ex) {
            nombreCliente = "Público General";
            clienteIdReal = null;
        }

        String comentario = (txtComentarios != null) ? txtComentarios.getText() : "";

        // Pasamos el ID del cliente (Long) al constructor de la venta en espera
        VentaEnEspera ventaEspera = new VentaEnEspera(
                nombreCliente,
                clienteSeleccionadoObj,
                clienteIdReal,
                productosEnCarrito,
                comentario,
                totalVentaActual
        );

        ventasEnEsperaList.add(ventaEspera);

        // Limpiar pantalla actual
        panelCarritoContenedor.removeAll();
        panelCarritoContenedor.revalidate();
        panelCarritoContenedor.repaint();

        if (txtComentarios != null) {
            txtComentarios.setText("");
        }

        calcularTotales();
        txtBuscador.setText("");

        if (comboClientes != null) {
            comboClientes.removeAllItems();
            comboClientes.addItem(new clientInterface.ItemClienteCombo(null, "Público General"));
            comboClientes.setSelectedIndex(0);
        }

        txtBuscador.requestFocusInWindow();

        JOptionPane.showMessageDialog(this, "Venta puesta en espera.\nFolio: " + ventaEspera.getFolio(), "Éxito", JOptionPane.INFORMATION_MESSAGE);
    }

    public void abrirDialogoVentasEnEspera() {
        Color COLOR_FONDO = new Color(248, 250, 252);
        Color COLOR_PRIMARIO = new Color(79, 70, 229);
        Color COLOR_PELIGRO = new Color(239, 68, 68);
        Color COLOR_TEXTO = new Color(15, 23, 42);
        Color COLOR_GRADIENTE = new Color(238, 242, 255);

        JDialog win = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), true);
        win.setUndecorated(true);
        win.setSize(600, 400);
        win.setLocationRelativeTo(this);
        win.getRootPane().setBorder(BorderFactory.createLineBorder(new Color(226, 232, 240), 1));

        JPanel layout = new JPanel(new BorderLayout());
        layout.setBackground(COLOR_FONDO);

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(COLOR_GRADIENTE);
        header.setBorder(new EmptyBorder(20, 25, 20, 25));

        JLabel titulo = new JLabel("VENTAS EN ESPERA (" + ventasEnEsperaList.size() + ")");
        titulo.setFont(new Font("Inter", Font.BOLD, 18));
        titulo.setForeground(COLOR_TEXTO);
        header.add(titulo, BorderLayout.WEST);

        JButton btnCerrarWin = new JButton("✕");
        btnCerrarWin.setFocusPainted(false);
        btnCerrarWin.setBorderPainted(false);
        btnCerrarWin.setContentAreaFilled(false);
        btnCerrarWin.setFont(new Font("Inter", Font.BOLD, 16));
        btnCerrarWin.addActionListener(e -> win.dispose());
        header.add(btnCerrarWin, BorderLayout.EAST);

        // Lista
        DefaultListModel<VentaEnEspera> modeloLista = new DefaultListModel<>();
        for (VentaEnEspera v : ventasEnEsperaList) {
            modeloLista.addElement(v);
        }

        JList<VentaEnEspera> listaUI = new JList<>(modeloLista);
        listaUI.setFont(new Font("Inter", Font.PLAIN, 14));
        listaUI.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane scrollPane = new JScrollPane(listaUI);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(15, 25, 15, 25));
        scrollPane.getViewport().setBackground(Color.WHITE);

        // Footer de botones
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 15));
        footer.setBackground(COLOR_FONDO);

        JButton btnEliminar = new JButton("Eliminar Venta");
        btnEliminar.setFont(new Font("Inter", Font.BOLD, 13));
        btnEliminar.setBackground(new Color(254, 226, 226));
        btnEliminar.setForeground(COLOR_PELIGRO);
        btnEliminar.setFocusPainted(false);

        JButton btnRecuperar = new JButton("Recuperar y Cargar");
        btnRecuperar.setFont(new Font("Inter", Font.BOLD, 13));
        btnRecuperar.setBackground(COLOR_PRIMARIO);
        btnRecuperar.setForeground(Color.WHITE);
        btnRecuperar.setFocusPainted(false);

        footer.add(btnEliminar);
        footer.add(btnRecuperar);

        // Acciones
        btnEliminar.addActionListener(e -> {
            VentaEnEspera sel = listaUI.getSelectedValue();
            if (sel != null) {
                if (JOptionPane.showConfirmDialog(win, "¿Eliminar esta venta?", "Confirmar", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                    ventasEnEsperaList.remove(sel);
                    modeloLista.removeElement(sel);
                    titulo.setText("VENTAS EN ESPERA (" + ventasEnEsperaList.size() + ")");
                }
            }
        });

        btnRecuperar.addActionListener(e -> {
            VentaEnEspera sel = listaUI.getSelectedValue();
            if (sel != null) {
                // Validar si hay una venta activa en pantalla
                if (panelCarritoContenedor.getComponentCount() > 0) {
                    int resp = JOptionPane.showConfirmDialog(win, "Tienes una venta activa. ¿Deseas reemplazarla?", "Aviso", JOptionPane.YES_NO_OPTION);
                    if (resp != JOptionPane.YES_OPTION) {
                        return;
                    }
                }

                // 1. Limpiar el carrito visual actual por completo
                panelCarritoContenedor.removeAll();

                // 2. Volver a pintar los productos guardados en el panel del carrito
                List<ProductoDTO> productosGuardados = (List<ProductoDTO>) sel.getItemsCarrito();
                for (ProductoDTO p : productosGuardados) {
                    BigDecimal cantidadReal = p.getCantidad() != null ? p.getCantidad() : BigDecimal.ONE;
                    agregarAlCarrito(p, cantidadReal);
                }

                // 3. Restaurar comentarios
                if (txtComentarios != null) {
                    txtComentarios.setText(sel.getComentario() != null ? sel.getComentario() : "");
                }

                // 4. RECARGAR CLIENTES Y SELECCIONAR EL CORRECTO
                if (comboClientes != null) {
                    // Limpiamos y volvemos a poblar el combo con los clientes de la BD
                    comboClientes.removeAllItems();
                    comboClientes.addItem(new clientInterface.ItemClienteCombo(null, "Público General"));
                    cargarClientesBD(comboClientes); // Asegura que existan opciones para buscar

                    Long idBuscado = sel.getClienteId();
                    boolean encontrado = false;

                    for (int i = 0; i < comboClientes.getItemCount(); i++) {
                        clientInterface.ItemClienteCombo item = comboClientes.getItemAt(i);
                        // Comparamos si el ID coincide
                        if ((item.getId() == null && idBuscado == null)
                                || (item.getId() != null && item.getId().equals(idBuscado))) {
                            comboClientes.setSelectedIndex(i);
                            encontrado = true;
                            break;
                        }
                    }

                    // Si no se encuentra, por seguridad se queda en Público General
                    if (!encontrado) {
                        comboClientes.setSelectedIndex(0);
                    }
                }

                // 5. Recalcular totales y refrescar el panel visual
                calcularTotales();
                panelCarritoContenedor.revalidate();
                panelCarritoContenedor.repaint();

                // 6. Eliminar de la lista de espera y cerrar el diálogo
                ventasEnEsperaList.remove(sel);
                win.dispose();

                JOptionPane.showMessageDialog(this, "Venta " + sel.getFolio() + " recuperada con éxito.", "Restaurado", JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(win, "Selecciona una venta de la lista para recuperar.", "Aviso", JOptionPane.WARNING_MESSAGE);
            }
        });

        layout.add(header, BorderLayout.NORTH);
        layout.add(scrollPane, BorderLayout.CENTER);
        layout.add(footer, BorderLayout.SOUTH);

        win.add(layout);
        win.setVisible(true);
    }
}
