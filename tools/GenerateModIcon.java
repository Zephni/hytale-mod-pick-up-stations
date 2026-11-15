import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/**
 * Generates the Pick Up Stations listing logo: a gold-trimmed workbench with tools and the same
 * lift arrow, palette and framing as the Pick Up Chests logo.
 */
public final class GenerateModIcon {
    private static final int OUTLINE = 0x100F13;
    private static final int GOLD_TOP = 0xFFE19A;
    private static final int GOLD_FRONT = 0xE7AE49;
    private static final int GOLD_SIDE = 0xC48A35;
    private static final int WOOD_TOP = 0xA96437;
    private static final int WOOD_FRONT = 0x70402B;
    private static final int WOOD_SIDE = 0x4D2B24;
    private static final double TOP = 166;

    private static Graphics2D g;

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            throw new IllegalArgumentException("Usage: java tools\\GenerateModIcon.java <output.png>");
        }
        var image = new BufferedImage(400, 400, BufferedImage.TYPE_INT_RGB);
        g = image.createGraphics();
        g.scale(400.0 / 512, 400.0 / 512);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setColor(new Color(0x17262D));
        g.fillRect(0, 0, 512, 512);
        g.setColor(new Color(0x263A40));
        g.fillRoundRect(20, 20, 472, 472, 72, 72);
        g.setColor(new Color(0x1D3036));
        g.fillRoundRect(26, 26, 460, 460, 64, 64);

        polygon(0x132329, false, iso(-0.02, 0, 0), iso(0.2, -0.25, -40), iso(1.15, -0.1, -30), iso(1.05, 1.05, 0));

        // Back legs, lower shelf, then front legs (painter's order).
        box(0.04, 0.13, 0.85, 0.96, 0, 135, GOLD_TOP, GOLD_FRONT, GOLD_SIDE);
        box(0.87, 0.96, 0.85, 0.96, 0, 135, GOLD_TOP, GOLD_FRONT, GOLD_SIDE);
        box(0.07, 0.93, 0.12, 0.90, 34, 50, WOOD_TOP, WOOD_FRONT, WOOD_SIDE);
        for (double u : new double[]{0.30, 0.52, 0.74}) {
            flat(WOOD_FRONT, false, 50, u, 0.14, u, 0.88, u + 0.012, 0.88, u + 0.012, 0.14);
        }
        box(0.04, 0.13, 0.04, 0.15, 0, 135, GOLD_TOP, GOLD_FRONT, GOLD_SIDE);
        box(0.87, 0.96, 0.04, 0.15, 0, 135, GOLD_TOP, GOLD_FRONT, GOLD_SIDE);

        // Bench top with gold edge bands and plank seams.
        box(0, 1, 0, 1, 130, TOP, WOOD_TOP, WOOD_FRONT, WOOD_SIDE);
        polygon(0xF6CF72, false, iso(0, 0, TOP), iso(1, 0, TOP), iso(1, 0, 160), iso(0, 0, 160));
        polygon(0xE9B553, false, iso(0, 0, 136), iso(1, 0, 136), iso(1, 0, 130), iso(0, 0, 130));
        polygon(GOLD_SIDE, false, iso(1, 0, TOP), iso(1, 1, TOP), iso(1, 1, 160), iso(1, 0, 160));
        polygon(0xBC8431, false, iso(1, 0, 136), iso(1, 1, 136), iso(1, 1, 130), iso(1, 0, 130));
        polygon(0xF4C669, false, iso(0, 0, TOP), iso(0.06, 0, TOP), iso(0.06, 0, 130), iso(0, 0, 130));
        polygon(0xD59A3B, false, iso(1, 0, TOP), iso(1, 0.06, TOP), iso(1, 0.06, 130), iso(1, 0, 130));
        polygon(0xAC762D, false, iso(0.94, 0, TOP), iso(1, 0, TOP), iso(1, 0, 130), iso(0.94, 0, 130));
        polygon(GOLD_TOP, false, iso(0, 0, TOP), iso(0, 1, TOP), iso(1, 1, TOP),
                iso(0.015, 0.985, TOP), iso(0.015, 0, TOP));
        polygon(GOLD_TOP, false, iso(0, 0, TOP), iso(1, 0, TOP), iso(1, 0.03, TOP), iso(0, 0.03, TOP));
        for (double v : new double[]{0.34, 0.67}) {
            flat(0x8E4D2D, false, TOP, 0.02, v, 0.98, v, 0.98, v + 0.025, 0.02, v + 0.025);
        }

        // Hammer.
        flat(0x5A3324, true, TOP, 0.14, 0.70, 0.17, 0.76, 0.50, 0.46, 0.47, 0.40);
        flat(0xC98B4B, false, TOP, 0.14, 0.70, 0.155, 0.73, 0.485, 0.43, 0.47, 0.40);
        box(0.44, 0.56, 0.26, 0.56, TOP, 180, 0xE6EEF2, 0x9AA7AE, 0x6C7A82);
        polygon(0xFFFFFF, false, iso(0.44, 0.26, 180), iso(0.44, 0.56, 180),
                iso(0.455, 0.56, 180), iso(0.455, 0.26, 180));

        // Saw.
        int teeth = 7;
        double[] blade = new double[(teeth * 2 + 4) * 2];
        int n = 0;
        for (int i = 0; i <= teeth; i++) {
            double u = 0.60 + i * (0.26 / teeth);
            blade[n++] = u;
            blade[n++] = 0.62;
            if (i < teeth) {
                blade[n++] = u + 0.26 / teeth / 2;
                blade[n++] = 0.59;
            }
        }
        blade[n++] = 0.86;
        blade[n++] = 0.78;
        blade[n++] = 0.60;
        blade[n++] = 0.70;
        blade = java.util.Arrays.copyOf(blade, n);
        flat(0xC9D3D8, true, TOP, blade);
        flat(0xE6EEF2, false, TOP, 0.60, 0.68, 0.86, 0.74, 0.86, 0.78, 0.60, 0.70);
        flat(WOOD_FRONT, true, TOP, 0.86, 0.60, 0.95, 0.60, 0.95, 0.84, 0.86, 0.84);
        flat(WOOD_TOP, false, TOP, 0.865, 0.62, 0.94, 0.62, 0.94, 0.82, 0.865, 0.82);
        flat(0x1D3036, false, TOP, 0.89, 0.68, 0.92, 0.68, 0.92, 0.77, 0.89, 0.77);

        // Lift arrow, identical to the Pick Up Chests logo.
        var arrow = shape(256, 51, 310, 105, 280, 105, 280, 158, 232, 158, 232, 105, 202, 105);
        g.setStroke(new BasicStroke(12, BasicStroke.CAP_SQUARE, BasicStroke.JOIN_MITER));
        g.setColor(new Color(0x14252B));
        g.draw(arrow);
        g.setColor(new Color(0xF3EBD2));
        g.fill(arrow);
        g.setColor(new Color(0xC6C7AD));
        g.fill(shape(268, 105, 280, 105, 280, 158, 232, 158, 232, 148, 268, 148));
        g.dispose();

        Path output = Path.of(args[0]).toAbsolutePath();
        Files.createDirectories(output.getParent());
        if (!ImageIO.write(image, "png", output.toFile())) {
            throw new IllegalStateException("PNG writer is unavailable");
        }
    }

    /** Isometric projection: u along the front edge, v into depth, h height in pixels. */
    private static double[] iso(double u, double v, double h) {
        return new double[]{79 + u * 230 + v * 120, 392 + u * 56 - v * 68 - h};
    }

    private static void box(double u0, double u1, double v0, double v1, double h0, double h1,
                            int top, int front, int side) {
        polygon(OUTLINE, true, iso(u0, v0, h0), iso(u0, v0, h1), iso(u0, v1, h1),
                iso(u1, v1, h1), iso(u1, v1, h0), iso(u1, v0, h0));
        polygon(front, false, iso(u0, v0, h0), iso(u0, v0, h1), iso(u1, v0, h1), iso(u1, v0, h0));
        polygon(side, false, iso(u1, v0, h0), iso(u1, v0, h1), iso(u1, v1, h1), iso(u1, v1, h0));
        polygon(top, false, iso(u0, v0, h1), iso(u0, v1, h1), iso(u1, v1, h1), iso(u1, v0, h1));
    }

    private static void flat(int color, boolean outlined, double h, double... uv) {
        var points = new double[uv.length / 2][];
        for (int i = 0; i < points.length; i++) {
            points[i] = iso(uv[i * 2], uv[i * 2 + 1], h);
        }
        polygon(color, outlined, points);
    }

    private static void polygon(int color, boolean outlined, double[]... points) {
        var flatPoints = new double[points.length * 2];
        for (int i = 0; i < points.length; i++) {
            flatPoints[i * 2] = points[i][0];
            flatPoints[i * 2 + 1] = points[i][1];
        }
        var path = shape(flatPoints);
        if (outlined) {
            g.setStroke(new BasicStroke(12, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(OUTLINE));
            g.draw(path);
        }
        g.setColor(new Color(color));
        g.fill(path);
    }

    private static Path2D shape(double... points) {
        var path = new Path2D.Double();
        path.moveTo(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2) {
            path.lineTo(points[i], points[i + 1]);
        }
        path.closePath();
        return path;
    }
}
