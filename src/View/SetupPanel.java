package View;

import Controller.AppController;
import Model.*;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.geom.Ellipse2D;

/** New game: player names and animals, number of players and difficulty (FR-SET-01…05). */
public class SetupPanel extends JPanel implements MainFrame.Screen {
    private final AppController app; private final AppController.Setup st;
    private final JLabel[] msgs = new JLabel[4];
    private Widgets.Ticket start; private JLabel startHint;

    public SetupPanel(AppController app) {
        this.app = app; this.st = app.setup();
        setOpaque(false); setLayout(new GridBagLayout());
        build();
    }
    private void build() {
        removeAll();
        JPanel col = Widgets.column();
        col.add(Widgets.left(new Widgets.Scrap("Who's playing?")));
        for (int i = 0; i < st.count; i++) col.add(playerRow(i));
        col.add(Box.createVerticalStrut(8));

        // number of players and difficulty share one line, so the whole screen fits a 1280×720 window without scrolling
        JPanel choices = Widgets.row(10, Widgets.lbl("Players:"));
        for (int n = 2; n <= 4; n++) {
            int count = n;
            Widgets.Ticket b = new Widgets.Ticket(String.valueOf(n), Widgets.Ticket.Variant.CREAM, Widgets.Ticket.Size.SMALL);
            b.setPressedState(st.count == n);
            b.addActionListener(e -> { st.count = count; rebuild(); });
            choices.add(Box.createHorizontalStrut(4));
            choices.add(b);
        }
        choices.add(Box.createHorizontalStrut(28));
        choices.add(Widgets.lbl("Difficulty:"));
        for (Difficulty d : Difficulty.values()) {
            Widgets.Ticket b = new Widgets.Ticket(d.label, Widgets.Ticket.Variant.CREAM, Widgets.Ticket.Size.SMALL);
            b.setPressedState(st.difficulty == d);
            b.addActionListener(e -> { st.difficulty = d; rebuild(); });
            choices.add(Box.createHorizontalStrut(4));
            choices.add(b);
        }
        choices.add(Widgets.glue());
        col.add(choices);

        String levelInfo = st.difficulty.info();
        if (st.difficulty == Difficulty.EASY) levelInfo += ". No question squares on this level – choose Medium or Hard to answer questions.";
        col.add(Box.createVerticalStrut(6));
        col.add(Widgets.left(Widgets.hint("<html><div style='width:" + Theme.css(690) + "px'>" + levelInfo + "</div></html>", true)));
        col.add(Box.createVerticalStrut(12));

        Widgets.Ticket back = Widgets.back("Back");
        back.addActionListener(e -> app.go("home"));
        start = new Widgets.Ticket("Let's play", Widgets.Ticket.Variant.LIME, Widgets.Ticket.Size.BIG, Icons.Kind.DIE, true);
        start.addActionListener(e -> { if (st.valid()) app.startGame(); });
        startHint = Widgets.hint("", true);
        startHint.setHorizontalAlignment(SwingConstants.RIGHT);
        col.add(Widgets.row(10, back, Widgets.glue(), startHint, start));
        updateValidity();
        GridBagConstraints gc = new GridBagConstraints(); gc.gridx = 0; gc.anchor = GridBagConstraints.CENTER; gc.insets = new Insets(0, 0, 0, 26);
        add(new Widgets.Picture("cat_die.png", 270), gc); gc.gridx = 1; gc.insets = new Insets(0, 0, 0, 0); add(col, gc);
    }
    private void rebuild() { build(); revalidate(); repaint(); }

