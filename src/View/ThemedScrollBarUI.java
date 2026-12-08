package View;

import javax.swing.*;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * The scroll bar of the whole program: a slim rounded thumb on a faint rounded track, no arrow buttons, in the
 * colors of the game (cream on the dark background, plum on the cream paper). It brightens when the mouse is over
 * it or drags it. Installed for every scroll bar by {@link #install()} (called once by {@link MainFrame}), so no
 * screen shows the default grey Java scroll bar. {@link #install()} also gives the tooltips the game's colors.
 */
public class ThemedScrollBarUI extends BasicScrollBarUI {
    /** Width of a vertical bar (height of a horizontal one) in pixels. */
    static final int SIZE = 12;
    private boolean hover;

    /** Called by Swing through the UIManager entry "ScrollBarUI". */
    public static ComponentUI createUI(JComponent c) {
        return new ThemedScrollBarUI();
    }

    /** Uses this look for every scroll bar created from now on. */
    public static void install() {
        UIManager.put("ScrollBarUI", ThemedScrollBarUI.class.getName());
        UIManager.put("ScrollBar.width", SIZE);
        UIManager.put("ScrollPane.border", BorderFactory.createEmptyBorder());
        // selected text in pink instead of the default green / blue
        for (String k : new String[]{"TextField", "TextArea", "EditorPane", "PasswordField", "FormattedTextField"}) {
            UIManager.put(k + ".selectionBackground", new Color(0xF2C4D7));
            UIManager.put(k + ".selectionForeground", Theme.INK);
        }
        // tooltips in the game's colors instead of the default pale yellow
        UIManager.put("ToolTip.background", Theme.PAPER2);
        UIManager.put("ToolTip.foreground", Theme.INK);
        UIManager.put("ToolTip.font", Theme.body(14));
        UIManager.put("ToolTip.border", BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.INK, 2), BorderFactory.createEmptyBorder(5, 9, 5, 9)));
    }

    @Override
    protected void installDefaults() {
        super.installDefaults();
        scrollbar.setOpaque(false);
        scrollbar.setBorder(null);
        scrollbar.setPreferredSize(new Dimension(SIZE, SIZE));
    }

    @Override
    protected void installListeners() {
        super.installListeners();
        MouseAdapter m = new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hover = true; scrollbar.repaint(); }
            @Override public void mouseExited(MouseEvent e) { hover = false; scrollbar.repaint(); }
        };
        scrollbar.addMouseListener(m);
    }

    @Override
    protected JButton createDecreaseButton(int orientation) { return noButton(); }

    @Override
    protected JButton createIncreaseButton(int orientation) { return noButton(); }

    private static JButton noButton() {
        JButton b = new JButton();
        b.setPreferredSize(new Dimension(0, 0));
        b.setMinimumSize(new Dimension(0, 0));
        b.setMaximumSize(new Dimension(0, 0));
        b.setFocusable(false);
        return b;
    }

    @Override
    protected Dimension getMinimumThumbSize() {
        return new Dimension(SIZE, 36);
    }

    /** @return true if the bar sits on cream paper (a table, a text area, a card), false on the dark background */
    private boolean onPaper() {
        for (Component c = scrollbar.getParent(); c != null; c = c.getParent()) {
            if (c instanceof Widgets.Paper) return true;
            if (c instanceof JViewport && ((JViewport) c).getView() instanceof JTable) return true;
            if (c instanceof JRootPane || c instanceof Window) break;
        }
        Container p = scrollbar.getParent();
        if (p instanceof JScrollPane) {
            Component v = ((JScrollPane) p).getViewport().getView();
            if (v instanceof JTable || v instanceof JTextArea || v instanceof JEditorPane) return true;
        }
        return false;
    }

    @Override
    protected void paintTrack(Graphics g0, JComponent c, Rectangle r) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.quality(g);
        boolean paper = onPaper();
        g.setColor(paper ? new Color(41, 19, 39, 22) : new Color(251, 243, 227, 18));
        g.fill(bar(r, 4));
        g.dispose();
    }

    @Override
    protected void paintThumb(Graphics g0, JComponent c, Rectangle r) {
        if (r.isEmpty() || !scrollbar.isEnabled()) return;
        Graphics2D g = (Graphics2D) g0.create();
        Theme.quality(g);
        boolean paper = onPaper(), hot = hover || isDragging;
        Color base = paper ? Theme.INK : Theme.PAPER;
        g.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), hot ? 175 : paper ? 95 : 110));
        g.fill(bar(r, hot ? 2 : 3));
        g.dispose();
    }

    /** A rounded bar inside r, inset by `inset` pixels across its thickness. */
    private RoundRectangle2D bar(Rectangle r, int inset) {
        boolean vertical = scrollbar.getOrientation() == JScrollBar.VERTICAL;
        double x = r.x + (vertical ? inset : 1), y = r.y + (vertical ? 1 : inset);
        double w = r.width - (vertical ? 2 * inset : 2), h = r.height - (vertical ? 2 : 2 * inset);
        double arc = Math.min(w, h);
        return new RoundRectangle2D.Double(x, y, Math.max(0, w), Math.max(0, h), arc, arc);
    }
}
