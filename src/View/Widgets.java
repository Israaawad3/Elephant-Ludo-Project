package View;

import Model.Animal;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;

/** Reusable components of the Elephant look: ticket buttons, torn paper, scrap titles, badges, fields. */
public final class Widgets {
    private Widgets() {}

    /* ---------- ticket button (.ticket) ---------- */
    /**
     * The game's button: a ticket shape with a title-font label and an optional icon. It lifts slightly under
     * the mouse, shows a dashed focus ring, and can stay "pressed" to mark the selected option in a group.
     */
    public static class Ticket extends JButton {
        /** Fill color of a ticket: cream (normal), lime (main action) or pink (leaving / warning actions). */
        public enum Variant {
            CREAM,
            LIME,
            PINK
        }

        /** Height and font size of a ticket. */
        public enum Size {
            SMALL,
            NORMAL,
            BIG
        }

        private final Variant variant;
        private final Size size;
        private final Icons.Kind icon;
        private final boolean iconAfter;
        private boolean pressedState, onPaper, hover;
        private int leftPad;

        /**
         * Reserves space on the left of the label, for something painted over the button (an animal badge).
         *
         * @param p extra left padding in pixels
         * @return this ticket, for chaining
         */
        public Ticket leftPad(int p) {
            leftPad = p;
            return this;
        }

        /**
         * Creates a ticket button with an icon.
         *
         * @param text label (shown in capitals)
         * @param v fill color
         * @param s size
         * @param icon icon to draw, or {@link Icons.Kind#NONE}
         * @param iconAfter true to draw the icon after the text, false before it
         */
        public Ticket(String text, Variant v, Size s, Icons.Kind icon, boolean iconAfter) {
            super(text.toUpperCase());
            this.variant = v;
            this.size = s;
            this.icon = icon;
            this.iconAfter = iconAfter;
            setFont(Theme.title(s == Size.BIG ? 38 : s == Size.SMALL ? 22 : 26));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(
                    new MouseAdapter() {
                        @Override
                        public void mouseEntered(MouseEvent e) {
                            hover = true;
                            repaint();
                        }

                        @Override
                        public void mouseExited(MouseEvent e) {
                            hover = false;
                            repaint();
                        }
                    });
        }

        /** Creates a ticket button without an icon. */
        public Ticket(String text, Variant v, Size s) {
            this(text, v, s, Icons.Kind.NONE, false);
        }

        /**
         * Uses the darker cream that stays visible on a paper background (a cream ticket would disappear on it).
         *
         * @return this ticket, for chaining
         */
        public Ticket onPaper() {
            onPaper = true;
            return this;
        }

