package view.components;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;

/**
 * Colours, fonts and sizes for the whole app, taken from the team's HTML prototype.
 * Call {@link #install()} once before any window is created.
 *
 * @author Tony Lin
 */
public final class Theme {
    public static final Color PAPER = new Color(0xF8F7F3);
    public static final Color WHITE = Color.WHITE;
    public static final Color NAVY = new Color(0x10264A);
    public static final Color NAVY_HOVER = new Color(0x244577);
    public static final Color BLUE = new Color(0x224B96);
    public static final Color INK = new Color(0x152642);
    public static final Color BODY = new Color(0x3D4B64);
    public static final Color MUTED = new Color(0x52617A);
    public static final Color SUBTLE = new Color(0x8A96AA);
    public static final Color LINE = new Color(0xE3E4E8);
    public static final Color FIELD_LINE = new Color(0xD5DAE3);
    public static final Color HOVER_LINE = new Color(0xB1BED5);
    public static final Color TINT = new Color(0xEAF0FB);
    public static final Color HERO = new Color(0xE9EFFA);
    public static final Color HERO_LINE = new Color(0xDCE5F4);
    public static final Color HOVER_FILL = new Color(0xF1F4FA);
    public static final Color PLACEHOLDER = new Color(0xE9EDF4);
    public static final Color FOCUS = new Color(0x5579C7);
    public static final Color ERROR = new Color(0xA12938);
    public static final Color ERROR_FILL = new Color(0xFBEDEF);
    public static final Color SUCCESS = new Color(0x266440);
    public static final Color SUCCESS_FILL = new Color(0xE9F5EB);
    public static final Color STAR = new Color(0xE0A43A);

    public static final int RADIUS = 10;
    public static final int SMALL_RADIUS = 7;
    public static final int CONTROL_HEIGHT = 40;
    public static final int PAGE_GUTTER = 40;

    private static final String SANS = pickFamily("Segoe UI", "Inter", "Helvetica Neue", "DM Sans",
            "Roboto", "Noto Sans", "Arial", Font.SANS_SERIF);
    private static final String SERIF = pickFamily("Georgia", "Gelasio", "Cambria", "Times New Roman",
            Font.SERIF);

    private Theme() {
    }

    /**
     * Returns the interface font.
     *
     * @param style {@link Font#PLAIN} or {@link Font#BOLD}
     * @param size the size in points
     * @return the font
     */
    public static Font sans(int style, float size) {
        return new Font(SANS, style, Math.round(size)).deriveFont(size);
    }

    /**
     * Returns the serif font used for big page headings.
     *
     * @param size the size in points
     * @return the font
     */
    public static Font serif(float size) {
        return new Font(SERIF, Font.BOLD, Math.round(size)).deriveFont(size);
    }

    /**
     * Turns on smooth shapes and text for custom painting.
     *
     * @param graphics the graphics to configure
     */
    public static void smooth(Graphics2D graphics) {
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }

    /**
     * Mixes two colours.
     *
     * @param from the first colour
     * @param to the second colour
     * @param amount how much of the second colour, from 0 to 1
     * @return the mixed colour
     */
    public static Color mix(Color from, Color to, double amount) {
        final double keep = 1 - amount;
        return new Color(
                (int) Math.round(from.getRed() * keep + to.getRed() * amount),
                (int) Math.round(from.getGreen() * keep + to.getGreen() * amount),
                (int) Math.round(from.getBlue() * keep + to.getBlue() * amount));
    }

    /** Applies the theme to Swing's defaults, so plain components and dialogs match too. */
    public static void install() {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        }
        catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException exception) {
            // The default look and feel still works; only some colours may differ.
        }
        final FontUIResource body = new FontUIResource(sans(Font.PLAIN, 14));
        for (Object key : UIManager.getLookAndFeelDefaults().keySet().toArray()) {
            if (key.toString().endsWith(".font")) {
                UIManager.put(key, body);
            }
        }
        final ColorUIResource paper = new ColorUIResource(PAPER);
        final ColorUIResource ink = new ColorUIResource(INK);
        UIManager.put("Panel.background", paper);
        UIManager.put("OptionPane.background", new ColorUIResource(WHITE));
        UIManager.put("OptionPane.messageForeground", ink);
        UIManager.put("Label.foreground", ink);
        UIManager.put("TextField.foreground", ink);
        UIManager.put("TextField.caretForeground", ink);
        UIManager.put("TextField.selectionBackground", new ColorUIResource(TINT));
        UIManager.put("TextField.selectionForeground", ink);
        UIManager.put("PasswordField.selectionBackground", new ColorUIResource(TINT));
        UIManager.put("TextArea.selectionBackground", new ColorUIResource(TINT));
        UIManager.put("TextArea.selectionForeground", ink);
        UIManager.put("List.selectionBackground", new ColorUIResource(TINT));
        UIManager.put("List.selectionForeground", ink);
        UIManager.put("ComboBox.selectionBackground", new ColorUIResource(TINT));
        UIManager.put("ComboBox.selectionForeground", ink);
        UIManager.put("ScrollPane.background", paper);
        UIManager.put("Viewport.background", paper);
        UIManager.put("ToolTip.background", new ColorUIResource(NAVY));
        UIManager.put("ToolTip.foreground", new ColorUIResource(WHITE));
        UIManager.put("ToolTip.border", BorderFactory.createEmptyBorder(5, 8, 5, 8));
        UIManager.put("Button.focus", new ColorUIResource(new Color(0, 0, 0, 0)));
        UIManager.put("Button.disabledText", new ColorUIResource(MUTED));
        UIManager.put("Button.select", new ColorUIResource(HOVER_FILL));
        UIManager.put("PopupMenu.border", BorderFactory.createLineBorder(LINE));
        UIManager.put("FileChooser.listViewBackground", new ColorUIResource(WHITE));
    }

    private static String pickFamily(String... families) {
        final Set<String> installed = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        String chosen = families[families.length - 1];
        for (String family : families) {
            if (installed.contains(family)) {
                chosen = family;
                break;
            }
        }
        return chosen;
    }
}
