package com.cardgame.client.view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.HashMap;
import java.util.Map;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;

import com.cardgame.client.controller.ClientConnectionController;
import com.cardgame.client.controller.DataPageController;
import com.cardgame.client.controller.PvpGameController;
import com.cardgame.client.controller.RoomController;
import com.cardgame.client.controller.SoloGameController;
import com.cardgame.client.model.RoomInfo;
import com.cardgame.client.model.Session;
import com.cardgame.client.network.NetworkClient;
import com.cardgame.client.network.ProtocolMessageType;
import com.cardgame.client.util.Json;
import static com.cardgame.client.view.UiTheme.*;
import com.cardgame.client.view.components.RoundedPanel;
import com.cardgame.client.view.components.VectorIcon;
import com.cardgame.client.view.components.WrappedLabel;
import com.cardgame.client.view.dialogs.ChangePasswordDialog;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

public class MainFrame {
    // Shared palette and symbol names are defined in UiTheme.
    public static final int PVP_BOARD_SIZE = 36;
    // =====================================================
    // VARIABLES
    // =====================================================
    public JFrame frame;
    CardLayout layout;
    JPanel root;
    public NetworkClient networkClient;
    public JButton loginButton;
    public JButton registerButton;
    public final Session session = new Session();
    public boolean myTurn = false;
    public final JButton[] cardButtons = new JButton[PVP_BOARD_SIZE];
    public final boolean[] revealed = new boolean[PVP_BOARD_SIZE];
    public final boolean[] matched = new boolean[PVP_BOARD_SIZE];
    public final boolean[] locked = new boolean[PVP_BOARD_SIZE];
    public final boolean[] privatePeek = new boolean[PVP_BOARD_SIZE];
    public final java.util.Set<String> availableCardCodes = new java.util.LinkedHashSet<>();
    public final java.util.Set<String> usedCardCodes = new java.util.HashSet<>();
    public String cardPromptPhase = "";
    public String pendingCardUseCode = "";
    public boolean selectingCardTarget = false;
    public JPanel ownedCardPanel;
    public JButton skipCardButton;
    public final java.util.List<String> ownedCardCodes = new java.util.ArrayList<>();
    public final Map<String, String> privateCardNames = new HashMap<>();
    public final Map<String, String> privateCardDescriptions = new HashMap<>();
    public JLabel gameStatus;
    public JLabel turnTimerLabel;
    public javax.swing.Timer pvpTurnClock;
    public long pvpTurnDeadline;
    public JLabel playerNamesLabel;
    public JLabel scoreLabel;
    public JLabel roomLabel;
    public JLabel coinLabel;
    public JLabel pointsLabel;
    public JLabel welcomeLabel;
    public JLabel waitingPlayersLabel;
    public JButton readyButton;
    public JTable collectionTable;
    public JTextPane matchLogArea;
    // Solo campaign: one continuous timer across all five levels.
    public JPanel soloBoard;
    public JLabel soloLevelLabel, soloTimerLabel, soloPairsLabel, soloStatusLabel, soloRecordLabel;
    public final JButton[] soloTiles = new JButton[64];
    public int[] soloDeck = new int[64];
    public boolean[] soloMatched = new boolean[64];
    public boolean[] soloEverFlipped = new boolean[64];
    public int soloLevel = 1, soloPairsFound = 0, soloPairCount = 2;
    public int soloFirst = -1, soloSecond = -1;
    public long soloStartedAt = 0L;
    public javax.swing.Timer soloClock, soloResolveTimer;
    public javax.swing.Timer reconnectTimer;
    public boolean soloBusy = false, soloFinished = false, soloAwaitingServer = false;
    public long soloPendingElapsed = 0L;
    public DefaultListModel<String> roomModel = new DefaultListModel<>();
    public JList<String> roomList;
    public final java.util.List<RoomInfo> availableRooms = new java.util.ArrayList<>();
    public JTable historyTable;
    public JTable leaderboardTable;
    public JButton soloLeaderboardTab, pvpLeaderboardTab;
    public boolean showingSoloLeaderboard = false;
    private final RoomController roomController = new RoomController(this);
    private final PvpGameController pvpGameController = new PvpGameController(this);
    private final SoloGameController soloGameController = new SoloGameController(this);
    private final DataPageController dataPageController = new DataPageController(this);
    private final ClientConnectionController clientConnectionController = new ClientConnectionController(this);

