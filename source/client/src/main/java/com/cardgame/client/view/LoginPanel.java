package com.cardgame.client.view;

import com.cardgame.client.controller.LoginController;
import com.cardgame.client.view.components.VectorIcon;
import com.cardgame.client.view.components.AuthFormShell;
import com.cardgame.client.view.components.WrappedLabel;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import static com.cardgame.client.view.UiTheme.*;

public final class LoginPanel {
    private LoginPanel() {
    }

    // Giữ tham chiếu để xóa dữ liệu / hiện lỗi từ bên ngoài
    private static JTextField userField;
    private static JPasswordField passField;
    private static JLabel statusLabel;

    /** Xóa toàn bộ ô nhập và thông báo lỗi. */
    public static void clearFields() {
        if (userField != null) {
            userField.setText("");
            userField.putClientProperty("JComponent.outline", null);
        }
        if (passField != null) {
            passField.setText("");
            passField.putClientProperty("JComponent.outline", null);
        }
        if (statusLabel != null) statusLabel.setText(" ");
    }

    /** Hiện lỗi đỏ ngay trên form; mật khẩu bị xóa và con trỏ quay lại ô mật khẩu (quy ước chung của web). */
    public static void showError(String message) {
        if (passField != null) {
            passField.setText("");
            passField.putClientProperty("JComponent.outline", "error");
            passField.requestFocusInWindow();
        }

        if (statusLabel != null) {
            statusLabel.setText(
                message == null || message.isBlank() ? " " : message
            );
        }
    }

    /** Đặt con trỏ vào ô tên đăng nhập khi mở trang. */
    public static void focus() {
        if (userField != null) SwingUtilities.invokeLater(() -> userField.requestFocusInWindow());
    }

    private static void fieldError(JTextField field, JLabel status, String message) {
        status.setText(message);
        field.putClientProperty("JComponent.outline", "error");
        field.requestFocusInWindow();
    }

