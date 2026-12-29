package clientes;

import com.formdev.flatlaf.FlatClientProperties;
import com.mycompany.chancuellarpuntodeventa.services.dtos.AbonoDTO;
import com.mycompany.chancuellarpuntodeventa.services.dtos.ClienteDTO;
import com.mycompany.chancuellarpuntodeventa.services.querys.ClienteServicio;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;

@Component
public class clientInterface extends JPanel {

    @Autowired
    private ClienteServicio clienteServicio;

    private JTextField txtBuscar;
    private JTable tableClientes;
    private DefaultTableModel tableModel;

    private JLabel lblTotalClientesVal;
    private JLabel lblDeudaTotalVal;
    private JLabel lblCreditoGlobalVal;

    public clientInterface() {
    }

    @jakarta.annotation.PostConstruct
public void init() {
        setLayout(new BorderLayout(0, 15));
        setBackground(new Color(235, 238, 242));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // ===== ENCABEZADO SUPERIOR UNIFICADO (BUSCADOR ADAPTABLE ENTRE CLIENTES Y BOTONES) =====
        JPanel topPanel = new JPanel(new GridBagLayout());
        topPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.CENTER;

        JLabel lblTitulo = new JLabel("Clientes");
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 22));
        lblTitulo.setForeground(new Color(28, 35, 49));
        gbc.gridx = 0;
        gbc.weightx = 0.0;
        gbc.fill = GridBagConstraints.NONE;
        gbc.insets = new Insets(0, 0, 0, 16);
        topPanel.add(lblTitulo, gbc);

        // Buscador adaptable (estilo catálogo suave, sin marco brillante, X con foco conservado)
        txtBuscar = new JTextField();
        txtBuscar.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtBuscar.setPreferredSize(new Dimension(260, 36));
        txtBuscar.setMinimumSize(new Dimension(160, 36));
        txtBuscar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        txtBuscar.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Buscar cliente");
        txtBuscar.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON,
                new com.formdev.flatlaf.icons.FlatSearchIcon());
        txtBuscar.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10;"
                + "margin: 2, 10, 2, 6;"
                + "background: #EEF1F5;"
                + "foreground: #1E293B;"
                + "placeholderForeground: #64748B;"
                + "borderWidth: 1;"
                + "borderColor: #CBD5E1;"
                + "focusedBackground: #FFFFFF;"
                + "focusedBorderColor: #94A3B8;"
                + "focusWidth: 0;"
                + "innerFocusWidth: 0");

        JButton btnLimpiarBuscar = new JButton("✕");
        btnLimpiarBuscar.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnLimpiarBuscar.setForeground(new Color(100, 116, 139));
        btnLimpiarBuscar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnLimpiarBuscar.setFocusable(false);
        btnLimpiarBuscar.setToolTipText("Limpiar búsqueda");
        btnLimpiarBuscar.putClientProperty(FlatClientProperties.STYLE,
                "background: null; borderWidth: 0; margin: 0, 4, 0, 4; hoverForeground: #0F172A;");
        btnLimpiarBuscar.setVisible(false);

        btnLimpiarBuscar.addActionListener(e -> {
            txtBuscar.setText("");
            btnLimpiarBuscar.setVisible(false);
            txtBuscar.requestFocusInWindow();
        });

        txtBuscar.putClientProperty(FlatClientProperties.TEXT_FIELD_TRAILING_COMPONENT, btnLimpiarBuscar);
        txtBuscar.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, false);

        txtBuscar.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("ESCAPE"), "limpiarBuscar");
        txtBuscar.getActionMap().put("limpiarBuscar", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!txtBuscar.getText().isEmpty()) {
                    txtBuscar.setText("");
                    btnLimpiarBuscar.setVisible(false);
                    txtBuscar.requestFocusInWindow();
                }
            }
        });

        txtBuscar.addActionListener(e -> filtrarClientesTabla());
        txtBuscar.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            private void actualizar() {
                btnLimpiarBuscar.setVisible(!txtBuscar.getText().isEmpty());
                filtrarClientesTabla();
            }

            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { actualizar(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { actualizar(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { actualizar(); }
        });

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(0, 0, 0, 14);
        topPanel.add(txtBuscar, gbc);

        JPanel rightToolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightToolbar.setOpaque(false);

        Font fuenteBoton = new Font("Segoe UI", Font.BOLD, 12);
        JButton btnActualizar = crearBotonAccion("Actualizar", new Color(100, 116, 139), new Dimension(102, 36), e -> cargarDatosTabla());
        JButton btnAbono = crearBotonAccion("Abonar / Dev.", new Color(14, 116, 144), new Dimension(128, 36), e -> abrirModalAbono());
        JButton btnEditar = crearBotonAccion("Editar", new Color(217, 119, 6), Color.WHITE, new Dimension(86, 36), e -> abrirModalEditarCliente());
        JButton btnEliminar = crearBotonAccion("Eliminar", new Color(185, 28, 28), new Dimension(96, 36), e -> eliminarClienteSeleccionado());
        JButton btnNuevo = crearBotonAccion("+ Nuevo", new Color(5, 150, 105), new Dimension(96, 36), e -> abrirModalNuevoCliente());

        for (JButton b : new JButton[]{btnActualizar, btnAbono, btnEditar, btnEliminar, btnNuevo}) {
            b.setFont(fuenteBoton);
            b.setFocusPainted(false);
            b.putClientProperty(FlatClientProperties.STYLE, "arc: 10; borderWidth: 0; focusWidth: 0");
        }

        rightToolbar.add(btnActualizar);
        rightToolbar.add(btnAbono);
        rightToolbar.add(btnEditar);
        rightToolbar.add(btnEliminar);
        rightToolbar.add(btnNuevo);

        gbc.gridx = 2;
        gbc.weightx = 0.0;
        gbc.fill = GridBagConstraints.NONE;
        gbc.insets = new Insets(0, 0, 0, 0);
        topPanel.add(rightToolbar, gbc);

        add(topPanel, BorderLayout.NORTH);

        // ===== PANEL CENTRAL (TARJETAS DE RESUMEN + TABLA) =====
        JPanel centerPanel = new JPanel(new BorderLayout(0, 15));
        centerPanel.setOpaque(false);

        JPanel statsPanel = new JPanel(new GridLayout(1, 3, 15, 0));
        statsPanel.setOpaque(false);
        statsPanel.setPreferredSize(new Dimension(0, 85));

        lblTotalClientesVal = new JLabel("0");
        lblDeudaTotalVal = new JLabel("$0.00");
        lblCreditoGlobalVal = new JLabel("$0.00");

        statsPanel.add(createMiniStatCardCustom("Total Clientes", lblTotalClientesVal, new Color(0, 153, 255)));
        statsPanel.add(createMiniStatCardCustom("Deuda Total en Tienda", lblDeudaTotalVal, new Color(220, 53, 69)));
        statsPanel.add(createMiniStatCardCustom("Crédito Global Disp.", lblCreditoGlobalVal, new Color(40, 167, 69)));

        centerPanel.add(statsPanel, BorderLayout.NORTH);

        // ===== TABLA DE CLIENTES (ESTILO PRO CON AVATARES, BADGES Y BARRA DE CRÉDITO) =====
        String[] columnas = {
            "ID",
            "Nombre",
            "Teléfono",
            "Límite Crédito",
            "Deuda Actual (Debe)",
            "Crédito Disponible",
            "Detalle de Productos"
        };

        tableModel = new DefaultTableModel(null, columnas) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tableClientes = new JTable(tableModel);
        tableClientes.setRowHeight(50);
        tableClientes.setShowVerticalLines(false);
        tableClientes.setShowHorizontalLines(true);
        tableClientes.setGridColor(new Color(226, 232, 240));
        tableClientes.setIntercellSpacing(new Dimension(0, 1));
        tableClientes.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableClientes.setSelectionBackground(new Color(219, 234, 254));
        tableClientes.setSelectionForeground(new Color(15, 23, 42));
        tableClientes.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tableClientes.setFillsViewportHeight(true);
        tableClientes.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);

        javax.swing.table.JTableHeader header = tableClientes.getTableHeader();
        header.setPreferredSize(new Dimension(0, 42));
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new javax.swing.table.TableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel lbl = new JLabel(value == null ? "" : value.toString().toUpperCase());
                lbl.setOpaque(true);
                lbl.setBackground(new Color(248, 250, 252));
                lbl.setForeground(new Color(100, 116, 139));
                lbl.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 11));
                lbl.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(203, 213, 225)),
                        BorderFactory.createEmptyBorder(0, 12, 0, 12)
                ));
                if (column == 0) {
                    lbl.setHorizontalAlignment(SwingConstants.CENTER);
                } else if (column >= 3 && column <= 5) {
                    lbl.setHorizontalAlignment(SwingConstants.RIGHT);
                } else {
                    lbl.setHorizontalAlignment(SwingConstants.LEFT);
                }
                return lbl;
            }
        });

        final int[] filaHover = {-1};
        tableClientes.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override
            public void mouseMoved(java.awt.event.MouseEvent e) {
                int row = tableClientes.rowAtPoint(e.getPoint());
                if (row != filaHover[0]) {
                    filaHover[0] = row;
                    tableClientes.repaint();
                }
            }
        });

        tableClientes.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                filaHover[0] = -1;
                tableClientes.repaint();
            }

            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int fila = tableClientes.getSelectedRow();
                    if (fila != -1) {
                        int modelRow = tableClientes.convertRowIndexToModel(fila);
                        String nombreCliente = String.valueOf(tableModel.getValueAt(modelRow, 1));
                        String detalleCompleto = String.valueOf(tableModel.getValueAt(modelRow, 6));
                        mostrarDialogoDetalleEnvases(nombreCliente, detalleCompleto);
                    }
                }
            }
        });

        tableClientes.setDefaultRenderer(Object.class, new javax.swing.table.TableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                String texto = value == null ? "" : value.toString();

                Color bg;
                if (isSelected) {
                    bg = new Color(219, 234, 254);
                } else if (row == filaHover[0]) {
                    bg = new Color(241, 245, 249);
                } else {
                    bg = (row % 2 == 0) ? Color.WHITE : new Color(250, 251, 253);
                }

                if (column == 1) {
                    return new JPanel() {
                        {
                            setOpaque(true);
                            setBackground(bg);
                            setLayout(new BorderLayout(10, 0));
                            setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                        }

                        @Override
                        protected void paintComponent(Graphics g) {
                            super.paintComponent(g);
                            Graphics2D g2 = (Graphics2D) g.create();
                            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                            int size = 30;
                            int x = 12;
                            int y = (getHeight() - size) / 2;
                            int hash = Math.abs(texto.hashCode());
                            Color[] paleta = {
                                new Color(219, 234, 254), new Color(209, 250, 229),
                                new Color(254, 243, 199), new Color(224, 231, 255)
                            };
                            Color[] textoPaleta = {
                                new Color(29, 78, 216), new Color(4, 120, 87),
                                new Color(180, 83, 9), new Color(67, 56, 202)
                            };
                            int idx = hash % paleta.length;

                            g2.setColor(paleta[idx]);
                            g2.fillOval(x, y, size, size);

                            String iniciales = obtenerIniciales(texto);
                            g2.setColor(textoPaleta[idx]);
                            g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
                            FontMetrics fm = g2.getFontMetrics();
                            g2.drawString(iniciales,
                                    x + (size - fm.stringWidth(iniciales)) / 2,
                                    y + ((size + fm.getAscent() - fm.getDescent()) / 2));

                            g2.setColor(new Color(15, 23, 42));
                            g2.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 13));
                            String nombreCorto = fmTextFit(g2, texto, getWidth() - (x + size + 22));
                            g2.drawString(nombreCorto, x + size + 10, (getHeight() + g2.getFontMetrics().getAscent() - g2.getFontMetrics().getDescent()) / 2);
                            g2.dispose();
                        }
                    };
                }

                if (column == 4) {
                    double monto = parsearMonto(texto);
                    boolean tieneDeuda = monto > 0.009;
                    return new JPanel() {
                        {
                            setOpaque(true);
                            setBackground(bg);
                            setLayout(new GridBagLayout());
                        }

                        @Override
                        protected void paintComponent(Graphics g) {
                            super.paintComponent(g);
                            Graphics2D g2 = (Graphics2D) g.create();
                            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                            String label = tieneDeuda ? texto : "Al corriente";
                            g2.setFont(new Font("Consolas", Font.BOLD, 12));
                            FontMetrics fm = g2.getFontMetrics();
                            int pillW = fm.stringWidth(label) + 20;
                            int pillH = 26;
                            int x = getWidth() - pillW - 12;
                            int y = (getHeight() - pillH) / 2;

                            g2.setColor(tieneDeuda ? new Color(254, 226, 226) : new Color(220, 252, 231));
                            g2.fillRoundRect(x, y, pillW, pillH, 999, 999);

                            g2.setColor(tieneDeuda ? new Color(185, 28, 28) : new Color(21, 128, 61));
                            g2.drawString(label, x + 10, y + ((pillH + fm.getAscent() - fm.getDescent()) / 2));
                            g2.dispose();
                        }
                    };
                }

                if (column == 5) {
                    int modelRow = table.convertRowIndexToModel(row);
                    double limite = parsearMonto(String.valueOf(tableModel.getValueAt(modelRow, 3)));
                    double disp = parsearMonto(texto);
                    double ratio = limite > 0 ? Math.max(0.0, Math.min(1.0, disp / limite)) : 0.0;

                    return new JPanel() {
                        {
                            setOpaque(true);
                            setBackground(bg);
                        }

                        @Override
                        protected void paintComponent(Graphics g) {
                            super.paintComponent(g);
                            Graphics2D g2 = (Graphics2D) g.create();
                            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                            g2.setFont(new Font("Consolas", Font.BOLD, 13));
                            FontMetrics fm = g2.getFontMetrics();
                            g2.setColor(disp > 0.009 ? new Color(21, 128, 61) : new Color(100, 116, 139));
                            int textX = getWidth() - fm.stringWidth(texto) - 12;
                            g2.drawString(texto, textX, 22);

                            int barW = Math.min(110, getWidth() - 24);
                            int barX = getWidth() - barW - 12;
                            int barY = 31;
                            g2.setColor(new Color(226, 232, 240));
                            g2.fillRoundRect(barX, barY, barW, 5, 5, 5);
                            g2.setColor(ratio > 0.25 ? new Color(16, 185, 129) : new Color(245, 158, 11));
                            g2.fillRoundRect(barX, barY, (int) (barW * ratio), 5, 5, 5);
                            g2.dispose();
                        }
                    };
                }

                JLabel lbl = new JLabel(texto);
                lbl.setOpaque(true);
                lbl.setBackground(bg);
                lbl.setForeground(isSelected ? new Color(15, 23, 42) : new Color(30, 41, 59));
                lbl.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                lbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));

                if (column == 0) {
                    lbl.setHorizontalAlignment(SwingConstants.CENTER);
                    lbl.setForeground(isSelected ? new Color(15, 23, 42) : new Color(100, 116, 139));
                } else if (column == 2) {
                    if (texto.isBlank()) {
                        lbl.setText("—");
                        lbl.setForeground(new Color(148, 163, 184));
                    }
                } else if (column == 3) {
                    lbl.setHorizontalAlignment(SwingConstants.RIGHT);
                    lbl.setFont(new Font("Consolas", Font.PLAIN, 13));
                } else if (column == 6) {
                    if (texto.isBlank() || texto.equalsIgnoreCase("Sin productos prestados")) {
                        lbl.setText("Sin productos prestados");
                        lbl.setForeground(new Color(148, 163, 184));
                        lbl.setFont(new Font("Segoe UI", Font.ITALIC, 12));
                    } else if (!isSelected) {
                        lbl.setForeground(new Color(3, 105, 161));
                    }
                }
                return lbl;
            }
        });

        int[] anchos = {65, 220, 125, 125, 150, 155, 230};
        for (int i = 0; i < anchos.length && i < tableClientes.getColumnModel().getColumnCount(); i++) {
            javax.swing.table.TableColumn col = tableClientes.getColumnModel().getColumn(i);
            col.setPreferredWidth(anchos[i]);
            if (i == 0) {
                col.setMinWidth(55);
                col.setMaxWidth(85);
            }
        }

        JScrollPane scrollPane = new JScrollPane(tableClientes);
        scrollPane.getViewport().setBackground(Color.WHITE);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(203, 213, 225), 1));
        centerPanel.add(scrollPane, BorderLayout.CENTER);

        add(centerPanel, BorderLayout.CENTER);

        cargarDatosTabla();
    }

    private double parsearMonto(String texto) {
        if (texto == null || texto.isBlank()) {
            return 0.0;
        }
        String limpio = texto.replaceAll("[^0-9.-]", "");
        try {
            return Double.parseDouble(limpio);
        } catch (NumberFormatException ex) {
            return 0.0;
        }
    }

    private String obtenerIniciales(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return "?";
        }
        String[] partes = nombre.trim().split("\\s+");
        if (partes.length == 1) {
            return partes[0].substring(0, Math.min(2, partes[0].length())).toUpperCase();
        }
        return ("" + partes[0].charAt(0) + partes[partes.length - 1].charAt(0)).toUpperCase();
    }

    private String fmTextFit(Graphics2D g2, String texto, int maxWidth) {
        if (maxWidth <= 20) {
            return texto;
        }
        FontMetrics fm = g2.getFontMetrics();
        if (fm.stringWidth(texto) <= maxWidth) {
            return texto;
        }
        String ellipsis = "…";
        int avail = maxWidth - fm.stringWidth(ellipsis);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < texto.length(); i++) {
            sb.append(texto.charAt(i));
            if (fm.stringWidth(sb.toString()) > avail) {
                sb.deleteCharAt(sb.length() - 1);
                break;
            }
        }
        return sb + ellipsis;
    }

