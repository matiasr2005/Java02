package com.estudio.nexus.ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

public class VentanaNexus extends JFrame {
    private static final String BASE_URL = "http://localhost:8080";
    private static final Color BG_DARK = new Color(11, 15, 23);
    private static final Color PANEL_DARK = new Color(19, 26, 40);
    private static final Color CARD_DARK = new Color(27, 37, 56);
    private static final Color BORDER_COLOR = new Color(148, 163, 184, 48);
    private static final Color TEXT_MAIN = new Color(241, 245, 249);
    private static final Color TEXT_MUTED = new Color(148, 163, 184);
    private static final Color ACCENT = new Color(99, 102, 241);
    private static final Color ACCENT_HOVER = new Color(129, 140, 248);
    private static final Color ACCENT_2 = new Color(34, 211, 238);
    private static final Color OK_COLOR = new Color(52, 211, 153);
    private static final Color DANGER = new Color(153, 27, 27);

    private static final Map<String, String> DEMO_USERS_BY_ROLE = Map.of(
            "ADMINISTRADOR", "mat_admin",
            "ORGANIZADOR", "camila_org",
            "JUGADOR", "lucas_gg",
            "PATROCINADOR", "elena_sponsor"
    );

    private final HttpClient http = HttpClient.newHttpClient();

    private String rolActual = "INVITADO";
    private int idUsuarioActual = 0;
    private Point dragOffset;

    private final JLabel lblUsuario = new JLabel("Invitado");
    private final JLabel lblRol = new JLabel("SIN ROL");
    private final JLabel lblPermisos = new JLabel("Solo lectura pública");
    private final JLabel lblEstadoDb = new JLabel("Conectando...");
    private final JLabel lblEstadoApi = new JLabel("Listo");

    private final DefaultTableModel modeloTorneos = new DefaultTableModel(
            new Object[]{"ID", "Nombre", "Juego", "Modalidad", "Premio", "Estado"}, 0);
    private final DefaultTableModel modeloEquipos = new DefaultTableModel(
            new Object[]{"ID", "Equipo", "Estado", "Descripción"}, 0);
    private final DefaultTableModel modeloSponsors = new DefaultTableModel(
            new Object[]{"ID", "Marca", "Tier", "Aporte USD", "Activo"}, 0);
    private final DefaultTableModel modeloPremios = new DefaultTableModel(
            new Object[]{"ID", "Torneo", "Puesto", "Patrocinador", "Monto USD"}, 0);
    private final DefaultTableModel modeloRanking = new DefaultTableModel(
            new Object[]{"#", "Equipo", "Pts", "V", "D"}, 0);

    private final List<RoleGuardedComponent> guardedComponents = new ArrayList<>();

    private record RoleGuardedComponent(Component comp, Set<String> roles) {}
    private record TablaConReferencia(JTable tabla, JScrollPane scroll) {}

    public VentanaNexus() {
        setUndecorated(true);
        setSize(1200, 760);
        setLocationRelativeTo(null);
        // Evitar fondo translúcido en X11/compositor si notas parpadeos al mover el ratón
        setShape(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 26, 26));

        RoundedPanel root = new RoundedPanel(26, BG_DARK, BORDER_COLOR);
        root.setLayout(new BorderLayout(14, 14));
        root.setBorder(new EmptyBorder(14, 14, 14, 14));

        root.add(crearBarraSuperior(), BorderLayout.NORTH);
        root.add(crearPanelLogin(), BorderLayout.WEST);
        root.add(crearTabsPrincipales(), BorderLayout.CENTER);
        root.add(crearBarraInferior(), BorderLayout.SOUTH);

