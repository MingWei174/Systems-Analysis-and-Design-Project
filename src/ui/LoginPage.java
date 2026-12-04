package ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import model.Member;

/**
 * 登入畫面：UC-02 Login，由 UC-01 以 include 使用（例外 1a1 導到這裡）。
 * 依底稿第一節，登入的細節不畫進 UC-01 的 UML，只存在程式中。
 */
public class LoginPage extends JDialog {
    private final List<Member> accounts;
    private final JTextField usernameField = new JTextField(16);
    private final JPasswordField passwordField = new JPasswordField(16);
    private final JLabel messageLabel = new JLabel();
    private Member loggedInMember;

    public LoginPage(Window owner, List<Member> accounts) {
        super(owner, "登入", ModalityType.APPLICATION_MODAL);
        this.accounts = accounts;

        JPanel card = Theme.card();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(left(Theme.title("登入")));
        card.add(left(Theme.muted("新增費用前請先登入")));
        card.add(Box.createVerticalStrut(16));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Theme.CARD);
        addRow(form, 0, "帳號", named(usernameField, "username"));
        addRow(form, 1, "密碼", named(passwordField, "password"));
        card.add(left(form));

        Theme.paintBox(messageLabel, Theme.ERROR, Theme.ERROR_BG);
        messageLabel.setVisible(false);
        card.add(Box.createVerticalStrut(10));
        card.add(left(named(messageLabel, "message")));

        JButton cancelButton = named(Theme.secondaryButton("取消"), "cancel");
        JButton loginButton = named(Theme.primaryButton("登入"), "login");
        cancelButton.addActionListener(e -> dispose());
        loginButton.addActionListener(e -> login());
        getRootPane().setDefaultButton(loginButton);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setBackground(Theme.CARD);
        buttons.add(cancelButton);
        buttons.add(loginButton);
        card.add(Box.createVerticalStrut(16));
        card.add(left(buttons));

        JPanel root = new JPanel(new BorderLayout());
        root.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        root.add(card, BorderLayout.CENTER);
        setContentPane(root);
        pack();
        setLocationRelativeTo(owner);
    }

    /** 帳號密碼都符合某位成員才算登入成功；成功後關閉畫面。 */
    private void login() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        if (username.isEmpty() || password.isEmpty()) {
            showError("請輸入帳號和密碼");
            return;
        }
        for (Member member : accounts) {
            if (member.getUsername().equals(username) && member.getPassword().equals(password)) {
                loggedInMember = member;
                dispose();
                return;
            }
        }
        showError("帳號或密碼錯誤");
    }

    /** 登入成功的成員；取消或尚未成功時為 null。 */
    public Member getLoggedInMember() {
        return loggedInMember;
    }

    private void showError(String message) {
        messageLabel.setText(message);
        messageLabel.setVisible(true);
        pack();
    }

    private static void addRow(JPanel form, int row, String label, JComponent field) {
        GridBagConstraints labelCell = new GridBagConstraints();
        labelCell.gridx = 0;
        labelCell.gridy = row;
        labelCell.anchor = GridBagConstraints.WEST;
        labelCell.insets = new Insets(4, 0, 4, 16);
        form.add(Theme.fieldLabel(label), labelCell);
        GridBagConstraints fieldCell = new GridBagConstraints();
        fieldCell.gridx = 1;
        fieldCell.gridy = row;
        fieldCell.anchor = GridBagConstraints.WEST;
        fieldCell.insets = new Insets(4, 0, 4, 0);
        form.add(field, fieldCell);
    }

    private static <T extends JComponent> T left(T component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        return component;
    }

    private static <T extends JComponent> T named(T component, String name) {
        component.setName(name);
        return component;
    }
}
