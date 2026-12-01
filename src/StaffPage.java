import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

// PIN-locked page with two tabs: ORDERS and MENU MANAGER
public class StaffPage extends JPanel {
    private final MenuManager menu;
    private final QueueManager queue;

    // rows.get(i) is the order shown in table row i
    private final ArrayList<Order> rows = new ArrayList<>();

    // ANONYMOUS INNER CLASS: a table model with no name, used only here. It makes the cells read-only so staff can't type inside the table
    private final DefaultTableModel orderModel = new DefaultTableModel(
            new String[]{"Queue #", "Customer", "Items", "Total", "Payment", "Status", "Placed"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable orderTable = new JTable(orderModel);
    private final JTextArea detailsBox = new JTextArea();
    private final JLabel summaryLabel = new JLabel();

    // ANONYMOUS INNER CLASS: same idea, a table model with no name that makes the menu table read-only
    private final DefaultTableModel menuModel = new DefaultTableModel(
            new String[]{"Food", "Category", "Price", "Status", "Photo"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable menuTable = new JTable(menuModel);

    public StaffPage(MenuManager menu, QueueManager queue, Runnable onLock) {
        this.menu = menu;
        this.queue = queue;

        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(15, 0, 0, 0));
        setBackground(Theme.PAGE_BACKGROUND);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.bold(14));
        tabs.addTab("ORDERS", buildOrdersTab());
        tabs.addTab("MENU MANAGER", buildMenuTab());

        FlatButton lockButton = new FlatButton("LOCK STAFF PAGE", Theme.SLATE);
        lockButton.addActionListener(e -> onLock.run());

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(lockButton, BorderLayout.EAST);

        add(top, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);

        queue.addListener(this::refreshOrders);
        menu.addListener(this::refreshMenu);
        refreshOrders();
        refreshMenu();
    }

    private JPanel buildOrdersTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));
        panel.setBackground(Color.WHITE);

        summaryLabel.setFont(Theme.bold(15));
        summaryLabel.setForeground(Theme.DARK_GREEN);

        FlatButton paidButton = new FlatButton("MARK PAID", Theme.GREEN);
        FlatButton readyButton = new FlatButton("MARK READY", Theme.BLUE);
        FlatButton doneButton = new FlatButton("PICKED UP / DONE", Theme.DARK_GREEN);
        FlatButton cancelButton = new FlatButton("CANCEL ORDER", Theme.RED);
        FlatButton receiptButton = new FlatButton("SAVE RECEIPT", Theme.GRAY);

        // LAMBDA: e -> markPaid() means "when the button is clicked, run markPaid()". The other buttons work the same way
        paidButton.addActionListener(e -> markPaid());
        readyButton.addActionListener(e -> markReady());
        doneButton.addActionListener(e -> markDone());
        cancelButton.addActionListener(e -> cancelOrder());
        receiptButton.addActionListener(e -> saveReceipt());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(paidButton);
        buttons.add(readyButton);
        buttons.add(doneButton);
        buttons.add(cancelButton);
        buttons.add(receiptButton);

        JPanel north = new JPanel(new GridLayout(0, 1, 0, 10));
        north.setOpaque(false);
        north.add(summaryLabel);
        north.add(buttons);

        styleTable(orderTable);
        orderTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        orderTable.setDefaultRenderer(Object.class, new OrderCellRenderer());

        int[] columnWidths = {70, 130, 330, 90, 90, 130, 70};
        for (int i = 0; i < columnWidths.length; i++) {
            orderTable.getColumnModel().getColumn(i).setPreferredWidth(columnWidths[i]);
        }

        orderTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showDetails();
            }
        });

        detailsBox.setEditable(false);
        detailsBox.setFont(new Font("Monospaced", Font.PLAIN, 13));
        detailsBox.setBorder(new EmptyBorder(8, 10, 8, 10));
        detailsBox.setBackground(new Color(250, 247, 244));

        JScrollPane detailsScroll = new JScrollPane(detailsBox);
        detailsScroll.setPreferredSize(new Dimension(0, 130));
        detailsScroll.setBorder(BorderFactory.createTitledBorder("Selected order"));

        panel.add(north, BorderLayout.NORTH);
        panel.add(new JScrollPane(orderTable), BorderLayout.CENTER);
        panel.add(detailsScroll, BorderLayout.SOUTH);
        return panel;
    }

    private void styleTable(JTable table) {
        table.setRowHeight(32);
        table.setFont(Theme.plain(14));
        table.getTableHeader().setFont(Theme.bold(13));
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);
    }

    private void refreshOrders() {
        int selectedNumber = -1;
        int selectedRow = orderTable.getSelectedRow();
        if (selectedRow >= 0 && selectedRow < rows.size()) {
            selectedNumber = rows.get(selectedRow).getQueueNumber();
        }

        rows.clear();
        orderModel.setRowCount(0);

        SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm");
        for (Order order : queue.getActive()) {
            rows.add(order);

            String paymentText;
            if (order.isPaid()) {
                paymentText = "PAID";
            } else {
                paymentText = "UNPAID";
            }

            orderModel.addRow(new Object[]{
                    order.getQueueLabel(),
                    order.getCustomerName(),
                    order.getItemsSummary(),
                    Theme.peso(order.getTotal()),
                    paymentText,
                    order.getStatus().getLabel(),
                    timeFormat.format(new Date(order.getCreatedAt()))
            });
        }

        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).getQueueNumber() == selectedNumber) {
                orderTable.setRowSelectionInterval(i, i);
                break;
            }
        }

        summaryLabel.setText(String.format(
                "WAITING %d    READY %d    UNPAID %d      |      Today: %d picked up, %s sales",
                queue.getWaiting().size(), queue.getReady().size(), queue.countUnpaid(),
                queue.getServedToday(), Theme.peso(queue.getSalesToday())));

        showDetails();
    }

    private void showDetails() {
        Order order = getSelectedOrder(false);
        if (order == null) {
            detailsBox.setText("Select an order above to see its details.");
            return;
        }

        StringBuilder text = new StringBuilder();
        text.append(order.getQueueLabel()).append("  ").append(order.getCustomerName()).append("\n");
        for (OrderLine line : order.getLines()) {
            text.append(String.format("  %dx %-26s %s%n",
                    line.getQty(), line.getName(), Theme.peso(line.getSubtotal())));
        }
        text.append("  TOTAL: ").append(Theme.peso(order.getTotal()));

        detailsBox.setText(text.toString());
        detailsBox.setCaretPosition(0);
    }

    private Order getSelectedOrder(boolean showWarning) {
        int row = orderTable.getSelectedRow();

        if (row < 0 || row >= rows.size()) {
            if (showWarning) {
                JOptionPane.showMessageDialog(this, "Please select an order first.");
            }
            return null;
        }
        return rows.get(row);
    }

    // ABSTRACTION: staff press one button (MARK PAID). The steps are hidden inside: ask for cash, check it, save the payment, write the receipt
    private void markPaid() {
        Order order = getSelectedOrder(true);
        if (order == null) {
            return;
        }
        if (order.isPaid()) {
            JOptionPane.showMessageDialog(this, order.getQueueLabel() + " is already paid.");
            return;
        }

        double total = order.getTotal();
        Object input = JOptionPane.showInputDialog(this,
                "Order " + order.getQueueLabel() + " - " + order.getCustomerName()
                        + "\nTotal: " + Theme.peso(total) + "\n\nCash received:",
                "Confirm Payment", JOptionPane.QUESTION_MESSAGE, null, null,
                String.format("%.2f", total));
        if (input == null) {
            return;
        }

        try {
            double cash = readMoney(input.toString());

            // INTERFACE: the variable's type is PaymentMethod (the interface), not CashPayment. This page only needs to ask: is it enough? how much change?
            PaymentMethod payment = new CashPayment(cash);
            if (!payment.isEnough(total)) {
                JOptionPane.showMessageDialog(this, "Insufficient cash!");
                return;
            }

            queue.markPaid(order, cash);
            boolean savedToHistory = Receipt.appendToHistory(order);

            String message = Receipt.build(order)
                    + "\n\nChange to give: " + Theme.peso(payment.getChange(total));
            if (savedToHistory) {
                message += "\n\nAdded to receipts.txt.\nSave a separate copy too?";
            } else {
                message += "\n\nCould not add this receipt to receipts.txt.\nSave a separate copy?";
            }

            int answer = JOptionPane.showConfirmDialog(this, message,
                    "Payment Received", JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE);
            if (answer == JOptionPane.YES_OPTION) {
                Receipt.save(this, order);
            }
        } catch (NumberFormatException e) {  // EXCEPTION HANDLING: staff typed letters, not a number. Show "Invalid cash amount!" instead of crashing
            JOptionPane.showMessageDialog(this, "Invalid cash amount!");
        }
    }

    private double readMoney(String text) {
        // EXCEPTION HANDLING: Theme.parseMoney throws NumberFormatException for bad text (also for NaN and Infinity). The caller catches it
        return Theme.parseMoney(text);
    }

    private void markReady() {
        Order order = getSelectedOrder(true);
        if (order == null) {
            return;
        }
        if (order.getStatus() == OrderStatus.READY) {
            JOptionPane.showMessageDialog(this, order.getQueueLabel() + " is already marked ready.");
            return;
        }
        queue.markReady(order);
    }

    // Allowed only if the order is paid and ready
    private void markDone() {
        Order order = getSelectedOrder(true);
        if (order == null) {
            return;
        }
        if (!order.isPaid()) {
            JOptionPane.showMessageDialog(this,
                    order.getQueueLabel() + " is not paid yet. Click MARK PAID first.");
            return;
        }
        if (order.getStatus() != OrderStatus.READY) {
            JOptionPane.showMessageDialog(this,
                    order.getQueueLabel() + " is not marked ready yet. Click MARK READY first.");
            return;
        }
        queue.complete(order);
    }

    private void cancelOrder() {
        Order order = getSelectedOrder(true);
        if (order == null) {
            return;
        }

        int answer = JOptionPane.showConfirmDialog(this,
                "Cancel order " + order.getQueueLabel() + " for " + order.getCustomerName() + "?",
                "Cancel Order", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer == JOptionPane.YES_OPTION) {
            queue.cancel(order);
        }
    }

    private void saveReceipt() {
        Order order = getSelectedOrder(true);
        if (order == null) {
            return;
        }
        if (!order.isPaid()) {
            JOptionPane.showMessageDialog(this, "A receipt is available after the order is paid.");
            return;
        }
        Receipt.save(this, order);
    }

    // STATIC NESTED CLASS: a class inside StaffPage marked static, so it works without a StaffPage object. It colors the PAID/UNPAID and status cells
    private static class OrderCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            Component cell = super.getTableCellRendererComponent(table, value, selected, focused, row, column);

            boolean centered = (column == 0 || column == 3 || column == 4 || column == 6);
            setHorizontalAlignment(centered ? CENTER : LEFT);
            setBorder(new EmptyBorder(0, 8, 0, 8));

            boolean bold = (column == 0 || column == 4 || column == 5);
            cell.setFont(bold ? Theme.bold(14) : Theme.plain(14));

            if (selected) {
                return cell;
            }

            cell.setForeground(Theme.TEXT);
            String text = String.valueOf(value);

            if (column == 4) {
                if (text.equals("PAID")) {
                    cell.setForeground(Theme.GOOD_TEXT);
                } else {
                    cell.setForeground(Theme.ERROR_TEXT);
                }
            }
            if (column == 5) {
                if (text.equals("Ready for pickup")) {
                    cell.setForeground(Theme.GOOD_TEXT);
                } else {
                    cell.setForeground(Theme.WARNING_TEXT);
                }
            }
            return cell;
        }
    }

    private JPanel buildMenuTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));
        panel.setBackground(Color.WHITE);

        FlatButton addButton = new FlatButton("ADD FOOD", Theme.GREEN);
        FlatButton editButton = new FlatButton("EDIT SELECTED", Theme.BLUE);
        FlatButton soldOutButton = new FlatButton("SOLD OUT / AVAILABLE", Theme.GOLD);
        FlatButton removeButton = new FlatButton("REMOVE", Theme.RED);

        addButton.addActionListener(e -> showFoodDialog(null));
        editButton.addActionListener(e -> editSelectedFood());
        soldOutButton.addActionListener(e -> toggleSoldOut());
        removeButton.addActionListener(e -> removeSelectedFood());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(addButton);
        buttons.add(editButton);
        buttons.add(soldOutButton);
        buttons.add(removeButton);

        styleTable(menuTable);
        menuTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // ANONYMOUS INNER CLASS: a cell renderer with no name, used only once. It shows "Sold out" in red and "Available" in green
        menuTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                           boolean focused, int row, int column) {
                Component cell = super.getTableCellRendererComponent(table, value, selected, focused, row, column);

                setBorder(new EmptyBorder(0, 8, 0, 8));
                setHorizontalAlignment(column == 2 ? RIGHT : LEFT);
                cell.setFont(column == 0 ? Theme.bold(14) : Theme.plain(14));

                if (!selected) {
                    cell.setForeground(Theme.TEXT);
                    if (column == 3) {
                        if (String.valueOf(value).equals("Sold out")) {
                            cell.setForeground(Theme.ERROR_TEXT);
                        } else {
                            cell.setForeground(Theme.GOOD_TEXT);
                        }
                    }
                }
                return cell;
            }
        });

        JLabel hint = new JLabel("Changes show on the customer menu right away and are saved automatically.");
        hint.setFont(Theme.plain(12));
        hint.setForeground(Theme.GRAY);

        panel.add(buttons, BorderLayout.NORTH);
        panel.add(new JScrollPane(menuTable), BorderLayout.CENTER);
        panel.add(hint, BorderLayout.SOUTH);
        return panel;
    }

    private void refreshMenu() {
        int selectedRow = menuTable.getSelectedRow();
        menuModel.setRowCount(0);

        for (FoodItem food : menu.getFoods()) {
            String statusText;
            if (food.isAvailable()) {
                statusText = "Available";
            } else {
                statusText = "Sold out";
            }

            menuModel.addRow(new Object[]{
                    food.getName(),
                    food.getCategory(),
                    Theme.peso(food.getPrice()),
                    statusText,
                    food.hasImageLabel()
            });
        }

        if (selectedRow >= 0 && selectedRow < menuModel.getRowCount()) {
            menuTable.setRowSelectionInterval(selectedRow, selectedRow);
        }
    }

    private FoodItem getSelectedFood() {
        int row = menuTable.getSelectedRow();

        if (row < 0 || row >= menu.getFoods().size()) {
            JOptionPane.showMessageDialog(this, "Please select a food first.");
            return null;
        }
        return menu.getFoods().get(row);
    }

    private void editSelectedFood() {
        FoodItem food = getSelectedFood();
        if (food != null) {
            showFoodDialog(food);
        }
    }

    private void toggleSoldOut() {
        FoodItem food = getSelectedFood();
        if (food == null) {
            return;
        }
        food.setAvailable(!food.isAvailable());
        menu.changed();
    }

    private void removeSelectedFood() {
        FoodItem food = getSelectedFood();
        if (food == null) {
            return;
        }

        int answer = JOptionPane.showConfirmDialog(this,
                "Remove \"" + food.getName() + "\" from the menu?",
                "Remove Food", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer == JOptionPane.YES_OPTION) {
            menu.remove(food);
        }
    }

    // existing == null means ADD a new food, otherwise EDIT that food
    private void showFoodDialog(FoodItem existing) {
        boolean isNew = (existing == null);

        JTextField nameField = new JTextField(isNew ? "" : existing.getName(), 22);
        JTextField priceField = new JTextField(isNew ? "" : String.format("%.2f", existing.getPrice()), 22);

        JComboBox<String> categoryBox = new JComboBox<>(MenuManager.CATEGORIES);
        if (!isNew) {
            categoryBox.setSelectedItem(existing.getCategory());
        }

        JCheckBox availableBox = new JCheckBox("Available (uncheck if sold out)",
                isNew || existing.isAvailable());

        JTextField imageField = new JTextField(isNew ? "" : existing.getImage(), 22);

        JPanel form = buildFoodForm(nameField, priceField, categoryBox, availableBox, imageField);

        // Show the form again until the input is valid
        while (true) {
            int answer = JOptionPane.showConfirmDialog(this, form,
                    isNew ? "Add Food" : "Edit Food",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (answer != JOptionPane.OK_OPTION) {
                return;
            }

            String name = Order.clean(nameField.getText()).trim();
            if (name.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter the food name.");
                continue;
            }

            double price;
            try {
                price = readMoney(priceField.getText());
            } catch (NumberFormatException e) {  // EXCEPTION HANDLING: the price is not a number. Show a message and ask again
                JOptionPane.showMessageDialog(this, "Please enter a valid price, for example 45 or 45.50.");
                continue;
            }
            if (price <= 0) {
                JOptionPane.showMessageDialog(this, "The price must be more than 0.");
                continue;
            }

            if (menu.nameExists(name, existing)) {
                JOptionPane.showMessageDialog(this, "\"" + name + "\" is already on the menu.");
                continue;
            }

            String category = (String) categoryBox.getSelectedItem();
            String image = imageField.getText().trim();
            saveFood(existing, name, price, category, image, availableBox.isSelected());
            return;
        }
    }

    private void saveFood(FoodItem existing, String name, double price,
                          String category, String image, boolean available) {
        if (existing == null) {
            FoodItem food = new FoodItem(name, price, category, image);
            food.setAvailable(available);
            menu.add(food);
        } else {
            existing.setName(name);
            existing.setPrice(price);
            existing.setCategory(category);
            existing.setImage(image);
            existing.setAvailable(available);
            menu.changed();
        }
    }

    private JPanel buildFoodForm(JTextField nameField, JTextField priceField, JComboBox<String> categoryBox,
                                 JCheckBox availableBox, JTextField imageField) {
        FlatButton browseButton = new FlatButton("BROWSE", Theme.GRAY);
        browseButton.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        browseButton.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileFilter(new FileNameExtensionFilter("Pictures (jpg, png, gif)", "jpg", "jpeg", "png", "gif"));
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                imageField.setText(chooser.getSelectedFile().getAbsolutePath());
            }
        });

        JPanel imageRow = new JPanel(new BorderLayout(6, 0));
        imageRow.add(imageField, BorderLayout.CENTER);
        imageRow.add(browseButton, BorderLayout.EAST);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints position = new GridBagConstraints();
        position.insets = new Insets(4, 4, 4, 4);
        position.anchor = GridBagConstraints.WEST;
        position.fill = GridBagConstraints.HORIZONTAL;

        String[] labels = {"Food name:", "Price (₱):", "Category:", "", "Photo (optional):"};
        Component[] fields = {nameField, priceField, categoryBox, availableBox, imageRow};

        for (int i = 0; i < labels.length; i++) {
            position.gridy = i;

            position.gridx = 0;
            position.weightx = 0;
            form.add(new JLabel(labels[i]), position);

            position.gridx = 1;
            position.weightx = 1;
            form.add(fields[i], position);
        }

        position.gridy = labels.length;
        position.gridx = 1;
        JLabel photoHint = new JLabel("<html><small>Click BROWSE to choose a picture file.<br>"
                + "Leave empty for a colored placeholder.</small></html>");
        photoHint.setForeground(Theme.GRAY);
        form.add(photoHint, position);

        return form;
    }
}

