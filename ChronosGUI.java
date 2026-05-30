package ui;

import battery.Battery;
import battery.BatteryCalculator;
import models.Task;
import models.User;
import scheduler.DailySchedule;
import scheduler.TaskManager;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.basic.BasicProgressBarUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;
import java.util.Timer;

// main swing frame that wires battery task manager and user into sidebar meters task grid dialogs and status messaging
public class ChronosGUI extends JFrame {

    private final DailySchedule dailySchedule;
    private final Battery battery;
    private final TaskManager taskManager;
    private final User user;

    private JProgressBar overallBatteryBar;
    private JProgressBar deepWorkBar;
    private JProgressBar routineBar;
    private JTable taskTable;
    private DefaultTableModel tableModel;
    private JLabel statusLabel;
    private JLabel clockLabel;
    private JLabel dateLabel;
    private JLabel tasksTodayLabel;
    private JLabel completedLabel;
    private JLabel energyUsedLabel;
    private boolean isEmergencyAlertShown;
    private boolean emergencyModeEnabled = false;

    // shared rgb anchors for cards bars and text on the dark skin
    private static final Color BG_MAIN       = new Color(10,  12,  20);
    private static final Color BG_CARD       = new Color(18,  22,  36);
    private static final Color BG_HEADER     = new Color(14,  17,  28);
    private static final Color BG_ROW_ODD    = new Color(20,  25,  40);
    private static final Color BG_ROW_EVEN   = new Color(16,  20,  33);
    private static final Color BG_ROW_SELECT = new Color(40,  60, 100);
    private static final Color BORDER_GLOW   = new Color(80, 140, 255, 60);
    private static final Color TEXT_PRIMARY   = new Color(230, 235, 255);
    private static final Color TEXT_DIM       = new Color(130, 145, 175);
    private static final Color TEXT_LABEL     = new Color(170, 185, 215);
    private static final Color ACCENT_BLUE    = new Color(90, 160, 255);
    private static final Color ACCENT_CYAN    = new Color(0,  210, 220);
    private static final Color ACCENT_GREEN   = new Color(50, 220, 140);
    private static final Color ACCENT_GOLD    = new Color(255, 200, 60);
    private static final Color ACCENT_RED     = new Color(255,  80,  80);
    private static final Color ACCENT_PURPLE  = new Color(160, 100, 255);

    // typefaces reused when constructing labels tables and dialogs
    private static final Font FONT_TITLE   = new Font("Segoe UI Black",  Font.BOLD,  20);
    private static final Font FONT_HEADING = new Font("Segoe UI",        Font.BOLD,  13);
    private static final Font FONT_BODY    = new Font("Segoe UI",        Font.PLAIN, 13);
    private static final Font FONT_SMALL   = new Font("Segoe UI",        Font.PLAIN, 11);
    private static final Font FONT_MONO    = new Font("Consolas",        Font.PLAIN, 12);
    private static final Font FONT_EMOJI   = new Font("Segoe UI Emoji",  Font.PLAIN, 14);
    private static final Font FONT_CLOCK   = new Font("Consolas",        Font.BOLD,  18);

    // stores collaborators nulls daily schedule for this lightweight gui variant then builds chrome and starts refresh loop
    public ChronosGUI(User user, TaskManager taskManager, Battery battery) {
        this.user         = user;
        this.taskManager  = taskManager;
        this.battery      = battery;
        this.dailySchedule = null;
        this.getContentPane().setBackground(new Color(20, 25, 35));
        // force an early repaint so the temporary background shows before nested panels cover the root pane
        this.repaint();

        setTitle("Chronos — Brain Energy HQ");
        setSize(1200, 820);
        setMinimumSize(new Dimension(1000, 700));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_MAIN);

