package View;

import Controller.AppController;
import Model.*;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.geom.Ellipse2D;

/**
 * New game screen: player names, animals, Human / Bot, number of players and difficulty
 * (FR-SET-01…05). The rules themselves are in {@link GameSetup}; this screen only shows the
 * choices, a message next to each invalid player (FR-SET-05) and keeps the Start button disabled
 * until everything is valid.
 */
public class SetupPanel extends JPanel implements MainFrame.Screen {
    /** Animals in the order of the buttons on each player row. */
    private static final Animal[] ANIMAL_BUTTONS = {Animal.CAT, Animal.BIRD, Animal.RABBIT, Animal.FROG};
    private static final int ROW_WIDTH = 700;
    private static final Color SOFT_TEXT = new Color(0xE2C9DA);
    private static final Color ERROR_TEXT = new Color(0xFFB3C7);
    private static final Color NAME_LINE = new Color(0x8A6E7F);

    private final AppController app;
    private final AppController.Setup st;
    /** The message under each player row ("✓ OK" or what must be fixed). */
    private final JLabel[] msgs = new JLabel[GameSetup.MAX_PLAYERS];
    private Widgets.Ticket start;
    private JLabel startHint;

    /**
     * Creates the setup screen with the choices kept in the controller, so they are still there
     * when the user comes back to this screen.
     *
     * @param app the application controller that owns the setup state and starts the game
     */
    public SetupPanel(AppController app) {
        this.app = app;
        this.st = app.setup();
        setOpaque(false);
        setLayout(new GridBagLayout());
        build();
    }

    /** Builds the whole screen from the current choices. */
    private void build() {
        removeAll();
        JPanel col = Widgets.column();
        col.add(Widgets.left(new Widgets.Scrap("Who's playing?")));
        for (int i = 0; i < st.count; i++) {
            col.add(playerRow(i));
        }
        col.add(Box.createVerticalStrut(8));
        // number of players and difficulty share one line, so the whole screen fits a 1280×720 window without scrolling
        col.add(choicesRow());
        col.add(Box.createVerticalStrut(6));
        col.add(timersRow());

        String levelInfo = st.difficulty.info();
        if (st.difficulty == Difficulty.EASY) {
            levelInfo += ". No question squares on this level – choose Medium or Hard to answer questions.";
        }
        col.add(Box.createVerticalStrut(6));
        col.add(Widgets.left(Widgets.hint("<html><div style='width:" + Theme.css(690) + "px'>" + levelInfo + "</div></html>", true)));
        col.add(Box.createVerticalStrut(12));

        Widgets.Ticket back = Widgets.back("Back");
        back.addActionListener(e -> app.go("home"));
        start = new Widgets.Ticket("Let's play", Widgets.Ticket.Variant.LIME, Widgets.Ticket.Size.BIG, Icons.Kind.DIE, true);
        start.addActionListener(e -> {
            if (st.valid()) app.startGame();
        });
        startHint = Widgets.hint("", true);
        startHint.setHorizontalAlignment(SwingConstants.RIGHT);
        col.add(Widgets.row(10, back, Widgets.glue(), startHint, start));
        updateValidity();

        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.anchor = GridBagConstraints.CENTER;
        gc.insets = new Insets(0, 0, 0, 26);
        add(new Widgets.Picture("cat_die.png", 270), gc);
        gc.gridx = 1;
        gc.insets = new Insets(0, 0, 0, 0);
        add(col, gc);
    }

    /** Rebuilds the screen after a choice that changes its layout (count, level, animal, Human / Bot). */
    private void rebuild() {
        build();
        revalidate();
        repaint();
    }

    /** @return the line with the number-of-players buttons (2–4) and the difficulty buttons */
    private JPanel choicesRow() {
        JPanel choices = Widgets.row(10, Widgets.lbl("Players:"));
        for (int n = GameSetup.MIN_PLAYERS; n <= GameSetup.MAX_PLAYERS; n++) {
            int count = n;
            Widgets.Ticket b = new Widgets.Ticket(String.valueOf(n), Widgets.Ticket.Variant.CREAM, Widgets.Ticket.Size.SMALL);
            b.setPressedState(st.count == n);
            b.addActionListener(e -> {
                st.count = count;
                rebuild();
            });
            choices.add(Box.createHorizontalStrut(4));
            choices.add(b);
        }
        choices.add(Box.createHorizontalStrut(28));
        choices.add(Widgets.lbl("Difficulty:"));
        for (Difficulty d : Difficulty.values()) {
            Widgets.Ticket b = new Widgets.Ticket(d.label, Widgets.Ticket.Variant.CREAM, Widgets.Ticket.Size.SMALL);
            b.setPressedState(st.difficulty == d);
            b.addActionListener(e -> {
                st.difficulty = d;
                rebuild();
            });
            choices.add(Box.createHorizontalStrut(4));
            choices.add(b);
        }
        choices.add(Widgets.glue());
        return choices;
    }

