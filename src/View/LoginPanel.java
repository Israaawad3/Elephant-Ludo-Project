package View;

import Controller.AppController;
import Model.AdminAccount;
import javax.swing.*;
import java.awt.*;

/** Administrator login with lockout after 3 failures (FR-AUT-01…03). */
public class LoginPanel extends JPanel implements MainFrame.Screen {
    private final Timer lockTimer;
    public LoginPanel(AppController app) {
        setOpaque(false); setLayout(new GridBagLayout());
        JPanel col = Widgets.column();
        col.add(Widgets.left(new Widgets.Scrap("Administrator login")));
        Widgets.Paper form = new Widgets.Paper() { @Override public Dimension getPreferredSize() { Dimension d = super.getPreferredSize(); return new Dimension(Math.max(d.width, 540), d.height); } }; JPanel f = Widgets.column(); form.setLayout(new BorderLayout()); form.add(f); form.setAlignmentX(0); form.setMaximumSize(new Dimension(520, 520));
        f.add(Widgets.left(Widgets.hint("Only the administrator can manage the question bank.", false))); f.add(Box.createVerticalStrut(10));
        JTextField user = Widgets.textField(40); JPasswordField pw = Widgets.styleField(new JPasswordField()); pw.setPreferredSize(new Dimension(200, 46));
        f.add(Widgets.left(Widgets.label("Username", Theme.bodyBold(17), Theme.INK))); f.add(Widgets.left(user)); f.add(Box.createVerticalStrut(12));
        f.add(Widgets.left(Widgets.label("Password", Theme.bodyBold(17), Theme.INK))); f.add(Widgets.left(pw)); f.add(Box.createVerticalStrut(8));
        user.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46)); pw.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        JLabel err = Widgets.label(" ", Theme.bodyBold(16), Theme.BAD); f.add(Widgets.left(err));
        Widgets.Ticket back = Widgets.back("Main menu"); back.onPaper(); back.addActionListener(e -> app.go("home"));
        Widgets.Ticket login = new Widgets.Ticket("Log in", Widgets.Ticket.Variant.LIME, Widgets.Ticket.Size.NORMAL);
        f.add(Box.createVerticalStrut(10)); f.add(Widgets.row(10, back, Widgets.glue(), login)); f.add(Box.createVerticalStrut(14));
        Widgets.Note note = new Widgets.Note("<b>For testers:</b> username <code>admin</code>, password <code>ludo2026</code>.<br>Only a salted SHA-256 hash of the password is stored (data/admin.dat, NFR-14). Login is blocked for 60 seconds after 3 failures.", "note");
        note.width(450); note.setAlignmentX(0); f.add(note);
        col.add(form);
        GridBagConstraints gc = new GridBagConstraints(); gc.gridx = 0; gc.insets = new Insets(0, 0, 0, 40); add(new Widgets.Picture("frog_cheer.png", 250), gc); gc.gridx = 1; gc.insets = new Insets(0, 0, 0, 0); add(col, gc);
        Runnable doLogin = () -> {
            AdminAccount.LoginResult r = app.admin().login(user.getText(), new String(pw.getPassword()));
            switch (r) {
                case OK: app.adminLoggedIn(); break;
                case EMPTY: err.setText("Enter both username and password."); break;
                case WRONG: err.setText("Incorrect username or password."); break;
                default: err.setText("Too many failed attempts. Login is blocked for " + app.admin().lockSecondsLeft() + " more seconds."); login.setEnabled(false);
            }
        };
        login.addActionListener(e -> doLogin.run()); pw.addActionListener(e -> doLogin.run()); user.addActionListener(e -> pw.requestFocusInWindow());
        lockTimer = new Timer(500, e -> { if (app.admin().isLocked()) { login.setEnabled(false); err.setText("Too many failed attempts. Login is blocked for " + app.admin().lockSecondsLeft() + " more seconds."); }
            else if (!login.isEnabled()) { login.setEnabled(true); err.setText(" "); } });
        lockTimer.start();
        SwingUtilities.invokeLater(user::requestFocusInWindow);
    }
    @Override public void leaving() { lockTimer.stop(); }
}