        initComponents();
        updateDisplay();
        startClock();
    }

    // wires north west center south sections then triggers first paint pass through update display helper
    private void initComponents() {
        setLayout(new BorderLayout(0, 0));
        add(buildHeader(),    BorderLayout.NORTH);
        add(buildSidebar(),   BorderLayout.WEST);
        add(buildCenter(),    BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);
    }

    // builds top banner with gradient fill brand block on the west and live clock stack on the east
    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(0, 0, new Color(14,17,30), getWidth(), 0, new Color(22,27,45));
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
                // narrow horizontal gradient line along bottom edge of header for separation from body
                GradientPaint line = new GradientPaint(0, getHeight()-2, new Color(90,160,255,0),
                        getWidth(), getHeight()-2, new Color(90,160,255,180));
                g2.setPaint(line);
                g2.fillRect(0, getHeight()-2, getWidth(), 2);
                g2.dispose();
            }
        };
        header.setBorder(new EmptyBorder(18, 28, 18, 28));
        header.setOpaque(false);

        // groups logo and stacked titles on the west side of the header border layout
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        left.setOpaque(false);

        JLabel logo = new JLabel("⚡");
        logo.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 30));
        logo.setForeground(ACCENT_GOLD);
        logo.setBorder(new EmptyBorder(0, 0, 0, 14));

        JPanel titleBlock = new JPanel(new GridLayout(2, 1, 0, 2));
        titleBlock.setOpaque(false);
        JLabel titleMain = new JLabel("CHRONOS");
        titleMain.setFont(FONT_TITLE);
        titleMain.setForeground(TEXT_PRIMARY);
        JLabel titleSub = new JLabel("Brain Energy Management System");
        titleSub.setFont(FONT_SMALL);
        titleSub.setForeground(TEXT_DIM);
        titleBlock.add(titleMain);
        titleBlock.add(titleSub);

        left.add(logo);
        left.add(titleBlock);

        // stacks clock and date labels on the east side so time stays visible during work
        JPanel right = new JPanel(new GridLayout(2, 1, 0, 3));
        right.setOpaque(false);
        clockLabel = new JLabel("00:00:00", SwingConstants.RIGHT);
        clockLabel.setFont(FONT_CLOCK);
        clockLabel.setForeground(ACCENT_CYAN);
        dateLabel = new JLabel("", SwingConstants.RIGHT);
        dateLabel.setFont(FONT_SMALL);
        dateLabel.setForeground(TEXT_DIM);
        right.add(clockLabel);
        right.add(dateLabel);

        header.add(left,  BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    // builds west column with profile card energy progress trio and quick action buttons inside a painted card panel
    private JPanel buildSidebar() {
        JPanel wrap = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(BG_CARD);
                g2.fillRect(0, 0, getWidth(), getHeight());
                GradientPaint gp = new GradientPaint(getWidth()-20, 0, new Color(90,160,255,0),
                        getWidth(), 0, new Color(90,160,255,25));
                g2.setPaint(gp);
                g2.fillRect(getWidth()-20, 0, 20, getHeight());
                g2.dispose();
            }
        };
        wrap.setPreferredSize(new Dimension(300, 0));
        wrap.setOpaque(false);

        JPanel inner = new JPanel();
        inner.setOpaque(false);
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
        inner.setBorder(new EmptyBorder(28, 22, 28, 22));

        inner.add(buildUserCard());
        inner.add(Box.createVerticalStrut(22));

        inner.add(sectionLabel("ENERGY BUDGET"));
        inner.add(Box.createVerticalStrut(14));
        overallBatteryBar = addEnergyCard(inner, "Total Capacity", "🔋", ACCENT_BLUE);
        inner.add(Box.createVerticalStrut(12));
        deepWorkBar       = addEnergyCard(inner, "Focus Pool",     "🧠", ACCENT_PURPLE);
        inner.add(Box.createVerticalStrut(12));
        routineBar        = addEnergyCard(inner, "Routine Pool",   "📅", ACCENT_CYAN);
        inner.add(Box.createVerticalStrut(26));

        inner.add(sectionLabel("QUICK ACTIONS"));
        inner.add(Box.createVerticalStrut(12));
        inner.add(buildSideButton("➕  Add Task",          ACCENT_GREEN,  this::handleAddAction));
        inner.add(Box.createVerticalStrut(9));
        inner.add(buildSideButton("🗑️  Remove Selected",  ACCENT_BLUE,   this::handleRemoveAction));
        inner.add(Box.createVerticalStrut(9));
        inner.add(buildSideButton("✅  Mark Completed",   ACCENT_GREEN,  this::handleMarkCompleted));
        inner.add(Box.createVerticalStrut(9));
        inner.add(buildSideButton("🏁  End Day Report",    ACCENT_GOLD,   e -> showEndDayReport()));
        inner.add(Box.createVerticalGlue());

        wrap.add(inner, BorderLayout.CENTER);
        return wrap;
    }

    private JLabel sectionLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 10));
        l.setForeground(TEXT_DIM);
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    private JProgressBar addEnergyCard(JPanel parent, String label, String icon, Color accent) {
        JPanel card = new JPanel(new BorderLayout(0, 8)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(22, 27, 48));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 100));
                g2.fillRoundRect(0, 0, getWidth(), 3, 3, 3);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(12, 14, 12, 14));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 88));
        card.setAlignmentX(LEFT_ALIGNMENT);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel iconLbl = new JLabel(icon + "  " + label);
        iconLbl.setFont(FONT_EMOJI);
        iconLbl.setForeground(TEXT_LABEL);
        top.add(iconLbl, BorderLayout.WEST);
        JLabel pctLbl = new JLabel("100%");
        pctLbl.setFont(FONT_MONO);
        pctLbl.setForeground(accent);
        top.add(pctLbl, BorderLayout.EAST);

        JProgressBar bar = new JProgressBar(0, 100);
        bar.setValue(100);
        bar.setStringPainted(false);
        bar.setForeground(accent);
        bar.setBackground(new Color(35, 40, 65));
        bar.setBorder(null);
        bar.setPreferredSize(new Dimension(250, 8));
        bar.setUI(new SlimProgressBarUI(accent));
        bar.putClientProperty("pctLabel", pctLbl);

        card.add(top, BorderLayout.NORTH);
        card.add(bar, BorderLayout.CENTER);
        parent.add(card);
        return bar;
    }


    // labels bound for live profile text updates when edit flow completes
    private JLabel userNameLabel;
    private JLabel userChronoLabel;

    // paints rounded profile row with icon editable name chronotype line and small edit launcher button
    private JPanel buildUserCard() {
        JPanel card = new JPanel(new BorderLayout(0, 6)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(22, 27, 48));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.setColor(new Color(ACCENT_GOLD.getRed(), ACCENT_GOLD.getGreen(), ACCENT_GOLD.getBlue(), 80));
                g2.fillRoundRect(0, 0, getWidth(), 3, 3, 3);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(12, 14, 12, 14));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));
        card.setAlignmentX(LEFT_ALIGNMENT);

        JLabel icon = new JLabel("👤");
        icon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 22));
        icon.setBorder(new EmptyBorder(0, 0, 0, 10));

        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setOpaque(false);

        String chrono = user.getChronotype().equals("EARLY_BIRD") ? "🌅 Early Bird" : "🌙 Night Owl";
        userNameLabel  = new JLabel(user.getName());
        userNameLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        userNameLabel.setForeground(new Color(230, 235, 255));

        userChronoLabel = new JLabel(chrono);
        userChronoLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        userChronoLabel.setForeground(new Color(130, 145, 175));

        info.add(userNameLabel);
        info.add(Box.createVerticalStrut(2));
        info.add(userChronoLabel);

        JButton editBtn = new JButton("✏️") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color fill = getModel().isRollover()
                        ? new Color(90, 160, 255, 60) : new Color(0, 0, 0, 0);
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        editBtn.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 14));
        editBtn.setForeground(new Color(130, 145, 175));
        editBtn.setOpaque(false);
        editBtn.setContentAreaFilled(false);
        editBtn.setBorderPainted(false);
        editBtn.setFocusPainted(false);
        editBtn.setToolTipText("Edit Profile");
        editBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        editBtn.addActionListener(e -> handleEditProfile());

        card.add(icon, BorderLayout.WEST);
        card.add(info, BorderLayout.CENTER);
        card.add(editBtn, BorderLayout.EAST);
        return card;
    }

    private void handleEditProfile() {
        models.UserProfile userProfile = new models.UserProfile();
        // deletes saved profile file temporarily so setup dialog believes it is first launch while edits are in progress
        userProfile.delete();
        ui.UserSetupDialog dialog = new ui.UserSetupDialog(this, userProfile);
        dialog.setVisible(true);
        models.User updated = dialog.getCreatedUser();
        if (updated != null) {
            // copies new name and chronotype labels into sidebar when dialog returns a user object
            userNameLabel.setText(updated.getName());
            String chrono = updated.getChronotype().equals("EARLY_BIRD") ? "🌅 Early Bird" : "🌙 Night Owl";
            userChronoLabel.setText(chrono);
            JOptionPane.showMessageDialog(this,
                    "Profile updated! Changes take full effect on next launch.",
                    "Profile Saved", JOptionPane.INFORMATION_MESSAGE);
        } else {
            // puts the previous user object back into the properties file when dialog ends with cancel so disk state matches memory
            userProfile.save(user);
        }
    }

    private JButton buildSideButton(String text, Color accent, ActionListener al) {
        JButton btn = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color fill;
                if (getModel().isPressed())       fill = new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 80);
                else if (getModel().isRollover())  fill = new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 55);
                else                              fill = new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 28);
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 130));
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setForeground(TEXT_PRIMARY);
        btn.setFont(FONT_EMOJI);
        btn.setOpaque(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setAlignmentX(LEFT_ALIGNMENT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        btn.setPreferredSize(new Dimension(240, 44));
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setBorder(new EmptyBorder(0, 14, 0, 14));
        btn.addActionListener(al);
        return btn;
    }

    // hosts stats row above scrollable task table in the main work area
    private JPanel buildCenter() {
        JPanel center = new JPanel(new BorderLayout(0, 16));
        center.setOpaque(false);
        center.setBorder(new EmptyBorder(22, 22, 22, 22));
        center.add(buildStatsRow(),   BorderLayout.NORTH);
        center.add(buildTablePanel(), BorderLayout.CENTER);
        return center;
    }

    private JPanel buildStatsRow() {
        JPanel row = new JPanel(new GridLayout(1, 3, 14, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 88));
        tasksTodayLabel = new JLabel("0");
        completedLabel = new JLabel("0");
        energyUsedLabel = new JLabel("0%");
        row.add(buildStatCard("Tasks Today",  tasksTodayLabel, ACCENT_CYAN,  "📋"));
        row.add(buildStatCard("Completed",    completedLabel, ACCENT_GREEN, "✅"));
        row.add(buildStatCard("Energy Used",  energyUsedLabel, ACCENT_GOLD,  "⚡"));
        return row;
    }

    private JPanel buildStatCard(String label, JLabel valueLabel, Color accent, String icon) {
        JPanel card = new JPanel(new BorderLayout(14, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(BG_CARD);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 55));
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(1, 1, getWidth()-2, getHeight()-2, 14, 14);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(18, 20, 18, 20));

        JLabel ico = new JLabel(icon);
        ico.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 26));
        ico.setForeground(accent);

        JPanel textBlock = new JPanel(new GridLayout(2, 1, 0, 2));
        textBlock.setOpaque(false);
        valueLabel.setFont(new Font("Segoe UI Black", Font.BOLD, 28));
        valueLabel.setForeground(accent);
        valueLabel.putClientProperty("statType", label);
        JLabel lbl = new JLabel(label);
        lbl.setFont(FONT_SMALL);
        lbl.setForeground(TEXT_DIM);
        textBlock.add(valueLabel);
        textBlock.add(lbl);

        card.add(ico,       BorderLayout.WEST);
        card.add(textBlock, BorderLayout.CENTER);
        return card;
    }

    // convenience overload that wraps a static string in a fresh label before delegating to the animated stat card builder
    private JPanel buildStatCard(String label, String value, Color accent, String icon) {
        JLabel valueLabel = new JLabel(value);
        return buildStatCard(label, valueLabel, accent, icon);
    }

    private JPanel buildTablePanel() {
        JPanel panel = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(BG_CARD);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.setColor(BORDER_GLOW);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(1, 1, getWidth()-2, getHeight()-2, 14, 14);
                g2.dispose();
            }
        };
        panel.setOpaque(false);

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        toolbar.setBorder(new EmptyBorder(16, 20, 12, 20));
        JLabel tTitle = new JLabel("📌  Task Schedule");
        tTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        tTitle.setForeground(TEXT_PRIMARY);
        toolbar.add(tTitle, BorderLayout.WEST);
        panel.add(toolbar, BorderLayout.NORTH);

        String[] cols = {"  ID", "  TASK NAME", "  DURATION", "  INTENSITY", "  CATEGORY", "  STATUS"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        taskTable = new JTable(tableModel) {
            @Override public Component prepareRenderer(TableCellRenderer renderer, int row, int col) {
                Component c = super.prepareRenderer(renderer, row, col);
                if (!isRowSelected(row))
                    c.setBackground(row % 2 == 0 ? BG_ROW_EVEN : BG_ROW_ODD);
                return c;
            }
        };
        styleTable();

        JScrollPane scroll = new JScrollPane(taskTable);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getViewport().setBackground(BG_CARD);
        scroll.setBorder(null);
        styleScrollBar(scroll.getVerticalScrollBar());
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private void styleTable() {
        taskTable.setBackground(BG_CARD);
        taskTable.setForeground(TEXT_PRIMARY);
        taskTable.setRowHeight(48);
        taskTable.setFont(FONT_BODY);
        taskTable.setGridColor(new Color(28, 35, 55));
        taskTable.setSelectionBackground(BG_ROW_SELECT);
        taskTable.setSelectionForeground(TEXT_PRIMARY);
        taskTable.setShowHorizontalLines(true);
        taskTable.setShowVerticalLines(false);
        taskTable.setIntercellSpacing(new Dimension(0, 0));
        taskTable.getTableHeader().setReorderingAllowed(false);

        JTableHeader h = taskTable.getTableHeader();
        h.setBackground(new Color(18, 22, 38));
        h.setForeground(TEXT_DIM);
        h.setFont(new Font("Segoe UI", Font.BOLD, 11));
        h.setPreferredSize(new Dimension(0, 42));
        h.setBorder(new MatteBorder(0, 0, 1, 0, new Color(40, 50, 75)));

        int[] widths = {60, 310, 100, 140, 120, 110};
        for (int i = 0; i < taskTable.getColumnCount(); i++)
            taskTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);

        DefaultTableCellRenderer base = new StyledCellRenderer();
        for (int i = 0; i < taskTable.getColumnCount(); i++)
            taskTable.getColumnModel().getColumn(i).setCellRenderer(base);

        taskTable.getColumnModel().getColumn(3).setCellRenderer(new StarRenderer());
        taskTable.getColumnModel().getColumn(4).setCellRenderer(new CategoryBadgeRenderer());
        taskTable.getColumnModel().getColumn(5).setCellRenderer(new StatusRenderer());
    }

    private void styleScrollBar(JScrollBar bar) {
        bar.setUI(new BasicScrollBarUI() {
            @Override protected void configureScrollBarColors() {
                thumbColor = new Color(55, 70, 110);
                trackColor = new Color(18, 22, 36);
            }
            @Override protected JButton createDecreaseButton(int o) { return zero(); }
            @Override protected JButton createIncreaseButton(int o) { return zero(); }
            private JButton zero() { JButton b = new JButton(); b.setPreferredSize(new Dimension(0,0)); return b; }
        });
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(BG_HEADER);
        bar.setBorder(new CompoundBorder(
                new MatteBorder(1, 0, 0, 0, new Color(35, 42, 65)),
                new EmptyBorder(8, 22, 8, 22)));
        statusLabel = new JLabel("  System Active · Ready for input");
        statusLabel.setFont(FONT_SMALL);
        statusLabel.setForeground(TEXT_DIM);
        bar.add(statusLabel, BorderLayout.WEST);
        JLabel ver = new JLabel("Chronos v2.0  ·  OOP Project");
        ver.setFont(FONT_SMALL);
        ver.setForeground(new Color(55, 70, 105));
        bar.add(ver, BorderLayout.EAST);
        return bar;
    }

    // table cell painters that tint rows and detect recurring tasks by substring in the name column
    private class StyledCellRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable t, Object v,
                boolean sel, boolean focus, int row, int col) {
            super.getTableCellRendererComponent(t, v, sel, focus, row, col);
            setBackground(sel ? BG_ROW_SELECT : row % 2 == 0 ? BG_ROW_EVEN : BG_ROW_ODD);
            boolean recurring = false;
            if (t.getColumnCount() > 1) {
                Object taskName = t.getValueAt(row, 1);
                if (taskName != null && taskName.toString().toLowerCase().contains("(recurring)")) {
                    recurring = true;
                }
            }
            setForeground(sel ? TEXT_PRIMARY : recurring ? new Color(150, 165, 190) : TEXT_PRIMARY);
            setBorder(new EmptyBorder(0, 6, 0, 6));
            return this;
        }
    }

    // maps one through ten intensity cell into five star glyphs so table shows compact visual load
    private static class StarRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable t, Object val,
                boolean sel, boolean focus, int row, int col) {
            JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 3, 10));
            p.setOpaque(true);
            p.setBackground(sel ? BG_ROW_SELECT : row % 2 == 0 ? BG_ROW_EVEN : BG_ROW_ODD);
            int intensity = (val instanceof Integer) ? (int) val : 0;
            int stars = Math.max(1, Math.min(5, (intensity + 1) / 2));
            Font sf = new Font("Segoe UI Emoji", Font.PLAIN, 15);
            for (int i = 0; i < 5; i++) {
                JLabel s = new JLabel(i < stars ? "★" : "☆");
                s.setFont(sf);
                s.setForeground(i < stars ? ACCENT_GOLD : new Color(55, 65, 90));
                p.add(s);
            }
            return p;
        }
    }

    // paints category string inside soft rounded pill with color keyed off deep routine or rest substrings
    private static class CategoryBadgeRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable t, Object val,
                boolean sel, boolean focus, int row, int col) {
            JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 11));
            p.setOpaque(true);
            p.setBackground(sel ? BG_ROW_SELECT : row % 2 == 0 ? BG_ROW_EVEN : BG_ROW_ODD);
            String cat = val == null ? "" : val.toString();
            final Color accent = cat.contains("DEEP") ? ACCENT_PURPLE
                               : cat.contains("ROUTINE") ? ACCENT_CYAN
                               : ACCENT_GREEN;
            JLabel badge = new JLabel(cat) {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 28));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                    g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 90));
                    g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 8, 8);
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            badge.setFont(new Font("Segoe UI", Font.BOLD, 10));
            badge.setForeground(accent);
            badge.setBorder(new EmptyBorder(3, 8, 3, 8));
            badge.setOpaque(false);
            p.add(badge);
            return p;
        }
    }

    // renders completion boolean as simple done versus pending text with color emphasis
    private static class StatusRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable t, Object val,
                boolean sel, boolean focus, int row, int col) {
            JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 14));
            p.setOpaque(true);
            p.setBackground(sel ? BG_ROW_SELECT : row % 2 == 0 ? BG_ROW_EVEN : BG_ROW_ODD);
            boolean done = Boolean.TRUE.equals(val);
            JLabel dot = new JLabel(done ? "● Done" : "○ Pending");
            dot.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            dot.setForeground(done ? ACCENT_GREEN : TEXT_DIM);
            p.add(dot);
            return p;
        }
    }

    // custom progress ui that draws rounded track and fill width proportional to percent complete for sidebar energy cards
    private static class SlimProgressBarUI extends BasicProgressBarUI {
        private final Color accent;
        SlimProgressBarUI(Color accent) { this.accent = accent; }
        @Override public void paint(Graphics g, JComponent c) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = c.getWidth(), h = c.getHeight();
            g2.setColor(new Color(35, 40, 65));
            g2.fillRoundRect(0, 0, w, h, h, h);
            int fill = (int)(w * progressBar.getPercentComplete());
            if (fill > 0) {
                GradientPaint gp = new GradientPaint(0, 0, accent, fill, 0,
                        new Color(Math.min(accent.getRed()+40,255),
                                  Math.min(accent.getGreen()+40,255),
                                  Math.min(accent.getBlue()+40,255)));
                g2.setPaint(gp);
                g2.fillRoundRect(0, 0, fill, h, h, h);
            }
            g2.dispose();
        }
        @Override public Dimension getPreferredSize(JComponent c) { return new Dimension(200, 8); }
    }

    // reads battery pools refreshes progress labels rebuilds table rows from task manager then refreshes stat numbers and emergency messaging
    private void updateDisplay() {
        int total = battery.getBatteryPercent();
        int dw    = battery.getFocusPool();
        int rt    = battery.getRoutineRemaining();

        updateBar(overallBatteryBar, total);
        updateBar(deepWorkBar, dw);
        updateBar(routineBar,  rt);
        overallBatteryBar.setForeground(total > 50 ? ACCENT_GREEN : total > 20 ? ACCENT_GOLD : ACCENT_RED);

        // clears model then walks current task list to insert one row per task with trimmed id padded name duration intensity category and completion flag
        tableModel.setRowCount(0);
        List<Task> tasks = taskManager.getAllTasks();
        for (Task t : tasks) {
            tableModel.addRow(new Object[]{
                "  " + t.getTaskId().substring(0, Math.min(4, t.getTaskId().length())),
                "  " + t.getName(),
                "  " + t.getDuration() + " min",
                t.getIntensity(),
                t.getCategory().toUpperCase(),
                t.isCompleted()
            });
        }

        // recomputes headline counters for tasks completed and simple energy used percent line
        updateStatCards();

        statusLabel.setText("  " + (tasks.isEmpty()
            ? "No tasks scheduled — add one to begin ✨"
            : tasks.size() + " task(s) scheduled  ·  Energy at " + total + "%"));
        checkAndUpdateEmergencyMode();
        if (!emergencyModeEnabled) {
            statusLabel.setText("  " + (tasks.isEmpty()
                ? "No tasks scheduled — add one to begin ✨"
                : tasks.size() + " task(s) scheduled  ·  Energy at " + total + "%"));
            statusLabel.setForeground(TEXT_DIM);
        }
    }

    // counts tasks and completed subset then sets energy used label to full scale minus remaining reserve percent so the card tracks inverse of battery percent
    private void updateStatCards() {
        List<Task> tasks = taskManager.getAllTasks();
        int totalTasks = tasks.size();
        long completedTasks = tasks.stream().filter(Task::isCompleted).count();
        
        // energy used display subtracts remaining reserve from full scale instead of summing drains so the number always matches the same battery object that powers the bars
        int energyUsedPercent = (int)(100 - battery.getBatteryPercent());
         
        tasksTodayLabel.setText(String.valueOf(totalTasks));
        completedLabel.setText(String.valueOf(completedTasks));
        energyUsedLabel.setText(energyUsedPercent + "%");
        
        // when battery reports critical the total capacity bar switches to red palette so the user sees danger without reading numbers
        if (battery.isCritical()) {
            overallBatteryBar.setForeground(ACCENT_RED);
            overallBatteryBar.setBackground(new Color(80, 20, 20));
        } else {
            // restores default blue bar colors when reserve climbs out of critical band
            overallBatteryBar.setForeground(ACCENT_BLUE);
            overallBatteryBar.setBackground(new Color(30, 30, 50));
        }
    }

    // writes numeric value into bar and mirrored percent label when label client property exists
    private void updateBar(JProgressBar bar, int value) {
        bar.setValue(value);
        JLabel lbl = (JLabel) bar.getClientProperty("pctLabel");
        if (lbl != null) lbl.setText(value + "%");
        bar.repaint();
    }

    // modal form that validates numeric fields maps combo text to internal category codes estimates drain with hour and intensity factors then respects emergency locks before inserting into task manager and replaying battery
    private void handleAddAction(ActionEvent e) {
        JDialog dlg = new JDialog(this, "Add New Task", true);
        dlg.setSize(460, 430);
        dlg.setLocationRelativeTo(this);
        dlg.getContentPane().setBackground(BG_CARD);
        dlg.setLayout(new BorderLayout());

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(BG_CARD);
        form.setBorder(new EmptyBorder(24, 28, 12, 28));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 0, 5, 0);
        gbc.weightx = 1.0;

        JTextField nameField = styledField();
        JTextField descField = styledField();
        JSpinner   durSpin   = styledSpinner(30, 1, 480);
        JSpinner   intSpin   = styledSpinner(5,  1, 10);
        JComboBox<String> cat = styledCombo("Deep Work", "Routine", "Rest");

        String[] labels = {"Task Name", "Description", "Duration (min)", "Intensity (1-10)", "Category"};
        Component[] flds = {nameField, descField, durSpin, intSpin, cat};

        for (int i = 0; i < labels.length; i++) {
            gbc.gridy = i * 2;
            JLabel l = new JLabel(labels[i]);
            l.setFont(new Font("Segoe UI", Font.BOLD, 11));
            l.setForeground(TEXT_DIM);
            form.add(l, gbc);
            gbc.gridy = i * 2 + 1;
            form.add(flds[i], gbc);
        }

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        btnRow.setBackground(BG_CARD);
        btnRow.setBorder(new EmptyBorder(4, 28, 20, 28));

        JButton cancel = dialogBtn("Cancel",   TEXT_DIM);
        JButton ok     = dialogBtn("Add Task", ACCENT_GREEN);
        btnRow.add(cancel);
        btnRow.add(ok);

        cancel.addActionListener(ev -> dlg.dispose());
        ok.addActionListener(ev -> {
            int duration;
            int intensity;
            try {
                duration = Integer.parseInt(((JSpinner.NumberEditor) durSpin.getEditor()).getTextField().getText().trim());
                intensity = Integer.parseInt(((JSpinner.NumberEditor) intSpin.getEditor()).getTextField().getText().trim());
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Error: Duration and Intensity must be numbers!");
                return;
            }

            String selectedCategory = (String) cat.getSelectedItem();
            String normalizedCategory = selectedCategory == null
                    ? ""
                    : selectedCategory.trim().toUpperCase().replace(" ", "_");
            double cost = (duration / 60.0) * (intensity / 5.0)
                    * (normalizedCategory.equals("DEEP_WORK") ? 20.0 : 10.0);

            if (emergencyModeEnabled) {
                int currentBattery = battery.getBatteryPercent();

                if (normalizedCategory.equals("DEEP_WORK") && currentBattery < 20) {
                    JOptionPane.showMessageDialog(this,
                            "⚠ Emergency Mode Active\n\nHard / Deep Work tasks cannot be added below 20% battery.",
                            "Emergency Restriction",
                            JOptionPane.WARNING_MESSAGE);
                    return;
                }

                if (normalizedCategory.equals("ROUTINE") && currentBattery < 15) {
                    JOptionPane.showMessageDialog(this,
                            "⚠ Emergency Mode Active\n\nRoutine tasks cannot be added below 15% battery.",
                            "Emergency Restriction",
                            JOptionPane.WARNING_MESSAGE);
                    return;
                }
            }

            if (!normalizedCategory.equals("REST")) {
                double remainingAfterTask = battery.getBatteryPercent() - cost;
                if (normalizedCategory.equals("DEEP_WORK") && remainingAfterTask < 15) {
                    JOptionPane.showMessageDialog(this,
                            "INSUFFICIENT ENERGY: Deep Work requires a 15% safety margin.");
                    return;
                }
                if (normalizedCategory.equals("ROUTINE") && remainingAfterTask < 0) {
                    JOptionPane.showMessageDialog(this,
                            "TOTAL EXHAUSTION: Not enough energy for this task. Add a REST task.");
                    return;
                }
            }

            String name = nameField.getText().trim();
            if (name.isEmpty()) { nameField.setBorder(new LineBorder(ACCENT_RED, 1)); return; }
            
            // creation path writes directly into task manager list because schedule wrapper is null in this constructor variant
            if (battery.canAddTask(normalizedCategory, (int) Math.round(cost))) {
                // branches factory calls by normalized combo selection so each category uses correct model constructor
                Task created = null;
                String category = selectedCategory;
                if ("Deep Work".equalsIgnoreCase(category)) {
                    created = taskManager.createDeepWorkTask(name, descField.getText().trim(),
                        duration, intensity);
                } else if ("Routine".equalsIgnoreCase(category)) {
                    created = taskManager.createRoutineTask(name, descField.getText().trim(),
                        duration, intensity);
                } else if ("Rest".equalsIgnoreCase(category)) {
                    created = taskManager.createRestTask(name, descField.getText().trim(),
                        duration, intensity);
                }
                
                if (created != null) {
                    // optional flat tax drains pools when user switches from non deep category into deep work to mimic mental reboot cost
                    boolean taxApplied = taskManager.applyContextSwitchTax(normalizedCategory, battery);
                    if (taxApplied) {
                        JOptionPane.showMessageDialog(this,
                            "Brain Reboot: 10% energy used for switching task types.",
                            "⚡ Context Switch", JOptionPane.INFORMATION_MESSAGE);
                    }
                    
                    // rebuilds all pools from chronotype baseline then reapplies every stored task so new ordering stays consistent
                    BatteryCalculator.updateBatteryFromTasks(battery, taskManager.getAllTasks(), user);
                    updateDisplay();
                    setStatus("✅ Task \"" + name + "\" added.", ACCENT_GREEN);
                    
                    // resets dialog inputs to defaults so rapid entry of multiple tasks feels smooth
                    nameField.setText("");
                    descField.setText("");
                    durSpin.setValue(30);
                    intSpin.setValue(5);
                    cat.setSelectedItem("Deep Work");
                }
            } else {
                setStatus("❌ Not enough energy to add that task.", ACCENT_RED);
            }
            dlg.dispose();
        });

        dlg.add(form,   BorderLayout.CENTER);
        dlg.add(btnRow, BorderLayout.SOUTH);
        dlg.setVisible(true);
    }

    private void handleRemoveAction(ActionEvent e) {
        int row = taskTable.getSelectedRow();
        if (row == -1) { setStatus("⚠ Select a task row to remove.", ACCENT_GOLD); return; }
        List<Task> tasks = taskManager.getAllTasks();
        if (row >= tasks.size()) return;
        String id = tasks.get(row).getTaskId();
        String name = tasks.get(row).getName();
        if (taskManager.deleteTask(id)) {
            // replay battery after removal because deleting shifts the implicit schedule total
            BatteryCalculator.updateBatteryFromTasks(battery, taskManager.getAllTasks(), user);
            updateDisplay();
            setStatus("🗑️ \"" + name + "\" removed.", TEXT_DIM);
        }
    }

    private void handleMarkCompleted(ActionEvent e) {
        int row = taskTable.getSelectedRow();
        if (row == -1) { setStatus("⚠ Select a task row to mark complete.", ACCENT_GOLD); return; }
        
        List<Task> tasks = taskManager.getAllTasks();
        if (row >= tasks.size()) return;
        
        Task task = tasks.get(row);
        if (task.isCompleted()) {
            setStatus("⚠ Task is already completed.", ACCENT_GOLD);
            return;
        }
        
        // toggles completion flag through manager layer
        if (taskManager.markTaskComplete(task.getTaskId())) {
            // rest completion path adds half of rounded rest recovery into each pool before global replay so partial credit shows immediately
            if ("REST".equalsIgnoreCase(task.getCategory())) {
                int energyRestore = Math.abs(BatteryCalculator.calculateEnergyDrain(task, user));
                battery.rechargeDeepWork(energyRestore / 2);
                battery.rechargeRoutine(energyRestore / 2);
            }
            
            // full schedule replay still runs so totals stay coherent with other categories
            BatteryCalculator.updateBatteryFromTasks(battery, taskManager.getAllTasks(), user);
            setStatus("✅ Task marked as completed!", ACCENT_GREEN);
            updateDisplay();
        }
    }

    // compares battery emergency flag to internal toggle so crossing the threshold auto enables restrictions and crossing back clears them without manual switches
    private void checkAndUpdateEmergencyMode() {
        boolean shouldBeActive = battery.isEmergencyMode();

        if (shouldBeActive && !emergencyModeEnabled) {
            // first crossing into low reserve flips latch replays tasks for consistent pools shows banner once and notifies task manager hook
            emergencyModeEnabled = true;
            taskManager.activateEmergencyMode();
            BatteryCalculator.updateBatteryFromTasks(battery, taskManager.getAllTasks(), user);
            setStatus("⚡ Emergency Mode AUTO-ACTIVATED: battery below 15%", ACCENT_RED);
            if (!isEmergencyAlertShown) {
                isEmergencyAlertShown = true;
                JOptionPane.showMessageDialog(ChronosGUI.this,
                    "⚡ Emergency Mode Activated\n\nYour battery has dropped below 15%.\n\n" +
                    "• Deep Work tasks are blocked below 20%\n" +
                    "• Routine tasks are blocked below 15%\n\n" +
                    "Add a Rest task to recover energy.",
                    "⚡ Emergency Mode", JOptionPane.WARNING_MESSAGE);
            }
        } else if (!shouldBeActive && emergencyModeEnabled) {
            // climbing back above emergency line resets latch clears alert memory and tells manager emergency ended
            emergencyModeEnabled = false;
            isEmergencyAlertShown = false;
            taskManager.deactivateEmergencyMode();
            setStatus("Emergency Mode deactivated — energy restored", ACCENT_GREEN);
        }
    }


    private void showEndDayReport() {
        saveDebtStatus();

        int pct = battery.getBatteryPercent();
        if (pct > 20) isEmergencyAlertShown = false;

        List<Task> tasks = taskManager.getAllTasks();
        long done = tasks.stream().filter(Task::isCompleted).count();
        int total = tasks.size();

        String brainDebt = pct < 10 ? "Detected" : "Stable";
        String grade;

        if (total > 0 && done == total) {
            grade = "A";
        } else if (total > 0 && done > total / 2.0) {
            grade = "B";
        } else if (done >= 1) {
            grade = "C";
        } else {
            grade = "F";
        }

        // builds modal shell with dark background and standard border layout slots for north center south sections
        JDialog dialog = new JDialog(this, "Day Summary", true);
        dialog.setLayout(new BorderLayout());
        dialog.getContentPane().setBackground(new Color(12, 18, 32));

        // title stack for report window with large wordmark and subtitle colors tuned for dark header panel
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(new Color(25, 35, 60));
        top.setBorder(BorderFactory.createEmptyBorder(20, 25, 20, 25));

        JLabel title = new JLabel("🌙 END OF DAY REPORT");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));

        JLabel subtitle = new JLabel("Your productivity and energy summary");
        subtitle.setForeground(new Color(180, 190, 220));
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 14));

        JPanel titleWrap = new JPanel();
        titleWrap.setLayout(new BoxLayout(titleWrap, BoxLayout.Y_AXIS));
        titleWrap.setOpaque(false);
        titleWrap.add(title);
        titleWrap.add(Box.createVerticalStrut(5));
        titleWrap.add(subtitle);
        top.add(titleWrap, BorderLayout.WEST);

        // tab control hosts summary metrics page and detailed textual report page side by side
        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(new Color(12, 18, 32));
        tabs.setForeground(Color.WHITE);
        tabs.setFont(new Font("Segoe UI", Font.BOLD, 13));

        // first tab stacks five equal height cards that echo totals grade and brain debt heuristic string
        JPanel summaryTab = new JPanel(new GridLayout(5, 1, 12, 12));
        summaryTab.setBackground(new Color(12, 18, 32));
        summaryTab.setBorder(BorderFactory.createEmptyBorder(20, 25, 20, 25));
        summaryTab.add(createSummaryCard("📋 Tasks Scheduled",  String.valueOf(total)));
        summaryTab.add(createSummaryCard("✅ Completed Tasks",   String.valueOf(done)));
        summaryTab.add(createSummaryCard("⚡ Energy Remaining",  pct + "%"));
        summaryTab.add(createSummaryCard("🧠 Brain Status",      brainDebt));
        summaryTab.add(createSummaryCard("🏆 Efficiency Grade",  grade));
        tabs.addTab("📊 Summary", summaryTab);

        // second tab delegates to builder that lays out per task rows grouped by category with manual totals math
        tabs.addTab("📝 Work Report", buildWorkSummaryPanel(tasks));

        // south strip only holds dismiss button that closes dialog without extra persistence beyond save already done
        JButton okBtn = new JButton("Close Report");
        okBtn.setFocusPainted(false);
        okBtn.setBackground(new Color(90, 160, 255));
        okBtn.setForeground(Color.WHITE);
        okBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        okBtn.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));
        okBtn.addActionListener(e -> dialog.dispose());

        JPanel bottom = new JPanel();
        bottom.setBackground(new Color(12, 18, 32));
        bottom.setBorder(BorderFactory.createEmptyBorder(10, 10, 20, 10));
        bottom.add(okBtn);

        dialog.add(top,    BorderLayout.NORTH);
        dialog.add(tabs,   BorderLayout.CENTER);
        dialog.add(bottom, BorderLayout.SOUTH);

        dialog.setSize(600, 540);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    // lays out manual column header row absolute positioned labels then scrolls body of rows built from sorted tasks and finishes with totals strip that sums minutes energy and completion counts
    private JPanel buildWorkSummaryPanel(List<Task> tasks) {
        Color BG        = new Color(12, 18, 32);
        Color CARD_BG   = new Color(20, 28, 48);
        Color BORDER    = new Color(60, 80, 130);
        Color HDR_BG    = new Color(30, 42, 72);
        Color TEXT_DIM  = new Color(180, 190, 220);
        Color DONE_CLR  = new Color(80, 220, 120);
        Color PEND_CLR  = new Color(255, 160, 60);
        Color DW_CLR    = new Color(120, 180, 255);
        Color RT_CLR    = new Color(180, 140, 255);
        Color RS_CLR    = new Color(80, 220, 180);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(BG);

        if (tasks.isEmpty()) {
            JLabel empty = new JLabel("No tasks were scheduled today.", SwingConstants.CENTER);
            empty.setForeground(TEXT_DIM);
            empty.setFont(new Font("Segoe UI", Font.ITALIC, 14));
            wrapper.add(empty, BorderLayout.CENTER);
            return wrapper;
        }

        // fixed width labels for each logical column in the faux table layout
        String[] cols = { "#", "Task Name", "Category", "Duration", "Intensity", "Energy", "Status" };
        int[] colWidths = { 35, 180, 90, 70, 70, 65, 75 };

        JPanel headerRow = new JPanel(null);
        headerRow.setBackground(HDR_BG);
        headerRow.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, BORDER));
        headerRow.setPreferredSize(new Dimension(0, 32));

        int x = 8;
        for (int i = 0; i < cols.length; i++) {
            JLabel lbl = new JLabel(cols[i]);
            lbl.setForeground(TEXT_DIM);
            lbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
            lbl.setBounds(x, 0, colWidths[i], 32);
            headerRow.add(lbl);
            x += colWidths[i];
        }

        // vertical stack panel receives alternating separator rows and task rows as loop walks sorted list
        JPanel rowsPanel = new JPanel();
        rowsPanel.setLayout(new BoxLayout(rowsPanel, BoxLayout.Y_AXIS));
        rowsPanel.setBackground(BG);

        // comparator maps category string to integer key so deep work sorts before routine before rest regardless of original insertion order
        tasks.sort(Comparator.comparingInt(t -> {
            switch (t.getCategory()) {
                case "DEEP_WORK": return 0;
                case "ROUTINE":   return 1;
                default:          return 2;
            }
        }));

        int totalMinutes   = 0;
        int completedCount = 0;
        int totalEnergy    = 0;
        String lastCat     = "";

        for (int i = 0; i < tasks.size(); i++) {
            Task t = tasks.get(i);
            String cat = t.getCategory();

            // inserts a thin labeled band whenever category string changes so reader sees section boundaries in the faux table
            if (!cat.equals(lastCat)) {
                String catLabel;
                Color catColor;
                switch (cat) {
                    case "DEEP_WORK": catLabel = "⚡ Deep Work";  catColor = DW_CLR; break;
                    case "ROUTINE":   catLabel = "🔄 Routine";    catColor = RT_CLR; break;
                    default:          catLabel = "😴 Rest";       catColor = RS_CLR; break;
                }
                JPanel sep = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
                sep.setBackground(new Color(18, 24, 42));
                sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
                JLabel catLbl = new JLabel(catLabel);
                catLbl.setForeground(catColor);
                catLbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
                sep.add(catLbl);
                rowsPanel.add(sep);
                lastCat = cat;
            }

            int energy = Math.abs(t.calculateEnergyImpact());
            totalMinutes   += t.getDuration();
            totalEnergy    += energy;
            if (t.isCompleted()) completedCount++;

            Color rowBg = (i % 2 == 0) ? CARD_BG : new Color(16, 23, 40);
            JPanel row  = new JPanel(null);
            row.setBackground(rowBg);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
            row.setPreferredSize(new Dimension(0, 34));

            String statusText = t.isCompleted() ? "✅ Done" : "⏳ Pending";
            Color  statusClr  = t.isCompleted() ? DONE_CLR : PEND_CLR;
            String catShort;
            switch (cat) {
                case "DEEP_WORK": catShort = "Deep Work"; break;
                case "ROUTINE":   catShort = "Routine";   break;
                default:          catShort = "Rest";      break;
            }

            String[] vals = {
                String.valueOf(i + 1),
                t.getName(),
                catShort,
                t.getDuration() + " min",
                t.getIntensity() + "/10",
                energy + " pts",
                statusText
            };
            Color[] clrs = {
                TEXT_DIM, Color.WHITE, TEXT_DIM, TEXT_DIM, TEXT_DIM, new Color(120, 210, 255), statusClr
            };

            x = 8;
            for (int c = 0; c < vals.length; c++) {
                JLabel cell = new JLabel(vals[c]);
                cell.setForeground(clrs[c]);
                cell.setFont(new Font("Segoe UI", c == 1 ? Font.BOLD : Font.PLAIN, 12));
                cell.setBounds(x, 0, colWidths[c], 34);
                row.add(cell);
                x += colWidths[c];
            }

            rowsPanel.add(row);
        }

        // final strip aggregates minutes into hours text plus sums energy points and completion fraction for footer labels
        JPanel totals = new JPanel(null);
        totals.setBackground(HDR_BG);
        totals.setBorder(BorderFactory.createMatteBorder(2, 0, 0, 0, BORDER));
        totals.setPreferredSize(new Dimension(0, 38));

        int hrs  = totalMinutes / 60;
        int mins = totalMinutes % 60;
        String timeStr = hrs > 0 ? hrs + "h " + mins + "m" : mins + " min";

        String[] totVals = {
            "", "TOTALS",
            completedCount + "/" + tasks.size() + " done",
            timeStr,
            "",
            totalEnergy + " pts",
            ""
        };
        Color[] totClrs = {
            Color.WHITE, new Color(255, 215, 80), TEXT_DIM,
            new Color(120, 210, 255), Color.WHITE,
            new Color(120, 210, 255), Color.WHITE
        };

        x = 8;
        for (int c = 0; c < totVals.length; c++) {
            JLabel cell = new JLabel(totVals[c]);
            cell.setForeground(totClrs[c]);
            cell.setFont(new Font("Segoe UI", Font.BOLD, 12));
            cell.setBounds(x, 0, colWidths[c], 38);
            totals.add(cell);
            x += colWidths[c];
        }

        JScrollPane scroll = new JScrollPane(rowsPanel);
        scroll.setBackground(BG);
        scroll.getViewport().setBackground(BG);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel inner = new JPanel(new BorderLayout());
        inner.setBackground(BG);
        inner.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));
        inner.add(headerRow, BorderLayout.NORTH);
        inner.add(scroll,    BorderLayout.CENTER);
        inner.add(totals,    BorderLayout.SOUTH);

        wrapper.add(inner, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel createSummaryCard(String label, String value) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(new Color(20, 28, 48));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(60, 80, 130), 1),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)
        ));

        JLabel left = new JLabel(label);
        left.setForeground(Color.WHITE);
        left.setFont(new Font("Segoe UI", Font.PLAIN, 15));

        JLabel right = new JLabel(value);
        right.setForeground(new Color(120, 210, 255));
        right.setFont(new Font("Segoe UI", Font.BOLD, 16));

        card.add(left, BorderLayout.WEST);
        card.add(right, BorderLayout.EAST);
        card.setPreferredSize(new Dimension(420, 55));

        return card;
    }

    private void saveDebtStatus() {
        try (PrintWriter writer = new PrintWriter("debt.txt")) {
            if (battery.getBatteryPercent() < 20) {
                writer.print("20");
            } else {
                writer.print("0");
            }
        } catch (Exception e) {
            System.out.println("File Error");
        }
    }

    private void setStatus(String msg, Color color) {
        statusLabel.setText("  " + msg);
        statusLabel.setForeground(color);
    }

    // small styling helpers shared by add task dialog for consistent dark inputs
    private JTextField styledField() {
        JTextField f = new JTextField();
        f.setBackground(new Color(25, 30, 48));
        f.setForeground(TEXT_PRIMARY);
        f.setCaretColor(ACCENT_BLUE);
        f.setFont(FONT_BODY);
        f.setBorder(new CompoundBorder(
                new LineBorder(new Color(45, 55, 80), 1),
                new EmptyBorder(7, 10, 7, 10)));
        return f;
    }

    private JSpinner styledSpinner(int val, int min, int max) {
        JSpinner s = new JSpinner(new SpinnerNumberModel(val, min, max, 1));
        JComponent ed = s.getEditor();
        if (ed instanceof JSpinner.DefaultEditor) {
            JTextField tf = ((JSpinner.DefaultEditor) ed).getTextField();
            tf.setBackground(new Color(25, 30, 48));
            tf.setForeground(TEXT_PRIMARY);
            tf.setCaretColor(ACCENT_BLUE);
            tf.setFont(FONT_BODY);
        }
        s.setBorder(new LineBorder(new Color(45, 55, 80), 1));
        return s;
    }

    private JComboBox<String> styledCombo(String... items) {
        JComboBox<String> c = new JComboBox<>(items);
        c.setBackground(new Color(25, 30, 48));
        c.setForeground(TEXT_PRIMARY);
        c.setFont(FONT_BODY);
        return c;
    }

    private JButton dialogBtn(String text, Color accent) {
        JButton b = new JButton(text);
        b.setFont(FONT_HEADING);
        b.setForeground(accent == TEXT_DIM ? TEXT_DIM : Color.WHITE);
        b.setBackground(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 40));
        b.setFocusPainted(false);
        b.setBorder(new CompoundBorder(
                new LineBorder(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 120), 1),
                new EmptyBorder(8, 20, 8, 20)));
        return b;
    }

    // timer fires each second on edt to refresh clock and date labels with current system time
    private void startClock() {
        Timer t = new Timer(true);
        t.scheduleAtFixedRate(new TimerTask() {
            @Override public void run() {
                SwingUtilities.invokeLater(() -> {
                    Date now = new Date();
                    clockLabel.setText(new SimpleDateFormat("HH:mm:ss").format(now));
                    dateLabel.setText(new SimpleDateFormat("EEEE, d MMMM yyyy").format(now));
                });
            }
        }, 0, 1000);
    }
}