    /** @return the line with the optional turn timer and question timer (bonus); "Off" is the normal rule */
    private JPanel timersRow() {
        JPanel row = Widgets.row(6, Widgets.label("Turn timer:", Theme.bodyBold(17), SOFT_TEXT));
        for (int sec : GameSetup.TURN_TIMER_OPTIONS) row.add(timerButton(sec, st.turnSeconds == sec, () -> st.turnSeconds = sec,
                sec == 0 ? "No time limit for a turn" : "A human player who does not act within " + sec + " s is played for (roll, move or continue)"));
        row.add(Box.createHorizontalStrut(22));
        row.add(Widgets.label("Question timer:", Theme.bodyBold(17), SOFT_TEXT));
        for (int sec : GameSetup.QUESTION_TIMER_OPTIONS) row.add(timerButton(sec, st.questionSeconds == sec, () -> st.questionSeconds = sec,
                sec == 0 ? "No time limit for a question" : "A question not answered within " + sec + " s counts as wrong"));
        row.add(Widgets.glue());
        return row;
    }
    private Widgets.Ticket timerButton(int sec, boolean on, Runnable choose, String tip) {
        Widgets.Ticket b = new Widgets.Ticket(sec == 0 ? "Off" : sec + " s", Widgets.Ticket.Variant.CREAM, Widgets.Ticket.Size.SMALL);
        b.setPressedState(on);
        b.setToolTipText(tip);
        b.addActionListener(e -> { choose.run(); rebuild(); });
        return b;
    }

    /**
     * One player: the animal badge, the name field, the Human / Bot toggle and the four animal
     * buttons, with the animal's name and the validation message on the line below.
     *
     * @param i index of the player
     * @return the row and its message line
     */
    private JComponent playerRow(int i) {
        JPanel wrap = Widgets.column();
        wrap.setAlignmentX(0);
        JPanel row = new JPanel(new BorderLayout(10, 0)) {
            {
                setOpaque(false);
            }

            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.quality(g);
                g.setColor(Theme.PAPER2);
                g.fill(Theme.ticket(0, 0, getWidth(), getHeight()));
                g.dispose();
            }
        };
        row.setBorder(BorderFactory.createEmptyBorder(4, 20, 4, 34));
        row.setMaximumSize(new Dimension(ROW_WIDTH, 56));
        row.setPreferredSize(new Dimension(ROW_WIDTH, 56));
        row.setAlignmentX(0);

        Widgets.Badge badge = new Widgets.Badge(st.animals[i], 44);
        JTextField name = nameField(i);

        JPanel animals = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        animals.setOpaque(false);
        // the Bot / Human toggle comes before the animal buttons so it sits on the left
        animals.add(botToggle(i));
        if (st.bots[i]) {
            animals.add(Box.createHorizontalStrut(2));
            for (int lvl = 0; lvl < 3; lvl++) {
                final int level = lvl;
                String[] labels = {"E", "M", "H"};
                String[] tips = {"Easy – random moves", "Medium – capture & safety aware", "Hard – strategic AI"};
                Widgets.Ticket b = new Widgets.Ticket(labels[lvl], Widgets.Ticket.Variant.CREAM, Widgets.Ticket.Size.SMALL);
                b.setPressedState(st.botLevels[i] == level);
                b.setToolTipText(tips[lvl]);
                b.addActionListener(e -> { st.botLevels[i] = level; rebuild(); });
                animals.add(b);
            }
        }
        animals.add(Box.createHorizontalStrut(4));
        for (Animal a : ANIMAL_BUTTONS) {
            animals.add(animalButton(i, a));
        }
        row.add(badge, BorderLayout.WEST);
        row.add(name, BorderLayout.CENTER);
        row.add(animals, BorderLayout.EAST);
        wrap.add(row);

