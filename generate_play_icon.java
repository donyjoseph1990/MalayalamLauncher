import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

public class generate_play_icon {
    public static void main(String[] args) throws Exception {
        int s = 512;
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Full-square opaque Warm Cream background (Play Store dynamically rounds corners)
        g.setColor(new Color(0xF4, 0xEC, 0xE0));
        g.fillRect(0, 0, s, s);
        g.setColor(new Color(0xEA, 0xDB, 0xC6));
        g.fillRect(0, 275, s, 237);

        double k = s / 108.0;

        // Outer Espresso Frame
        g.setColor(new Color(0x23, 0x1F, 0x1A));
        g.fill(new RoundRectangle2D.Double(26*k, 26*k, 56*k, 56*k, 16*k, 16*k));

        // Inner Cream Surface
        g.setColor(new Color(0xF7, 0xF1, 0xE5));
        g.fill(new RoundRectangle2D.Double(30*k, 30*k, 48*k, 48*k, 10*k, 10*k));

        // Golden Sun / Clock Circle
        g.setColor(new Color(0xD4, 0x94, 0x2A));
        g.fill(new Ellipse2D.Double(35*k, 35*k, 16*k, 16*k));

        // Top Right Bars
        g.setColor(new Color(0x23, 0x1F, 0x1A));
        g.fill(new RoundRectangle2D.Double(56*k, 38*k, 15*k, 4*k, 4*k, 4*k));
        g.setColor(new Color(0xD4, 0x94, 0x2A));
        g.fill(new RoundRectangle2D.Double(56*k, 45*k, 11*k, 4*k, 4*k, 4*k));

        // Center Divider
        g.setColor(new Color(0xD4, 0x94, 0x2A));
        g.fill(new Rectangle2D.Double(53*k, 55*k, 2*k, 18*k));

        // Left & Right Shortcut Bars
        g.setColor(new Color(0x23, 0x1F, 0x1A));
        g.fill(new RoundRectangle2D.Double(36*k, 57*k, 13*k, 4*k, 4*k, 4*k));
        g.fill(new RoundRectangle2D.Double(59*k, 57*k, 13*k, 4*k, 4*k, 4*k));

        g.setColor(new Color(0x6B, 0x65, 0x59));
        g.fill(new RoundRectangle2D.Double(39*k, 65*k, 10*k, 4*k, 4*k, 4*k));
        g.fill(new RoundRectangle2D.Double(59*k, 65*k, 10*k, 4*k, 4*k, 4*k));

        g.dispose();
        ImageIO.write(img, "PNG", new File("play_store_512.png"));
    }
}
