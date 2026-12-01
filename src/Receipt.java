import java.awt.Component;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;

class Receipt {
    public static String build(Order order) {
        double total = order.getTotal();
        String time = new SimpleDateFormat("yyyy-MM-dd HH:mm")
                .format(new Date(order.getCreatedAt()));

        String text = "===== CAPETERYA CANTEEN RECEIPT =====\n\n"
                + "Queue No: " + order.getQueueLabel() + "\n"
                + "Customer: " + order.getCustomerName() + "\n"
                + "Date: " + time + "\n\n"
                + order.getReceiptDetails()
                + "-----------------------------\n"
                + String.format("Total: ₱%.2f\n", total);

        if (order.isPaid()) {
            double cash = order.getCashReceived();
            text += String.format("Cash: ₱%.2f\n", cash)
                  + String.format("Change: ₱%.2f\n", cash - total)
                  + "Status: PAID\n";
        } else {
            text += "Status: UNPAID\n";
        }

        text += "\nThank you! Enjoy your meal!";
        return text;
    }

    // FILE HANDLING: add the receipt to receipts.txt. "true" means append: new receipts go to the bottom and old ones are kept
    public static boolean appendToHistory(Order order) {
        try (Writer writer = new OutputStreamWriter(
                new FileOutputStream("receipts.txt", true), StandardCharsets.UTF_8)) {
            writer.write(build(order));
            writer.write("\n\n========================================\n\n");
            return true;
        } catch (IOException e) {  // EXCEPTION HANDLING: if the file can't be written, print a message and return false instead of crashing
            System.err.println("Could not add receipt to receipts.txt: " + e.getMessage());
            return false;
        }
    }

    public static boolean save(Component parent, Order order) {
        JFileChooser chooser = new JFileChooser();
        String fileName = "CAPETERYA_Receipt_" + String.format("%03d", order.getQueueNumber()) + ".txt";
        chooser.setSelectedFile(new File(fileName));

        int answer = chooser.showSaveDialog(parent);
        if (answer != JFileChooser.APPROVE_OPTION) {
            return false;
        }

        try (Writer writer = new OutputStreamWriter(
                new FileOutputStream(chooser.getSelectedFile()), StandardCharsets.UTF_8)) {
            writer.write(build(order));
            JOptionPane.showMessageDialog(parent, "Receipt saved successfully!");
            return true;
        } catch (IOException e) {  // EXCEPTION HANDLING: if the receipt can't be saved, show "Error saving receipt!" and return false
            JOptionPane.showMessageDialog(parent, "Error saving receipt!");
            return false;
        }
    }
}

