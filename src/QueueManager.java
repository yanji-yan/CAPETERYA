import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

// The queue: first come, first served. Saved to data/queue.txt
class QueueManager {
    private static final File FILE = new File("data/queue.txt");

    // LINKEDLIST: the line of customers. A new order goes to the back (addLast) and the first order stays in front: first come, first served
    private final LinkedList<Order> active = new LinkedList<>();
    // Picked-up and cancelled orders
    private final ArrayList<Order> finished = new ArrayList<>();

    // LISTENERS: each page adds its redraw method here. When the queue changes, every method in this list runs, so all pages redraw
    private final ArrayList<Runnable> listeners = new ArrayList<>();

    private int nextNumber = 1;

    public QueueManager() {
        loadFromFile();
    }

    public void addListener(Runnable listener) {
        listeners.add(listener);
    }

    private void changed() {
        saveToFile();
        for (Runnable listener : new ArrayList<>(listeners)) {
            listener.run();
        }
    }

    public Order place(Order cart, String customerName) {  // ABSTRACTION: the Order page only calls place(). How the number is made, saved and redrawn is hidden inside
        cart.setQueueNumber(nextNumber);
        nextNumber++;

        cart.setCustomerName(customerName);
        cart.setStatus(OrderStatus.WAITING);
        cart.setPaid(false);
        cart.setCreatedAt(System.currentTimeMillis());

        // LINKEDLIST: addLast() puts the new order at the back of the line, behind everyone already waiting
        active.addLast(cart);
        changed();
        return cart;
    }

    public void markPaid(Order order, double cash) {
        order.setPaid(true);
        order.setCashReceived(cash);
        changed();
    }

    public void markReady(Order order) {
        order.setStatus(OrderStatus.READY);
        changed();
    }

    public void complete(Order order) {
        order.setStatus(OrderStatus.COMPLETED);
        active.remove(order);
        finished.add(order);
        changed();
    }

    public void cancel(Order order) {
        order.setStatus(OrderStatus.CANCELLED);
        active.remove(order);
        finished.add(order);
        changed();
    }

    // Returns a copy so other code cannot change the real queue
    public ArrayList<Order> getActive() {
        return new ArrayList<>(active);
    }

    public ArrayList<Order> getWaiting() {
        return getOrdersWithStatus(OrderStatus.WAITING);
    }

    public ArrayList<Order> getReady() {
        return getOrdersWithStatus(OrderStatus.READY);
    }

    private ArrayList<Order> getOrdersWithStatus(OrderStatus status) {
        ArrayList<Order> result = new ArrayList<>();
        for (Order order : active) {
            if (order.getStatus() == status) {
                result.add(order);
            }
        }
        return result;
    }

    public int getOrdersAhead(Order order) {
        int ahead = 0;
        for (Order other : active) {
            if (other == order) {
                break;
            }
            if (other.getStatus() == OrderStatus.WAITING) {
                ahead++;
            }
        }
        return ahead;
    }

    public String getAheadText(Order order) {
        int ahead = getOrdersAhead(order);
        if (ahead == 0) {
            return "You are next in line!";
        }
        return "Orders ahead of you: " + ahead;
    }

    public Order findActive(int number) {
        for (Order order : active) {
            if (order.getQueueNumber() == number) {
                return order;
            }
        }
        return null;
    }

    public Order findFinished(int number) {
        for (Order order : finished) {
            if (order.getQueueNumber() == number) {
                return order;
            }
        }
        return null;
    }

    public int countUnpaid() {
        int count = 0;
        for (Order order : active) {
            if (!order.isPaid()) {
                count++;
            }
        }
        return count;
    }

    public int getServedToday() {
        int count = 0;
        for (Order order : finished) {
            if (order.getStatus() == OrderStatus.COMPLETED) {
                count++;
            }
        }
        return count;
    }

    public double getSalesToday() {
        double sum = 0;
        for (Order order : finished) {
            if (order.getStatus() == OrderStatus.COMPLETED) {
                sum += order.getTotal();
            }
        }
        return sum;
    }

    // FILE HANDLING: save the queue to data/queue.txt. Line 1 = today's date + next number. Then one line per order (A = still in line, F = finished)
    private void saveToFile() {
        List<String> lines = new ArrayList<>();

        lines.add(LocalDate.now() + "\t" + nextNumber);
        for (Order order : active) {
            lines.add(orderToLine("A", order));
        }
        for (Order order : finished) {
            lines.add(orderToLine("F", order));
        }

        try {
            FILE.getParentFile().mkdirs();
            // Write the queue to data/queue.txt
            Files.write(FILE.toPath(), lines, StandardCharsets.UTF_8);
        } catch (IOException e) {  // EXCEPTION HANDLING: if the file can't be written, print a message and keep the program running
            System.err.println("Could not save queue: " + e.getMessage());
        }
    }

    private String orderToLine(String type, Order order) {
        StringBuilder items = new StringBuilder();
        for (OrderLine line : order.getLines()) {
            if (items.length() > 0) {
                items.append(";");
            }
            items.append(Order.clean(line.getName())).append("~")
                 .append(line.getPrice()).append("~")
                 .append(line.getQty());
        }

        return type + "\t"
                + order.getQueueNumber() + "\t"
                + Order.clean(order.getCustomerName()) + "\t"
                + order.getStatus().name() + "\t"
                + order.isPaid() + "\t"
                + order.getCashReceived() + "\t"
                + order.getCreatedAt() + "\t"
                + items;
    }

    private void loadFromFile() {
        if (!FILE.exists()) {
            return;
        }

        try {
            // FILE HANDLING: load the queue from data/queue.txt when the program starts
            List<String> lines = Files.readAllLines(FILE.toPath(), StandardCharsets.UTF_8);
            if (lines.isEmpty()) {
                return;
            }

            // A new day starts a fresh queue: numbers restart at #001
            String[] firstLine = lines.get(0).split("\t", -1);
            if (firstLine.length < 2 || !firstLine[0].equals(LocalDate.now().toString())) {
                return;
            }
            nextNumber = Integer.parseInt(firstLine[1]);

            for (int i = 1; i < lines.size(); i++) {
                try {
                    loadOneOrder(lines.get(i));
                } catch (RuntimeException e) {  // EXCEPTION HANDLING: this saved order line is damaged. Skip it and keep loading the other orders
                }
            }
        } catch (IOException | RuntimeException e) {  // EXCEPTION HANDLING: if the file can't be read, print a message and keep the program running
            System.err.println("Could not read saved queue: " + e.getMessage());
        }
    }

    private void loadOneOrder(String line) {
        String[] parts = line.split("\t", -1);
        if (parts.length < 8) {
            return;
        }

        Order order = new Order();
        order.setQueueNumber(Integer.parseInt(parts[1]));
        order.setCustomerName(parts[2]);
        order.setStatus(OrderStatus.valueOf(parts[3]));
        order.setPaid(Boolean.parseBoolean(parts[4]));
        order.setCashReceived(Double.parseDouble(parts[5]));
        order.setCreatedAt(Long.parseLong(parts[6]));

        for (String item : parts[7].split(";")) {
            String[] itemParts = item.split("~");
            if (itemParts.length < 3) {
                continue;
            }
            String name = itemParts[0];
            double price = Double.parseDouble(itemParts[1]);
            int qty = Integer.parseInt(itemParts[2]);
            order.getLines().add(new OrderLine(name, price, qty));
        }

        if (parts[0].equals("A")) {
            active.addLast(order);
        } else {
            finished.add(order);
        }
    }
}

