package View;

import Model.Animal;
import Model.Certificate;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;

/** Draws the winner certificate (bonus) as a picture that can be saved or printed. */
final class CertificateImage {
    static final int WIDTH = 1600, HEIGHT = 1100;
    private static final int TEXT_LEFT = 590, TEXT_RIGHT = 1490;

    private CertificateImage() {}

    /**
     * @param c the texts of the certificate
     * @param animal the winner's animal (portrait, symbol and color)
     * @return the certificate, {@link #WIDTH} × {@link #HEIGHT} pixels
     */
    static BufferedImage draw(Certificate c, Animal animal) {
        BufferedImage img = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        Theme.quality(g);
        g.setColor(Theme.BG);
        g.fillRect(0, 0, WIDTH, HEIGHT);
        g.setColor(Theme.PAPER);
        g.fill(Theme.torn(40, 40, WIDTH - 80, HEIGHT - 80));
        g.setColor(Theme.board(animal));
        g.setStroke(new BasicStroke(6));
        g.draw(new Rectangle2D.Double(80, 80, WIDTH - 160, HEIGHT - 160));
        portrait(g, animal);

        line(g, "CERTIFICATE OF VICTORY", 250, Theme.title(118), Theme.INK);
        line(g, "Ludo – Educational Edition", 310, Theme.body(34), Theme.MUTED);
        line(g, c.name(), 520, Theme.title(190), Theme.board(animal).darker());
        g.setColor(Theme.INK);
        g.setStroke(new BasicStroke(3));
        g.draw(new Line2D.Double(TEXT_LEFT + 80, 570, TEXT_RIGHT - 80, 570));
        line(g, c.achievement(), 650, Theme.bodyBold(40), Theme.INK);
        line(g, c.facts(), 720, Theme.body(38), Theme.INK);
        line(g, c.details(), 940, Theme.body(30), Theme.MUTED);
        g.dispose();
        return img;
    }

    /** The winner's portrait in a slightly turned white frame, with the animal's badge on its corner. */
    private static void portrait(Graphics2D g0, Animal animal) {
        Graphics2D g = (Graphics2D) g0.create();
        BufferedImage p = Theme.image(Theme.portrait(animal));
        int w = 380, h = p.getHeight() * w / p.getWidth();
        g.translate(340, HEIGHT / 2.0);
        g.rotate(Math.toRadians(-3));
        g.translate(-w / 2.0, -h / 2.0);
        g.setColor(Theme.BG);
        g.fillRect(-10, -8, w + 32, h + 32);
        g.setColor(Color.WHITE);
        g.fillRect(-16, -16, w + 32, h + 32);
        g.drawImage(p, 0, 0, w, h, null);
        Widgets.paintBadge(g, animal, w - 70, h - 70, 100, true);
        g.dispose();
    }

    /** One centered line; a text that is too long gets a smaller font, so it never leaves the paper. */
    private static void line(Graphics2D g, String text, int baseline, Font font, Color color) {
        if (text.isEmpty()) return;
        double room = TEXT_RIGHT - TEXT_LEFT, width = g.getFontMetrics(font).stringWidth(text);
        if (width > room) font = font.deriveFont((float) (font.getSize2D() * room / width));
        g.setFont(font);
        g.setColor(color);
        g.drawString(text, (float) (TEXT_LEFT + (room - g.getFontMetrics().stringWidth(text)) / 2), baseline);
    }
}
