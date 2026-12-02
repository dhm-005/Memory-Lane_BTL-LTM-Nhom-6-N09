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

public final class RegisterPanel {
    private RegisterPanel() {
    }

    // Giữ tham chiếu để xóa dữ liệu / hiện lỗi từ bên ngoài
    private static JTextField userField;
    private static JPasswordField passField;
    private static JPasswordField confirmField;
    private static JLabel statusLabel;

    /** Xóa toàn bộ ô nhập và thông báo lỗi. */
    public static void clearFields() {
        for (JTextField f : new JTextField[]{userField, passField, confirmField}) {
            if (f != null) {
                f.setText("");
                f.putClientProperty("JComponent.outline", null);
            }
        }
        if (statusLabel != null) statusLabel.setText(" ");
    }

    /** Hiện lỗi từ server (ví dụ "Tài khoản đã tồn tại.") ngay trên form. */
    public static void showError(String message) {
        if (statusLabel == null) return;
        statusLabel.setText(message == null || message.isBlank() ? " " : message);
        if (message != null && message.toLowerCase().contains("tài khoản đã tồn tại") && userField != null) {
            userField.putClientProperty("JComponent.outline", "error");
            userField.requestFocusInWindow();
            userField.selectAll();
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

        JLabel slogan = new WrappedLabel("Tạo tài khoản mới<br>và bắt đầu thử thách!", 1000, SwingConstants.CENTER);
        slogan.setFont(new Font("Segoe UI", Font.BOLD, 24));
        slogan.setForeground(TEXT);
        slogan.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel description = new WrappedLabel("Lưu thành tích và so tài cùng bạn bè", 1000, SwingConstants.CENTER);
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

        JLabel heading = owner.title("Tạo tài khoản", 27);
        JLabel hint = owner.wrappedLabel("Đăng ký tài khoản và tham gia các trận đấu.", 420);

        JTextField user = new JTextField();
        owner.styleField(user, "Nhập tên đăng nhập");
        user.putClientProperty("JTextField.showClearButton", true);

        JPasswordField pass = new JPasswordField();
        owner.styleField(pass, "Nhập mật khẩu");
        pass.putClientProperty("JPasswordField.showRevealButton", true);

        JPasswordField confirm = new JPasswordField();
        owner.styleField(confirm, "Nhập lại mật khẩu");
        confirm.putClientProperty("JPasswordField.showRevealButton", true);

        JLabel userHint = new WrappedLabel("3–24 ký tự.", 420);
        userHint.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        userHint.setForeground(MUTED);
        userHint.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel passHint = new WrappedLabel("Ít nhất 4 ký tự.", 420);
        passHint.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        passHint.setForeground(MUTED);
        passHint.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel status = owner.errorLabel();

        userField = user;
        passField = pass;
        confirmField = confirm;
        statusLabel = status;

        JButton submit = owner.primaryButton("ĐĂNG KÝ");
        owner.registerButton = submit;
        owner.fillWidth(submit, 48);

        JButton goLogin = owner.linkButton("Đăng nhập");
        JPanel loginRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
        loginRow.setOpaque(false);
        JLabel haveAccount = new JLabel("Đã có tài khoản?");
        haveAccount.setForeground(MUTED);
        haveAccount.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        loginRow.add(haveAccount);
        loginRow.add(goLogin);
        loginRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));

        LoginController controller = new LoginController(owner);

        DocumentListener clearError = new DocumentListener() {
            private void reset() {
                user.putClientProperty("JComponent.outline", null);
                pass.putClientProperty("JComponent.outline", null);
                confirm.putClientProperty("JComponent.outline", null);
                if (!status.getText().isBlank()) status.setText(" ");
            }
            @Override public void insertUpdate(DocumentEvent e) { reset(); }
            @Override public void removeUpdate(DocumentEvent e) { reset(); }
            @Override public void changedUpdate(DocumentEvent e) { reset(); }
        };
        user.getDocument().addDocumentListener(clearError);
        pass.getDocument().addDocumentListener(clearError);
        confirm.getDocument().addDocumentListener(clearError);

        submit.addActionListener(e -> {
            String username = user.getText().trim();
            String password = new String(pass.getPassword());
            String confirmation = new String(confirm.getPassword());
            // Kiểm tra từng ô theo thứ tự từ trên xuống, giống quy tắc phía server
            if (username.isEmpty()) {
                fieldError(user, status, "Vui lòng nhập tên đăng nhập.");
            } else if (username.length() < 3 || username.length() > 24) {
                fieldError(user, status, "Tên đăng nhập cần từ 3 đến 24 ký tự.");
            } else if (password.isEmpty()) {
                fieldError(pass, status, "Vui lòng nhập mật khẩu.");
            } else if (password.length() < 4) {
                fieldError(pass, status, "Mật khẩu cần ít nhất 4 ký tự.");
            } else if (confirmation.isEmpty()) {
                fieldError(confirm, status, "Vui lòng nhập lại mật khẩu.");
            } else if (!password.equals(confirmation)) {
                fieldError(confirm, status, "Mật khẩu xác nhận không khớp.");
            } else {
                controller.register(username, password, confirmation, submit, status);
            }
        });

        // Enter: chuyển ô lần lượt, ô cuối thì gửi form
        user.addActionListener(e -> pass.requestFocusInWindow());
        pass.addActionListener(e -> confirm.requestFocusInWindow());
        confirm.addActionListener(e -> submit.doClick());

        goLogin.addActionListener(e -> {
            LoginPanel.clearFields();
            RegisterPanel.clearFields();
            owner.showPage("login");
        });

        form.add(compactBrand);
        form.add(Box.createVerticalStrut(10));
        form.add(heading);
        form.add(Box.createVerticalStrut(8));
        form.add(hint);
        form.add(Box.createVerticalStrut(18));
        form.add(owner.eyebrow("TÊN ĐĂNG NHẬP"));
        form.add(Box.createVerticalStrut(6));
        form.add(user);
        form.add(Box.createVerticalStrut(3));
        form.add(userHint);
        form.add(Box.createVerticalStrut(12));
        form.add(owner.eyebrow("MẬT KHẨU"));
        form.add(Box.createVerticalStrut(6));
        form.add(pass);
        form.add(Box.createVerticalStrut(3));
        form.add(passHint);
        form.add(Box.createVerticalStrut(12));
        form.add(owner.eyebrow("XÁC NHẬN MẬT KHẨU"));
        form.add(Box.createVerticalStrut(6));
        form.add(confirm);
        form.add(Box.createVerticalStrut(8));
        form.add(status);
        form.add(Box.createVerticalStrut(8));
        form.add(submit);
        form.add(Box.createVerticalStrut(10));
        form.add(loginRow);

        return AuthFormShell.build(art, hero, form, compactBrand, BG, WHITE, BORDER, 920, 640);
    }


}
