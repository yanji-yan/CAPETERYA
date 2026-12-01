import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

// The main window: shows one page at a time and shares the two managers
public class Main extends JFrame {
    // Staff PIN
    private static final String STAFF_PIN = "1234";

    private static final String ORDER = "ORDER";
    private static final String BOARD = "BOARD";
    private static final String STAFF = "STAFF";

    // SHARED MANAGERS: the menu and the queue are created only once and given to every page, so a change on one page shows on all pages
    private final MenuManager menu = new MenuManager();
    private final QueueManager queue = new QueueManager();

    // CardLayout shows one page (card) at a time
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JPanel mainPanel = new JPanel(new BorderLayout());

    private OrderPage orderPage;
    private BoardPage boardPage;
    private StaffPage staffPage;

    private FlatButton orderButton;
    private FlatButton boardButton;
    private FlatButton staffButton;

    private boolean staffUnlocked = false;

    public Main() {
        setTitle("CAPETERYA | Canteen Ordering & Queue System");
        setSize(1180, 780);
        setMinimumSize(new Dimension(1000, 680));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        mainPanel.setBackground(Theme.PAGE_BACKGROUND);
        mainPanel.setBorder(new EmptyBorder(15, 15, 15, 15));
        setContentPane(mainPanel);

        mainPanel.add(buildHeader(), BorderLayout.NORTH);

        orderPage = new OrderPage(menu, queue);
        boardPage = new BoardPage(queue);
        staffPage = new StaffPage(menu, queue, this::lockStaff);

        content.setOpaque(false);
        content.add(orderPage, ORDER);
        content.add(boardPage, BOARD);
        content.add(staffPage, STAFF);
        mainPanel.add(content, BorderLayout.CENTER);

        showPage(ORDER);
        setVisible(true);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.DARK_GREEN);
        header.setBorder(new EmptyBorder(14, 20, 14, 20));

        JLabel title = new JLabel("CAPETERYA");
        title.setFont(Theme.bold(28));
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("Canteen Ordering  |  Skip the line, we'll call your number!");
        subtitle.setForeground(new Color(229, 207, 143));

        JPanel heading = new JPanel(new GridLayout(2, 1));
        heading.setOpaque(false);
        heading.add(title);
        heading.add(subtitle);

        orderButton = new FlatButton("ORDER FOOD", Theme.SLATE);
        boardButton = new FlatButton("WAITING LIST", Theme.SLATE);
        staffButton = new FlatButton("STAFF", Theme.SLATE);

        // LAMBDA: e -> showPage(ORDER) means "when the button is clicked, show the Order page"
        orderButton.addActionListener(e -> showPage(ORDER));
        boardButton.addActionListener(e -> showPage(BOARD));
        staffButton.addActionListener(e -> showPage(STAFF));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        buttons.setOpaque(false);
        buttons.add(orderButton);
        buttons.add(boardButton);
        buttons.add(staffButton);

        header.add(heading, BorderLayout.WEST);
        header.add(buttons, BorderLayout.EAST);
        return header;
    }

    private void showPage(String page) {
        boolean needsPin = page.equals(STAFF) && !staffUnlocked;
        if (needsPin && !askPin()) {
            return;
        }

        cards.show(content, page);

        orderButton.setBase(page.equals(ORDER) ? Theme.GREEN : Theme.SLATE);
        boardButton.setBase(page.equals(BOARD) ? Theme.GREEN : Theme.SLATE);
        staffButton.setBase(page.equals(STAFF) ? Theme.GREEN : Theme.SLATE);
    }

    private boolean askPin() {
        JPasswordField pinField = new JPasswordField(10);

        pinField.addHierarchyListener(e -> {
            if (pinField.isShowing()) {
                SwingUtilities.invokeLater(pinField::requestFocusInWindow);
            }
        });

        int answer = JOptionPane.showConfirmDialog(this,
                new Object[]{"Enter the staff PIN:", pinField},
                "Staff Login", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (answer != JOptionPane.OK_OPTION) {
            return false;
        }

        String typedPin = new String(pinField.getPassword());
        if (typedPin.equals(STAFF_PIN)) {
            staffUnlocked = true;
            return true;
        }

        JOptionPane.showMessageDialog(this, "Wrong PIN.", "Staff Login", JOptionPane.ERROR_MESSAGE);
        return false;
    }

    private void lockStaff() {
        staffUnlocked = false;
        showPage(ORDER);
    }

    public static void main(String[] args) {
        // Swing windows must be created on the Swing thread
        SwingUtilities.invokeLater(() -> new Main());
    }
}