        /**
         * Marks this ticket as the selected option of a group (lime with a dark frame), for example the chosen
         * number of players or difficulty.
         */
        public void setPressedState(boolean b) {
            pressedState = b;
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            int padX = size == Size.BIG ? 36 : size == Size.SMALL ? 18 : 26,
                    h = size == Size.BIG ? 66 : size == Size.SMALL ? 44 : 48;
            int iconW =
                    icon == Icons.Kind.NONE
                            ? 0
                            : (size == Size.BIG ? 34 : 26) + (getText().isEmpty() ? 0 : 10);
            int minW = size == Size.BIG ? 190 : size == Size.NORMAL ? 120 : 0;
            return new Dimension(
                    Math.max(minW, fm.stringWidth(getText()) + padX * 2 + iconW + leftPad), h);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.quality(g);
            int w = getWidth(), h = getHeight();
            boolean en = isEnabled();
            if (en && hover) g.translate(0, -2);
            Color bg =
                    !en
                            ? Theme.DISABLED
                            : pressedState
                                    ? Theme.LIME
                                    : variant == Variant.LIME
                                            ? Theme.LIME
                                            : variant == Variant.PINK
                                                    ? Theme.PINK
                                                    : onPaper ? Theme.PAPER_BTN : Theme.CREAM;
            Shape s = Theme.ticket(0, 2, w, h - 4);
            g.setColor(bg);
            g.fill(s);
            if (pressedState && en) {
                g.setClip(s);
                g.setColor(Theme.INK);
                g.setStroke(new BasicStroke(6));
                g.draw(s);
                g.setClip(null);
            }
            Color fg = en ? Theme.INK : Theme.DISABLED_TEXT;
            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            int iconS = icon == Icons.Kind.NONE ? 0 : (size == Size.BIG ? 34 : 26),
                    gap = iconS > 0 && !getText().isEmpty() ? 10 : 0;
            int tw = fm.stringWidth(getText()),
                    total = tw + iconS + gap,
                    x = leftPad + (w - leftPad - total) / 2,
                    ty = (h + fm.getAscent() - fm.getDescent()) / 2 + 1;
            g.setColor(fg);
            if (!iconAfter) {
                Icons.draw(g, icon, x, (h - iconS) / 2.0, iconS, fg);
                x += iconS + gap;
            }
            g.drawString(getText(), x, ty);
            if (iconAfter) Icons.draw(g, icon, x + tw + gap, (h - iconS) / 2.0, iconS, fg);
            if (isFocusOwner()) {
                g.setColor(Theme.INK);
                g.setStroke(
                        new BasicStroke(
                                2f,
                                BasicStroke.CAP_BUTT,
                                BasicStroke.JOIN_MITER,
                                10,
                                new float[] {5, 4},
                                0));
                g.draw(new Rectangle2D.Double(8, 9, w - 16, h - 18));
            }
            g.dispose();
        }
    }

    /** Shortcut for {@code new Ticket(t, v, s)}. */
    public static Ticket ticket(String t, Ticket.Variant v, Ticket.Size s) {
        return new Ticket(t, v, s);
    }

    /** A small cream "Back" style ticket with a left arrow. */
    public static Ticket back(String t) {
        return new Ticket(t, Ticket.Variant.CREAM, Ticket.Size.SMALL, Icons.Kind.BACK, false);
    }

    /* ---------- torn paper (.paper / .msg) ---------- */
    /** A panel drawn as a sheet of torn paper; screens and cards place their content on it. */
    public static class Paper extends JPanel {
        private final Color color;

        /**
         * @param color paper color
         * @param pad inner margin in pixels
         */
        public Paper(Color color, int pad) {
            this.color = color;
            setOpaque(false);
            setBorder(new EmptyBorder(pad, pad + 2, pad, pad + 2));
            setForeground(Theme.INK);
        }

        /** Cream paper with the standard margin. */
        public Paper() {
            this(Theme.PAPER, 26);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.quality(g);
            g.setColor(color);
            g.fill(Theme.torn(0, 0, getWidth(), getHeight()));
            g.dispose();
        }
    }

    /* ---------- scrap title (.scrap) ---------- */
    /** A screen or card title on a slightly rotated colored paper scrap ("WHO'S PLAYING?"). */
    public static class Scrap extends JComponent {
        private final String text;
        private final Color color;
        private final float size;

        /**
         * @param text title (shown in capitals)
         * @param color scrap color
         * @param size font size
         */
        public Scrap(String text, Color color, float size) {
            this.text = text.toUpperCase();
            this.color = color;
            this.size = size;
            setFont(Theme.title(size));
            setAlignmentX(Component.LEFT_ALIGNMENT);
        }

        /** A pink scrap title in the standard size. */
        public Scrap(String text) {
            this(text, Theme.PINK, 44);
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            int px = size > 40 ? 26 : 18;
            return new Dimension(
                    fm.stringWidth(text) + px * 2 + 10, (int) (size * 1.0) + (size > 40 ? 26 : 18));
        }

        @Override
        public Dimension getMaximumSize() {
            return getPreferredSize();
        }

        @Override
        public Dimension getMinimumSize() {
            return getPreferredSize();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.quality(g);
            int w = getWidth(), h = getHeight();
            g.rotate(Math.toRadians(-1.5), w / 2.0, h / 2.0);
            g.setColor(color);
            g.fill(Theme.ticket(4, 3, w - 8, h - 6));
            g.setColor(Theme.INK);
            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            g.drawString(
                    text,
                    (w - fm.stringWidth(text)) / 2,
                    (h + fm.getAscent() - fm.getDescent()) / 2 + 2);
            g.dispose();
        }
    }

