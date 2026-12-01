import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

// Keeps the food list, saves it to data/menu.txt, and tells the pages to redraw
class MenuManager {
    public static final String[] CATEGORIES = {"Meals", "Snacks", "Drinks", "Desserts"};

    private static final File FILE = new File("data/menu.txt");

    // ARRAYLIST: a list that grows. It holds all the foods on the menu
    private final ArrayList<FoodItem> foods = new ArrayList<>();

    // LISTENERS: each page adds its redraw method here. When the menu changes, every method in this list runs, so all pages redraw
    private final ArrayList<Runnable> listeners = new ArrayList<>();

    public MenuManager() {
        boolean loaded = loadFromFile();
        if (!loaded) {
            addDefaultFoods();
            saveToFile();
        }
        sortFoods();
    }

    public ArrayList<FoodItem> getFoods() {
        return foods;
    }

    public void addListener(Runnable listener) {
        listeners.add(listener);
    }

    public boolean nameExists(String name, FoodItem ignore) {
        for (FoodItem food : foods) {
            if (food != ignore && food.getName().equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }

    public void add(FoodItem food) {
        foods.add(food);
        changed();
    }

    public void remove(FoodItem food) {
        foods.remove(food);
        changed();
    }

    public void changed() {
        sortFoods();
        saveToFile();

        for (Runnable listener : new ArrayList<>(listeners)) {
            listener.run();
        }
    }

    private void sortFoods() {
        // LAMBDA: (a, b) -> ... tells Java how to compare two foods: by name, ignoring capital letters. That keeps the menu A to Z
        foods.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
    }

    private void addDefaultFoods() {
        addDefault("Bottled Water", 15, "Drinks", "bottled_water");
        addDefault("Chicken Adobo w/ Rice", 75, "Meals", "chicken_adobo");
        addDefault("Classic Burger", 55, "Meals", "burger");
        addDefault("Coke", 25, "Drinks", "coke");
        addDefault("French Fries", 40, "Snacks", "french_fries");
        addDefault("Fried Chicken", 40, "Meals", "fried_chicken");
        addDefault("Fried Chicken w/ Rice", 60, "Meals", "fried_chicken_rice");
        addDefault("Fried Egg", 15, "Meals", "fried_egg");
        addDefault("Hotdog", 35, "Meals", "hotdog");
        addDefault("Pancit Canton (Calamansi)", 30, "Meals", "pancit_calamansi");
        addDefault("Pancit Canton (Chilimansi)", 30, "Meals", "pancit_chilimansi");
        addDefault("Pancit Canton (Extra Hot Chili)", 30, "Meals", "pancit_extra_hot");
        addDefault("Pancit Canton (Original)", 30, "Meals", "pancit_original");
        addDefault("Plain Rice", 15, "Meals", "rice");
        addDefault("Pork Sisig", 65, "Meals", "pork_sisig");
        addDefault("Pork Sisig w/ Rice", 85, "Meals", "pork_sisig_rice");
        addDefault("Royal", 25, "Drinks", "royal");
        addDefault("Sandwich", 45, "Meals", "sandwich");
        addDefault("Siomai (4 pcs)", 20, "Snacks", "siomai");
        addDefault("Sprite", 25, "Drinks", "sprite");
        addDefault("Turon", 15, "Snacks", "turon");
        addDefault("Mango Graham", 40, "Desserts", "mango_graham");
    }

    private void addDefault(String name, double price, String category, String pictureName) {
        foods.add(new FoodItem(name, price, category, "images/" + pictureName + ".jpg"));
    }

    // FILE HANDLING: save the menu to data/menu.txt. One food per line, parts separated by TAB: name, price, category, available, image
    private void saveToFile() {
        List<String> lines = new ArrayList<>();

        for (FoodItem food : foods) {
            String line = Order.clean(food.getName()) + "\t"
                    + food.getPrice() + "\t"
                    + food.getCategory() + "\t"
                    + food.isAvailable() + "\t"
                    + food.getImage();
            lines.add(line);
        }

        try {
            FILE.getParentFile().mkdirs();
            // Write the menu to data/menu.txt
            Files.write(FILE.toPath(), lines, StandardCharsets.UTF_8);
        } catch (IOException e) {  // EXCEPTION HANDLING: if the file can't be written, print a message and keep the program running
            System.err.println("Could not save menu: " + e.getMessage());
        }
    }

    private boolean loadFromFile() {
        if (!FILE.exists()) {
            return false;
        }

        try {
            // FILE HANDLING: load the menu from data/menu.txt when the program starts, and rebuild each food from its line
            List<String> lines = Files.readAllLines(FILE.toPath(), StandardCharsets.UTF_8);

            for (String line : lines) {
                String[] parts = line.split("\t", -1);
                if (parts.length < 5) {
                    continue;
                }

                try {
                    String name = parts[0];
                    double price = Double.parseDouble(parts[1]);
                    String category = parts[2];
                    boolean available = Boolean.parseBoolean(parts[3]);
                    String image = parts[4];

                    FoodItem food = new FoodItem(name, price, category, image);
                    food.setAvailable(available);
                    foods.add(food);
                } catch (NumberFormatException e) {  // EXCEPTION HANDLING: the price on this line is damaged (not a number). Skip this line and keep loading
                }
            }
        } catch (IOException e) {  // EXCEPTION HANDLING: if the file can't be read, stop loading and return false instead of crashing
            return false;
        }

        return !foods.isEmpty();
    }
}

