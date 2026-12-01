import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

// Waiting list: READY column (green) and WAITING column
public class BoardPage extends JPanel {
    private final QueueManager queue;

    private final JPanel readyGrid = new JPanel(new GridLayout(0, 2, 10, 10));
    private final JPanel waitingGrid = new JPanel(new GridLayout(0, 2, 10, 10));

    private final JLabel statsLabel = new JLabel();
    private final JTextField numberField = new JTextField(5);
    private JScrollPane readyScroll;
    private JScrollPane waitingScroll;

    public BoardPage(QueueManager queue) {
        this.queue = queue;

        setLayout(new BorderLayout(15, 15));
        setBorder(new EmptyBorder(15, 0, 0, 0));
        setBackground(Theme.PAGE_BACKGROUND);

        add(buildTopBar(), BorderLayout.NORTH);

        readyScroll = new JScrollPane();
        waitingScroll = new JScrollPane();

        JPanel columns = new JPanel(new GridLayout(1, 2, 15, 0));
        columns.setOpaque(false);
        columns.add(buildColumn("READY FOR PICKUP", Theme.GREEN, readyGrid, readyScroll));
        columns.add(buildColumn("WAITING", Theme.GOLD, waitingGrid, waitingScroll));
        add(columns, BorderLayout.CENTER);

        // LAMBDA: this::refresh is a short way to say "call refresh()". The queue calls it every time it changes, so this page redraws by itself
        queue.addListener(this::refresh);
        refresh();
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout(10, 0));
        bar.setOpaque(false);

        statsLabel.setFont(Theme.bold(18));
        statsLabel.setForeground(Theme.DARK_GREEN);

        JLabel lookupLabel = new JLabel("My queue number:");
        lookupLabel.setFont(Theme.bold(13));
        numberField.setFont(Theme.plain(15));

        FlatButton checkButton = new FlatButton("CHECK STATUS", Theme.BLUE);
        // LAMBDA: e -> checkStatus() means "when the button is clicked, run checkStatus()"
        checkButton.addActionListener(e -> checkStatus());
        numberField.addActionListener(e -> checkStatus());

        JPanel lookup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        lookup.setOpaque(false);
        lookup.add(lookupLabel);
        lookup.add(numberField);
        lookup.add(checkButton);

        bar.add(statsLabel, BorderLayout.WEST);
        bar.add(lookup, BorderLayout.EAST);
        return bar;
    }

    private JPanel buildColumn(String title, Color color, JPanel grid, JScrollPane scroll) {
        JPanel column = new JPanel(new BorderLayout());
        column.setBackground(Color.WHITE);
        column.setBorder(BorderFactory.createLineBorder(Theme.BORDER));

        JLabel header = new JLabel(title, SwingConstants.CENTER);
        header.setOpaque(true);
        header.setBackground(color);
        header.setForeground(Color.WHITE);
        header.setFont(Theme.bold(20));
        header.setBorder(new EmptyBorder(12, 10, 12, 10));

        grid.setOpaque(false);
        grid.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(grid, BorderLayout.NORTH);

        scroll.setViewportView(wrapper);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.getViewport().setBackground(Color.WHITE);

        column.add(header, BorderLayout.NORTH);
        column.add(scroll, BorderLayout.CENTER);
        return column;
    }

    private void refresh() {
        ArrayList<Order> readyOrders = queue.getReady();
        ArrayList<Order> waitingOrders = queue.getWaiting();

        statsLabel.setText("Ready: " + readyOrders.size() + "     Waiting: " + waitingOrders.size());

        readyGrid.removeAll();
        for (Order order : readyOrders) {
            String note;
            if (order.isPaid()) {
                note = "Paid - please pick up";
            } else {
                note = "Pay at the counter";
            }
            readyGrid.add(createBadge(order, Theme.GREEN, note));
        }
        fillEmptySpace(readyGrid, readyOrders.size(), "No orders ready yet");

        waitingGrid.removeAll();
        for (int i = 0; i < waitingOrders.size(); i++) {
            Order order = waitingOrders.get(i);

            String note;
            if (i == 0) {
                note = "Next up";
            } else {
                note = i + " ahead";
            }
            waitingGrid.add(createBadge(order, Theme.GOLD, note));
        }
        fillEmptySpace(waitingGrid, waitingOrders.size(), "No one is waiting");

        readyGrid.revalidate();
        readyGrid.repaint();
        waitingGrid.revalidate();
        waitingGrid.repaint();
    }

    // Keeps the 2-column grid looking normal when it has 0 or 1 badge
    private void fillEmptySpace(JPanel grid, int count, String message) {
        if (count == 0) {
            JLabel messageLabel = new JLabel(message, SwingConstants.CENTER);
            messageLabel.setFont(Theme.plain(15));
            messageLabel.setForeground(Theme.GRAY);
            grid.add(messageLabel);
            grid.add(new JLabel());
        } else if (count == 1) {
            grid.add(new JLabel());
        }
    }

    private JPanel createBadge(Order order, Color color, String note) {
        JPanel badge = new JPanel(new GridLayout(3, 1, 0, 2));
        badge.setBackground(new Color(252, 250, 247));
        badge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 6, 0, 0, color),
                new EmptyBorder(8, 12, 8, 8)));

        JLabel numberLabel = new JLabel(order.getQueueLabel());
        numberLabel.setFont(Theme.bold(30));
        numberLabel.setForeground(color.darker());

        JLabel nameLabel = new JLabel(order.getCustomerName());
        nameLabel.setFont(Theme.bold(14));

        JLabel noteLabel = new JLabel(note);
        noteLabel.setFont(Theme.plain(12));
        noteLabel.setForeground(Theme.GRAY);

        badge.add(numberLabel);
        badge.add(nameLabel);
        badge.add(noteLabel);
        return badge;
    }

    private void checkStatus() {
        String text = numberField.getText().replace("#", "").trim();

        int number;
        try {
            number = Integer.parseInt(text);
        } catch (NumberFormatException e) {  // EXCEPTION HANDLING: the customer typed letters, not a number. We catch the error and show a message instead of crashing
            JOptionPane.showMessageDialog(this, "Please type your queue number, for example 5.");
            return;
        }

        JOptionPane.showMessageDialog(this, getStatusMessage(number),
                "Order Status", JOptionPane.INFORMATION_MESSAGE);
    }

    private String getStatusMessage(int number) {
        String label = Order.queueLabel(number);
        Order order = queue.findActive(number);

        if (order != null && order.getStatus() == OrderStatus.READY) {
            if (order.isPaid()) {
                return "Order " + label + " is READY!\nPlease go to the counter to pick it up.";
            }
            return "Order " + label + " is READY!\nPlease go to the counter to pay and pick it up.";
        }

        if (order != null) {
            return "Order " + label + " is still being prepared.\n" + queue.getAheadText(order);
        }

        Order finishedOrder = queue.findFinished(number);
        if (finishedOrder == null) {
            return "Order " + label + " was not found. Please check the number or ask the staff.";
        }
        if (finishedOrder.getStatus() == OrderStatus.COMPLETED) {
            return "Order " + label + " was already picked up.";
        }
        return "Order " + label + " was cancelled. Please ask the staff.";
    }
}