        setContentPane(root);
        aplicarRbac();
        refrescarDatos();
    }

    private JPanel crearBarraSuperior() {
        RoundedPanel bar = new RoundedPanel(18, PANEL_DARK, BORDER_COLOR);
        bar.setLayout(new BorderLayout());
        bar.setBorder(new EmptyBorder(10, 16, 10, 16));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);

        JLabel badge = new JLabel("NX", SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setPaint(new GradientPaint(0, 0, ACCENT, getWidth(), getHeight(), ACCENT_2));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                } finally {
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        badge.setPreferredSize(new Dimension(38, 38));
        badge.setForeground(new Color(8, 16, 28));
        badge.setFont(new Font("SansSerif", Font.BOLD, 14));

        JLabel titulo = new JLabel("NEXUS · Desktop RBAC");
        titulo.setForeground(TEXT_MAIN);
        titulo.setFont(new Font("SansSerif", Font.BOLD, 16));

        left.add(badge);
        left.add(titulo);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);

        JButton btnRefrescar = crearBoton("Actualizar", CARD_DARK, TEXT_MAIN, false);
        btnRefrescar.addActionListener(e -> refrescarDatos());

        JButton btnMin = crearBoton("—", CARD_DARK, TEXT_MUTED, false);
        btnMin.addActionListener(e -> setState(JFrame.ICONIFIED));

        JButton btnCerrar = crearBoton("✕", DANGER, Color.WHITE, false);
        btnCerrar.addActionListener(e -> dispose());

        right.add(btnRefrescar);
        right.add(btnMin);
        right.add(btnCerrar);

        bar.add(left, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);

        MouseAdapter drag = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragOffset = e.getPoint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (dragOffset != null) {
                    Point p = getLocationOnScreen();
                    setLocation(p.x + e.getX() - dragOffset.x, p.y + e.getY() - dragOffset.y);
                }
            }
        };
        bar.addMouseListener(drag);
        bar.addMouseMotionListener(drag);
        return bar;
    }

    private JPanel crearPanelLogin() {
        RoundedPanel side = new RoundedPanel(20, PANEL_DARK, BORDER_COLOR);
        side.setPreferredSize(new Dimension(285, 0));
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBorder(new EmptyBorder(16, 16, 16, 16));

        JLabel title = new JLabel("Iniciar sesión");
        title.setForeground(TEXT_MAIN);
        title.setFont(new Font("SansSerif", Font.BOLD, 16));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JComboBox<String> cmbRol = new JComboBox<>(new String[]{
                "ADMINISTRADOR",
                "ORGANIZADOR",
                "JUGADOR",
                "PATROCINADOR"
        });
        estilizarCombo(cmbRol);

        JTextField txtUser = crearInput("mat_admin");
        txtUser.setText("mat_admin");

        JPasswordField txtPass = new JPasswordField();
        estilizarCampo(txtPass);

        cmbRol.addActionListener(e -> {
            String rol = (String) cmbRol.getSelectedItem();
            if (rol != null && DEMO_USERS_BY_ROLE.containsKey(rol)) {
                txtUser.setText(DEMO_USERS_BY_ROLE.get(rol));
            }
        });

        JButton btnLogin = crearBoton("Entrar al sistema", ACCENT, Color.WHITE, true);
        btnLogin.addActionListener(e -> hacerLogin(
                txtUser.getText().trim(),
                new String(txtPass.getPassword()),
                true
        ));

        JButton btnDemo = crearBoton("Demo del rol", CARD_DARK, ACCENT_2, false);
        btnDemo.addActionListener(e -> {
            String rol = (String) cmbRol.getSelectedItem();
            if (rol != null) {
                String u = DEMO_USERS_BY_ROLE.get(rol);
                txtUser.setText(u);
                hacerLogin(u, "", false);
            }
        });

        JButton btnLogout = crearBoton("Cerrar sesión", CARD_DARK, TEXT_MUTED, false);
        btnLogout.addActionListener(e -> {
            rolActual = "INVITADO";
            idUsuarioActual = 0;
            lblUsuario.setText("Invitado");
            lblRol.setText("SIN ROL");
            lblPermisos.setText("Solo lectura pública");
            aplicarRbac();
            lblEstadoApi.setText("Sesión cerrada");
        });

        RoundedPanel sessionCard = new RoundedPanel(16, CARD_DARK, BORDER_COLOR);
        sessionCard.setLayout(new BoxLayout(sessionCard, BoxLayout.Y_AXIS));
        sessionCard.setBorder(new EmptyBorder(12, 12, 12, 12));
        sessionCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 108));
        sessionCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblTag = new JLabel("Sesión activa");
        lblTag.setForeground(TEXT_MUTED);
        lblTag.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lblUsuario.setForeground(TEXT_MAIN);
        lblUsuario.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblRol.setForeground(ACCENT_2);
        lblRol.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblPermisos.setForeground(TEXT_MUTED);
        lblPermisos.setFont(new Font("SansSerif", Font.PLAIN, 11));

        sessionCard.add(lblTag);
        sessionCard.add(Box.createVerticalStrut(4));
        sessionCard.add(lblUsuario);
        sessionCard.add(Box.createVerticalStrut(4));
        sessionCard.add(lblRol);
        sessionCard.add(Box.createVerticalStrut(4));
        sessionCard.add(lblPermisos);

        side.add(title);
        side.add(Box.createVerticalStrut(12));
        side.add(crearEtiqueta("Rol objetivo"));
        side.add(Box.createVerticalStrut(4));
        side.add(cmbRol);
        side.add(Box.createVerticalStrut(10));
        side.add(crearEtiqueta("Usuario o correo"));
        side.add(Box.createVerticalStrut(4));
        side.add(txtUser);
        side.add(Box.createVerticalStrut(10));
        side.add(crearEtiqueta("Contraseña / hash"));
        side.add(Box.createVerticalStrut(4));
        side.add(txtPass);
        side.add(Box.createVerticalStrut(12));
        side.add(btnLogin);
        side.add(Box.createVerticalStrut(8));
        side.add(btnDemo);
        side.add(Box.createVerticalStrut(14));
        side.add(sessionCard);
        side.add(Box.createVerticalGlue());
        side.add(btnLogout);
        return side;
    }

    private JTabbedPane crearTabsPrincipales() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setOpaque(true);
        tabs.setBackground(BG_DARK);
        tabs.setForeground(TEXT_MAIN);
        tabs.setFont(new Font("SansSerif", Font.BOLD, 12));
        tabs.setUI(new BasicTabbedPaneUI() {
            @Override
            protected void installDefaults() {
                super.installDefaults();
                highlight = PANEL_DARK;
                lightHighlight = PANEL_DARK;
                shadow = BG_DARK;
                darkShadow = BG_DARK;
                focus = ACCENT;
            }

            @Override
            protected void paintTabBackground(Graphics g, int tabPlacement, int tabIndex,
                                              int x, int y, int w, int h, boolean isSelected) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(isSelected ? ACCENT : PANEL_DARK);
                    g2.fillRoundRect(x + 2, y + 2, w - 4, h - 4, 12, 12);
                } finally {
                    g2.dispose();
                }
            }

            @Override
            protected void paintTabBorder(Graphics g, int tabPlacement, int tabIndex,
                                          int x, int y, int w, int h, boolean isSelected) {
            }

            @Override
            protected void paintContentBorder(Graphics g, int tabPlacement, int selectedIndex) {
            }

            @Override
            protected Insets getTabAreaInsets(int tabPlacement) {
                return new Insets(4, 4, 8, 4);
            }
        });

        tabs.addTab("Torneos", crearTabTorneos());
        tabs.addTab("Equipos", crearTabEquipos());
        tabs.addTab("Patrocinadores & Premios", crearTabSponsorsPremios());
        tabs.addTab("Ranking", crearTabRanking());
        return tabs;
    }

    private JPanel crearTabTorneos() {
        JPanel p = new JPanel(new BorderLayout(12, 12));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(6, 4, 4, 4));

        RoundedPanel form = new RoundedPanel(18, PANEL_DARK, BORDER_COLOR);
        form.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 10));

        JTextField txtNombre = crearInput("Nombre torneo");
        txtNombre.setPreferredSize(new Dimension(190, 36));
        JTextField txtJuego = crearInput("Videojuego");
        txtJuego.setPreferredSize(new Dimension(140, 36));
        JTextField txtMod = crearInput("5v5");
        txtMod.setPreferredSize(new Dimension(95, 36));
        JTextField txtPremio = crearInput("500");
        txtPremio.setPreferredSize(new Dimension(90, 36));

        JButton btnCrear = crearBoton("Crear torneo", ACCENT, Color.WHITE, true);
        registrarGuardia(btnCrear, Set.of("ADMINISTRADOR", "ORGANIZADOR"));

        TablaConReferencia tablaRef = crearTablaConReferencia(modeloTorneos);

        JButton btnEliminar = crearBoton("Eliminar", DANGER, Color.WHITE, false);
        registrarGuardia(btnEliminar, Set.of("ADMINISTRADOR", "ORGANIZADOR"));

        btnCrear.addActionListener(e -> {
            if (!validarCamposObligatorios(txtNombre.getText(), txtJuego.getText(), txtMod.getText())) {
                return;
            }
            Double premio = parsearMontoNoNegativo(
                    txtPremio.getText().isBlank() ? "0" : txtPremio.getText(), "El premio");
            if (premio == null) return;

            String body = String.format(Locale.ROOT,
                    "{\"nombre\":\"%s\",\"videojuego\":\"%s\",\"modalidad\":\"%s\",\"maxParticipantes\":8,\"premio\":%.2f}",
                    esc(txtNombre.getText().trim()),
                    esc(txtJuego.getText().trim()),
                    esc(txtMod.getText().trim()),
                    premio);
            enviarEscritura("POST", "/api/torneos", body, "Torneo creado");
        });

        btnEliminar.addActionListener(e -> {
            int fila = tablaRef.tabla().getSelectedRow();
            if (fila < 0) {
                mostrarError("Selecciona un torneo en la tabla para eliminar.");
                return;
            }
            String id = String.valueOf(modeloTorneos.getValueAt(fila, 0)).trim();
            String nombre = String.valueOf(modeloTorneos.getValueAt(fila, 1)).trim();
            int op = JOptionPane.showConfirmDialog(
                    this,
                    "¿Eliminar el torneo #" + id + (nombre.isEmpty() ? " (vacío)" : " - " + nombre) + "?",
                    "Confirmar eliminación",
                    JOptionPane.YES_NO_OPTION);
            if (op == JOptionPane.YES_OPTION) {
                enviarEliminacion("/api/torneos/" + id, "Torneo #" + id + " eliminado");
            }
        });

        form.add(txtNombre);
        form.add(txtJuego);
        form.add(txtMod);
        form.add(txtPremio);
        form.add(btnCrear);
        form.add(btnEliminar);

        p.add(form, BorderLayout.NORTH);
        p.add(tablaRef.scroll(), BorderLayout.CENTER);
        return p;
    }

    private JPanel crearTabEquipos() {
        JPanel p = new JPanel(new BorderLayout(12, 12));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(6, 4, 4, 4));

        RoundedPanel form = new RoundedPanel(18, PANEL_DARK, BORDER_COLOR);
        form.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 10));

        JTextField txtEquipo = crearInput("Nombre equipo");
        txtEquipo.setPreferredSize(new Dimension(210, 36));
        JTextField txtDesc = crearInput("Descripción");
        txtDesc.setPreferredSize(new Dimension(230, 36));

        JButton btnCrear = crearBoton("Crear equipo", ACCENT, Color.WHITE, true);
        registrarGuardia(btnCrear, Set.of("ADMINISTRADOR", "ORGANIZADOR", "JUGADOR"));

        TablaConReferencia tablaRef = crearTablaConReferencia(modeloEquipos);

        JButton btnEliminar = crearBoton("Eliminar", DANGER, Color.WHITE, false);
        registrarGuardia(btnEliminar, Set.of("ADMINISTRADOR", "ORGANIZADOR"));

        btnCrear.addActionListener(e -> {
            if (!validarCamposObligatorios(txtEquipo.getText())) {
                return;
            }
            String body = String.format(Locale.ROOT,
                    "{\"nombre\":\"%s\",\"descripcion\":\"%s\",\"idCapitan\":%d}",
                    esc(txtEquipo.getText().trim()),
                    esc(txtDesc.getText().trim()),
                    idUsuarioActual > 0 ? idUsuarioActual : -1);
            enviarEscritura("POST", "/api/equipos", body, "Equipo creado");
        });

        btnEliminar.addActionListener(e -> {
            int fila = tablaRef.tabla().getSelectedRow();
            if (fila < 0) {
                mostrarError("Selecciona un equipo en la tabla para eliminar.");
                return;
            }
            String id = String.valueOf(modeloEquipos.getValueAt(fila, 0)).trim();
            String nombre = String.valueOf(modeloEquipos.getValueAt(fila, 1)).trim();
            int op = JOptionPane.showConfirmDialog(
                    this,
                    "¿Eliminar el equipo #" + id + (nombre.isEmpty() ? " (vacío)" : " - " + nombre) + "?",
                    "Confirmar eliminación",
                    JOptionPane.YES_NO_OPTION);
            if (op == JOptionPane.YES_OPTION) {
                enviarEliminacion("/api/equipos/" + id, "Equipo #" + id + " eliminado");
            }
        });

        form.add(txtEquipo);
        form.add(txtDesc);
        form.add(btnCrear);
        form.add(btnEliminar);

        p.add(form, BorderLayout.NORTH);
        p.add(tablaRef.scroll(), BorderLayout.CENTER);
        return p;
    }

    private JPanel crearTabSponsorsPremios() {
        JPanel p = new JPanel(new GridLayout(2, 1, 12, 12));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(6, 4, 4, 4));

        JPanel top = new JPanel(new BorderLayout(8, 8));
        top.setOpaque(false);
        RoundedPanel formSp = new RoundedPanel(18, PANEL_DARK, BORDER_COLOR);
        formSp.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 8));

        JTextField txtMarca = crearInput("Marca");
        txtMarca.setPreferredSize(new Dimension(170, 36));
        JTextField txtTier = crearInput("DIAMANTE");
        txtTier.setPreferredSize(new Dimension(115, 36));
        JTextField txtAporte = crearInput("500");
        txtAporte.setPreferredSize(new Dimension(95, 36));

        JButton btnSponsor = crearBoton("Guardar patrocinador", ACCENT, Color.WHITE, true);
        registrarGuardia(btnSponsor, Set.of("ADMINISTRADOR", "ORGANIZADOR", "PATROCINADOR"));

        TablaConReferencia sponsorsRef = crearTablaConReferencia(modeloSponsors);

        JButton btnEliminarSponsor = crearBoton("Eliminar", DANGER, Color.WHITE, false);
        registrarGuardia(btnEliminarSponsor, Set.of("ADMINISTRADOR", "ORGANIZADOR"));

        btnSponsor.addActionListener(e -> {
            if (!validarCamposObligatorios(txtMarca.getText())) {
                return;
            }
            Double aporte = parsearMontoNoNegativo(
                    txtAporte.getText().isBlank() ? "0" : txtAporte.getText(), "El aporte USD");
            if (aporte == null) return;

            String tier = txtTier.getText().isBlank() ? "SILVER" : txtTier.getText().trim();
            String body = String.format(Locale.ROOT,
                    "{\"nombre\":\"%s\",\"tier\":\"%s\",\"aporte_usd\":%.2f,\"sitio_web\":\"\"}",
                    esc(txtMarca.getText().trim()),
                    esc(tier),
                    aporte);
            enviarEscritura("POST", "/api/patrocinadores", body, "Patrocinador guardado");
        });

        btnEliminarSponsor.addActionListener(e -> {
            int fila = sponsorsRef.tabla().getSelectedRow();
            if (fila < 0) {
                mostrarError("Selecciona un patrocinador en la tabla para eliminar.");
                return;
            }
            String id = String.valueOf(modeloSponsors.getValueAt(fila, 0)).trim();
            String nombre = String.valueOf(modeloSponsors.getValueAt(fila, 1)).trim();
            int op = JOptionPane.showConfirmDialog(
                    this,
                    "¿Eliminar el patrocinador #" + id + (nombre.isEmpty() ? " (vacío)" : " - " + nombre) + "?",
                    "Confirmar eliminación",
                    JOptionPane.YES_NO_OPTION);
            if (op == JOptionPane.YES_OPTION) {
                enviarEliminacion("/api/patrocinadores/" + id, "Patrocinador #" + id + " eliminado");
            }
        });

        formSp.add(txtMarca);
        formSp.add(txtTier);
        formSp.add(txtAporte);
        formSp.add(btnSponsor);
        formSp.add(btnEliminarSponsor);

        top.add(formSp, BorderLayout.NORTH);
        top.add(sponsorsRef.scroll(), BorderLayout.CENTER);

        p.add(top);
        p.add(crearTablaConReferencia(modeloPremios).scroll());
        return p;
    }

    private JPanel crearTabRanking() {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(6, 4, 4, 4));
        p.add(crearTablaConReferencia(modeloRanking).scroll(), BorderLayout.CENTER);
        return p;
    }

    private JPanel crearBarraInferior() {
        RoundedPanel bar = new RoundedPanel(16, PANEL_DARK, BORDER_COLOR);
        bar.setLayout(new BorderLayout());
        bar.setBorder(new EmptyBorder(8, 14, 8, 14));
        lblEstadoDb.setForeground(TEXT_MUTED);
        lblEstadoApi.setForeground(OK_COLOR);
        bar.add(lblEstadoDb, BorderLayout.WEST);
        bar.add(lblEstadoApi, BorderLayout.EAST);
        return bar;
    }

    private boolean validarCamposObligatorios(String... valores) {
        for (String v : valores) {
            if (v == null || v.trim().isEmpty()) {
                mostrarError("Completa todos los campos obligatorios antes de guardar.");
                return false;
            }
        }
        return true;
    }

    private Double parsearMontoNoNegativo(String texto, String etiqueta) {
        try {
            double val = Double.parseDouble(texto.trim().replace(",", "."));
            if (val < 0 || Double.isNaN(val) || Double.isInfinite(val)) {
                mostrarError(etiqueta + " debe ser un número mayor o igual a 0.");
                return null;
            }
            return val;
        } catch (NumberFormatException ex) {
            mostrarError(etiqueta + " debe ser un número válido.");
            return null;
        }
    }

    private void registrarGuardia(Component c, Set<String> roles) {
        guardedComponents.add(new RoleGuardedComponent(c, roles));
    }

    private void aplicarRbac() {
        for (RoleGuardedComponent g : guardedComponents) {
            boolean ok = g.roles().contains(rolActual);
            if (g.comp().isEnabled() != ok) {
                g.comp().setEnabled(ok);
                if (g.comp() instanceof JComponent jc) {
                    jc.setToolTipText(ok ? "Permitido para " + rolActual : "Requiere: " + String.join(", ", g.roles()));
                }
                g.comp().repaint(0, 0, g.comp().getWidth(), g.comp().getHeight());
            }
        }
    }

    private String descripcionPermisos(String rol) {
        return switch (rol) {
            case "ADMINISTRADOR" -> "Acceso total (Torneos, Equipos, Sponsors)";
            case "ORGANIZADOR" -> "Gestiona torneos, equipos y sponsors";
            case "JUGADOR" -> "Crea equipos · Torneos bloqueados";
            case "PATROCINADOR" -> "Gestiona sponsors · Torneos/Equipos bloqueados";
            default -> "Solo lectura pública";
        };
    }

    private void hacerLogin(String usuario, String pass, boolean exigirPassword) {
        if (usuario.isBlank()) {
            mostrarError("Ingresa usuario o correo.");
            return;
        }
        if (exigirPassword && pass.isBlank()) {
            mostrarError("Ingresa la contraseña o hash para iniciar sesión.");
            return;
        }
        new Thread(() -> {
            try {
                String body = String.format("{\"usuario\":\"%s\",\"password\":\"%s\"}", esc(usuario), esc(pass));
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(BASE_URL + "/api/login"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(body))
                        .build();
                HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() != 200) {
                    SwingUtilities.invokeLater(() -> mostrarError("Login fallido (" + resp.statusCode() + "): " + resp.body()));
                    return;
                }
                String json = resp.body();
                String rol = extraer(json, "rol", "INVITADO");
                int id = Integer.parseInt(extraer(json, "id_usuario", "0"));
                String nombre = extraer(json, "nombre", usuario);

                SwingUtilities.invokeLater(() -> {
                    rolActual = rol;
                    idUsuarioActual = id;
                    lblUsuario.setText(nombre + " (@" + usuario + ")");
                    lblRol.setText(rolActual);
                    lblPermisos.setText(descripcionPermisos(rolActual));
                    lblEstadoApi.setText("Autenticado como " + rolActual);
                    aplicarRbac();
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> mostrarError("Error de conexión: " + ex.getMessage()));
            }
        }).start();
    }

    private void enviarEscritura(String metodo, String ruta, String body, String okMsg) {
        new Thread(() -> {
            try {
                HttpRequest.Builder b = HttpRequest.newBuilder()
                        .uri(URI.create(BASE_URL + ruta))
                        .header("Content-Type", "application/json")
                        .header("X-Rol", rolActual);
                if ("PUT".equalsIgnoreCase(metodo)) {
                    b.PUT(HttpRequest.BodyPublishers.ofString(body));
                } else {
                    b.POST(HttpRequest.BodyPublishers.ofString(body));
                }
                HttpResponse<String> resp = http.send(b.build(), HttpResponse.BodyHandlers.ofString());
                SwingUtilities.invokeLater(() -> {
                    if (resp.statusCode() == 403) {
                        mostrarError("RBAC 403: Rol " + rolActual + " sin permiso en " + ruta);
                        return;
                    }
                    if (resp.statusCode() >= 400) {
                        mostrarError("Error " + resp.statusCode() + ": " + resp.body());
                        return;
                    }
                    lblEstadoApi.setText(okMsg);
                    refrescarDatos();
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> mostrarError(ex.getMessage()));
            }
        }).start();
    }

    private void enviarEliminacion(String ruta, String okMsg) {
        new Thread(() -> {
            try {
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(BASE_URL + ruta))
                        .header("X-Rol", rolActual)
                        .DELETE()
                        .build();
                HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
                SwingUtilities.invokeLater(() -> {
                    if (resp.statusCode() == 403) {
                        mostrarError("RBAC 403: Rol " + rolActual + " sin permiso para eliminar.");
                        return;
                    }
                    if (resp.statusCode() == 404 || resp.statusCode() == 405) {
                        mostrarError("El backend aún no soporta DELETE en " + ruta + " (" + resp.statusCode() + ").");
                        return;
                    }
                    if (resp.statusCode() >= 400) {
                        mostrarError("Error " + resp.statusCode() + ": " + resp.body());
                        return;
                    }
                    lblEstadoApi.setText(okMsg);
                    refrescarDatos();
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> mostrarError(ex.getMessage()));
            }
        }).start();
    }

    private void refrescarDatos() {
        new Thread(() -> {
            try {
                String estado = getJson("/api/estado");
                String torneos = getJson("/api/torneos");
                String equipos = getJson("/api/equipos");
                String sponsors = getJson("/api/patrocinadores");
                String premios = getJson("/api/premios");
                String ranking = getJson("/api/ranking?idTorneo=1");

                SwingUtilities.invokeLater(() -> {
                    lblEstadoDb.setText("BD: " + extraer(estado, "bd", "nexus_db")
                            + " · Torneos: " + extraer(estado, "torneos", "0")
                            + " · Equipos: " + extraer(estado, "equipos", "0"));

                    cargarModelo(modeloTorneos, torneos, new String[]{"id", "nombre", "videojuego", "modalidad", "premio", "estado"});
                    cargarModelo(modeloEquipos, equipos, new String[]{"id", "nombre", "estado", "descripcion"});
                    cargarModelo(modeloSponsors, sponsors, new String[]{"id_patrocinador", "nombre", "tier", "aporte_usd", "activo"});
                    cargarModelo(modeloPremios, premios, new String[]{"id_premio", "torneo", "puesto", "patrocinador", "monto_usd"});
                    cargarModelo(modeloRanking, ranking, new String[]{"posicion", "nombreEquipo", "puntos", "victorias", "derrotas"});
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> lblEstadoDb.setText("Sin conexión API: " + ex.getMessage()));
            }
        }).start();
    }

    private String getJson(String ruta) throws Exception {
        HttpRequest req = HttpRequest.newBuilder().uri(URI.create(BASE_URL + ruta)).GET().build();
        return http.send(req, HttpResponse.BodyHandlers.ofString()).body();
    }

    private void cargarModelo(DefaultTableModel model, String jsonArray, String[] keys) {
        model.setRowCount(0);
        Matcher objMatcher = Pattern.compile("\\{[^{}]*\\}").matcher(jsonArray);
        while (objMatcher.find()) {
            String obj = objMatcher.group();
            Object[] fila = new Object[keys.length];
            for (int i = 0; i < keys.length; i++) {
                fila[i] = extraer(obj, keys[i], "");
            }
            model.addRow(fila);
        }
    }

    private String extraer(String json, String key, String def) {
        Matcher mStr = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
        if (mStr.find()) return mStr.group(1);
        Matcher mNum = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*([^,}\\]]+)").matcher(json);
        return mNum.find() ? mNum.group(1).trim() : def;
    }

    private String esc(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private void mostrarError(String msg) {
        lblEstadoApi.setText(msg);
        JOptionPane.showMessageDialog(this, msg, "NEXUS", JOptionPane.WARNING_MESSAGE);
    }

    private TablaConReferencia crearTablaConReferencia(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setBackground(CARD_DARK);
        table.setForeground(TEXT_MAIN);
        table.setGridColor(BORDER_COLOR);
        table.setSelectionBackground(new Color(99, 102, 241, 90));
        table.setSelectionForeground(Color.WHITE);
        table.setRowHeight(28);
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
        table.setFillsViewportHeight(true);

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val, boolean sel, boolean foc, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t, val, sel, foc, r, c);
                comp.setBackground(sel ? new Color(79, 70, 229) : (r % 2 == 0 ? CARD_DARK : PANEL_DARK));
                comp.setForeground(TEXT_MAIN);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                return comp;
            }
        };
        table.setDefaultRenderer(Object.class, cellRenderer);

        JTableHeader header = table.getTableHeader();
        header.setBackground(PANEL_DARK);
        header.setForeground(TEXT_MUTED);
        header.setFont(new Font("SansSerif", Font.BOLD, 12));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR));

        JScrollPane sp = new JScrollPane(table);
        sp.getViewport().setBackground(CARD_DARK);
        sp.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1, true));
        return new TablaConReferencia(table, sp);
    }

    private JLabel crearEtiqueta(String txt) {
        JLabel l = new JLabel(txt);
        l.setForeground(TEXT_MUTED);
        l.setFont(new Font("SansSerif", Font.PLAIN, 12));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private JTextField crearInput(String placeholder) {
        JTextField tf = new JTextField();
        tf.setToolTipText(placeholder);
        estilizarCampo(tf);
        return tf;
    }

    private void estilizarCampo(JTextField tf) {
        tf.setBackground(CARD_DARK);
        tf.setForeground(TEXT_MAIN);
        tf.setCaretColor(ACCENT_2);
        tf.setFont(new Font("SansSerif", Font.PLAIN, 13));
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(7, 11, 7, 11)));
        tf.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        tf.setAlignmentX(Component.LEFT_ALIGNMENT);
    }

    private void estilizarCombo(JComboBox<String> cmb) {
        cmb.setBackground(CARD_DARK);
        cmb.setForeground(TEXT_MAIN);
        cmb.setFont(new Font("SansSerif", Font.BOLD, 12));
        cmb.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        cmb.setAlignmentX(Component.LEFT_ALIGNMENT);
        cmb.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                l.setBackground(isSelected ? ACCENT : CARD_DARK);
                l.setForeground(TEXT_MAIN);
                l.setBorder(new EmptyBorder(6, 10, 6, 10));
                return l;
            }
        });
        cmb.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton b = new JButton("▾");
                b.setBackground(CARD_DARK);
                b.setForeground(TEXT_MUTED);
                b.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 8));
                return b;
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
                g.setColor(CARD_DARK);
                g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
            }
        });
    }

    private JButton crearBoton(String texto, Color bg, Color fg, boolean primary) {
        JButton btn = new JButton(texto) {
            private boolean hover = false;

            {
                setOpaque(false);
                setDoubleBuffered(true);
                setRolloverEnabled(false);
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        if (!hover && isEnabled()) {
                            hover = true;
                            repaint(0, 0, getWidth(), getHeight());
                        }
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        if (hover) {
                            hover = false;
                            repaint(0, 0, getWidth(), getHeight());
                        }
                    }
                });
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setClip(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 14, 14));

                    Color fill = !isEnabled()
                            ? new Color(45, 55, 72)
                            : (hover ? (primary ? ACCENT_HOVER : bg.brighter()) : bg);
                    g2.setColor(fill);
                    g2.fillRect(0, 0, getWidth(), getHeight());

                    if (!isEnabled()) {
                        g2.setColor(BORDER_COLOR);
                        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                    }

                    g2.setFont(getFont());
                    g2.setColor(isEnabled() ? fg : new Color(148, 163, 184, 150));
                    FontMetrics fm = g2.getFontMetrics();
                    String text = getText();
                    int tx = (getWidth() - fm.stringWidth(text)) / 2;
                    int ty = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
                    g2.drawString(text, tx, ty);
                } finally {
                    g2.dispose();
                }
            }
        };
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(Math.max(115, texto.length() * 8 + 28), 38));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        return btn;
    }

    private static class RoundedPanel extends JPanel {
        private final int radius;
        private final Color bg;
        private final Color border;

        RoundedPanel(int radius, Color bg, Color border) {
            this.radius = radius;
            this.bg = bg;
            this.border = border;
            setOpaque(false);
            setDoubleBuffered(true);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
                g2.setColor(border);
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new VentanaNexus().setVisible(true));
    }
}