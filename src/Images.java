import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;

class Images {
    // HASHMAP: a dictionary (file path -> loaded picture). A photo is read from the disk only once, then taken from this map
    private static final Map<String, BufferedImage> cache = new HashMap<>();

    public static BufferedImage get(FoodItem food) {
        String path = food.getImage();
        if (path.isEmpty()) {
            return null;
        }

        if (cache.containsKey(path)) {
            return cache.get(path);
        }

        try {
            BufferedImage picture = ImageIO.read(new File(path));
            if (picture == null) {
                return null;
            }
            picture = shrink(picture, 500);
            cache.put(path, picture);
            return picture;
        } catch (IOException e) {  // EXCEPTION HANDLING: if the photo file is missing or can't be read, return null (no photo) instead of crashing
            return null;
        }
    }

    private static BufferedImage shrink(BufferedImage picture, int maxWidth) {
        if (picture.getWidth() <= maxWidth) {
            return picture;
        }

        int newWidth = maxWidth;
        int newHeight = picture.getHeight() * maxWidth / picture.getWidth();

        BufferedImage small = new BufferedImage(newWidth, newHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = small.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(picture, 0, 0, newWidth, newHeight, null);
        g.dispose();
        return small;
    }
}

