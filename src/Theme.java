import java.awt.Color;
import java.awt.Font;

// Colors, fonts and helpers used by every page (all static)
class Theme {
    public static final Color DARK_GREEN = new Color(24, 68, 45);
    public static final Color SLATE      = new Color(86, 112, 94);
    public static final Color GOLD       = new Color(202, 151, 47);
    public static final Color GREEN      = new Color(39, 126, 68);
    public static final Color BLUE       = new Color(57, 119, 173);
    public static final Color RED        = new Color(185, 66, 61);
    public static final Color GRAY       = new Color(112, 130, 116);
    public static final Color BORDER     = new Color(211, 224, 213);

    public static final Color PAGE_BACKGROUND = new Color(241, 247, 241);

    public static final Color TEXT         = Color.DARK_GRAY;
    public static final Color GOOD_TEXT    = GREEN.darker();
    public static final Color WARNING_TEXT = new Color(180, 100, 24);
    public static final Color ERROR_TEXT   = RED;
    public static final Color PRICE_TEXT   = GOLD.darker();

    public static Font bold(int size) {
        return new Font("Arial", Font.BOLD, size);
    }

    public static Font plain(int size) {
        return new Font("Arial", Font.PLAIN, size);
    }

    // 1234.5 -> "₱1,234.50"
    public static String peso(double value) {
        return String.format("₱%,.2f", value);
    }

    // "₱1,234.50" -> 1234.5
    // EXCEPTION HANDLING: throws NumberFormatException when the text is not a real number (also for "NaN" and "Infinity")
    // (this includes "NaN" and "Infinity", which Double.parseDouble would accept)
    public static double parseMoney(String text) {
        String cleaned = text.replace("₱", "").replace(",", "").trim();
        double value = Double.parseDouble(cleaned);

        if (Double.isNaN(value) || Double.isInfinite(value)) {
            throw new NumberFormatException("Not a real amount: " + cleaned);
        }
        return value;
    }

    // Escapes < > & so a customer's name cannot break an HTML label
    public static String html(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}