// Método auxiliar seguro para la creación de botones
    private JButton crearBotonAccion(String texto, Color bg, Dimension dim, java.awt.event.ActionListener accion) {
        return crearBotonAccion(texto, bg, Color.WHITE, dim, accion);
    }

    private JButton crearBotonAccion(String texto, Color bg, Color fg, Dimension dim, java.awt.event.ActionListener accion) {
        JButton btn = new JButton(texto);
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFont(new Font("Segoe UI Emoji", Font.BOLD, 12));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.putClientProperty(FlatClientProperties.STYLE, "arc:12; borderWidth:0");
        btn.setPreferredSize(dim);
        btn.addActionListener(accion);
        return btn;
    }

    // ===== DIÁLOGO FLOTANTE PARA VER DETALLE COMPLETO DE ENVASES =====
    private void mostrarDialogoDetalleEnvases(String nombreCliente, String detalle) {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Desglose de Envases y Artículos - " + nombreCliente, true);
        dialog.setSize(500, 350);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout(0, 0));

        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        panel.setBackground(Color.WHITE);

        JLabel lblHeader = new JLabel("Artículos prestados pendientes de devolución:");
        lblHeader.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblHeader.setForeground(new Color(30, 41, 59));

        JTextArea txtArea = new JTextArea(detalle.replace(", ", "\n• "));
        if (!detalle.equals("Sin productos prestados")) {
            txtArea.setText("• " + txtArea.getText());
        }
        txtArea.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtArea.setEditable(false);
        txtArea.setLineWrap(true);
        txtArea.setWrapStyleWord(true);
        txtArea.setMargin(new Insets(10, 10, 10, 10));

        JScrollPane scroll = new JScrollPane(txtArea);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(226, 232, 240), 1));

        JButton btnCerrar = new JButton("Cerrar");
        btnCerrar.setBackground(new Color(108, 117, 125));
        btnCerrar.setForeground(Color.WHITE);
        btnCerrar.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnCerrar.setPreferredSize(new Dimension(120, 38));
        btnCerrar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnCerrar.putClientProperty(FlatClientProperties.STYLE, "arc:10; borderWidth:0");
        btnCerrar.addActionListener(e -> dialog.dispose());

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        btnPanel.setOpaque(false);
        btnPanel.add(btnCerrar);

        panel.add(lblHeader, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(btnPanel, BorderLayout.SOUTH);

        dialog.add(panel);
        dialog.setVisible(true);
    }

    private JPanel createMiniStatCardCustom(String title, JLabel lblValue, Color color) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(220, 220, 220), 1),
                BorderFactory.createEmptyBorder(10, 15, 10, 15)
        ));
        card.putClientProperty(FlatClientProperties.STYLE, "arc:12");

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblTitle.setForeground(Color.GRAY);

        lblValue.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblValue.setForeground(color);

        card.add(lblTitle, BorderLayout.NORTH);
        card.add(lblValue, BorderLayout.CENTER);
        return card;
    }

    public void cargarDatosTabla() {
        tableModel.setRowCount(0);
        List<ClienteDTO> clientes = clienteServicio.obtenerTodosLosClientes();

        BigDecimal deudaTotalTienda = BigDecimal.ZERO;
        BigDecimal creditoGlobalDisp = BigDecimal.ZERO;

        for (ClienteDTO c : clientes) {
            BigDecimal limite = c.getLimiteCredito() != null ? c.getLimiteCredito() : BigDecimal.ZERO;
            BigDecimal deuda = c.getDeudaActual() != null ? c.getDeudaActual() : BigDecimal.ZERO;
            BigDecimal disponible = limite.subtract(deuda);

            String detalleProd = (c.getDetalleProductos() != null && !c.getDetalleProductos().isEmpty())
                    ? c.getDetalleProductos()
                    : "Sin productos prestados";

            tableModel.addRow(new Object[]{
                c.getId(),
                c.getNombre(),
                c.getTelefono() != null ? c.getTelefono() : "N/A",
                "$" + limite,
                "$" + deuda,
                "$" + disponible,
                detalleProd
            });

            deudaTotalTienda = deudaTotalTienda.add(deuda);
            creditoGlobalDisp = creditoGlobalDisp.add(disponible);
        }

        lblTotalClientesVal.setText(String.valueOf(clientes.size()));
        lblDeudaTotalVal.setText("$" + deudaTotalTienda);
        lblCreditoGlobalVal.setText("$" + creditoGlobalDisp);
    }

    private void filtrarClientesTabla() {
        tableModel.setRowCount(0);
        List<ClienteDTO> clientes = clienteServicio.buscarClientes(txtBuscar.getText());

        BigDecimal deudaTotalTienda = BigDecimal.ZERO;
        BigDecimal creditoGlobalDisp = BigDecimal.ZERO;

        for (ClienteDTO c : clientes) {
            BigDecimal limite = c.getLimiteCredito() != null ? c.getLimiteCredito() : BigDecimal.ZERO;
            BigDecimal deuda = c.getDeudaActual() != null ? c.getDeudaActual() : BigDecimal.ZERO;
            BigDecimal disponible = limite.subtract(deuda);

            int envasesDebe = c.getEnvasesPendientes() != null ? c.getEnvasesPendientes() : 0;
            String detalleProd = (c.getDetalleProductos() != null && !c.getDetalleProductos().isEmpty())
                    ? c.getDetalleProductos()
                    : "Sin productos prestados";

            tableModel.addRow(new Object[]{
                c.getId(),
                c.getNombre(),
                c.getTelefono() != null ? c.getTelefono() : "N/A",
                "$" + limite,
                "$" + deuda,
                "$" + disponible,
                envasesDebe + " pzas",
                detalleProd
            });

            deudaTotalTienda = deudaTotalTienda.add(deuda);
            creditoGlobalDisp = creditoGlobalDisp.add(disponible);
        }

        lblTotalClientesVal.setText(String.valueOf(clientes.size()));
        lblDeudaTotalVal.setText("$" + deudaTotalTienda);
        lblCreditoGlobalVal.setText("$" + creditoGlobalDisp);
    }

    // ==========================================
    // MÉTODO AUXILIAR DE VALIDACIÓN DE CAMPOS
    // ==========================================
    private boolean validarCamposCliente(JDialog dialog, String nombre, String telefono, String limiteCreditoStr) {
        // 1. Validar Nombre Requerido
        if (nombre.isEmpty()) {
            JOptionPane.showMessageDialog(dialog, "El Nombre / Razón Social es obligatorio.", "Campo Requerido", JOptionPane.WARNING_MESSAGE);
            return false;
        }

        // 2. Validar Teléfono (Opcional o de 10 dígitos)
        if (!telefono.isEmpty()) {
            if (!telefono.matches("\\d{10}")) {
                JOptionPane.showMessageDialog(dialog, "El número de teléfono debe contener exactamente 10 dígitos numéricos.", "Teléfono Inválido", JOptionPane.WARNING_MESSAGE);
                return false;
            }
        }

        // 3. Validar Límite de Crédito Requerido y Válido
        if (limiteCreditoStr.isEmpty()) {
            JOptionPane.showMessageDialog(dialog, "El Límite de Crédito es obligatorio.", "Campo Requerido", JOptionPane.WARNING_MESSAGE);
            return false;
        }

        try {
            BigDecimal limite = new BigDecimal(limiteCreditoStr);
            if (limite.compareTo(BigDecimal.ZERO) < 0) {
                JOptionPane.showMessageDialog(dialog, "El límite de crédito no puede ser negativo.", "Monto Inválido", JOptionPane.WARNING_MESSAGE);
                return false;
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(dialog, "Ingrese un número válido para el límite de crédito.", "Error de Formato", JOptionPane.ERROR_MESSAGE);
            return false;
        }

        return true;
    }

    // ==========================================
    // MODAL: REGISTRAR NUEVO CLIENTE
    // ==========================================
    private void abrirModalNuevoCliente() {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Registrar Nuevo Cliente", true);
        dialog.setSize(480, 480);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout(0, 0));

        JPanel panelPrincipal = new JPanel(new BorderLayout(16, 16));
        panelPrincipal.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        panelPrincipal.setBackground(Color.WHITE);

        // --- ENCABEZADO ---
        JLabel lblTitulo = new JLabel("Información del Cliente");
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblTitulo.setForeground(new Color(30, 41, 59));

        // --- FORMULARIO CENTRAL ---
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 0, 6, 0);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        Font fontLabel = new Font("Segoe UI", Font.BOLD, 13);
        Color colorLabel = new Color(71, 85, 105);

        JTextField txtNombre = new JTextField();
        txtNombre.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtNombre.setPreferredSize(new Dimension(0, 38));
        txtNombre.putClientProperty("JTextField.placeholderText", "Ej. Ronaldo Isaias Murillo Aguilar");

        JTextField txtTelefono = new JTextField();
        txtTelefono.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtTelefono.setPreferredSize(new Dimension(0, 38));
        txtTelefono.putClientProperty("JTextField.placeholderText", "10 dígitos numéricos");

        JTextField txtDireccion = new JTextField();
        txtDireccion.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtDireccion.setPreferredSize(new Dimension(0, 38));
        txtDireccion.putClientProperty("JTextField.placeholderText", "Calle, Número, Colonia");

        JTextField txtLimiteCredito = new JTextField("0.00");
        txtLimiteCredito.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtLimiteCredito.setPreferredSize(new Dimension(0, 38));

        // Agregar Componentes al Formulario
        gbc.gridx = 0;
        gbc.gridy = 0;
        form.add(crearEtiqueta("Nombre *:", fontLabel, colorLabel), gbc);
        gbc.gridy = 1;
        form.add(txtNombre, gbc);

        gbc.gridy = 2;
        form.add(crearEtiqueta("Teléfono (10 dígitos):", fontLabel, colorLabel), gbc);
        gbc.gridy = 3;
        form.add(txtTelefono, gbc);

        gbc.gridy = 4;
        form.add(crearEtiqueta("Dirección:", fontLabel, colorLabel), gbc);
        gbc.gridy = 5;
        form.add(txtDireccion, gbc);

        gbc.gridy = 6;
        form.add(crearEtiqueta("Límite de Crédito ($) *:", fontLabel, colorLabel), gbc);
        gbc.gridy = 7;
        form.add(txtLimiteCredito, gbc);

        // --- BOTÓN DE ACCIÓN ---
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        btnPanel.setOpaque(false);

        JButton btnGuardar = new JButton("Guardar Cliente");
        btnGuardar.setBackground(new Color(16, 185, 129)); // Verde Esmeralda Moderno
        btnGuardar.setForeground(Color.WHITE);
        btnGuardar.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnGuardar.setPreferredSize(new Dimension(160, 42));
        btnGuardar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnGuardar.putClientProperty(com.formdev.flatlaf.FlatClientProperties.STYLE, "arc:12; borderWidth:0");

        btnGuardar.addActionListener(e -> {
            String nombre = txtNombre.getText().trim();
            String telefono = txtTelefono.getText().trim();
            String direccion = txtDireccion.getText().trim();
            String limiteStr = txtLimiteCredito.getText().trim();

            if (!validarCamposCliente(dialog, nombre, telefono, limiteStr)) {
                return;
            }

            try {
                ClienteDTO nuevo = new ClienteDTO();
                nuevo.setNombre(nombre);
                nuevo.setTelefono(telefono);
                nuevo.setDireccion(direccion);
                nuevo.setLimiteCredito(new BigDecimal(limiteStr));
                nuevo.setDeudaActual(BigDecimal.ZERO);

                clienteServicio.guardarCliente(nuevo);
                JOptionPane.showMessageDialog(dialog, "¡Cliente guardado exitosamente!");
                dialog.dispose();
                cargarDatosTabla();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, "Error al guardar el cliente: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnPanel.add(btnGuardar);

        panelPrincipal.add(lblTitulo, BorderLayout.NORTH);
        panelPrincipal.add(form, BorderLayout.CENTER);
        panelPrincipal.add(btnPanel, BorderLayout.SOUTH);

        dialog.add(panelPrincipal);
        dialog.setVisible(true);
    }

    // ==========================================
    // MODAL: EDITAR CLIENTE
    // ==========================================
    private void abrirModalEditarCliente() {
        int filaSeleccionada = tableClientes.getSelectedRow();
        if (filaSeleccionada == -1) {
            JOptionPane.showMessageDialog(this, "Por favor seleccione un cliente de la tabla para editar.", "Advertencia", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Long clienteId = (Long) tableModel.getValueAt(filaSeleccionada, 0);
        List<ClienteDTO> clientes = clienteServicio.obtenerTodosLosClientes();
        ClienteDTO clienteActual = clientes.stream().filter(c -> c.getId().equals(clienteId)).findFirst().orElse(null);

        if (clienteActual == null) {
            return;
        }

        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Editar Cliente", true);
        dialog.setSize(480, 480);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout(0, 0));

        JPanel panelPrincipal = new JPanel(new BorderLayout(16, 16));
        panelPrincipal.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        panelPrincipal.setBackground(Color.WHITE);

        // --- ENCABEZADO ---
        JLabel lblTitulo = new JLabel("Editar Información del Cliente");
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblTitulo.setForeground(new Color(30, 41, 59));

        // --- FORMULARIO CENTRAL ---
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 0, 6, 0);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        Font fontLabel = new Font("Segoe UI", Font.BOLD, 13);
        Color colorLabel = new Color(71, 85, 105);

        JTextField txtNombre = new JTextField(clienteActual.getNombre());
        txtNombre.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtNombre.setPreferredSize(new Dimension(0, 38));

        JTextField txtTelefono = new JTextField(clienteActual.getTelefono());
        txtTelefono.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtTelefono.setPreferredSize(new Dimension(0, 38));

        JTextField txtDireccion = new JTextField(clienteActual.getDireccion());
        txtDireccion.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtDireccion.setPreferredSize(new Dimension(0, 38));

        JTextField txtLimiteCredito = new JTextField(String.valueOf(clienteActual.getLimiteCredito()));
        txtLimiteCredito.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtLimiteCredito.setPreferredSize(new Dimension(0, 38));

        // Agregar Componentes al Formulario
        gbc.gridx = 0;
        gbc.gridy = 0;
        form.add(crearEtiqueta("Nombre / Razón Social *:", fontLabel, colorLabel), gbc);
        gbc.gridy = 1;
        form.add(txtNombre, gbc);

        gbc.gridy = 2;
        form.add(crearEtiqueta("Teléfono (10 dígitos):", fontLabel, colorLabel), gbc);
        gbc.gridy = 3;
        form.add(txtTelefono, gbc);

        gbc.gridy = 4;
        form.add(crearEtiqueta("Dirección:", fontLabel, colorLabel), gbc);
        gbc.gridy = 5;
        form.add(txtDireccion, gbc);

        gbc.gridy = 6;
        form.add(crearEtiqueta("Límite de Crédito ($) *:", fontLabel, colorLabel), gbc);
        gbc.gridy = 7;
        form.add(txtLimiteCredito, gbc);

        // --- BOTÓN DE ACCIÓN ---
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        btnPanel.setOpaque(false);

        JButton btnActualizar = new JButton("Actualizar Cliente");
        btnActualizar.setBackground(new Color(245, 158, 11)); // Ámbar / Naranja Moderno
        btnActualizar.setForeground(Color.WHITE);
        btnActualizar.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnActualizar.setPreferredSize(new Dimension(170, 42));
        btnActualizar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnActualizar.putClientProperty(com.formdev.flatlaf.FlatClientProperties.STYLE, "arc:12; borderWidth:0");

        btnActualizar.addActionListener(e -> {
            String nombre = txtNombre.getText().trim();
            String telefono = txtTelefono.getText().trim();
            String direccion = txtDireccion.getText().trim();
            String limiteStr = txtLimiteCredito.getText().trim();

            if (!validarCamposCliente(dialog, nombre, telefono, limiteStr)) {
                return;
            }

            try {
                clienteServicio.actualizarCliente(
                        clienteId,
                        nombre,
                        telefono,
                        direccion,
                        new BigDecimal(limiteStr)
                );
                JOptionPane.showMessageDialog(dialog, "¡Cliente actualizado correctamente!");
                dialog.dispose();
                cargarDatosTabla();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, "Error al actualizar: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnPanel.add(btnActualizar);

        panelPrincipal.add(lblTitulo, BorderLayout.NORTH);
        panelPrincipal.add(form, BorderLayout.CENTER);
        panelPrincipal.add(btnPanel, BorderLayout.SOUTH);

        dialog.add(panelPrincipal);
        dialog.setVisible(true);
    }

    // Método de soporte rápido para estilizar etiquetas
    private JLabel crearEtiqueta(String texto, Font font, Color color) {
        JLabel lbl = new JLabel(texto);
        lbl.setFont(font);
        lbl.setForeground(color);
        return lbl;
    }

    private void eliminarClienteSeleccionado() {
        int filaSeleccionada = tableClientes.getSelectedRow();
        if (filaSeleccionada == -1) {
            JOptionPane.showMessageDialog(this, "Por favor seleccione un cliente de la tabla para eliminar.", "Advertencia", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Long clienteId = (Long) tableModel.getValueAt(filaSeleccionada, 0);
        String nombreCliente = (String) tableModel.getValueAt(filaSeleccionada, 1);

        int confirmacion = JOptionPane.showConfirmDialog(this,
                "¿Está seguro de eliminar al cliente " + nombreCliente + "?",
                "Confirmar Eliminación",
                JOptionPane.YES_NO_OPTION);

        if (confirmacion == JOptionPane.YES_OPTION) {
            try {
                clienteServicio.eliminarCliente(clienteId);
                JOptionPane.showMessageDialog(this, "Cliente eliminado exitosamente.");
                cargarDatosTabla();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "No se puede eliminar", JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    private void abrirModalAbono() {
        // 1. Obtener todos los clientes de la BD previamente
        List<ClienteDTO> listaClientesOriginales = new ArrayList<>();
        if (clienteServicio != null) {
            try {
                List<ClienteDTO> clientes = clienteServicio.obtenerTodosLosClientes();
                if (clientes != null) {
                    listaClientesOriginales.addAll(clientes);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        // 2. Configuración del diálogo
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Registrar Abono a Deuda", true);
        dialog.setSize(680, 560);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout(0, 0));

        JPanel panelPrincipal = new JPanel(new BorderLayout(14, 14));
        panelPrincipal.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        panelPrincipal.setBackground(Color.WHITE);

        // --- ENCABEZADO Y BUSCADOR ---
        JPanel panelNorte = new JPanel(new BorderLayout(8, 8));
        panelNorte.setOpaque(false);

        JLabel lblTituloModal = new JLabel("Control de Cartera - Selección de Cliente y Venta");
        lblTituloModal.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblTituloModal.setForeground(new Color(30, 41, 59));

        JTextField txtFiltro = new JTextField();
        txtFiltro.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtFiltro.putClientProperty("JTextField.placeholderText", "Escribe el nombre del cliente para filtrar...");
        txtFiltro.putClientProperty("JTextField.showClearButton", true);
        txtFiltro.setPreferredSize(new Dimension(0, 38));

        panelNorte.add(lblTituloModal, BorderLayout.NORTH);
        panelNorte.add(txtFiltro, BorderLayout.CENTER);

        // --- TABLA DE CLIENTES ---
        String[] columnas = {"ID", "Nombre del Cliente", "Deuda Actual", "Envases Pendientes"};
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

        JTextField txtMontoAbono = new JTextField("0.00");
        txtMontoAbono.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtMontoAbono.putClientProperty("JTextField.showClearButton", true);

        // Clase auxiliar para manejar el combo box de ventas del cliente seleccionado
        class ItemVentaCombo {

            private Long ventaId;
            private String folio;
            private BigDecimal total;

            public ItemVentaCombo(Long ventaId, String folio, BigDecimal total) {
                this.ventaId = ventaId;
                this.folio = folio;
                this.total = total;
            }

            public Long getVentaId() {
                return ventaId;
            }

            public String getFolio() {
                return folio;
            }

            @Override
            public String toString() {
                return folio + " (Total: $" + (total != null ? total.toPlainString() : "0.00") + ")";
            }
        }

        JComboBox<ItemVentaCombo> cmbVentasCliente = new JComboBox<>();
        cmbVentasCliente.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        // Función para cargar las ventas del cliente seleccionado en la base de datos
        // Función para cargar las ventas del cliente seleccionado en la base de datos
        Runnable cargarVentasDelClienteSeleccionado = () -> {
            cmbVentasCliente.removeAllItems();
            int filaSel = tablaClientes.getSelectedRow();
            if (filaSel == -1) {
                return;
            }

            Long clienteId = (Long) modeloTabla.getValueAt(filaSel, 0);

            // AQUÍ: Usa tu método o variable de conexión existente (por ejemplo: ConexionBD.obtenerConexion() o dataSource.getConnection())
            try (Connection conn = Conexion.Conexion.conectar(); // <-- Cambia esto por tu método de conexión si es estático o diferente
                     PreparedStatement pstmt = conn.prepareStatement("SELECT id, uuid_venta, total FROM ventas WHERE cliente_id = ? ORDER BY id DESC LIMIT 50")) {

                pstmt.setLong(1, clienteId);
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        Long vId = rs.getLong("id");
                        String vFolio = rs.getString("uuid_venta");
                        if (vFolio == null || vFolio.isEmpty()) {
                            vFolio = "Venta #" + vId;
                        }
                        BigDecimal vTotal = rs.getBigDecimal("total");
                        cmbVentasCliente.addItem(new ItemVentaCombo(vId, vFolio, vTotal));
                    }
                }
            } catch (Exception ex) {
                System.err.println("Error al cargar ventas del cliente: " + ex.getMessage());
            }

            if (cmbVentasCliente.getItemCount() == 0) {
                cmbVentasCliente.addItem(new ItemVentaCombo(null, "Sin ventas registradas", BigDecimal.ZERO));
            }
        };
        // Listener cuando cambia la selección del cliente en la tabla
        tablaClientes.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                cargarVentasDelClienteSeleccionado.run();
            }
        });

        // Función para filtrar y llenar la tabla de clientes
        Runnable actualizarTabla = () -> {
            modeloTabla.setRowCount(0);
            String filtro = txtFiltro.getText().toLowerCase().trim();

            for (ClienteDTO c : listaClientesOriginales) {
                String nombre = c.getNombre() != null ? c.getNombre() : "";
                String telefono = c.getTelefono() != null ? c.getTelefono() : "";
                BigDecimal deuda = c.getDeudaActual() != null ? c.getDeudaActual() : BigDecimal.ZERO;
                int envases = c.getEnvasesPendientes() != null ? c.getEnvasesPendientes() : 0;

                if (filtro.isEmpty() || nombre.toLowerCase().contains(filtro) || telefono.toLowerCase().contains(filtro)) {
                    modeloTabla.addRow(new Object[]{c.getId(), nombre, "$" + deuda, envases + " pzas"});
                }
            }
            if (modeloTabla.getRowCount() > 0) {
                tablaClientes.setRowSelectionInterval(0, 0);
            }
        };

        actualizarTabla.run();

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
        scrollPane.setPreferredSize(new Dimension(0, 160));

        // --- PANEL DE FORMULARIO ---
        JPanel panelFormulario = new JPanel(new GridLayout(2, 2, 12, 10));
        panelFormulario.setOpaque(false);
        panelFormulario.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));

        Font fontLabel = new Font("Segoe UI", Font.BOLD, 13);
        Color colorLabel = new Color(71, 85, 105);

        JLabel lblMonto = new JLabel("Monto a Abonar ($):");
        lblMonto.setFont(fontLabel);
        lblMonto.setForeground(colorLabel);

        JLabel lblVenta = new JLabel("Venta Asociada (Folio):");
        lblVenta.setFont(fontLabel);
        lblVenta.setForeground(colorLabel);

        panelFormulario.add(lblMonto);
        panelFormulario.add(txtMontoAbono);
        panelFormulario.add(lblVenta);
        panelFormulario.add(cmbVentasCliente);

        // --- BOTÓN DE ACCIÓN ---
        JPanel btnPanel = new JPanel(new BorderLayout());
        btnPanel.setOpaque(false);

        JButton btnAplicar = new JButton("Registrar Abono y Relacionar Venta");
        btnAplicar.setBackground(new Color(13, 148, 136));
        btnAplicar.setForeground(Color.WHITE);
        btnAplicar.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnAplicar.setPreferredSize(new Dimension(0, 46));
        btnAplicar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnAplicar.putClientProperty(com.formdev.flatlaf.FlatClientProperties.STYLE, "arc:12; borderWidth:0");

        btnAplicar.addActionListener(e -> {
            try {
                int filaSeleccionada = tablaClientes.getSelectedRow();
                if (filaSeleccionada == -1) {
                    JOptionPane.showMessageDialog(dialog, "Seleccione un cliente de la tabla.", "Advertencia", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                Long clienteId = (Long) modeloTabla.getValueAt(filaSeleccionada, 0);
                BigDecimal monto = new BigDecimal(txtMontoAbono.getText().trim().isEmpty() ? "0" : txtMontoAbono.getText().trim());

                ItemVentaCombo seleccionVenta = (ItemVentaCombo) cmbVentasCliente.getSelectedItem();
                Long ventaIdSeleccionada = (seleccionVenta != null) ? seleccionVenta.getVentaId() : null;
                String folioSeleccionado = (seleccionVenta != null) ? seleccionVenta.getFolio() : null;

                // Construimos el DTO enviando el cliente y la relación exacta con la venta (ID y Folio)
                AbonoDTO abonoDto = new AbonoDTO();
                abonoDto.setClienteId(clienteId);
                abonoDto.setVentaId(ventaIdSeleccionada); // ID relacional en la BD
                abonoDto.setFolioVenta(folioSeleccionado); // Folio en texto (uuid_venta)
                abonoDto.setMonto(monto);
                abonoDto.setStatus("ACTIVO");

                // Invocamos el servicio encargado de guardar en la BD y actualizar saldos
                clienteServicio.registrarAbonoDetallado(abonoDto);

                JOptionPane.showMessageDialog(dialog, "¡Abono registrado y vinculado a la venta correctamente!");
                dialog.dispose();
                cargarDatosTabla();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialog, "Por favor, ingrese cantidades numéricas válidas.", "Error de Formato", JOptionPane.ERROR_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(), "Validación", JOptionPane.WARNING_MESSAGE);
            }
        });

        btnPanel.add(btnAplicar, BorderLayout.CENTER);

        JPanel panelCentro = new JPanel(new BorderLayout(0, 10));
        panelCentro.setOpaque(false);
        panelCentro.add(scrollPane, BorderLayout.CENTER);
        panelCentro.add(panelFormulario, BorderLayout.SOUTH);

        panelPrincipal.add(panelNorte, BorderLayout.NORTH);
        panelPrincipal.add(panelCentro, BorderLayout.CENTER);
        panelPrincipal.add(btnPanel, BorderLayout.SOUTH);

        dialog.add(panelPrincipal);
        dialog.setVisible(true);
    }

    private static class ItemCombo {

        private final Long id;
        private final String nombre;

        public ItemCombo(Long id, String nombre) {
            this.id = id;
            this.nombre = nombre;
        }

        public Long getId() {
            return id;
        }

        @Override
        public String toString() {
            return nombre;
        }
    }

    public static class ItemClienteCombo {

        private final Long id;
        private final String texto;

        public ItemClienteCombo(Long id, String texto) {
            this.id = id;
            this.texto = texto;
        }

        public Long getId() {
            return id;
        }

        @Override
        public String toString() {
            return texto;
        }
    }
}