    private JComponent playerRow(int i) {
        JPanel wrap = Widgets.column(); wrap.setAlignmentX(0);
        JPanel row = new JPanel(new BorderLayout(10, 0)) { { setOpaque(false); }
            @Override protected void paintComponent(Graphics g0) { Graphics2D g = (Graphics2D) g0.create(); Theme.quality(g); g.setColor(Theme.PAPER2); g.fill(Theme.ticket(0, 0, getWidth(), getHeight())); g.dispose(); } };
        row.setBorder(BorderFactory.createEmptyBorder(4, 20, 4, 34)); row.setMaximumSize(new Dimension(700, 56)); row.setPreferredSize(new Dimension(700, 56)); row.setAlignmentX(0);
        Widgets.Badge badge = new Widgets.Badge(st.animals[i], 44);
        JTextField name = Widgets.textField(15); name.setText(st.names[i]); name.setToolTipText("Player " + (i + 1) + " name");
        name.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, new Color(0x8A6E7F)), BorderFactory.createEmptyBorder(4, 6, 4, 6)));
        name.setOpaque(false); name.setFont(Theme.title(28));
        JPanel animals = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0)); animals.setOpaque(false);
        // Bot/Human toggle – placed before the animal buttons so it sits on the left
        int bi = i;
        Widgets.Ticket botToggle = new Widgets.Ticket(
            st.bots[i] ? "Bot" : "Human",
            st.bots[i] ? Widgets.Ticket.Variant.LIME : Widgets.Ticket.Variant.CREAM,
            Widgets.Ticket.Size.SMALL);
        botToggle.addActionListener(e -> { st.bots[bi] = !st.bots[bi]; rebuild(); });
        botToggle.setToolTipText(st.bots[i] ? "Computer-controlled – click to make Human" : "Human player – click to make Bot");
        animals.add(botToggle);
        animals.add(Box.createHorizontalStrut(4));
        for (Animal a : new Animal[]{Animal.CAT, Animal.BIRD, Animal.RABBIT, Animal.FROG}) {
            boolean taken = false; for (int j = 0; j < st.count; j++) if (j != i && st.animals[j] == a) taken = true;
            boolean chosen = st.animals[i] == a; boolean tk = taken;
            JButton b = new JButton() { @Override protected void paintComponent(Graphics g0) { Graphics2D g = (Graphics2D) g0.create(); Theme.quality(g);
                if (tk) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
                Widgets.paintBadge(g, a, 2, 2, 40, true); if (chosen) { g.setColor(Theme.INK); g.setStroke(new BasicStroke(3)); g.draw(new Ellipse2D.Double(0, 0, 43, 43)); } g.dispose(); } };
            b.setPreferredSize(new Dimension(44, 44)); b.setContentAreaFilled(false); b.setBorderPainted(false); b.setFocusPainted(false); b.setEnabled(!taken);
            b.setToolTipText(a.label() + (taken ? " – taken" : "")); b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            b.addActionListener(e -> { st.animals[i] = a; rebuild(); });
            animals.add(b);
        }
        row.add(badge, BorderLayout.WEST); row.add(name, BorderLayout.CENTER); row.add(animals, BorderLayout.EAST);
        wrap.add(row);
        JLabel who = Widgets.label(st.animals[i].displayName() + " · " + st.animals[i].colorName(), Theme.body(16), new Color(0xE2C9DA));
        msgs[i] = Widgets.label("", Theme.body(16), new Color(0xE2C9DA));
        msgs[i].setHorizontalAlignment(SwingConstants.RIGHT);   // an HTML label ("✓ OK") takes the spare width, so keep its text on the right
        JPanel line = Widgets.row(0, who, Widgets.glue(), msgs[i]); line.setBorder(BorderFactory.createEmptyBorder(0, 20, 4, 30)); line.setMaximumSize(new Dimension(700, 26));
        wrap.add(line);
        name.getDocument().addDocumentListener(new DocumentListener() {
            void ch() { st.names[i] = name.getText(); st.touched[i] = true; updateValidity(); }
            public void insertUpdate(DocumentEvent e) { ch(); } public void removeUpdate(DocumentEvent e) { ch(); } public void changedUpdate(DocumentEvent e) { ch(); }
        });
        return wrap;
    }
    private boolean allBotsSelected() {
        for (int j = 0; j < st.count; j++) if (!st.bots[j]) return false;
        return true;
    }
    private int countNameErrors() {
        int errs = 0; for (int j = 0; j < st.count; j++) if (!st.nameError(j).isEmpty()) errs++; return errs;
    }
    private void updateValidity() {
        for (int j = 0; j < st.count; j++) if (msgs[j] != null) {
            String e = st.nameError(j);
            msgs[j].setText(e.isEmpty() ? "<html>" + Theme.symbolHtml("✓") + " OK</html>" : st.touched[j] ? e : "Required: 1–15 characters, no commas");
            msgs[j].setForeground(st.touched[j] && !e.isEmpty() ? new Color(0xFFB3C7) : new Color(0xE2C9DA));
            msgs[j].setFont(st.touched[j] && !e.isEmpty() ? Theme.bodyBold(16) : Theme.body(16));
        }
        boolean ok = st.valid();
        if (start != null) start.setEnabled(ok);
        if (startHint != null) startHint.setText(ok ? "Ready! The first player will be chosen at random."
            : allBotsSelected() ? "At least one player must be Human, not Bot."
            : "Every player needs a valid, unique name to start.");
    }
}
