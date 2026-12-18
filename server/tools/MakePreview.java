import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * Draws the website's link-preview picture (1200 x 630) with the game's own
 * art: the cliff, falling rocks, three goats on a ledge, the title and the
 * address. Used by link previews and the dcism.org project showcase.
 *
 *   javac -d build/tools -sourcepath src server/tools/MakePreview.java
 *   java -Djava.awt.headless=true -cp build/tools:src MakePreview server/public/assets/preview.png
 *   java -Djava.awt.headless=true -cp build/tools:src MakePreview server/public/assets/loading.png loading
 *
 * With "loading" it draws the web page's loading-screen picture instead: the
 * same scene without the bottom banner, where the page puts its loading bar.
 */
public class MakePreview {
    public static void main(String[] args) throws Exception {
        int w = 1200, h = 630;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();

        // Red-cliffs sunset, the warmest of the four zones.
        MountainArt.setBiome(1);
        MountainArt.drawBackground(g, w, h, 520);

        // Rocks and a boulder tumbling down, with their warning signs.
        new Rock(170, 250, 44, 44, 0, 0).draw(g, 3);
        new Rock(1010, 70, 36, 36, 0, 0).draw(g, 7);
        new Boulder(930, 380, 76, 76, 0, 0).draw(g, 5);
        new Rock(250, 470, 30, 30, 0, 0).draw(g, 2);

        // Title card.
        int cardW = 640, cardX = (w - cardW) / 2, cardY = 40;
        MountainArt.drawPanel(g, cardX, cardY, cardW, 180);
        g.setFont(Fonts.get(150f));
        center(g, "GOATSCAPE", w / 2, cardY + 128, Color.WHITE);
        g.setFont(Fonts.get(36f));
        center(g, "Climb. Dash. Don't look down.", w / 2, cardY + 166, new Color(225, 235, 245));

        // Three goats on a wooden ledge.
        int scale = 6;
        int gw = MountainArt.goatWidth(scale), gh = MountainArt.goatHeight(scale);
        int ledgeY = 440;
        Skin[] skins = {Skin.FROGGY, Skin.CLASSIC, Skin.GOLDEN};
        int gap = 40, total = skins.length * gw + (skins.length - 1) * gap;
        int x0 = (w - total) / 2;
        drawLedge(g, x0 - 30, ledgeY, total + 60);
        for (int i = 0; i < skins.length; i++) {
            MountainArt.drawGoat(g, MountainArt.snap(x0 + i * (gw + gap)), MountainArt.snap(ledgeY - gh), i == 0, scale, 0, skins[i]);
        }

        boolean loading = args.length > 1 && args[1].equals("loading");
        if (loading) {
            g.dispose();
            ImageIO.write(img, "png", new File(args[0]));
            System.out.println("Wrote " + args[0]);
            return;
        }

        // Call to action.
        g.setFont(Fonts.get(38f));
        String cta = "PLAY FREE IN YOUR BROWSER  -  goatscape.dcism.org";
        int tw = g.getFontMetrics().stringWidth(cta);
        MountainArt.drawPanel(g, (w - tw) / 2 - 26, 520, tw + 52, 62);
        center(g, cta, w / 2, 563, new Color(255, 214, 102));

        g.dispose();
        File out = new File(args.length > 0 ? args[0] : "preview.png");
        ImageIO.write(img, "png", out);
        System.out.println("Wrote " + out);
    }

    private static void center(Graphics2D g, String text, int cx, int y, Color c) {
        int tw = g.getFontMetrics().stringWidth(text);
        MountainArt.drawShadowText(g, text, cx - tw / 2, y, c);
    }

    /** A plank ledge like the one on the menu. */
    private static void drawLedge(Graphics2D g, int x, int y, int width) {
        int p = MountainArt.P;
        x = MountainArt.snap(x);
        y = MountainArt.snap(y);
        g.setColor(new Color(0x2a1a10));
        g.fillRect(x - p, y - p, width + 2 * p, 7 * p);
        g.setColor(new Color(0x9c6a3c));
        g.fillRect(x, y, width, 5 * p);
        g.setColor(new Color(0xc48a52));
        g.fillRect(x, y, width, p);
        g.setColor(new Color(0x6e4524));
        for (int px = x + 12 * p; px < x + width; px += 14 * p) g.fillRect(px, y + p, p, 4 * p);
    }
}
