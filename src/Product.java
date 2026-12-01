// ABSTRACT CLASS: too general to create with "new Product(...)". It only exists so other classes (FoodItem) can extend it
abstract class Product {
    // ENCAPSULATION: name and price are private. Other classes must use getName(), setPrice() and the other getters and setters
    private String name;
    private double price;

    public Product(String name, double price) {
        this.name = name;
        this.price = price;
    }

    // ABSTRACT METHOD: a rule with no code. Every child class must write its own getCategory()
    public abstract String getCategory();

    public String getName() { return name; }
    public double getPrice() { return price; }

    public void setName(String name) { this.name = name; }
    public void setPrice(double price) { this.price = price; }
}

