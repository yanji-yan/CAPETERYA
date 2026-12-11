// INHERITANCE: FoodItem extends Product, so it gets name and price from Product for free. It only adds category, image and sold-out
class FoodItem extends Product {
    private String category;
    private String image;
    private boolean available = true;

    public FoodItem(String name, double price, String category, String image) {
        super(name, price);
        this.category = category;
        this.image = cleanImage(image);
    }

    // ABSTRACT METHOD: Product said every child must have getCategory(). This is FoodItem's own answer: it returns its category
    @Override
    public String getCategory() {
        return category;
    }

    public String getImage() { return image; }
    public boolean isAvailable() { return available; }

    public void setCategory(String category) { this.category = category; }
    public void setImage(String image) { this.image = cleanImage(image); }
    public void setAvailable(boolean available) { this.available = available; }

    public String hasImageLabel() {
        if (image.isEmpty()) {
            return "-";
        }
        return "Yes";
    }

    private String cleanImage(String text) {
        if (text == null) {
            return "";
        }
        return text.trim();
    }
}

