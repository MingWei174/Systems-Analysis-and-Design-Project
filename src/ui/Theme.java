package ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.Collections;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;

/** 畫面共用的顏色、字型與元件樣式（只影響外觀，不屬於 Class Diagram 的分析類別）。 */
public final class Theme {
    public static final Color BACKGROUND = new Color(0xF1F4F7);
    public static final Color CARD = Color.WHITE;
    public static final Color TEXT = new Color(0x1F2937);
    public static final Color MUTED = new Color(0x6B7280);
    public static final Color BORDER = new Color(0xD9DEE5);
    public static final Color PRIMARY = new Color(0x1F2937);
    public static final Color INFO_BG = new Color(0xEEF4FF);
    public static final Color ERROR = new Color(0xB42318);
    public static final Color ERROR_BG = new Color(0xFEF3F2);
    public static final Color SUCCESS = new Color(0x067647);
    public static final Color SUCCESS_BG = new Color(0xECFDF3);

    private static String family = Font.DIALOG;

    private Theme() {}

    /** 在建立任何畫面前呼叫：Windows 有微軟正黑體就用它，中文比較清楚。 */
    public static void install() {
        String[] fonts = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String candidate : new String[] {"Microsoft JhengHei UI", "Microsoft JhengHei", "PingFang TC", "Noto Sans CJK TC"}) {
            if (Arrays.asList(fonts).contains(candidate)) {
                family = candidate;
                break;
            }
        }
        FontUIResource base = new FontUIResource(family, Font.PLAIN, 14);
        for (Object key : Collections.list(UIManager.getDefaults().keys())) {
            if (key.toString().endsWith(".font")) UIManager.put(key, base);
        }
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("CheckBox.background", CARD);
        UIManager.put("RadioButton.background", CARD);
    }

    /** 白色卡片，上緣一條深色線。 */
    public static JPanel card() {
        JPanel card = new JPanel();
        card.setBackground(CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(4, 0, 0, 0, PRIMARY),
                        BorderFactory.createMatteBorder(0, 1, 1, 1, BORDER)),
                BorderFactory.createEmptyBorder(20, 24, 20, 24)));
        return card;
    }

    public static JLabel title(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(family, Font.BOLD, 22));
        label.setForeground(TEXT);
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 12)); // 留一點寬度，避免中文最後一個字被裁掉
        return label;
    }

    public static JLabel muted(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(family, Font.PLAIN, 13));
        label.setForeground(MUTED);
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 12));
        return label;
    }

    public static JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(family, Font.BOLD, 14));
        label.setForeground(TEXT);
        return label;
    }

    public static JButton primaryButton(String text) {
        return button(text, PRIMARY, Color.WHITE, PRIMARY);
    }

    public static JButton secondaryButton(String text) {
        return button(text, CARD, TEXT, BORDER);
    }

    private static JButton button(String text, Color background, Color foreground, Color border) {
        JButton button = new JButton(text);
        button.setBackground(background);
        button.setForeground(foreground);
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setFont(new Font(family, Font.BOLD, 14));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border),
                BorderFactory.createEmptyBorder(7, 18, 7, 18)));
        return button;
    }

    /** 有底色的提示框：預覽、錯誤訊息、成功結果共用。 */
    public static void paintBox(JComponent box, Color foreground, Color background) {
        box.setOpaque(true);
        box.setForeground(foreground);
        box.setBackground(background);
        box.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
    }
}
