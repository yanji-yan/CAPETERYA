import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

// Customer page: pick food, build the cart, join the queue
public class OrderPage extends JPanel {
    private static final String ALL = "All";

    private final MenuManager menu;
    private final QueueManager queue;

    // The cart is an Order that has not joined the queue yet
    private Order cart = new Order();
    private String category = ALL;

    private final JTextField searchField = new JTextField(14);
    private final JPanel menuGrid = new JPanel(new GridLayout(0, 3, 15, 15));
    private final JPanel cartRows = new JPanel(new GridLayout(0, 1, 0, 6));
    private final JLabel totalLabel = new JLabel("TOTAL: ₱0.00");
    private final JLabel queueInfo = new JLabel();
    private final ArrayList<FlatButton> categoryButtons = new ArrayList<>();
    private JScrollPane menuScroll;

    public OrderPage(MenuManager menu, QueueManager queue) {
        this.menu = menu;
        this.queue = queue;

        setLayout(new BorderLayout(15, 15));
        setBorder(new EmptyBorder(15, 0, 0, 0));
        setBackground(Theme.PAGE_BACKGROUND);

        add(buildFilterBar(), BorderLayout.NORTH);
        add(buildMenuArea(), BorderLayout.CENTER);
        add(buildCartPanel(), BorderLayout.EAST);

        // LAMBDA: this::rebuildMenu is a method reference, a short lambda that means "call rebuildMenu()". It runs every time the menu changes
        menu.addListener(this::rebuildMenu);
        queue.addListener(this::refreshQueueInfo);

        rebuildMenu();
        refreshCart();
        refreshQueueInfo();
    }

