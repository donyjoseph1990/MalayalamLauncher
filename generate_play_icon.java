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

        RadialGradientPaint bg = new RadialGradientPaint(
            new Point2D.Float(256f, 228f), 340f,
            new float[]{0f, 1f},
            new Color[]{new Color(0x1E, 0x38, 0x2E), new Color(0x11, 0x1F, 0x1A)}
        );
        g.setPaint(bg);
        g.fillRect(0, 0, s, s);

        double k = s / 108.0;
        GeneralPath ma = new GeneralPath(GeneralPath.WIND_EVEN_ODD);
        ma.moveTo(28 * k, 70 * k);
        ma.lineTo(28 * k, 46 * k);
        ma.curveTo(28 * k, 19.3 * k, 80 * k, 19.3 * k, 80 * k, 46 * k);
        ma.lineTo(80 * k, 70 * k);
        ma.closePath();

        ma.moveTo(37.5 * k, 62.5 * k);
        ma.lineTo(42.5 * k, 62.5 * k);
        ma.curveTo(49.5 * k, 55.5 * k, 51.5 * k, 44.5 * k, 44.5 * k, 38.5 * k);
        ma.curveTo(40.0 * k, 38.5 * k, 37.5 * k, 41.0 * k, 37.5 * k, 45.5 * k);
        ma.closePath();

        ma.moveTo(51.0 * k, 62.5 * k);
        ma.lineTo(70.5 * k, 62.5 * k);
        ma.lineTo(70.5 * k, 46.5 * k);
        ma.curveTo(70.5 * k, 29.0 * k, 53.5 * k, 29.5 * k, 45.5 * k, 35.8 * k);
        ma.curveTo(58.5 * k, 41.5 * k, 58.0 * k, 54.5 * k, 51.0 * k, 62.5 * k);
        ma.closePath();

        LinearGradientPaint gold = new LinearGradientPaint(
            (float)(28 * k), (float)(26 * k), (float)(80 * k), (float)(70 * k),
            new float[]{0f, 0.5f, 1f},
            new Color[]{new Color(0xF5, 0xD7, 0x82), new Color(0xD4, 0x94, 0x2A), new Color(0x9E, 0x68, 0x14)}
        );
        g.setPaint(gold);
        g.fill(ma);

        g.setColor(new Color(0xF7, 0xF1, 0xE5));
        g.fill(new Rectangle2D.Double(0, 82 * k, s, 2.0 * k));
        g.setColor(new Color(0xD4, 0x94, 0x2A));
        g.fill(new Rectangle2D.Double(0, 86 * k, s, 2.4 * k));

        g.dispose();
        ImageIO.write(img, "PNG", new File("play_store_512.png"));
    }
}
