import java.util.ArrayList;

// Used as the cart first, then as the queue ticket
class Order {
    // ENCAPSULATION: the fields are private, so other classes can't change them directly. They must use the getters and setters
    private int queueNumber = 0;
    private String customerName = "";
    private OrderStatus status = OrderStatus.WAITING;
    private boolean paid = false;
    private double cashReceived = 0;
    private long createdAt = System.currentTimeMillis();

    // ARRAYLIST: a list that grows. It holds the rows of the cart. Adding the same food again raises the quantity
    private final ArrayList<OrderLine> lines = new ArrayList<>();

    // Same food added again: quantity goes up instead of a new row
    public void addItem(FoodItem food) {
        for (OrderLine line : lines) {
            if (line.getName().equals(food.getName())) {
                if (line.getQty() < 99) {
                    line.setQty(line.getQty() + 1);
                }
                return;
            }
        }

        lines.add(new OrderLine(food.getName(), food.getPrice(), 1));
    }

    public void changeQty(int index, int change) {
        if (index < 0 || index >= lines.size()) {
            return;
        }

        OrderLine line = lines.get(index);
        int newQty = line.getQty() + change;

        if (newQty <= 0) {
            lines.remove(index);
        } else if (newQty <= 99) {
            line.setQty(newQty);
        }
    }

    public ArrayList<OrderLine> getLines() { return lines; }

    public boolean isEmpty() { return lines.isEmpty(); }

    public double getTotal() {
        double total = 0;
        for (OrderLine line : lines) {
            total += line.getSubtotal();
        }
        return total;
    }

    public String getItemsSummary() {
        StringBuilder text = new StringBuilder();
        for (OrderLine line : lines) {
            if (text.length() > 0) {
                text.append(", ");
            }
            text.append(line.getQty()).append("x ").append(line.getName());
        }
        return text.toString();
    }

    public String getReceiptDetails() {
        StringBuilder text = new StringBuilder();
        for (OrderLine line : lines) {
            text.append(String.format("%dx %s - ₱%.2f\n",
                    line.getQty(), line.getName(), line.getSubtotal()));
        }
        return text.toString();
    }

    public int getQueueNumber() { return queueNumber; }
    public String getCustomerName() { return customerName; }
    public OrderStatus getStatus() { return status; }
    public boolean isPaid() { return paid; }
    public double getCashReceived() { return cashReceived; }
    public long getCreatedAt() { return createdAt; }

    public String getQueueLabel() {
        return queueLabel(queueNumber);
    }

    public static String queueLabel(int number) {
        return String.format("#%03d", number);
    }

    public void setQueueNumber(int queueNumber) { this.queueNumber = queueNumber; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public void setPaid(boolean paid) { this.paid = paid; }
    public void setCashReceived(double cashReceived) { this.cashReceived = cashReceived; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    // FILE HANDLING: the save files use TAB, |, ~ and ; as separators. clean() replaces them with a space so a customer name can't break the file
    public static String clean(String text) {
        if (text == null) {
            return "";
        }
        return text.replaceAll("[\\t\\r\\n|~;]", " ");
    }
}

