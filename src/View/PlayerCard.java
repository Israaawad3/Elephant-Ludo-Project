package View;

import Model.*;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/** Player card in the side panel (.pcard): badge, name, YOUR TURN / rank tag, animal and color, finished pieces. */
public class PlayerCard extends JComponent {
    private final Game game;
    private final Player p;
    private final boolean active;

    /**
     * @param game the running game (for finished pieces and the ranking)
     * @param p the player shown on this card
     * @param active true if it is this player's turn (the card gets a frame and a YOUR TURN tag)
     */
    public PlayerCard(Game game, Player p, boolean active) {
        this.game = game;
        this.p = p;
        this.active = active;
        setPreferredSize(new Dimension(360, 58));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        setMinimumSize(new Dimension(300, 58));
        setAlignmentX(0);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.quality(g);
        int w = getWidth(),
                h = getHeight(),
                rank = game.ranking.indexOf(p),
                done = game.finishedCount(p);
        if (rank >= 0) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.6f));
        Color accent = Theme.pastel(p.animal);
        if (active) {
            RoundRectangle2D r = new RoundRectangle2D.Double(5, 5, w - 10, h - 10, 12, 12);
            g.setColor(Theme.PAPER);
            g.fill(r);
            g.setColor(accent);
            g.setStroke(new BasicStroke(4));
            g.draw(new RoundRectangle2D.Double(1, 1, w - 3, h - 3, 16, 16));
            g.draw(new RoundRectangle2D.Double(7, 7, w - 14, h - 14, 10, 10));
        } else {
            g.setColor(Theme.PAPER);
            g.fill(Theme.ticket(0, 0, w, h));
        }
        Widgets.paintBadge(g, p.animal, 14, (h - 40) / 2.0, 40, true);
        g.setColor(Theme.INK);
        g.setFont(Theme.title(26));
        FontMetrics fm = g.getFontMetrics();
        int x = 62;
        g.drawString(p.name, x, 30);
        x += fm.stringWidth(p.name) + 8;
        String tag = active ? (p.isBot ? "BOT'S TURN" : "YOUR TURN") : (p.isBot ? "BOT" : null);
        if (rank >= 0) tag = "#" + (rank + 1);
        if (tag != null) {
            g.setFont(Theme.bodyBold(14));
            FontMetrics tf = g.getFontMetrics();
            int tw = tf.stringWidth(tag) + 14;
            g.setColor(Theme.INK);
            g.fill(new RoundRectangle2D.Double(x, 14, tw, 19, 14, 14));
            g.setColor(Color.WHITE);
            g.drawString(tag, x + 7, 28);
        }
        g.setFont(Theme.body(15));
        g.setColor(Theme.MUTED);
        g.drawString(
                p.animal.displayName()
                        + " · "
                        + p.animal.colorName()
                        + (p.isBot ? " · " + Theme.botLevelName(p.botLevel) + " bot" : "")
                        + (p.skipNextTurn ? " · skips next turn" : ""),
                62,
                50);
        int px = w - 104;
        for (int j = 0; j < 4; j++) {
            Ellipse2D e = new Ellipse2D.Double(px + j * 20, 16, 16, 16);
            g.setColor(j < done ? accent : Color.WHITE);
            g.fill(e);
            g.setColor(Theme.INK);
            g.setStroke(new BasicStroke(2));
            g.draw(e);
        }
        g.setFont(Theme.body(14));
        g.setColor(Theme.MUTED);
        String hm = done + "/4 home";
        g.drawString(hm, px + 40 - g.getFontMetrics().stringWidth(hm) / 2, 50);
        g.dispose();
    }
}