    public static JPanel create(MainFrame owner) {
        // ===== CỘT TRÁI: minh họa =====
        JPanel art = new JPanel(new GridBagLayout());
        art.setBackground(new Color(235, 226, 255));
        JPanel artContent = owner.vertical();

        JPanel logoRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 9, 0));
        logoRow.setOpaque(false);
        JLabel logoText = new JLabel("MEMORY DUEL");
        logoText.setFont(new Font("Segoe UI", Font.BOLD, 29));
        logoText.setForeground(TEXT);
        logoRow.add(new JLabel(new VectorIcon("sparkle", 29)));
        logoRow.add(logoText);
        logoRow.setAlignmentX(Component.CENTER_ALIGNMENT);
        logoRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        JLabel tagline = new WrappedLabel("THINK FAST. MATCH SMART. WIN THE DUEL.", 1000, SwingConstants.CENTER);
        tagline.setFont(new Font("Segoe UI", Font.BOLD, 11));
        tagline.setForeground(PURPLE_DARK);
        tagline.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel hero = new JPanel(new GridBagLayout());
        hero.setOpaque(false);
        hero.setPreferredSize(new Dimension(300, 170));
        hero.setMaximumSize(new Dimension(Integer.MAX_VALUE, 170));
        hero.setMinimumSize(new Dimension(0, 170));
        hero.add(new JLabel(new VectorIcon("playing-card", 145)));
        hero.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel slogan = new WrappedLabel("Một chút tinh mắt,<br>một chút may mắn!", 1000, SwingConstants.CENTER);
        slogan.setFont(new Font("Segoe UI", Font.BOLD, 24));
        slogan.setForeground(TEXT);
        slogan.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel description = new WrappedLabel("Thử thách trí nhớ trong trận đấu 1v1", 1000, SwingConstants.CENTER);
        description.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        description.setForeground(MUTED);
        description.setAlignmentX(Component.CENTER_ALIGNMENT);

        artContent.add(logoRow);
        artContent.add(Box.createVerticalStrut(12));
        artContent.add(tagline);
        artContent.add(Box.createVerticalStrut(20));
        artContent.add(hero);
        artContent.add(Box.createVerticalStrut(12));
        artContent.add(slogan);
        artContent.add(Box.createVerticalStrut(10));
        artContent.add(description);
        GridBagConstraints ac = new GridBagConstraints();
        ac.weightx = 1;
        ac.fill = GridBagConstraints.HORIZONTAL;
        ac.insets = new Insets(24, 24, 24, 24);
        art.add(artContent, ac);

        // ===== CỘT PHẢI: form =====
        JPanel form = owner.vertical();

        // Logo gọn, chỉ hiện khi cửa sổ hẹp và cột minh họa bị ẩn
        JPanel compactBrand = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        compactBrand.setOpaque(false);
        JLabel brandText = new JLabel("MEMORY DUEL");
        brandText.setFont(new Font("Segoe UI", Font.BOLD, 20));
        brandText.setForeground(TEXT);
        compactBrand.add(new JLabel(new VectorIcon("sparkle", 22)));
        compactBrand.add(Box.createHorizontalStrut(8));
        compactBrand.add(brandText);
        compactBrand.setAlignmentX(Component.LEFT_ALIGNMENT);
        compactBrand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        compactBrand.setVisible(false);

        JLabel heading = owner.title("Chào mừng trở lại!", 27);
        JLabel hint = owner.wrappedLabel("Đăng nhập hoặc tạo tài khoản để tham gia những trận đấu thú vị.", 420);

        JTextField user = new JTextField();
        owner.styleField(user, "Nhập tên đăng nhập");
        user.putClientProperty("JTextField.showClearButton", true);

        JPasswordField pass = new JPasswordField();
        owner.styleField(pass, "Nhập mật khẩu");
        pass.putClientProperty("JPasswordField.showRevealButton", true); // nút hiện/ẩn mật khẩu

        JLabel status = owner.errorLabel();

        userField = user;
        passField = pass;
        statusLabel = status;

        JButton login = owner.primaryButton("ĐĂNG NHẬP");
        owner.loginButton = login;
        owner.fillWidth(login, 48);

        JButton goRegister = owner.linkButton("Đăng ký ngay");
        JPanel registerRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
        registerRow.setOpaque(false);
        JLabel noAccount = new JLabel("Chưa có tài khoản?");
        noAccount.setForeground(MUTED);
        noAccount.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        registerRow.add(noAccount);
        registerRow.add(goRegister);
        registerRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        registerRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));

        LoginController controller = new LoginController(owner);

        // Gõ lại thì xóa trạng thái lỗi
        DocumentListener clearError = new DocumentListener() {
            private void reset() {
                user.putClientProperty("JComponent.outline", null);
                pass.putClientProperty("JComponent.outline", null);
                if (!status.getText().isBlank()) status.setText(" ");
            }
            @Override public void insertUpdate(DocumentEvent e) { reset(); }
            @Override public void removeUpdate(DocumentEvent e) { reset(); }
            @Override public void changedUpdate(DocumentEvent e) { reset(); }
        };
        user.getDocument().addDocumentListener(clearError);
        pass.getDocument().addDocumentListener(clearError);

        login.addActionListener(e -> {
            String username = user.getText().trim();
            String password = new String(pass.getPassword());
            if (username.isEmpty()) {
                fieldError(user, status, "Vui lòng nhập tên đăng nhập.");
                return;
            }
            if (password.isEmpty()) {
                fieldError(pass, status, "Vui lòng nhập mật khẩu.");
                return;
            }
            controller.login(username, password, login, status);
        });

        // Enter: tên đăng nhập -> mật khẩu -> đăng nhập
        user.addActionListener(e -> pass.requestFocusInWindow());
        pass.addActionListener(e -> login.doClick());

        goRegister.addActionListener(e -> {
            LoginPanel.clearFields();
            RegisterPanel.clearFields();
            owner.showPage("register");
        });

        form.add(compactBrand);
        form.add(Box.createVerticalStrut(10));
        form.add(heading);
        form.add(Box.createVerticalStrut(8));
        form.add(hint);
        form.add(Box.createVerticalStrut(24));
        form.add(owner.eyebrow("TÊN ĐĂNG NHẬP"));
        form.add(Box.createVerticalStrut(7));
        form.add(user);
        form.add(Box.createVerticalStrut(15));
        form.add(owner.eyebrow("MẬT KHẨU"));
        form.add(Box.createVerticalStrut(7));
        form.add(pass);
        form.add(Box.createVerticalStrut(8));
        form.add(status);
        form.add(Box.createVerticalStrut(8));
        form.add(login);
        form.add(Box.createVerticalStrut(12));
        form.add(registerRow);

        return AuthFormShell.build(art, hero, form, compactBrand, BG, WHITE, BORDER, 920, 570);
    }


}
