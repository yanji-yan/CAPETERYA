import java.awt.Color;
import java.awt.Cursor;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;

// Rounded button that we draw ourselves
class FlatButton extends JButton {
    private Color color;
    private boolean mouseIsOver = false;

    public FlatButton(String text, Color color) {
        super(text);
        this.color = color;

        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);

        setForeground(Color.WHITE);
        setFont(Theme.bold(13));
        setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        // ANONYMOUS INNER CLASS: a mouse listener with no name, used only here. It remembers when the mouse is over the button so we can draw it darker
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                mouseIsOver = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                mouseIsOver = false;
                repaint();
            }
        });
    }

    public void setBase(Color newColor) {
        color = newColor;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Gray = disabled, darkest = pressed, dark = mouse over
        Color fill;
        if (!isEnabled()) {
            fill = new Color(195, 197, 202);
        } else if (getModel().isPressed()) {
            fill = color.darker().darker();
        } else if (mouseIsOver) {
            fill = color.darker();
        } else {
            fill = color;
        }

        g2.setColor(fill);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);

        g2.setFont(getFont());
        FontMetrics metrics = g2.getFontMetrics();
        int textX = (getWidth() - metrics.stringWidth(getText())) / 2;
        int textY = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();

        if (isEnabled()) {
            g2.setColor(getForeground());
        } else {
            g2.setColor(new Color(250, 250, 250));
        }
        g2.drawString(getText(), textX, textY);

        g2.dispose();
    }
}

