// One row of an order. Name and price are copied, so old orders keep the old price
class OrderLine {
    private final String name;
    private final double price;
    private int qty;

    public OrderLine(String name, double price, int qty) {
        this.name = name;
        this.price = price;
        this.qty = qty;
    }

    public String getName() { return name; }
    public double getPrice() { return price; }
    public int getQty() { return qty; }
    public void setQty(int qty) { this.qty = qty; }

    public double getSubtotal() {
        return price * qty;
    }
}