    // =====================================================
    // MAIN
    // =====================================================
    private JPanel dataPage(String heading, String description, String type) {
        JPanel panel = DataPagePanel.create(this, heading, description);
        JTable table = (JTable) panel.getClientProperty("dataTable");
        switch (type) {
            case "history" -> historyTable = table;
            case "leaderboard" -> leaderboardTable = table;
            case "collection" -> collectionTable = table;
            default -> throw new IllegalArgumentException("Unknown data page: " + type);
        }
        return panel;
    }

    public void show() {
        frame = new JFrame("Memory Duel");
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                int choice = JOptionPane.showConfirmDialog(frame,
                        session.roomId.isBlank()
                                ? "Bạn có chắc muốn thoát Memory Duel?"
                                : "Bạn đang ở trong phòng/trận đấu. Thoát sẽ khiến trận bị tính là rời trận. Bạn có chắc không?",
                        "Xác nhận thoát", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
                if (choice == JOptionPane.YES_OPTION) {
                    if (networkClient != null)
                        networkClient.close();
                    frame.dispose();
                    System.exit(0);
                }
            }
        });
        // Cỡ cửa sổ mặc định co theo màn hình thực tế (trừ thanh taskbar) và cho phép
        // thu nhỏ.
        Rectangle usable = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int width = Math.min(1180, (int) (usable.width * 0.94));
        int height = Math.min(800, (int) (usable.height * 0.94));
        frame.setMinimumSize(new Dimension(Math.min(640, width), Math.min(480, height)));
        frame.setSize(width, height);
        frame.setLocationRelativeTo(null);
        layout = new CardLayout();
        root = new JPanel(layout);
        root.setBackground(BG);
        // Đăng nhập / đăng ký / phòng chờ tự co giãn bên trong; các trang còn lại bọc
        // FitPage để vừa khít cửa sổ.
        root.add(LoginPanel.create(this), "login");
        root.add(RegisterPanel.create(this), "register");
        root.add(InlineFitPage.wrap(LobbyPanel.create(this)), "lobby");
        root.add(WaitingPanel.create(this), "waiting");
        root.add(InlineFitPage.wrap(PvPGamePanel.create(this)), "game");
        root.add(InlineFitPage.wrap(SoloGamePanel.create(this)), "solo");
        root.add(InlineFitPage.wrap(dataPage("LỊCH SỬ TRẬN ĐẤU", "Lịch sử những trận đấu gần đây của bạn.", "history")),
                "history");
        root.add(InlineFitPage.wrap(dataPage("BẢNG XẾP HẠNG", "Thành tích và điểm số của người chơi.", "leaderboard")),
                "leaderboard");
        root.add(
                InlineFitPage.wrap(dataPage("BỘ SƯU TẬP THẺ", "Thông tin các thẻ chức năng trong game.", "collection")),
                "collection");
        frame.setContentPane(root);
        frame.setVisible(true);
        connect();
    }

    // =====================================================
    // COMMON UI
    // =====================================================
    JPanel page() {
        JPanel p = new JPanel(new BorderLayout(0, 16));
        p.setBackground(BG);
        p.setBorder(new EmptyBorder(20, 32, 20, 32));
        return p;
    }

    JPanel vertical() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        return p;
    }

    JLabel title(String text, int size) {
        JLabel l = new JLabel(text);
        l.setForeground(TEXT);
        l.setFont(new Font("Segoe UI", Font.BOLD, size));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    JLabel subtitle(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(MUTED);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    /** Nhãn tự xuống dòng theo bề rộng khung chứa (width là bề rộng tối đa). */
    JLabel wrappedLabel(String text, int width) {
        JLabel l = new WrappedLabel(text, width);
        l.setForeground(MUTED);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    /** Dòng thông báo lỗi màu đỏ hiển thị ngay trên form. */
    JLabel errorLabel() {
        JLabel l = new WrappedLabel(" ", 1000);
        l.setForeground(DANGER);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    JLabel eyebrow(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(PURPLE_DARK);
        l.setFont(new Font("Segoe UI", Font.BOLD, 11));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    JLabel iconLabel(String text, String icon, int size) {
        JLabel l = new JLabel(text, new VectorIcon(icon, size),
                SwingConstants.LEFT);
        l.setFont(new Font("Segoe UI", Font.BOLD, 19));
        l.setForeground(TEXT);
        l.setIconTextGap(10);
        return l;
    }

    JPanel panel(Color color) {
        RoundedPanel p = new RoundedPanel(color);
        p.setLayout(new BorderLayout(0, 14));
        p.setBorder(new EmptyBorder(24, 26, 24, 26));
        return p;
    }

    JButton primaryButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 14));
        b.setForeground(Color.WHITE);
        b.setBackground(PURPLE);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(12, 20, 12, 20));
        b.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                b.setBackground(PURPLE_DARK);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                b.setBackground(PURPLE);
            }
        });
        return b;
    }

    JButton secondaryButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setForeground(PURPLE_DARK);
        b.setBackground(LAVENDER);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(11, 17, 11, 17));
        return b;
    }

    JButton iconButton(String text, String icon) {
        JButton b = secondaryButton(text);
        b.setIcon(new VectorIcon(icon, 18));
        b.setIconTextGap(8);
        return b;
    }

    void setFixedWidth(JComponent c, int width, int height) {
        Dimension d = new Dimension(width, height);
        c.setPreferredSize(d);
        c.setMinimumSize(d);
        c.setMaximumSize(d);
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
    }

    /** Component giãn hết bề rộng khung chứa (BoxLayout dọc), chiều cao cố định. */
    void fillWidth(JComponent c, int height) {
        c.setPreferredSize(new Dimension(10, height));
        c.setMinimumSize(new Dimension(0, height));
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
    }

    /**
     * Nút dạng liên kết (chữ tím, gạch chân khi rê chuột) như các trang web thông
     * thường.
     */
    JButton linkButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setForeground(PURPLE_DARK);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setOpaque(false);
        b.setMargin(new Insets(0, 4, 0, 4));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                b.setText("<html><u>" + text + "</u></html>");
            }

            @Override
            public void mouseExited(MouseEvent e) {
                b.setText(text);
            }
        });
        return b;
    }

    public String currentPage = "login";

    public void showPage(String name) {
        String previousPage = currentPage;
        currentPage = name;
        if (!previousPage.equals(name)) {
            com.cardgame.client.util.TerminalLog.log("UI/STATE",
                    "Page " + previousPage + " -> " + name);
        }
        if ("lobby".equals(name))
            LobbyPanel.updateSession(this);
        layout.show(root, name);
        if ("login".equals(name))
            LoginPanel.focus();
        else if ("register".equals(name))
            RegisterPanel.focus();
    }

    // =====================================================
    // LOGIN / REGISTER
    // =====================================================
    void showChangePasswordDialog() {
        ChangePasswordDialog.show(frame,
                (oldPassword, newPassword) -> send(ProtocolMessageType.CHANGE_PASSWORD, "oldPassword", oldPassword,
                        "newPassword", newPassword),
                this::popup);
    }

    void styleField(JTextField field, String placeholder) {
        field.putClientProperty("JTextField.placeholderText", placeholder);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setForeground(TEXT);
        field.setBackground(Color.WHITE);
        fillWidth(field, 46);
        field.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(BORDER),
                        new EmptyBorder(8, 12, 8, 12)));
    }

    // =====================================================
    // LOBBY
    // =====================================================
    // =====================================================
    // WAITING ROOM
    // =====================================================
    // =====================================================
    // GAME
    // =====================================================
    // =====================================================
    // SOLO CAMPAIGN
    // =====================================================
    public void startSoloCampaign() {
        soloGameController.startSoloCampaign();
    }

    public void requestRooms() {
        roomController.requestRooms();
    }

    public void createRoom() {
        roomController.createRoom();
    }

    public void joinRoom(String roomId) {
        roomController.joinRoom(roomId);
    }

    public void setRoomReady(boolean ready) {
        roomController.setReady(ready);
    }

    public void leaveRoom() {
        roomController.leaveRoom();
    }

    public int pairsForLevel(int level) {
        return soloGameController.pairsForLevel(level);
    }

    public int[] boardDimensionsForLevel(int level) {
        return soloGameController.boardDimensionsForLevel(level);
    }

    public void setupSoloLevel() {
        soloGameController.setupSoloLevel();
    }

    public void soloFlip(int index) {
        soloGameController.soloFlip(index);
    }

    public void finishSoloLevel() {
        soloGameController.finishSoloLevel();
    }

    public void acceptSoloLevel(int acceptedLevel) {
        soloGameController.acceptSoloLevel(acceptedLevel);
    }

    public void updateSoloClock() {
        soloGameController.updateSoloClock();
    }

    public String formatSoloTime(long millis) {
        return soloGameController.formatSoloTime(millis);
    }

    public void stopSoloTimers() {
        soloGameController.stopSoloTimers();
    }

    public void onSoloServerError() {
        soloGameController.onServerError();
    }

    // =====================================================
    // HISTORY
    // =====================================================
    // =====================================================
    // LEADERBOARD
    // =====================================================
    public void updateLeaderboardTabs() {
        dataPageController.updateLeaderboardTabs();
    }

    // =====================================================
    // DATA PAGE
    // =====================================================
    // =====================================================
    // TABLE STYLE
    // =====================================================
    public void styleTable(JTable table) {
        table.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        table.setForeground(TEXT);
        table.setBackground(WHITE);
        table.setGridColor(new Color(242, 236, 246));
        table.setSelectionBackground(LAVENDER);
        table.setSelectionForeground(TEXT);
        table.setRowHeight(46);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        table.setFillsViewportHeight(true);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.getTableHeader().setFont(
                new Font("Segoe UI", Font.BOLD, 13));
        table.getTableHeader().setForeground(PURPLE_DARK);
        table.getTableHeader().setBackground(
                new Color(243, 237, 255));
        table.getTableHeader().setPreferredSize(
                new Dimension(0, 46));
        table.getTableHeader().setReorderingAllowed(false);
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table,
                    Object value,
                    boolean selected,
                    boolean focus,
                    int row,
                    int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(
                        table, value, selected, focus, row, column);
                label.setHorizontalAlignment(SwingConstants.CENTER);
                label.setVerticalAlignment(SwingConstants.CENTER);
                label.setBorder(new EmptyBorder(5, 8, 5, 8));
                label.setFont(new Font("Segoe UI", Font.PLAIN, 13));
                if (!selected) {
                    label.setBackground(
                            row % 2 == 0
                                    ? WHITE
                                    : new Color(250, 247, 255));
                    label.setForeground(TEXT);
                }
                label.setToolTipText(
                        value == null ? null : value.toString());
                return label;
            }
        };
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel()
                    .getColumn(i)
                    .setCellRenderer(renderer);
            table.getColumnModel()
                    .getColumn(i)
                    .setPreferredWidth(160);
        }
        table.setAutoCreateRowSorter(false);
        table.setRowSorter(null);
    }

    // =====================================================
    // TABLE DECORATIONS
    // =====================================================
    public void decorateHistory(JTable table) {
        if (table.getColumnCount() == 0) {
            return;
        }
        table.getColumnModel().getColumn(0).setPreferredWidth(180);
        DefaultTableCellRenderer historyRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table,
                    Object value,
                    boolean selected,
                    boolean focus,
                    int row,
                    int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(
                        table, value, selected, focus, row, column);
                label.setHorizontalAlignment(SwingConstants.CENTER);
                label.setIcon(new VectorIcon("history", 17));
                label.setIconTextGap(7);
                label.setFont(new Font("Segoe UI", Font.PLAIN, 13));
                if (!selected) {
                    label.setBackground(
                            row % 2 == 0
                                    ? WHITE
                                    : new Color(250, 247, 255));
                    label.setForeground(TEXT);
                }
                return label;
            }
        };
        table.getColumnModel()
                .getColumn(0)
                .setCellRenderer(historyRenderer);
    }

    public void decorateLeaderboard(JTable table) {
        if (table.getColumnCount() == 0) {
            return;
        }
        table.getColumnModel().getColumn(0).setPreferredWidth(250);
        if (table.getColumnCount() > 1) {
            table.getColumnModel().getColumn(1).setPreferredWidth(150);
        }
        if (table.getColumnCount() > 2) {
            table.getColumnModel().getColumn(2).setPreferredWidth(150);
        }
        if (table.getColumnCount() > 3) {
            table.getColumnModel().getColumn(3).setPreferredWidth(150);
        }
        DefaultTableCellRenderer rankRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table,
                    Object value,
                    boolean selected,
                    boolean focus,
                    int row,
                    int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(
                        table, value, selected, focus, row, column);
                label.setHorizontalAlignment(SwingConstants.CENTER);
                label.setFont(new Font("Segoe UI", Font.BOLD, 14));
                if (!selected) {
                    label.setBackground(
                            row % 2 == 0
                                    ? WHITE
                                    : new Color(250, 247, 255));
                    label.setForeground(TEXT);
                }
                String icon = switch (row) {
                    case 0 -> "medal-gold";
                    case 1 -> "medal-silver";
                    case 2 -> "medal-bronze";
                    default -> "medal";
                };
                label.setIcon(new VectorIcon(icon, 22));
                label.setIconTextGap(8);
                return label;
            }
        };
        table.getColumnModel()
                .getColumn(0)
                .setCellRenderer(rankRenderer);
    }

    // =====================================================
    // UPDATE TABLE DATA
    // =====================================================
    public void updateDataPage(String pageName, ArrayNode rows, String[] keys) {
        dataPageController.updateDataPage(pageName, rows, keys);
    }

    public void updateCollection(ArrayNode rows) {
        dataPageController.updateCollection(rows);
    }

    public void startPvpTurnClock(int seconds) {
        pvpGameController.startTurnClock(seconds);
    }

    public void updatePvpTurnClock() {
        pvpGameController.updateTurnClock();
    }

    public void stopPvpTurnClock() {
        pvpGameController.stopTurnClock();
    }

    public void appendLog(String message) {
        appendLog(message, TEXT);
    }

    public void appendLog(String message, Color color) {
        if (matchLogArea == null)
            return;
        SimpleAttributeSet style = new SimpleAttributeSet();
        StyleConstants.setForeground(style, color);
        StyleConstants.setFontFamily(style, "Segoe UI");
        StyleConstants.setFontSize(style, 12);
        try {
            matchLogArea.getDocument().insertString(matchLogArea.getDocument().getLength(), "• " + message + "\n",
                    style);
            matchLogArea.setCaretPosition(matchLogArea.getDocument().getLength());
        } catch (BadLocationException ignored) {
        }
    }

    public void refreshPrivateCards(ArrayNode cards) {
        ownedCardCodes.clear();
        privateCardNames.clear();
        privateCardDescriptions.clear();
        usedCardCodes.clear();
        if (cards != null)
            for (JsonNode el : cards) {
                ObjectNode c = (ObjectNode) el;
                String code = Json.str(c, "code");
                ownedCardCodes.add(code);
                privateCardNames.put(code, Json.str(c, "name"));
                String state = Json.str(c, "category").equals("LUCK") ? "Tự động cuối trận" : "Chưa dùng";
                privateCardDescriptions.put(code, code + " – " + Json.str(c, "name") + "\n" + Json.str(c, "description")
                        + "\nTrạng thái: " + state + "\n\n");
            }
        renderPrivateCards();
    }

    public void renderPrivateCards() {
        if (ownedCardPanel == null)
            return;
        ownedCardPanel.removeAll();
        if (ownedCardCodes.isEmpty()) {
            JLabel empty = subtitle("Bạn chưa chọn thẻ nào.");
            empty.setAlignmentX(Component.CENTER_ALIGNMENT);
            ownedCardPanel.add(empty);
        }
        for (String code : ownedCardCodes) {
            String name = privateCardNames.getOrDefault(code, code);
            boolean eligible = availableCardCodes.contains(code);
            boolean alreadyUsed = usedCardCodes.contains(code);
            String group = code.startsWith("A") ? "A · TẤN CÔNG" : code.startsWith("S") ? "S · HỖ TRỢ" : "L · MAY MẮN";
            JPanel card = new JPanel();
            card.setOpaque(true);
            card.setBackground(eligible ? new Color(255, 250, 231) : Color.WHITE);
            card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
            card.setBorder(BorderFactory.createCompoundBorder(BorderFactory
                    .createLineBorder(eligible ? new Color(220, 180, 105) : BORDER, eligible ? 2 : 1, true),
                    new EmptyBorder(8, 9, 8, 9)));
            JLabel category = new JLabel(group);
            category.setFont(new Font("Segoe UI", Font.BOLD, 10));
            category.setForeground(PURPLE_DARK);
            JLabel title = new JLabel(name);
            title.setFont(new Font("Segoe UI", Font.BOLD, 13));
            title.setForeground(TEXT);
            String state = eligible ? "Có thể dùng"
                    : (code.startsWith("L") || code.equals("S02") ? "Tự động"
                            : alreadyUsed ? "Đã dùng" : "Chờ điều kiện");
            JLabel detail = new JLabel(code + " · " + state);
            detail.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            detail.setForeground(MUTED);
            card.add(category);
            card.add(Box.createVerticalStrut(3));
            card.add(title);
            card.add(Box.createVerticalStrut(3));
            card.add(detail);
            card.setToolTipText(privateCardDescriptions.getOrDefault(code, name));
            if (eligible) {
                JButton use = primaryButton("DÙNG THẺ");
                use.setAlignmentX(Component.LEFT_ALIGNMENT);
                setFixedWidth(use, 190, 34);
                use.addActionListener(e -> useOwnedCard(code));
                card.add(Box.createVerticalStrut(7));
                card.add(use);
            }
            card.setAlignmentX(Component.CENTER_ALIGNMENT);
            card.setMaximumSize(new Dimension(220, eligible ? 116 : 82));
            ownedCardPanel.add(card);
            ownedCardPanel.add(Box.createVerticalStrut(7));
        }
        if (skipCardButton != null) {
            boolean endOptions = cardPromptPhase.equals("END_TURN") && !availableCardCodes.isEmpty();
            skipCardButton.setVisible(endOptions);
            skipCardButton.setText("BỎ QUA THẺ");
        }
        ownedCardPanel.revalidate();
        ownedCardPanel.repaint();
    }

    // =====================================================
    // NETWORK CONNECTION
    // =====================================================
    public void connect() {
        clientConnectionController.connect();
    }

    public void handleSessionReplaced(String message) {
        clientConnectionController.handleSessionReplaced(message);
    }

    public void send(String type, Object... pairs) {
        clientConnectionController.send(type, pairs);
    }

    // =====================================================
    // HANDLE SERVER MESSAGES
    // =====================================================
    public void handle(ObjectNode message) {
        ServerMessageHandler.handle(this, message);
    }

    public void setTurnIndicator(boolean ownTurn) {
        if (gameStatus == null)
            return;
        gameStatus.setText(ownTurn ? "Lượt của bạn" : "Lượt đối thủ");
        gameStatus.setForeground(ownTurn ? new Color(35, 145, 82) : new Color(205, 67, 67));
        gameStatus.setFont(new Font("Segoe UI", Font.BOLD, 15));
    }

    public String scoreForMe(int score1, int score2, ObjectNode message) {
        String p1 = Json.str(message, "player1");
        return session.username.equals(p1) ? score1 + "   —   " + score2 : score2 + "   —   " + score1;
    }

    public void refreshBoardEnabled() {
        int openCount = 0;
        for (int i = 0; i < PVP_BOARD_SIZE; i++)
            if (revealed[i] && !privatePeek[i])
                openCount++;
        boolean waitingEndTurnChoice = cardPromptPhase.equals("END_TURN") && !availableCardCodes.isEmpty();
        for (int i = 0; i < PVP_BOARD_SIZE; i++)
            cardButtons[i].setEnabled(selectingCardTarget ? (!matched[i] && !revealed[i] && !locked[i])
                    : (myTurn && !waitingEndTurnChoice && !matched[i] && !revealed[i] && !locked[i] && openCount < 2));
    }

    public void showCardPurchaseDialog(ArrayNode cards) {
        pvpGameController.showCardPurchaseDialog(cards);
    }

    public void useOwnedCard(String code) {
        pvpGameController.useOwnedCard(code);
    }

    public void showOrderChoiceDialog() {
        pvpGameController.showOrderChoiceDialog();
    }

    public void showRpsChoiceDialog(boolean tie) {
        pvpGameController.showRpsChoiceDialog(tie);
    }

    // =====================================================
    // POPUP
    // =====================================================
    public void popup(String message) {
        JOptionPane pane = new JOptionPane(
                message,
                JOptionPane.INFORMATION_MESSAGE);

        JDialog dialog = pane.createDialog(frame, "Memory Duel");
        dialog.setLocationRelativeTo(frame);
        dialog.setVisible(true);
        dialog.dispose();
    }

    // Helpers embedded to preserve the original file count.
    /**
     * Bọc một trang để nó luôn "vừa khít" cửa sổ.
     * Cửa sổ đủ lớn: trang giãn đầy khung. Cửa sổ nhỏ hơn kích thước tối thiểu của
     * nội dung:
     * hiện thanh cuộn thay vì để chữ đè lên nhau.
     */
    private static final class InlineFitPage extends JPanel implements Scrollable {
        private final JComponent content;

        private InlineFitPage(JComponent content) {
            super(new BorderLayout());
            this.content = content;
            setOpaque(true);
            setBackground(content.getBackground());
            add(content, BorderLayout.CENTER);
        }

        public static JScrollPane wrap(JComponent content) {
            InlineFitPage page = new InlineFitPage(content);
            JScrollPane scroll = new JScrollPane(page,
                    ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                    ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
            scroll.setBorder(null);
            scroll.getViewport().setBackground(content.getBackground());
            scroll.getVerticalScrollBar().setUnitIncrement(18);
            scroll.getHorizontalScrollBar().setUnitIncrement(18);
            return scroll;
        }

        @Override
        public Dimension getPreferredSize() {
            return content.getMinimumSize();
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return orientation == SwingConstants.VERTICAL ? visibleRect.height - 24 : visibleRect.width - 24;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return !(getParent() instanceof JViewport vp) || vp.getWidth() >= content.getMinimumSize().width;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return !(getParent() instanceof JViewport vp) || vp.getHeight() >= content.getMinimumSize().height;
        }
    }

    /**
     * JLabel tự xuống dòng theo bề rộng thật của khung chứa.
     * Chiều cao ưu tiên được tính lại theo bề rộng hiện tại nên chữ không bao giờ
     * bị cắt hay đè lên thành phần khác.
     */
}