    /* ---------- animal badge (.badge) ---------- */
    /**
     * A round badge with a player's animal symbol on its pastel color. The symbol makes players distinguishable
     * without relying on color alone.
     */
    public static class Badge extends JComponent {
        private Animal animal;
        private final int size;

        /**
         * @param a the animal to show
         * @param size diameter in pixels
         */
        public Badge(Animal a, int size) {
            this.animal = a;
            this.size = size;
            setPreferredSize(new Dimension(size, size));
            setMinimumSize(new Dimension(size, size));
            setMaximumSize(new Dimension(size, size));
            setToolTipText(a.label());
        }

        /** Changes the animal shown and its tooltip. */
        public void setAnimal(Animal a) {
            animal = a;
            setToolTipText(a.label());
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            paintBadge((Graphics2D) g0, animal, 0, 0, Math.min(getWidth(), getHeight()), true);
        }
    }

    /**
     * Paints an animal badge (see {@link Badge}) anywhere, for example inside a button or a table row.
     *
     * @param g0 where to paint (not modified)
     * @param a the animal
     * @param x left edge
     * @param y top edge
     * @param s diameter
     * @param border true to draw a dark outline
     */
    public static void paintBadge(
            Graphics2D g0, Animal a, double x, double y, double s, boolean border) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.quality(g);
        Ellipse2D e = new Ellipse2D.Double(x + 1, y + 1, s - 2, s - 2);
        g.setColor(Theme.pastel(a));
        g.fill(e);
        if (border) {
            g.setColor(Theme.INK);
            g.setStroke(new BasicStroke(2f));
            g.draw(e);
        }
        Icons.symbol(g, a, x + s * 0.2, y + s * 0.2, s * 0.6, Theme.INK);
        g.dispose();
    }

    /* ---------- labels, notes, fields ---------- */
    /**
     * Creates a label.
     *
     * @param html plain text, or HTML starting with {@code <html>}
     * @param f font
     * @param c text color
     */
    public static JLabel label(String html, Font f, Color c) {
        JLabel l = new JLabel(html);
        l.setFont(f);
        l.setForeground(c);
        return l;
    }

    /**
     * A small hint text.
     *
     * @param light true for the light pink used on the dark background, false for gray on paper
     */
    public static JLabel hint(String t, boolean light) {
        return label(t, Theme.body(16), light ? new Color(0xE2C9DA) : Theme.MUTED);
    }

    /** A pink capital title-font label for the dark background, such as "PLAYERS:". */
    public static JLabel lbl(String t) {
        return label(t.toUpperCase(), Theme.title(28), Theme.PINK);
    }

    /** A message box with a dashed rounded frame, colored by its kind (information, error or warning). */
    public static class Note extends JPanel {
        private final JLabel text;
        private Color bg, border;
        private String raw = "";
        private int textWidth = 560;

        /**
         * Sets the width at which the text wraps.
         *
         * @param w width in CSS pixels (converted with {@link Theme#css} so it is the same on every platform)
         * @return this note, for chaining
         */
        public Note width(int w) {
            textWidth = w;
            setText(raw);
            return this;
        }

        /**
         * @param html the message (may contain HTML tags such as {@code <b>})
         * @param kind "info" (teal), "err" (red) or anything else (yellow warning)
         */
        public Note(String html, String kind) {
            setOpaque(false);
            setLayout(new BorderLayout());
            setBorder(new EmptyBorder(10, 12, 10, 12));
            text = new JLabel();
            text.setFont(Theme.body(16));
            add(text);
            setKind(kind);
            setText(html);
        }

        /** Replaces the message (HTML allowed); it wraps at the note's width. */
        public void setText(String html) {
            raw = html;
            text.setText(
                    "<html><div style='width:"
                            + Theme.css(textWidth)
                            + "px'>"
                            + html
                            + "</div></html>");
        }

        /** Changes the colors: "info", "err", or anything else for a warning. */
        public void setKind(String kind) {
            switch (kind) {
                case "info":
                    bg = new Color(0xE9F6F5);
                    border = new Color(0x3D9995);
                    text.setForeground(new Color(0x1D4B49));
                    break;
                case "err":
                    bg = new Color(0xF6D6D2);
                    border = Theme.BAD;
                    text.setForeground(Theme.BAD);
                    break;
                default:
                    bg = new Color(0xFFF3C4);
                    border = new Color(0xB08A1A);
                    text.setForeground(new Color(0x4D3B00));
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.quality(g);
            RoundRectangle2D r =
                    new RoundRectangle2D.Double(1, 1, getWidth() - 3, getHeight() - 3, 14, 14);
            g.setColor(bg);
            g.fill(r);
            g.setColor(border);
            g.setStroke(
                    new BasicStroke(
                            2f,
                            BasicStroke.CAP_BUTT,
                            BasicStroke.JOIN_MITER,
                            10,
                            new float[] {6, 4},
                            0));
            g.draw(r);
            g.dispose();
        }
    }

    /** Repaints a field when it gains or loses the keyboard focus, so its frame color follows the focus. */
    static final java.awt.event.FocusListener REPAINT_ON_FOCUS = new java.awt.event.FocusAdapter() {
        @Override public void focusGained(java.awt.event.FocusEvent e) { e.getComponent().repaint(); }
        @Override public void focusLost(java.awt.event.FocusEvent e) { e.getComponent().repaint(); }
    };

    /** The rounded dark frame of input fields and dropdowns (pink while the field has the keyboard focus). */
    public static Border fieldBorder() {
        return new CompoundBorder(
                new AbstractBorder() {
                    @Override
                    public void paintBorder(Component c, Graphics g0, int x, int y, int w, int h) {
                        Graphics2D g = (Graphics2D) g0.create();
                        Theme.quality(g);
                        boolean focus = c.isFocusOwner() || (c instanceof JComboBox && ((JComboBox<?>) c).isPopupVisible());
                        g.setColor(focus ? Theme.PINK.darker() : Theme.INK);       // the field being typed in is outlined in pink
                        g.setStroke(new BasicStroke(focus ? 2.6f : 2f));
                        g.draw(new RoundRectangle2D.Double(x + 1, y + 1, w - 3, h - 3, 16, 16));
                        g.dispose();
                    }

                    @Override
                    public Insets getBorderInsets(Component c) {
                        return new Insets(3, 3, 3, 3);
                    }
                },
                new EmptyBorder(6, 10, 6, 10));
    }

    /**
     * Gives an input component the game's field look (font, colors, rounded frame).
     *
     * @return the same component, for chaining
     */
    public static <T extends JComponent> T styleField(T f) {
        f.setFont(Theme.body(17));
        f.setBackground(Theme.FIELD);
        f.setForeground(Theme.INK);
        f.setBorder(fieldBorder());
        f.setOpaque(true);
        if (f instanceof JTextField) ((JTextField) f).setCaretColor(Theme.INK);
        f.addFocusListener(REPAINT_ON_FOCUS);
        return f;
    }

    /**
     * A styled text field that refuses input beyond {@code maxLen} characters (typed or pasted).
     *
     * @param maxLen maximum number of characters
     */
    public static JTextField textField(int maxLen) {
        JTextField t = styleField(new JTextField());
        ((AbstractDocument) t.getDocument()).setDocumentFilter(new MaxLen(maxLen));
        t.setPreferredSize(new Dimension(200, 46));
        return t;
    }

    /** Document filter that cuts typed or pasted text so the document never exceeds a maximum length. */
    public static class MaxLen extends DocumentFilter {
        private final int max;

        /** @param max maximum number of characters in the document */
        public MaxLen(int max) {
            this.max = max;
        }

        @Override
        public void insertString(FilterBypass fb, int off, String s, AttributeSet a)
                throws BadLocationException {
            if (fb.getDocument().getLength() + s.length() <= max) super.insertString(fb, off, s, a);
            else
                super.insertString(
                        fb,
                        off,
                        s.substring(0, Math.max(0, max - fb.getDocument().getLength())),
                        a);
        }

        @Override
        public void replace(FilterBypass fb, int off, int len, String s, AttributeSet a)
                throws BadLocationException {
            int room = max - fb.getDocument().getLength() + len;
            if (s != null && s.length() > room) s = s.substring(0, Math.max(0, room));
            super.replace(fb, off, len, s, a);
        }
    }

    /** A dropdown with the game's field look and a drawn arrow (see {@link ComboUI}). */
    public static <E> JComboBox<E> combo(E[] items) {
        JComboBox<E> c = new JComboBox<>(items);
        c.setUI(new ComboUI());
        c.setFont(Theme.body(17));
        c.setBackground(Theme.FIELD);
        c.setForeground(Theme.INK);
        c.setBorder(fieldBorder());
        c.setOpaque(false);
        c.setPreferredSize(new Dimension(170, 46));
        c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        c.addFocusListener(REPAINT_ON_FOCUS);
        c.setRenderer(new DefaultListCellRenderer() {                         // roomy rows in the open list; the closed box keeps its look
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean sel, boolean f) {
                super.getListCellRendererComponent(l, v, i, sel, false);
                if (i >= 0) {
                    setBorder(new EmptyBorder(8, 12, 8, 12));
                    setFont(sel ? Theme.bodyBold(17) : Theme.body(17));
                    setBackground(sel ? Theme.PINK : Theme.FIELD);
                    setForeground(Theme.INK);
                }
                return this;
            }
        });
        return c;
    }

    /* ---------- tables like the prototype (.tbl): no grid, dashed row lines, transparent on paper ---------- */
    static final Color ROW_LINE = new Color(0xB49CA9);

    /**
     * A dashed line under a table cell, as between the prototype's table rows.
     *
     * @param padLeft space before the cell text, in pixels
     */
    public static Border dashedBottom(int padLeft) {
        return new CompoundBorder(
                new AbstractBorder() {
                    @Override
                    public void paintBorder(Component c, Graphics g0, int x, int y, int w, int h) {
                        Graphics2D g = (Graphics2D) g0.create();
                        g.setColor(ROW_LINE);
                        g.setStroke(
                                new BasicStroke(
                                        1.5f,
                                        BasicStroke.CAP_BUTT,
                                        BasicStroke.JOIN_MITER,
                                        10,
                                        new float[] {4, 3},
                                        0));
                        g.drawLine(x, y + h - 1, x + w, y + h - 1);
                        g.dispose();
                    }

                    @Override
                    public Insets getBorderInsets(Component c) {
                        return new Insets(0, 0, 2, 0);
                    }
                },
                new EmptyBorder(0, padLeft, 0, 8));
    }

    /** Table cell look: transparent on paper, dashed row line, a tooltip with the full text of cut-off cells. */
    public static class CellRenderer extends javax.swing.table.DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable t, Object v, boolean sel, boolean f, int r, int c) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, sel, false, r, c);
            l.setBorder(dashedBottom(12));
            l.setFont(Theme.body(17));
            l.setForeground(Theme.INK);
            l.setOpaque(sel);
            l.setBackground(new Color(0xF3F9D6));
            l.setHorizontalAlignment(LEFT);
            l.setToolTipText(v == null ? null : String.valueOf(v));
            return l;
        }
    }

    /** level cell drawn as a rounded pill: "E · Easy" */
    public static class LevelPill extends javax.swing.table.DefaultTableCellRenderer {
        private Model.Difficulty level;
        private boolean sel;

        @Override
        public Component getTableCellRendererComponent(
                JTable t, Object v, boolean s, boolean f, int r, int c) {
            super.getTableCellRendererComponent(t, v, s, false, r, c);
            String txt = String.valueOf(v);
            level =
                    txt.contains("Easy")
                            ? Model.Difficulty.EASY
                            : txt.contains("Medium")
                                    ? Model.Difficulty.MEDIUM
                                    : Model.Difficulty.HARD;
            sel = s;
            setText(level.letter + " · " + level.label);
            setFont(Theme.bodyBold(17));
            setForeground(Theme.INK);
            setOpaque(false);
            setBorder(dashedBottom(12));
            return this;
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.quality(g);
            if (sel) {
                g.setColor(new Color(0xF3F9D6));
                g.fillRect(0, 0, getWidth(), getHeight());
            }
            FontMetrics fm = g.getFontMetrics(getFont());
            int w = fm.stringWidth(getText()) + 24, h = 30, x = 10, y = (getHeight() - h) / 2;
            java.awt.geom.RoundRectangle2D rr =
                    new java.awt.geom.RoundRectangle2D.Double(x, y, w, h, h, h);
            g.setColor(Theme.level(level));
            g.fill(rr);
            g.setColor(Theme.INK);
            g.setStroke(new BasicStroke(1.5f));
            g.draw(rr);
            g.setFont(getFont());
            g.drawString(getText(), x + 12, y + h / 2 + fm.getAscent() / 2 - 2);
            g.setColor(ROW_LINE);
            g.setStroke(
                    new BasicStroke(
                            1.5f,
                            BasicStroke.CAP_BUTT,
                            BasicStroke.JOIN_MITER,
                            10,
                            new float[] {4, 3},
                            0));
            g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            g.dispose();
        }
    }

    /** Client property of a paper table: the row under the mouse, highlighted by the viewport. */
    private static final String HOVER_ROW = "ludo.hoverRow";

    /** Applies the prototype table look and returns a transparent scroll pane sized to its rows. */
    public static JScrollPane paperTable(JTable t, int rowHeight, int maxHeight) {
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 0));
        t.setOpaque(false);
        t.setRowHeight(rowHeight);
        t.setDefaultRenderer(Object.class, new CellRenderer());
        t.setFillsViewportHeight(false);
        t.setFocusable(false);
        t.setSelectionBackground(new Color(0xF3F9D6));
        t.setSelectionForeground(Theme.INK);
        javax.swing.table.JTableHeader th = t.getTableHeader();
        th.setOpaque(false);
        th.setReorderingAllowed(false);
        th.setBackground(Theme.PAPER);
        th.setDefaultRenderer(
                (tb, v, s, f, r, c) -> {
                    JLabel l = new JLabel(String.valueOf(v));
                    l.setFont(Theme.bodyBold(17));
                    l.setForeground(Theme.INK);
                    l.setBorder(dashedBottom(12));
                    l.setPreferredSize(new Dimension(10, 46));
                    return l;
                });
        JScrollPane sp =
                new JScrollPane(t) {
                    @Override
                    public Dimension getPreferredSize() {
                        Dimension d = super.getPreferredSize();
                        int h = 50 + t.getRowCount() * rowHeight + 4;
                        return new Dimension(d.width, Math.min(maxHeight, h));
                    }

                    @Override
                    public Dimension getMaximumSize() {
                        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
                    }
                };
        JViewport vp =                                                             // paints a soft highlight behind the row under the mouse
                new JViewport() {
                    @Override
                    protected void paintComponent(Graphics g0) {
                        super.paintComponent(g0);
                        Object h = t.getClientProperty(HOVER_ROW);
                        int r = h instanceof Integer ? (Integer) h : -1;
                        if (r < 0 || r >= t.getRowCount()) return;
                        Rectangle rr = t.getCellRect(r, 0, true);
                        Point p = SwingUtilities.convertPoint(t, 0, rr.y, this);
                        Graphics2D g = (Graphics2D) g0.create();
                        Theme.quality(g);
                        g.setColor(new Color(255, 252, 244, 190));
                        g.fill(new RoundRectangle2D.Double(p.x + 2, p.y + 3, t.getWidth() - 4, rr.height - 6, 14, 14));
                        g.dispose();
                    }
                };
        vp.setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        vp.setView(t);
        sp.setViewport(vp);
        MouseAdapter hover =
                new MouseAdapter() {
                    @Override
                    public void mouseMoved(MouseEvent e) {
                        int r = t.rowAtPoint(e.getPoint());
                        if (!Integer.valueOf(r).equals(t.getClientProperty(HOVER_ROW))) { t.putClientProperty(HOVER_ROW, r); vp.repaint(); }
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        t.putClientProperty(HOVER_ROW, -1);
                        vp.repaint();
                    }
                };
        t.addMouseMotionListener(hover);
        t.addMouseListener(hover);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setViewportBorder(null);
        th.setBorder(null);
        t.setBorder(null);
        sp.setColumnHeaderView(th);
        if (sp.getColumnHeader() != null) sp.getColumnHeader().setOpaque(false);
        sp.setAlignmentX(Component.LEFT_ALIGNMENT);
        sp.getVerticalScrollBar().setUnitIncrement(18);
        return sp;
    }

    /* ---------- dropdown like the prototype (.inp select) ---------- */
    /** Dropdown look: rounded field background and a simple drawn arrow instead of the system button. */
    public static class ComboUI extends javax.swing.plaf.basic.BasicComboBoxUI {
        @Override
        protected JButton createArrowButton() {
            JButton b =
                    new JButton() {
                        @Override
                        protected void paintComponent(Graphics g0) {
                            Graphics2D g = (Graphics2D) g0.create();
                            Theme.quality(g);
                            g.setColor(Theme.INK);
                            g.setStroke(
                                    new BasicStroke(
                                            2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                            int cx = getWidth() / 2 - 4, cy = getHeight() / 2;
                            g.drawLine(cx - 5, cy - 3, cx, cy + 3);
                            g.drawLine(cx, cy + 3, cx + 5, cy - 3);
                            g.dispose();
                        }
                    };
            b.setContentAreaFilled(false);
            b.setBorderPainted(false);
            b.setFocusPainted(false);
            b.setOpaque(false);
            b.setPreferredSize(new Dimension(30, 30));
            return b;
        }

        /** The open list: cream rows with padding, the hovered row in pink, a dark rounded frame. */
        @Override
        protected javax.swing.plaf.basic.ComboPopup createPopup() {
            javax.swing.plaf.basic.BasicComboPopup p = new javax.swing.plaf.basic.BasicComboPopup(comboBox);
            p.setBorder(new CompoundBorder(BorderFactory.createLineBorder(Theme.INK, 2), new EmptyBorder(4, 0, 4, 0)));
            JList<Object> list = p.getList();
            list.setBackground(Theme.FIELD);
            list.setForeground(Theme.INK);
            list.setSelectionBackground(Theme.PINK);
            list.setSelectionForeground(Theme.INK);
            list.setFont(Theme.body(17));
            return p;
        }

        @Override
        public void paintCurrentValueBackground(Graphics g, Rectangle r, boolean focus) {
            g.setColor(Theme.FIELD);
            g.fillRect(r.x, r.y, r.width, r.height);
        }

        @Override
        public void paint(Graphics g0, JComponent c) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.quality(g);
            g.setColor(Theme.FIELD);
            g.fill(
                    new java.awt.geom.RoundRectangle2D.Double(
                            2, 2, c.getWidth() - 4, c.getHeight() - 4, 16, 16));
            g.dispose();
            super.paint(g0, c);
        }
    }

    /** radio button drawn like the prototype's 24 px radio */
    public static class RadioIcon implements Icon {
        private final boolean on;

        /** @param on true for the selected (filled) state */
        public RadioIcon(boolean on) {
            this.on = on;
        }

        @Override
        public int getIconWidth() {
            return 24;
        }

        @Override
        public int getIconHeight() {
            return 24;
        }

        @Override
        public void paintIcon(Component c, Graphics g0, int x, int y) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.quality(g);
            g.setColor(Color.WHITE);
            g.fillOval(x + 1, y + 1, 22, 22);
            g.setColor(Theme.INK);
            g.setStroke(new BasicStroke(2f));
            g.drawOval(x + 1, y + 1, 22, 22);
            if (on) g.fillOval(x + 6, y + 6, 12, 12);
            g.dispose();
        }
    }

    /** A radio button drawn with {@link RadioIcon} (used to mark the correct answer of a question). */
    public static JRadioButton radio() {
        JRadioButton r = new JRadioButton();
        r.setOpaque(false);
        r.setIcon(new RadioIcon(false));
        r.setSelectedIcon(new RadioIcon(true));
        r.setFocusPainted(false);
        r.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return r;
    }

    /* ---------- layout helpers ---------- */
    /**
     * A transparent left-aligned horizontal row.
     *
     * @param gap space between the components, in pixels
     * @param cs the components, left to right ({@link #glue()} pushes the rest to the right)
     */
    public static JPanel row(int gap, Component... cs) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.X_AXIS));
        for (int i = 0; i < cs.length; i++) {
            if (i > 0 && gap > 0) p.add(Box.createHorizontalStrut(gap));
            p.add(cs[i]);
        }
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        return p;
    }

    /** A transparent vertical column (children should all use left alignment, see {@link #left}). */
    public static JPanel column() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        return p;
    }

    /** Flexible empty space in a {@link #row}; it takes all the free width. */
    public static Component glue() {
        return Box.createHorizontalGlue();
    }

    /**
     * Left-aligns a component for a {@link #column}. Mixed alignments in one column make Swing cut off children.
     *
     * @return the same component, for chaining
     */
    public static <T extends JComponent> T left(T c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    /** Image that keeps its aspect ratio, optionally rotated, inside a paper frame for portraits. */
    public static class Picture extends JComponent {
        private final java.awt.image.BufferedImage img;
        private final int maxW;

        /**
         * @param name image file in {@code resources/art}
         * @param maxW width in pixels; the height follows the image's aspect ratio
         */
        public Picture(String name, int maxW) {
            img = Theme.image(name);
            this.maxW = maxW;
            int h = img.getWidth() == 0 ? 10 : img.getHeight() * maxW / img.getWidth();
            setPreferredSize(new Dimension(maxW, h));
            setMinimumSize(new Dimension(maxW, h));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.quality(g);
            double s =
                    Math.min(
                            getWidth() / (double) img.getWidth(),
                            getHeight() / (double) img.getHeight());
            int w = (int) (img.getWidth() * s), h = (int) (img.getHeight() * s);
            g.drawImage(img, (getWidth() - w) / 2, (getHeight() - h) / 2, w, h, null);
            g.dispose();
        }
    }

    /**
     * Asks for a file with the operating system's own file window (Finder on macOS, Explorer on Windows) instead of
     * the plain Swing file chooser.
     *
     * @param owner a component of the window
     * @param title title of the file window
     * @param save true to save a file, false to open one
     * @param name suggested file name when saving (may be null)
     * @param ext the file extension to show when opening, for example "csv" (may be null)
     * @return the chosen file, or null if the user cancelled
     */
    public static java.io.File chooseFile(Component owner, String title, boolean save, String name, String ext) {
        Window w = SwingUtilities.getWindowAncestor(owner);
        FileDialog d = w instanceof Frame ? new FileDialog((Frame) w, title, save ? FileDialog.SAVE : FileDialog.LOAD)
                : new FileDialog((Frame) null, title, save ? FileDialog.SAVE : FileDialog.LOAD);
        if (name != null) d.setFile(name);
        if (!save && ext != null) d.setFilenameFilter((dir, n) -> n.toLowerCase().endsWith("." + ext));
        d.setVisible(true);
        if (d.getFile() == null) return null;
        java.io.File f = new java.io.File(d.getDirectory(), d.getFile());
        if (save && ext != null && !f.getName().toLowerCase().endsWith("." + ext)) f = new java.io.File(f.getParentFile(), f.getName() + "." + ext);
        return f;
    }
}