    private JPanel buildFilterBar() {
        JPanel bar = new JPanel(new BorderLayout(10, 0));
        bar.setOpaque(false);

        JPanel categoryPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        categoryPanel.setOpaque(false);

        addCategoryButton(categoryPanel, ALL);
        for (String name : MenuManager.CATEGORIES) {
            addCategoryButton(categoryPanel, name);
        }

        JLabel searchLabel = new JLabel("Search:");
        searchLabel.setFont(Theme.bold(13));
        searchField.setFont(Theme.plain(14));

        // ANONYMOUS INNER CLASS: a listener with no name, used only once. It filters the menu again every time the customer types or deletes a letter
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                rebuildMenu();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                rebuildMenu();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                rebuildMenu();
            }
        });

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        searchPanel.setOpaque(false);
        searchPanel.add(searchLabel);
        searchPanel.add(searchField);

        bar.add(categoryPanel, BorderLayout.WEST);
        bar.add(searchPanel, BorderLayout.EAST);

        highlightCategoryButtons();
        return bar;
    }

    private void addCategoryButton(JPanel panel, String name) {
        FlatButton button = new FlatButton(name, Theme.GRAY);
        button.setBorder(BorderFactory.createEmptyBorder(7, 16, 7, 16));

        button.addActionListener(e -> {
            category = name;
            highlightCategoryButtons();
            rebuildMenu();
        });

        categoryButtons.add(button);
        panel.add(button);
    }

    private void highlightCategoryButtons() {
        for (FlatButton button : categoryButtons) {
            if (button.getText().equals(category)) {
                button.setBase(Theme.GREEN);
            } else {
                button.setBase(Theme.GRAY);
            }
        }
    }

    private JComponent buildMenuArea() {
        menuGrid.setOpaque(false);
        menuGrid.setBorder(new EmptyBorder(4, 4, 10, 10));

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(menuGrid, BorderLayout.NORTH);

        menuScroll = new JScrollPane(wrapper);
        menuScroll.setBorder(null);
        menuScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        menuScroll.getVerticalScrollBar().setUnitIncrement(18);
        menuScroll.getViewport().setBackground(Theme.PAGE_BACKGROUND);
        return menuScroll;
    }

    private void rebuildMenu() {
        menuGrid.removeAll();
        String searchText = searchField.getText().trim().toLowerCase();

        int shown = 0;

        for (FoodItem food : menu.getFoods()) {
            if (matchesFilter(food, searchText)) {
                menuGrid.add(createFoodCard(food));
                shown++;
            }
        }

        if (shown == 0) {
            JLabel message = new JLabel("No food found.", SwingConstants.CENTER);
            message.setFont(Theme.plain(16));
            menuGrid.add(message);
        }

        while (shown > 0 && shown < 3) {
            JPanel empty = new JPanel();
            empty.setOpaque(false);
            menuGrid.add(empty);
            shown++;
        }

        menuGrid.revalidate();
        menuGrid.repaint();
    }

    private boolean matchesFilter(FoodItem food, String searchText) {
        boolean categoryOk = category.equals(ALL) || category.equals(food.getCategory());
        boolean nameOk = searchText.isEmpty() || food.getName().toLowerCase().contains(searchText);
        return categoryOk && nameOk;
    }

    private JPanel createFoodCard(FoodItem food) {
        JPanel card = new JPanel(new BorderLayout(5, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                new EmptyBorder(10, 10, 10, 10)));

        PhotoPanel photo = new PhotoPanel(food);

        JLabel nameLabel = new JLabel(food.getName(), SwingConstants.CENTER);
        nameLabel.setFont(Theme.bold(16));

        JLabel priceLabel = new JLabel(Theme.peso(food.getPrice()), SwingConstants.CENTER);
        priceLabel.setFont(Theme.bold(14));
        priceLabel.setForeground(Theme.PRICE_TEXT);

        String buttonText = food.isAvailable() ? "ADD TO ORDER" : "SOLD OUT";
        FlatButton addButton = new FlatButton(buttonText, Theme.GOLD);
        addButton.setEnabled(food.isAvailable());
        addButton.addActionListener(e -> {
            cart.addItem(food);
            refreshCart();
        });

        JPanel info = new JPanel(new GridLayout(3, 1, 5, 5));
        info.setOpaque(false);
        info.add(nameLabel);
        info.add(priceLabel);
        info.add(addButton);

        card.add(photo, BorderLayout.NORTH);
        card.add(info, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildCartPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setPreferredSize(new Dimension(310, 0));
        panel.setBackground(Color.WHITE);
        panel.setBorder(new EmptyBorder(15, 15, 15, 15));

        JLabel title = new JLabel("YOUR ORDER");
        title.setFont(Theme.bold(21));

        cartRows.setOpaque(false);
        JPanel rowsWrapper = new JPanel(new BorderLayout());
        rowsWrapper.setBackground(Color.WHITE);
        rowsWrapper.add(cartRows, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(rowsWrapper);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        scroll.getVerticalScrollBar().setUnitIncrement(14);

        totalLabel.setFont(Theme.bold(18));

        FlatButton clearButton = new FlatButton("CLEAR ORDER", Theme.GRAY);
        clearButton.addActionListener(e -> {
            cart = new Order();
            refreshCart();
        });

        FlatButton joinButton = new FlatButton("JOIN THE QUEUE", Theme.GREEN);
        joinButton.setFont(Theme.bold(16));
        // LAMBDA: e -> placeOrder() means "when the button is clicked, join the queue"
        joinButton.addActionListener(e -> placeOrder());

        queueInfo.setFont(Theme.bold(13));
        queueInfo.setForeground(Theme.SLATE);

        JLabel note = new JLabel("<html>Pay at the counter when your number is ready. No need to line up!</html>");
        note.setFont(Theme.plain(12));
        note.setForeground(Theme.GRAY);

        JPanel buttonsPanel = new JPanel(new GridLayout(0, 1, 8, 8));
        buttonsPanel.setOpaque(false);
        buttonsPanel.add(totalLabel);
        buttonsPanel.add(clearButton);
        buttonsPanel.add(joinButton);

        JPanel infoPanel = new JPanel(new GridLayout(0, 1, 2, 2));
        infoPanel.setOpaque(false);
        infoPanel.add(queueInfo);
        infoPanel.add(note);

        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.setOpaque(false);
        bottom.add(buttonsPanel, BorderLayout.NORTH);
        bottom.add(infoPanel, BorderLayout.CENTER);

        panel.add(title, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private void refreshCart() {
        cartRows.removeAll();

        if (cart.isEmpty()) {
            JLabel emptyMessage = new JLabel(
                    "<html><center>Your order is empty.<br>Tap ADD TO ORDER on a food.</center></html>",
                    SwingConstants.CENTER);
            emptyMessage.setFont(Theme.plain(13));
            emptyMessage.setForeground(Theme.GRAY);
            emptyMessage.setBorder(new EmptyBorder(30, 5, 30, 5));
            cartRows.add(emptyMessage);
        } else {
            ArrayList<OrderLine> lines = cart.getLines();
            for (int i = 0; i < lines.size(); i++) {
                cartRows.add(createCartRow(i, lines.get(i)));
            }
        }

        totalLabel.setText("TOTAL: " + Theme.peso(cart.getTotal()));

        cartRows.revalidate();
        cartRows.repaint();
    }

    private JPanel createCartRow(int index, OrderLine line) {
        JPanel row = new JPanel(new BorderLayout(6, 0));
        row.setBackground(new Color(250, 247, 244));
        row.setBorder(new EmptyBorder(6, 8, 6, 6));

        JLabel nameLabel = new JLabel("<html><b>" + Theme.html(line.getName()) + "</b><br>"
                + Theme.peso(line.getSubtotal()) + "</html>");
        nameLabel.setFont(Theme.plain(13));

        FlatButton minusButton = createSmallButton("-");
        FlatButton plusButton = createSmallButton("+");
        minusButton.addActionListener(e -> {
            cart.changeQty(index, -1);
            refreshCart();
        });
        plusButton.addActionListener(e -> {
            cart.changeQty(index, +1);
            refreshCart();
        });

        JLabel qtyLabel = new JLabel(String.valueOf(line.getQty()), SwingConstants.CENTER);
        qtyLabel.setFont(Theme.bold(14));
        qtyLabel.setPreferredSize(new Dimension(26, 26));

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 3, 0));
        controls.setOpaque(false);
        controls.add(minusButton);
        controls.add(qtyLabel);
        controls.add(plusButton);

        row.add(nameLabel, BorderLayout.CENTER);
        row.add(controls, BorderLayout.EAST);
        return row;
    }

    private FlatButton createSmallButton(String text) {
        FlatButton button = new FlatButton(text, Theme.SLATE);
        button.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        button.setPreferredSize(new Dimension(28, 28));
        return button;
    }

    private void refreshQueueInfo() {
        int waiting = queue.getWaiting().size();

        if (waiting == 0) {
            queueInfo.setText("No one is waiting right now.");
        } else {
            queueInfo.setText("Orders waiting now: " + waiting);
        }
    }

    private void placeOrder() {
        if (cart.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Your order is empty!");
            return;
        }

        String name;
        while (true) {
            name = JOptionPane.showInputDialog(this,
                    "Enter your name for the queue:", "Join the Queue", JOptionPane.QUESTION_MESSAGE);
            if (name == null) {
                return;
            }

            name = Order.clean(name).trim();
            if (name.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter your name so we can call you.");
            } else if (!isValidName(name)) {
                JOptionPane.showMessageDialog(this,
                        "Please use letters only (spaces, . ' - are okay), up to 30 characters.");
            } else {
                break;
            }
        }

        Order ticket = queue.place(cart, name);
        cart = new Order();
        refreshCart();

        showTicket(ticket);
    }

    // REGEX: \p{L} = any letter (also accepts ñ, é...). The name must start with a letter, then can have
    // letters, spaces, dots, apostrophes or hyphens. {0,29} keeps the whole name at 30 characters or less
    private boolean isValidName(String name) {
        return name.matches("\\p{L}[\\p{L} .'-]{0,29}");
    }

    private void showTicket(Order order) {
        String aheadText = queue.getAheadText(order);

        JLabel topLabel = centeredLabel("YOUR QUEUE NUMBER", Theme.bold(14), Theme.GRAY);
        JLabel numberLabel = centeredLabel(order.getQueueLabel(), Theme.bold(60), Theme.GOLD);
        JLabel nameLabel = centeredLabel(Theme.html(order.getCustomerName()), Theme.bold(18), Color.DARK_GRAY);
        JLabel aheadLabel = centeredLabel(aheadText, Theme.bold(15), Theme.SLATE);
        JLabel itemsLabel = centeredLabel(
                "<html><center>" + Theme.html(order.getItemsSummary()) + "</center></html>",
                Theme.plain(13), Color.DARK_GRAY);
        JLabel payLabel = centeredLabel("Total to pay: " + Theme.peso(order.getTotal()),
                Theme.bold(16), Color.DARK_GRAY);
        JLabel hintLabel = centeredLabel(
                "<html><center>Please pay at the counter. Watch the WAITING LIST<br>"
                        + "screen. We will call your number when it is ready.</center></html>",
                Theme.plain(12), Theme.GRAY);

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.add(topLabel);
        panel.add(numberLabel);
        panel.add(nameLabel);
        panel.add(Box.createVerticalStrut(8));
        panel.add(aheadLabel);
        panel.add(Box.createVerticalStrut(10));
        panel.add(itemsLabel);
        panel.add(Box.createVerticalStrut(6));
        panel.add(payLabel);
        panel.add(Box.createVerticalStrut(10));
        panel.add(hintLabel);

        JOptionPane.showMessageDialog(this, panel, "Your Queue Ticket", JOptionPane.PLAIN_MESSAGE);
    }

    private JLabel centeredLabel(String text, Font font, Color color) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setFont(font);
        label.setForeground(color);
        label.setAlignmentX(Component.CENTER_ALIGNMENT);
        return label;
    }

    // MEMBER INNER CLASS: a class written inside OrderPage (but outside any method). PhotoPanel draws one food's photo
    private class PhotoPanel extends JPanel {
        private final BufferedImage image;
        private final String firstLetter;
        private final Color tint;

        PhotoPanel(FoodItem food) {
            setPreferredSize(new Dimension(190, 125));
            image = Images.get(food);

            String name = food.getName().trim();
            if (name.isEmpty()) {
                firstLetter = "?";
            } else {
                firstLetter = name.substring(0, 1).toUpperCase();
            }

            String foodCategory = food.getCategory();
            if (foodCategory == null) {
                foodCategory = "";
            }
            switch (foodCategory) {
                case "Meals":    tint = new Color(240, 160, 100); break;
                case "Snacks":   tint = new Color(235, 195, 80);  break;
                case "Drinks":   tint = new Color(100, 170, 230); break;
                case "Desserts": tint = new Color(230, 135, 170); break;
                default:         tint = new Color(160, 165, 175);
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            int width = getWidth();
            int height = getHeight();

            if (image != null) {
                drawPhoto(g2, width, height);
            } else {
                drawPlaceholder(g2, width, height);
            }

            g2.dispose();
        }

        private void drawPhoto(Graphics2D g2, int width, int height) {
            double scale = Math.max((double) width / image.getWidth(),
                                    (double) height / image.getHeight());
            int drawWidth = (int) Math.ceil(image.getWidth() * scale);
            int drawHeight = (int) Math.ceil(image.getHeight() * scale);

            g2.setClip(0, 0, width, height);
            g2.drawImage(image, (width - drawWidth) / 2, (height - drawHeight) / 2,
                    drawWidth, drawHeight, null);
        }

        // No photo: colored box with the food's first letter
        private void drawPlaceholder(Graphics2D g2, int width, int height) {
            g2.setPaint(new GradientPaint(0, 0, tint, width, height, tint.darker()));
            g2.fillRect(0, 0, width, height);

            g2.setFont(Theme.bold(54));
            g2.setColor(new Color(255, 255, 255, 190));
            FontMetrics metrics = g2.getFontMetrics();
            int x = (width - metrics.stringWidth(firstLetter)) / 2;
            int y = (height - metrics.getHeight()) / 2 + metrics.getAscent();
            g2.drawString(firstLetter, x, y);
        }
    }
}