        JLabel who = Widgets.label(st.animals[i].displayName() + " · " + st.animals[i].colorName()
                + (st.bots[i] ? " · " + Theme.botLevelName(st.botLevels[i]) + " bot" : ""), Theme.body(16), SOFT_TEXT);
        msgs[i] = Widgets.label("", Theme.body(16), SOFT_TEXT);
        msgs[i].setHorizontalAlignment(SwingConstants.RIGHT);   // an HTML label ("✓ OK") takes the spare width, so keep its text on the right
        JPanel line = Widgets.row(0, who, Widgets.glue(), msgs[i]);
        line.setBorder(BorderFactory.createEmptyBorder(0, 20, 4, 30));
        line.setMaximumSize(new Dimension(ROW_WIDTH, 26));
        wrap.add(line);
        return wrap;
    }

    /**
     * @param i index of the player
     * @return the name field; every change is stored in the setup state and checked at once
     */
    private JTextField nameField(int i) {
        JTextField name = Widgets.textField(GameSetup.MAX_NAME_LENGTH);
        name.setText(st.names[i]);
        name.setToolTipText("Player " + (i + 1) + " name");
        name.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, NAME_LINE),
                BorderFactory.createEmptyBorder(4, 6, 4, 6)));
        name.setOpaque(false);
        name.setFont(Theme.title(28));
        name.getDocument().addDocumentListener(new DocumentListener() {
            void changed() {
                st.names[i] = name.getText();
                st.touched[i] = true;
                updateValidity();
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                changed();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                changed();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                changed();
            }
        });
        return name;
    }

    /**
     * @param i index of the player
     * @return the button that switches the player between Human and Bot
     */
    private Widgets.Ticket botToggle(int i) {
        boolean bot = st.bots[i];
        Widgets.Ticket toggle = new Widgets.Ticket(
                bot ? "Bot" : "Human",
                bot ? Widgets.Ticket.Variant.LIME : Widgets.Ticket.Variant.CREAM,
                Widgets.Ticket.Size.SMALL);
        toggle.addActionListener(e -> {
            st.bots[i] = !st.bots[i];
            rebuild();
        });
        toggle.setToolTipText(bot ? "Computer-controlled – click to make Human" : "Human player – click to make Bot");
        return toggle;
    }

    /**
     * An animal button of one player. An animal held by another player is faded and disabled
     * (FR-SET-04); the player's own animal has a dark ring.
     *
     * @param i index of the player
     * @param a the animal of this button
     * @return the button
     */
    private JButton animalButton(int i, Animal a) {
        boolean taken = false;
        for (int j = 0; j < st.count; j++) {
            if (j != i && st.animals[j] == a) taken = true;
        }
        boolean chosen = st.animals[i] == a;
        boolean faded = taken;
        JButton b = new JButton() {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.quality(g);
                if (faded) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
                Widgets.paintBadge(g, a, 2, 2, 40, true);
                if (chosen) {
                    g.setColor(Theme.INK);
                    g.setStroke(new BasicStroke(3));
                    g.draw(new Ellipse2D.Double(0, 0, 43, 43));
                }
                g.dispose();
            }
        };
        b.setPreferredSize(new Dimension(44, 44));
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setEnabled(!taken);
        b.setToolTipText(a.label() + (taken ? " – taken" : ""));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> {
            st.animals[i] = a;
            rebuild();
        });
        return b;
    }

    /** @return true if every player in the game is a bot (at least one must be human) */
    private boolean allBotsSelected() {
        for (int j = 0; j < st.count; j++) {
            if (!st.bots[j]) return false;
        }
        return true;
    }

    /**
     * Updates the message of every player and the Start button (FR-SET-05). A duplicate animal is
     * shown at once, because it can appear without typing (when the player count is raised); name
     * errors are shown in bold only after the user has edited that name.
     */
    private void updateValidity() {
        for (int j = 0; j < st.count; j++) {
            if (msgs[j] == null) continue;
            String nameError = st.nameError(j);
            String animalError = st.animalError(j);
            boolean showNameError = st.touched[j] && !nameError.isEmpty();
            boolean showError = showNameError || !animalError.isEmpty();
            String text;
            if (showNameError) text = nameError;
            else if (!animalError.isEmpty()) text = animalError;
            else if (!nameError.isEmpty()) text = "Required: 1–" + GameSetup.MAX_NAME_LENGTH + " characters, no commas";
            else text = "<html>" + Theme.symbolHtml("✓") + " OK</html>";
            msgs[j].setText(text);
            msgs[j].setForeground(showError ? ERROR_TEXT : SOFT_TEXT);
            msgs[j].setFont(showError ? Theme.bodyBold(16) : Theme.body(16));
        }
        boolean ok = st.valid();
        if (start != null) start.setEnabled(ok);
        if (startHint == null) return;
        if (ok) startHint.setText("Ready! The first player will be chosen at random.");
        else if (st.hasDuplicateAnimal()) startHint.setText("Each player needs a different animal.");
        else if (allBotsSelected()) startHint.setText("At least one player must be Human, not Bot.");
        else startHint.setText("Every player needs a valid, unique name to start.");
    }
}
