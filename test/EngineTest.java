import Controller.*;
import Model.*;
import java.nio.file.*;
import java.util.*;

/** Automated checks of the game engine (no window). Run: java -cp bin:test-bin EngineTest */
public class EngineTest {
    static int pass = 0, fail = 0;
    static void check(boolean ok, String m) { if (ok) pass++; else fail++; System.out.println((ok ? "PASS " : "FAIL ") + m); }

    static class FakeUI implements GameUI {
        final Random r = new Random(); int questions, surprises; Boolean answer; // null = random
        public boolean askQuestion(Question q) { questions++; return answer != null ? answer : r.nextBoolean(); }
        public void showSurprise(String t, String x) { surprises++; }
        public Player chooseOpponent(List<Player> o) { return o.get(0); }
        public int rollForOpponent(Player o) { return 5; }
        public boolean saveFailed(String e) { return false; }
        public Integer choosePieceDirectly(Player o, List<Integer> ks) { return ks.get(r.nextInt(ks.size())); }
    }
    static Path tmp; static QuestionBank bank; static HistoryRepository repo;
    static GameController.GameResult last;

    static GameController newGame(Difficulty d, int n, FakeUI ui) {
        Animal[] an = {Animal.CAT, Animal.BIRD, Animal.RABBIT, Animal.FROG}; List<Player> ps = new ArrayList<>();
        for (int i = 0; i < n; i++) ps.add(new Player("P" + i, an[i]));
        Game g = new Game(d, ps, new Random());
        return new GameController(g, ui, bank, repo, r -> last = r);
    }
    /** Question validation (FR-QM-05, FR-QM-06) and safe loading of the question file, on a separate temporary bank. */
    static void questionBankChecks() throws Exception {
        QuestionBank qb = new QuestionBank(tmp.resolve("q-checks.accdb"));
        String[] ok = {"A", "B", "C", "D"};
        check(qb.check(null, Difficulty.EASY, "A brand-new question?", ok, 2).ok(), "question check: a valid question is accepted");
        check(qb.check(null, Difficulty.EASY, "  ", ok, 2).text != null, "question check: empty text is rejected");
        check(qb.check(null, Difficulty.EASY, "x".repeat(301), ok, 2).text != null, "question check: text over 300 characters is rejected");
        check(qb.check(null, Difficulty.EASY, qb.all().get(0).text.toUpperCase(), ok, 2).text != null, "question check: duplicate text is rejected");
        check(qb.check(null, Difficulty.EASY, "Q?", new String[]{"A", "a", "C", "D"}, 2).answers != null, "question check: identical answers are rejected");
        check(qb.check(null, Difficulty.EASY, "Q?", new String[]{"A", "", "C", "D"}, 2).answers != null, "question check: an empty answer is rejected");
        check(qb.check(null, Difficulty.EASY, "Q?", ok, -1).answers != null, "question check: no correct answer is rejected");
        boolean threw = false;
        try { qb.add(Difficulty.EASY, "T", "", ok, 0); } catch (IllegalArgumentException e) { threw = true; }
        check(threw && qb.all().size() == defaultCount(), "question bank: add() refuses an invalid question");

        while (qb.count(Difficulty.EASY) > QuestionBank.MIN_PER_LEVEL)                 // leave exactly 5 easy questions
            for (Question q : qb.all()) if (q.level == Difficulty.EASY) { qb.delete(q); break; }
        Question easy = null; for (Question q : qb.all()) if (q.level == Difficulty.EASY) easy = q;
        Question medium = null; for (Question q : qb.all()) if (q.level == Difficulty.MEDIUM) medium = q;
        check(qb.levelChangeBlockedReason(easy, Difficulty.MEDIUM) != null, "question level: moving the 5th easy question to another level is blocked");
        check(qb.levelChangeBlockedReason(medium, Difficulty.EASY) == null, "question level: moving a question from a level with more than 5 is allowed");
        check(qb.levelChangeBlockedReason(easy, Difficulty.EASY) == null, "question level: keeping the same level is allowed");
        threw = false;
        try { qb.update(easy, Difficulty.HARD, easy.topic, easy.text, easy.options, easy.correct); } catch (IllegalArgumentException e) { threw = true; }
        check(threw && easy.level == Difficulty.EASY && qb.count(Difficulty.EASY) == 5, "question level: update() refuses the blocked level change");

        check(QuestionBank.parseLine("7\teasy\tT\tText?\tA\tB\tC\tD\t1") != null, "question file: a correct line is read");
        check(QuestionBank.parseLine("7\tveryhard\tT\tText?\tA\tB\tC\tD\t1") == null
            && QuestionBank.parseLine("x\teasy\tT\tText?\tA\tB\tC\tD\t1") == null
            && QuestionBank.parseLine("7\teasy\tT\tText?\tA\tB\tC\tD\t9") == null
            && QuestionBank.parseLine("7\teasy\tT\tText?\tA\tB") == null, "question file: damaged lines are skipped, not fatal");
        Path broken = tmp.resolve("q-broken.accdb"); Files.write(broken, new byte[]{1, 2, 3, 4, 5});
        QuestionBank fromBroken = new QuestionBank(broken);
        check(fromBroken.all().size() == defaultCount() && Files.exists(tmp.resolve("q-broken.accdb.bad")), "question database: an unreadable database is kept as .bad and the defaults are loaded");
    }



    /** @return the number of default questions in resources/data/questions_default.tsv (the bank a new database starts with) */
    static int defaultCount() throws java.io.IOException {
        try (java.io.InputStream in = EngineTest.class.getResourceAsStream("/data/questions_default.tsv")) {
            return (int) new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).lines().filter(l -> !l.isBlank()).count();
        }
    }
    /** @return true if the Questions table has one row per default question with readable texts and no correct answer stored as a plain 0–3 */
    static boolean correctAnswersEncrypted(Path db) throws Exception {
        int rows = 0; boolean plain = false, texts = true;
        try (java.sql.Connection c = java.sql.DriverManager.getConnection("jdbc:ucanaccess://" + db.toAbsolutePath() + ";immediatelyReleaseResources=true");
             java.sql.ResultSet r = c.createStatement().executeQuery("SELECT QuestionText, CorrectAnswer FROM Questions")) {
            while (r.next()) { rows++; texts &= !r.getString(1).isBlank(); plain |= r.getString(2).trim().matches("[0-3]"); }
        }
        return rows == defaultCount() && texts && !plain;
    }
    /** Explanations (iteration 3): defaults, database round trip, length rule, old files and old databases without the column. */
    static void explanationChecks() throws Exception {
        QuestionBank qb = new QuestionBank(tmp.resolve("q-expl.accdb"));
        check(qb.all().stream().allMatch(q -> !q.explanation.isBlank()), "explanation: every default question has an explanation");
        String[] ok = {"Stub", "Driver", "Mock", "Spy"};
        qb.add(Difficulty.HARD, "Testing", "Which helper calls the unit under test?", ok, 1, "A driver calls the unit; a stub is called by it.");
        Question back = null; for (Question q : new QuestionBank(tmp.resolve("q-expl.accdb")).all()) if (q.text.startsWith("Which helper calls")) back = q;
        check(back != null && back.explanation.equals("A driver calls the unit; a stub is called by it."), "explanation: saved in the database and read back");
        check(qb.check(null, Difficulty.EASY, "Another question?", ok, 0, "x".repeat(301)).explanation != null
            && qb.check(null, Difficulty.EASY, "Another question?", ok, 0, "x".repeat(300)).ok(), "explanation: at most 300 characters (300 accepted, 301 refused)");
        Question nine = QuestionBank.parseLine("7\teasy\tT\tText?\tA\tB\tC\tD\t1");
        check(nine != null && nine.explanation.isEmpty(), "explanation: a line without the 10th field is still read (no explanation)");
        // an older database (iteration 3, first version) has no Explanation column
        Path old = tmp.resolve("q-old.accdb");
        try (java.sql.Connection c = java.sql.DriverManager.getConnection("jdbc:ucanaccess://" + old.toAbsolutePath() + ";newdatabaseversion=V2010;immediatelyReleaseResources=true");
             java.sql.Statement st = c.createStatement()) {
            st.execute("CREATE TABLE Questions (ID INTEGER PRIMARY KEY, QuestionLevel VARCHAR(10), Topic VARCHAR(100), QuestionText MEMO, Answer1 VARCHAR(150), Answer2 VARCHAR(150), Answer3 VARCHAR(150), Answer4 VARCHAR(150), CorrectAnswer VARCHAR(100))");
            QuestionBank src = new QuestionBank(tmp.resolve("q-src.accdb"));
            try (java.sql.ResultSet r = java.sql.DriverManager.getConnection("jdbc:ucanaccess://" + tmp.resolve("q-src.accdb").toAbsolutePath() + ";immediatelyReleaseResources=true")
                     .createStatement().executeQuery("SELECT ID, QuestionLevel, Topic, QuestionText, Answer1, Answer2, Answer3, Answer4, CorrectAnswer FROM Questions")) {
                java.sql.PreparedStatement ins = c.prepareStatement("INSERT INTO Questions VALUES (?,?,?,?,?,?,?,?,?)");
                while (r.next()) { for (int i = 1; i <= 9; i++) ins.setObject(i, r.getObject(i)); ins.executeUpdate(); }
            }
        }
        QuestionBank oldBank = new QuestionBank(old);
        check(oldBank.all().size() == defaultCount() && oldBank.skippedLines() == 0, "explanation: an older database without the Explanation column still opens");
        oldBank.update(oldBank.all().get(0), oldBank.all().get(0).level, "Agile", oldBank.all().get(0).text, oldBank.all().get(0).options, oldBank.all().get(0).correct, "Added later.");
        check(new QuestionBank(old).all().get(0).explanation.equals("Added later."), "explanation: saving adds the column to the older database");
    }

    /** Import / export of the question bank as CSV (iteration 3 bonus). */
    static void csvChecks() throws Exception {
        QuestionBank qb = new QuestionBank(tmp.resolve("q-csv.accdb"));
        Path out = tmp.resolve("export.csv");
        QuestionCsv.export(qb.all(), out);
        QuestionCsv.ParseResult pr = QuestionCsv.parse(out);
        boolean same = pr.errors.isEmpty() && pr.rows.size() == qb.all().size();
        for (int i = 0; same && i < pr.rows.size(); i++) { QuestionCsv.Row r = pr.rows.get(i); Question q = qb.all().get(i);
            same = r.text.equals(q.text) && r.level == q.level && r.correct == q.correct && Arrays.equals(r.options, q.options) && r.explanation.equals(q.explanation); }
        check(same, "csv: all questions are exported and read back unchanged (" + pr.rows.size() + ")");
        QuestionBank.ImportResult again = qb.importQuestions(pr.rows);
        check(again.added == 0 && again.skipped.size() == qb.all().size() && again.skipped.get(0).contains("same text"), "csv: importing the same questions again skips every duplicate");

        String tricky = "Is \"A, B\" one field?\nYes – \u05db\u05df";
        qb.add(Difficulty.EASY, "CSV", tricky, new String[]{"Yes, with a comma", "No", "Maybe \"quoted\"", "Line\nbreak"}, 2, "Quotes, commas; and line breaks survive.");
        QuestionCsv.export(qb.all(), out);
        QuestionCsv.Row back = null; for (QuestionCsv.Row r : QuestionCsv.parse(out).rows) if (r.text.equals(tricky)) back = r;
        check(back != null && back.options[2].equals("Maybe \"quoted\"") && back.options[3].equals("Line\nbreak") && back.correct == 2,
              "csv: commas, quotes, line breaks and Hebrew survive the round trip");

        Path in = tmp.resolve("import.csv");
        Files.writeString(in, "\uFEFFID;Level;Topic;Question;Answer A;Answer B;Answer C;Answer D;Correct answer;Explanation\r\n"
            + ";Hard;Testing;What does a driver do in bottom-up testing?;Calls the tested unit;Replaces a called unit;Deletes data;Draws the GUI;A;Drivers call, stubs are called.\r\n"
            + ";Expert;Testing;Bad level?;A;B;C;D;A;\r\n"
            + ";Easy;Testing;Bad letter?;A;B;C;D;E;\r\n"
            + ";Easy;Testing;Too few columns?;A;B\r\n"
            + ";Easy;Testing;Same answers?;A;a;B;C;B;\r\n");
        QuestionCsv.ParseResult ip = QuestionCsv.parse(in);
        check(ip.rows.size() == 2 && ip.errors.size() == 3 && ip.errors.get(0).startsWith("Line 3:") && ip.errors.get(1).startsWith("Line 4:") && ip.errors.get(2).startsWith("Line 5:"),
              "csv: a semicolon file is read; wrong level, wrong correct letter and wrong column count are reported with their line");
        int before = qb.all().size();
        QuestionBank.ImportResult ir = qb.importQuestions(ip.rows);
        check(ir.added == 1 && ir.skipped.size() == 1 && ir.skipped.get(0).startsWith("Line 6:") && ir.skipped.get(0).contains("different"),
              "csv: valid rows are added, rows breaking the question rules are skipped with the reason");
        check(new QuestionBank(tmp.resolve("q-csv.accdb")).all().size() == before + 1, "csv: the imported question is saved in the database");
        Files.writeString(in, "Hard,Testing,No header row?,A,B,C,D,A\r\n");
        check(QuestionCsv.parse(in).rows.isEmpty() && QuestionCsv.parse(in).errors.get(0).contains("header"), "csv: a file without the header row is refused");
    }

    /** The events used by the sound effects and animations (iteration 3 bonus): capture, finish, answers, surprise. */
    /** Bonus (iteration 3): every enabled button plays the click; disabled buttons and other components do not. */
    static void clickChecks() {
        javax.swing.JButton b = new javax.swing.JButton("OK");
        check(View.Sound.isClickTarget(b), "click: an enabled button plays the click");
        javax.swing.JLabel inner = new javax.swing.JLabel("x"); b.add(inner);
        check(View.Sound.isClickTarget(inner), "click: a press on a label inside a button plays the click");
        check(View.Sound.isClickTarget(new javax.swing.JToggleButton()) && View.Sound.isClickTarget(new javax.swing.JComboBox<String>()), "click: toggles and drop-down lists play the click");
        b.setEnabled(false);
        check(!View.Sound.isClickTarget(b), "click: a disabled button is silent");
        javax.swing.JPanel off = new javax.swing.JPanel(); javax.swing.JButton in = new javax.swing.JButton(); off.add(in); off.setEnabled(false);
        check(!View.Sound.isClickTarget(in), "click: a button in a disabled panel is silent");
        check(!View.Sound.isClickTarget(new javax.swing.JLabel("text")) && !View.Sound.isClickTarget(null), "click: labels and empty space are silent");
    }

    static void effectEventChecks() throws Exception {
        GameController[] c = new GameController[1];
        Game g = easy(c); Player p0 = g.players.get(0), p1 = g.players.get(1);
        List<GameEvent> ev = new ArrayList<>(); g.addObserver(ev::add);
        int idx = g.board.route(p1.animal).indexOf(g.board.route(p0.animal).get(10));
        p0.pieces[0] = 7; p1.pieces[0] = idx; c[0].roll(new int[]{3}); c[0].move(0);
        GameEvent cap = null; for (GameEvent e : ev) if (e.type == GameEvent.Type.CAPTURE) cap = e;
        check(cap != null && cap.key.equals(g.keyOf(p0, 10)), "effects: a capture sends CAPTURE with the square");
        g = easy(c); p0 = g.players.get(0); ev.clear(); g.addObserver(ev::add);
        p0.pieces[0] = g.finish() - 2; c[0].roll(new int[]{2}); c[0].move(0);
        check(ev.stream().anyMatch(e -> e.type == GameEvent.Type.PIECE_FINISHED && e.key != null), "effects: reaching the finish sends PIECE_FINISHED");
        for (boolean right : new boolean[]{true, false}) {
            FakeUI ui = new FakeUI(); ui.answer = right; c[0] = newGame(Difficulty.MEDIUM, 2, ui); g = c[0].game(); g.turn = 0;
            for (Cell cl : g.board.cells()) cl.special = Cell.Special.NONE;
            Cell q = g.board.cell(g.board.route(g.current().animal).get(20)); q.special = Cell.Special.QUESTION; q.questionLevel = Difficulty.EASY;
            List<GameEvent> e2 = new ArrayList<>(); g.addObserver(e2::add);
            g.current().pieces[0] = 17; c[0].roll(new int[]{3, 2}); c[0].move(0);
            GameEvent.Type want = right ? GameEvent.Type.ANSWER_RIGHT : GameEvent.Type.ANSWER_WRONG;
            check(e2.stream().filter(e -> e.type == GameEvent.Type.ANSWER_RIGHT || e.type == GameEvent.Type.ANSWER_WRONG).map(e -> e.type).collect(java.util.stream.Collectors.toList()).equals(List.of(want)),
                  "effects: a " + (right ? "right" : "wrong") + " answer sends " + want);
        }
        FakeUI ui = new FakeUI(); c[0] = newGame(Difficulty.MEDIUM, 2, ui); g = c[0].game(); g.turn = 0;
        for (Cell cl : g.board.cells()) cl.special = Cell.Special.NONE;
        g.board.cell(g.board.route(g.current().animal).get(20)).special = Cell.Special.SURPRISE;
        List<GameEvent> e3 = new ArrayList<>(); g.addObserver(e3::add);
        g.current().pieces[0] = 17; c[0].forceSurprise = Surprise.FINISH; c[0].roll(new int[]{3, 2}); c[0].move(0);
        check(e3.stream().anyMatch(e -> e.type == GameEvent.Type.SURPRISE) && e3.stream().anyMatch(e -> e.type == GameEvent.Type.PIECE_FINISHED),
              "effects: a surprise sends SURPRISE, and \"Move to finish\" sends PIECE_FINISHED");
    }

    /** Optional turn and question timers (iteration 3 bonus). */
    static void timerChecks() throws Exception {
        // a game with a 1-second turn timer, two humans, no special squares
        java.util.function.Supplier<GameController> timed = () -> {
            List<Player> ps = new ArrayList<>(List.of(new Player("P0", Animal.CAT), new Player("P1", Animal.BIRD)));
            Game g = new Game(Difficulty.EASY, ps, new Random(4)); g.turn = 0; g.turnSeconds = 1;
            for (Cell cl : g.board.cells()) cl.special = Cell.Special.NONE;
            return new GameController(g, new FakeUI(), bank, repo, r -> {});
        };
        GameController c = timed.get(); Game g = c.game();
        c.checkInitialBot();                                                        // starts the Roll state (and its timer)
        check(g.turnSecondsLeft == 1, "timer: a human player's turn starts with the full time shown");
        check(waitFor(() -> g.rolled), "timer: when a human's turn time is up in the Roll state, the game rolls for them");
        c.shutdown();

        GameController c2 = timed.get(); Game g2 = c2.game(); Player p0 = g2.players.get(0); p0.pieces[0] = 5;
        c2.roll(new int[]{3});                                                       // Move state
        check(waitFor(() -> p0.pieces[0] == 8), "timer: when the time is up in the Move state, the game moves a piece (5 → 8)");
        c2.shutdown();

        GameController c3 = timed.get(); Game g3 = c3.game();
        g3.pausedAt = System.currentTimeMillis(); c3.checkInitialBot();
        Thread.sleep(1600);
        check(!g3.rolled && g3.turnSecondsLeft == 1, "timer: the turn timer stands still while the game is paused");
        g3.pausedAt = 0; c3.shutdown();

        List<Player> bots = new ArrayList<>(List.of(new Player("Bot", Animal.CAT, true), new Player("P1", Animal.BIRD)));
        Game g4 = new Game(Difficulty.EASY, bots, new Random(4)); g4.turnSeconds = 1; g4.turn = botIndex(g4);
        GameController c4 = new GameController(g4, new FakeUI(), bank, repo, r -> {});
        c4.checkInitialBot();
        check(g4.turnSecondsLeft == -1, "timer: a bot's turn is not timed");
        c4.shutdown();

        int[] asked = {-1};
        FakeUI ui = new FakeUI() { @Override public boolean askQuestion(Question q, int seconds) { asked[0] = seconds; return true; } };
        GameController c5 = newGame(Difficulty.MEDIUM, 2, ui); Game g5 = c5.game(); g5.turn = 0; g5.questionSeconds = 30;
        for (Cell cl : g5.board.cells()) cl.special = Cell.Special.NONE;
        Cell q = g5.board.cell(g5.board.route(g5.current().animal).get(20)); q.special = Cell.Special.QUESTION; q.questionLevel = Difficulty.EASY;
        g5.current().pieces[0] = 17; c5.roll(new int[]{3, 2}); c5.move(0);
        check(asked[0] == 30, "timer: the question time limit (30 s) is passed to the question card");
        GameController c6 = newGame(Difficulty.EASY, 2, new FakeUI());
        check(c6.game().turnSeconds == 0 && c6.game().questionSeconds == 0 && c6.game().turnSecondsLeft == -1, "timer: without a choice there is no time limit (the normal rules)");
    }

    /** A Medium game where player 0's piece 0 will land on a "Move an opponent back" surprise with the roll {3, 2}. */
    static GameController opponentSurprise(FakeUI ui, int n) {
        GameController c = newGame(Difficulty.MEDIUM, n, ui); Game g = c.game(); g.turn = 0;
        for (Cell cl : g.board.cells()) cl.special = Cell.Special.NONE;
        g.board.cell(g.board.route(g.current().animal).get(20)).special = Cell.Special.SURPRISE;
        g.players.get(0).pieces[0] = 17; c.forceSurprise = Surprise.OPPONENT;
        return c;
    }
    static void play(Difficulty d, int n) {
        FakeUI ui = new FakeUI(); GameController c = newGame(d, n, ui); Game g = c.game(); Random r = new Random(); int rolls = 0;
        last = null;
        while (g.phase != Game.Phase.OVER && rolls < 200000) {
            if (g.phase == Game.Phase.ROLL) { c.roll(null); rolls++; }
            else if (g.phase == Game.Phase.NO_MOVE) c.afterMove();
            else if (g.phase == Game.Phase.MOVE) { List<Integer> ks = new ArrayList<>(g.moves.keySet()); c.move(ks.get(r.nextInt(ks.size()))); }
            else throw new IllegalStateException("phase " + g.phase);
        }
        check(last != null && last.real && last.ranked.size() == n && last.saveError == null,
            d.label + " full game, " + n + " players: rolls=" + rolls + " questions=" + ui.questions + " surprises=" + ui.surprises + " winner=" + (last == null ? "-" : last.ranked.get(0).name));
    }
    /** Factory Method (Samar): each level has its own creator, which creates its own board class. */
    static void factoryMethodChecks() {
        BoardCreator ec = Difficulty.EASY.boardCreator(), mc = Difficulty.MEDIUM.boardCreator(), hc = Difficulty.HARD.boardCreator();
        check(ec instanceof EasyBoardCreator && mc instanceof MediumBoardCreator && hc instanceof HardBoardCreator,
            "factory method: each level returns its own concrete creator");
        Board eb = ec.create(new Random(3)), mb = mc.create(new Random(3)), hb = hc.create(new Random(3));
        check(eb instanceof EasyBoard && mb instanceof MediumBoard && hb instanceof HardBoard,
            "factory method: each creator builds its own concrete board");
        check(eb.difficulty == Difficulty.EASY && mb.difficulty == Difficulty.MEDIUM && hb.difficulty == Difficulty.HARD,
            "factory method: each board belongs to the right level");
        check(eb.routeLength() == 57 && mb.routeLength() == 116 && hb.routeLength() == 188,
            "factory method: route lengths 57 / 116 / 188 (outer tracks of each board)");
        check(Difficulty.MEDIUM.boardCreator() != mc, "factory method: a new creator for every request (no shared state between games)");
        Board a = mc.create(new Random(42)), b = mc.create(new Random(42));
        boolean same = true;
        for (Cell c : a.cells()) {
            Cell o = b.cell(Board.key(c.row, c.col));
            if (o == null || o.special != c.special || o.questionLevel != c.questionLevel) same = false;
        }
        check(same, "factory method: the same random seed gives the same board");
        for (Difficulty d : Difficulty.values()) {
            Board bd = d.boardCreator().create(new Random(7));
            boolean onShared = true;
            for (Cell c : bd.cells()) {
                if (c.special != Cell.Special.NONE && (c.kind != Cell.Kind.TRACK || c.startOwner != null || c.arrowOwner != null)) onShared = false;
            }
            check(onShared, "factory method: " + d.label + " special squares only on shared-track squares");
        }
    }
    /**
     * NFR-11 (Samar): over 10,000 rolls every die face and every surprise outcome must be within
     * ±2 percentage points of its defined probability. The dice are rolled through the real
     * GameController.roll() of a Medium game (regular + Boost) and with the extra UltraBoost roll;
     * the surprises are drawn with Surprise.draw(), which the game uses. A fixed seed keeps the test repeatable.
     */
    static void nfr11Checks() {
        final int N = 10_000;
        List<Player> ps = new ArrayList<>();
        ps.add(new Player("P0", Animal.CAT));
        ps.add(new Player("P1", Animal.BIRD));
        Game g = new Game(Difficulty.MEDIUM, ps, new Random(2026));
        GameController c = new GameController(g, new FakeUI(), bank, repo, r -> last = r);
        int[] regular = new int[7], boost = new int[4], ultra = new int[7];
        for (int i = 0; i < N; i++) {
            g.sixes = 0;                                   // so a third 6 never ends the test turn
            c.roll(null);
            regular[g.roll]++;
            boost[g.boost]++;
        }
        for (int i = 0; i < N; i++) {
            g.sixes = 0;
            g.extraUltra = true;                           // the extra UltraBoost roll from a surprise
            c.roll(null);
            ultra[g.boost]++;
        }
        check(within(regular, 1, 6, N, 100.0 / 6), "NFR-11: regular die 1–6, each face 16.7 % ± 2 pp over 10,000 rolls " + pct(regular, 1, 6, N));
        check(within(boost, 1, 3, N, 100.0 / 3), "NFR-11: Boost die 1–3, each face 33.3 % ± 2 pp over 10,000 rolls " + pct(boost, 1, 3, N));
        check(within(ultra, 1, 6, N, 100.0 / 6), "NFR-11: UltraBoost die 1–6, each face 16.7 % ± 2 pp over 10,000 rolls " + pct(ultra, 1, 6, N));

        int sum = 0;
        for (Surprise s : Surprise.values()) sum += s.percent;
        check(sum == 100, "NFR-11: surprise probabilities add up to 100 %");
        Random rnd = new Random(2026);
        Map<Surprise, Integer> count = new EnumMap<>(Surprise.class);
        for (int i = 0; i < N; i++) count.merge(Surprise.draw(rnd), 1, Integer::sum);
        boolean ok = true;
        StringBuilder sb = new StringBuilder();
        for (Surprise s : Surprise.values()) {
            double p = 100.0 * count.getOrDefault(s, 0) / N;
            if (Math.abs(p - s.percent) > 2) ok = false;
            sb.append(String.format(Locale.ROOT, " %s %.1f", s.name(), p));
        }
        check(ok, "NFR-11: each surprise outcome within ± 2 pp of 10/10/10/30/30/10 % over 10,000 draws (" + sb.toString().trim() + ")");
    }
    static boolean within(int[] counts, int lo, int hi, int n, double expected) {
        for (int v = lo; v <= hi; v++) if (Math.abs(100.0 * counts[v] / n - expected) > 2) return false;
        return true;
    }
    static String pct(int[] counts, int lo, int hi, int n) {
        StringBuilder sb = new StringBuilder("(");
        for (int v = lo; v <= hi; v++) sb.append(v > lo ? " " : "").append(String.format(Locale.ROOT, "%d:%.1f", v, 100.0 * counts[v] / n));
        return sb.append(")").toString();
    }
    /** A bot must not play while the pause menu is open, and must go on after Resume. */
    static void botPauseChecks() throws Exception {
        List<Player> ps = new ArrayList<>();
        ps.add(new Player("Bot", Animal.CAT, true));
        ps.add(new Player("P1", Animal.BIRD));
        Game g = new Game(Difficulty.EASY, ps, new Random(1));
        g.turn = botIndex(g);
        GameController c = new GameController(g, new FakeUI(), bank, repo, r -> last = r);

        g.pausedAt = System.currentTimeMillis();              // the pause menu is open
        c.checkInitialBot();
        Thread.sleep(300);
        check(!botPlayed(g), "bot: does not play while the game is paused");

        g.pausedAt = 0;                                        // Resume
        long end = System.currentTimeMillis() + 2000;
        while (!botPlayed(g) && System.currentTimeMillis() < end) Thread.sleep(20);
        check(botPlayed(g), "bot: plays again after Resume");
        c.shutdown();
    }

    /** A two-player game (A plays first, on square {@code from}) that is paused at the {@code hop}-th step of a moving piece (0 = never). */
    static GameController pausedInAMove(Difficulty d, boolean bot, int from, int hop, FakeUI ui) {
        Player a = new Player("A", Animal.CAT, bot); Game g = new Game(d, List.of(a, new Player("B", Animal.BIRD)), new Random(5));
        g.turn = g.players.indexOf(a); a.pieces[0] = from; int[] hops = {0};
        g.addObserver(e -> { if (e.type == GameEvent.Type.PIECE_MOVED && ++hops[0] == hop) g.pausedAt = System.currentTimeMillis(); });   // on the game thread: always the same moment
        return new GameController(g, ui, bank, repo, r -> last = r);
    }
    /** The pause menu holds everything: a moving piece, the end of the turn, questions and surprises; Resume goes on with the same roll. */
    static void pauseInAMoveChecks() throws Exception {
        for (boolean bot : new boolean[]{false, true}) {
            GameController c = pausedInAMove(Difficulty.EASY, bot, 1, 2, new FakeUI()); Game g = c.game(); Player a = g.current();
            c.roll(new int[]{5}); if (!bot) c.pieceClicked(a, 0);
            waitFor(() -> g.pausedAt != 0); Thread.sleep(200);
            check(a.pieces[0] == 3 && g.current() == a, "pause: a moving piece of a " + (bot ? "bot" : "human") + " stops and the turn does not pass");
            g.pausedAt = 0;
            check(waitFor(() -> g.current() != a) && a.pieces[0] == 6, "pause: after Resume the " + (bot ? "bot" : "human") + "'s piece finishes the same roll, then the turn passes");
            c.shutdown();
        }
        for (Cell.Special kind : new Cell.Special[]{Cell.Special.QUESTION, Cell.Special.SURPRISE}) {
            FakeUI ui = new FakeUI(); GameController c = pausedInAMove(Difficulty.MEDIUM, false, 0, 4, ui); Game g = c.game(); Player a = g.current();
            int sq = 5; while (g.board.cell(g.keyOf(a, sq)).special != kind) sq++;
            a.pieces[0] = sq - 4; c.roll(new int[]{4, 2}); c.pieceClicked(a, 0);                // 4 steps: lands on the square and is paused there
            waitFor(() -> g.pausedAt != 0); Thread.sleep(200); boolean quiet = ui.questions + ui.surprises == 0;
            g.pausedAt = 0;
            check(quiet && waitFor(() -> ui.questions + ui.surprises > 0), "pause: a " + kind.name().toLowerCase() + " card opens only after Resume");
            c.shutdown();
        }
        GameController b = pausedInAMove(Difficulty.EASY, true, 1, 0, new FakeUI()); Game g = b.game(); Player bot = g.current();
        g.pausedAt = System.currentTimeMillis(); GameController.FAST = false;                    // the real speed, for this check only
        try {
            b.roll(new int[]{5}); Thread.sleep(700); g.pausedAt = 0; Thread.sleep(500);          // Resume, then half of the bot's second
            check(g.current() == bot && g.roll == 5 && bot.pieces[0] == 1, "pause: after Resume a bot keeps its roll and waits before it acts");
        } finally { GameController.FAST = true; b.shutdown(); }

        GameController w = pausedInAMove(Difficulty.EASY, false, 0, 2, new FakeUI()); Game wg = w.game(); Player p = wg.current();
        for (int i = 1; i < 4; i++) p.pieces[i] = wg.finish();
        p.pieces[0] = wg.finish() - 4; int rows = repo.load().records.size(); w.roll(new int[]{4}); w.pieceClicked(p, 0);
        waitFor(() -> wg.pausedAt != 0); w.shutdown(); Thread.sleep(200);
        check(wg.phase != Game.Phase.OVER && repo.load().records.size() == rows, "pause: leaving in the middle of the winning move writes nothing to the history");
    }

    /** Bot levels (Strategy pattern): the setup carries the level, each level picks differently, and stronger levels win more. */
    static void botStrategyChecks() {
        GameSetup st = new GameSetup(); st.count = 2; st.names[0] = "Ann"; st.names[1] = "Robo"; st.bots[1] = true; st.botLevels[1] = 2; st.botLevels[0] = 2;
        List<Player> made = st.players();
        check(made.get(1).isBot && made.get(1).botLevel == 2 && made.get(0).botLevel == 0, "bot level: the setup gives the chosen level to the bot (a human has none)");
        check(BotStrategy.forLevel(0) instanceof BotStrategy.Easy && BotStrategy.forLevel(1) instanceof BotStrategy.Medium && BotStrategy.forLevel(2) instanceof BotStrategy.Hard,
            "bot level: each level has its own strategy");

        GameController[] c = new GameController[1]; Game g; Player p0, p1;
        g = easy(c); p0 = g.players.get(0); p1 = g.players.get(1);
        int idx = g.board.route(p1.animal).indexOf(g.board.route(p0.animal).get(10));
        p0.pieces[0] = 7; p0.pieces[1] = 30; p1.pieces[0] = idx; c[0].roll(new int[]{3});
        check(BotStrategy.HARD.pickMove(g) == 0 && BotStrategy.MEDIUM.pickMove(g) == 0, "hard/medium bot: takes a capture instead of a plain move");

        g = easy(c); p0 = g.players.get(0); p1 = g.players.get(1);
        p0.pieces[0] = 40; p0.pieces[1] = 10; p1.pieces[0] = idx - 2; c[0].roll(new int[]{5});
        check(idx >= 3 && BotStrategy.MEDIUM.pickMove(g) == 0 && BotStrategy.HARD.pickMove(g) == 1,
            "hard bot: moves the piece an opponent is right behind (medium just moves the furthest piece)");

        g = easy(c); p0 = g.players.get(0); p1 = g.players.get(1);
        p0.pieces[0] = 10; p1.pieces[0] = idx + 2; p1.pieces[1] = idx - 10;
        List<Integer> ks = g.piecesMovableBack(p1);
        check(ks.equals(List.of(0, 1)) && BotStrategy.MEDIUM.pickPieceToPushBack(g, p0, p1, ks, 2) == 0 && BotStrategy.HARD.pickPieceToPushBack(g, p0, p1, ks, 2) == 1,
            "hard bot: never pushes an opponent back onto its own lone piece (medium pushes the furthest)");

        HistoryRepository botRepo = new HistoryRepository(tmp.resolve("bot-games.csv"));   // keep the shared history copy unchanged
        int[][] matches = {{2, 0}, {1, 0}, {2, 1}}; double[] min = {0.75, 0.65, 0.5}; int games = 300; boolean legal = true;
        for (int mi = 0; mi < matches.length; mi++) {
            int strong = 0;
            for (int gi = 0; gi < games; gi++) {
                List<Player> ps = new ArrayList<>();
                ps.add(new Player("A", Animal.CAT, false, matches[mi][gi % 2])); ps.add(new Player("B", Animal.BIRD, false, matches[mi][1 - gi % 2]));
                g = new Game(Difficulty.EASY, ps, new Random()); GameController gc = new GameController(g, new FakeUI(), bank, botRepo, r -> {});
                int steps = 0;
                while (g.phase != Game.Phase.OVER && steps++ < 200000) {
                    if (g.phase == Game.Phase.ROLL) gc.roll(null);
                    else if (g.phase == Game.Phase.NO_MOVE) gc.afterMove();
                    else { int k = BotStrategy.forLevel(g.current().botLevel).pickMove(g); legal &= g.moves.containsKey(k); gc.move(k); }
                }
                if (g.finalRanking().get(0).botLevel == matches[mi][0]) strong++;
                gc.shutdown();
            }
            String[] nm = {"Easy", "Medium", "Hard"};
            check(strong > min[mi] * games, String.format(Locale.ROOT, "bot strength: %s beats %s in %d of %d games (more than %.0f%%)",
                nm[matches[mi][0]], nm[matches[mi][1]], strong, games, 100 * min[mi]));
        }
        check(legal, "bot strategies: every chosen piece has a legal move");
    }
    /** @return the index of the bot (players are sorted by castle, so it is not always 0) */
    static int botIndex(Game g) {
        for (int i = 0; i < g.players.size(); i++) if (g.players.get(i).isBot) return i;
        return -1;
    }
    /** @return true once the bot has rolled: the turn passed on, or one of its pieces left the castle */
    static boolean botPlayed(Game g) {
        int b = botIndex(g);
        if (g.turn != b || g.roll != null) return true;
        for (int pos : g.players.get(b).pieces) if (pos != -1) return true;
        return false;
    }

    /** Observer pattern: the Subject (Game) notifies its observers, observers can unregister, GAME_OVER saves the game once. */
    static void observerChecks() throws Exception {
        // 1. a normal move sends the expected events in order
        GameController[] c = new GameController[1]; Game g = easy(c);
        List<GameEvent.Type> seen = new ArrayList<>(); GameObserver rec = e -> seen.add(e.type);
        g.addObserver(rec); g.current().pieces[0] = 5;
        c[0].roll(new int[]{3}); c[0].move(0);                                          // 3 steps, no 6 → the turn passes
        int dice = seen.indexOf(GameEvent.Type.DICE_ROLLED), firstStep = seen.indexOf(GameEvent.Type.PIECE_MOVED);
        check(dice >= 0 && firstStep > dice && Collections.frequency(seen, GameEvent.Type.PIECE_MOVED) == 3
            && seen.contains(GameEvent.Type.MESSAGE) && seen.indexOf(GameEvent.Type.TURN_CHANGED) > firstStep,
            "observer: roll + move send DICE_ROLLED, 3× PIECE_MOVED, MESSAGE and TURN_CHANGED in order " + seen);

        // 2. an observer that was removed is not notified any more
        g.removeObserver(rec); seen.clear(); c[0].roll(new int[]{3});
        check(seen.isEmpty(), "observer: a removed observer receives no more events");

        // 3. the end of the game: GAME_OVER is sent once, and the history saver appends exactly one row
        g = easy(c); Player p0 = g.players.get(0);
        int[] over = {0}; GameObserver counter = e -> { if (e.type == GameEvent.Type.GAME_OVER) over[0]++; };
        g.addObserver(counter);
        int observersBefore = g.observerCount();                                         // history saver + counter
        int rows = repo.load().records.size(); last = null;
        p0.pieces[0] = g.finish() - 2; p0.pieces[1] = p0.pieces[2] = p0.pieces[3] = g.finish();
        c[0].roll(new int[]{2}); c[0].move(0);                                           // last piece in → 2-player game over
        c[0].finish(true);                                                                // a second call must do nothing
        check(g.phase == Game.Phase.OVER && over[0] == 1 && last != null && last.ranked.get(0) == p0
            && repo.load().records.size() == rows + 1, "observer: GAME_OVER is sent once and the game is saved to the history once");

        // 4. the history saver unregisters itself after saving (observers must unregister)
        check(observersBefore == 2 && g.observerCount() == 1, "observer: the history saver unregisters itself after GAME_OVER");

        // 5. loose coupling: the Model (Subject) does not depend on the View or on Swing
        boolean clean = true;
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(Paths.get("src/Model"), "*.java")) {
            for (Path f : ds) { String s = new String(Files.readAllBytes(f), "UTF-8");
                if (s.contains("import View") || s.contains("import javax.swing") || s.contains("import java.awt")) { clean = false; System.out.println("  View/Swing import in " + f); } }
        }
        check(clean, "observer: no class in Model imports View, Swing or AWT");
    }

    /** Waits (at most 3 s) until {@code ok} is true; the game-flow thread works in the background. */
    static boolean waitFor(java.util.function.BooleanSupplier ok) throws InterruptedException {
        long end = System.currentTimeMillis() + 3000;
        while (!ok.getAsBoolean() && System.currentTimeMillis() < end) Thread.sleep(10);
        return ok.getAsBoolean();
    }

    /**
     * State pattern (Samah): each phase of the turn accepts only its own input, through the same three
     * methods the window calls (rollClicked, passClicked, pieceClicked).
     */
    static void stateChecks() throws Exception {
        GameController[] c = new GameController[1]; Game g;

        // ROLL: only Roll is accepted, and only once
        g = easy(c); Player p0 = g.players.get(0), p1 = g.players.get(1); p0.pieces[0] = 5;
        c[0].passClicked(); c[0].pieceClicked(p0, 0);
        check(g.phase == Game.Phase.ROLL && !g.rolled && p0.pieces[0] == 5, "state ROLL: OK – continue and piece clicks are ignored");
        int[] dice = {0}; Game.Phase[] atRoll = {null}; g.addObserver(e -> { if (e.type == GameEvent.Type.DICE_ROLLED) { dice[0]++; atRoll[0] = e.game.phase; } });
        c[0].rollClicked(); c[0].rollClicked(); c[0].rollClicked();                // a quick double click
        waitFor(() -> g0(c).phase != Game.Phase.BUSY); Thread.sleep(50);
        check(atRoll[0] == Game.Phase.BUSY, "state ROLL: Roll leaves the state at once (BUSY)");   // seen while the dice roll, so it does not depend on the speed of the computer
        check(dice[0] == 1, "state ROLL: pressing Roll three times quickly rolls only once (" + dice[0] + ")");

        // NO_MOVE: only "OK – continue" is accepted, and it passes the turn
        g = easy(c); p0 = g.players.get(0); c[0].roll(new int[]{5});              // all pieces in the castle, no 6
        c[0].rollClicked(); Thread.sleep(50);
        check(g.phase == Game.Phase.NO_MOVE && g.turn == 0 && g.roll == 5, "state NO_MOVE: Roll is ignored");
        c[0].pieceClicked(p0, 0);
        check(g.phase == Game.Phase.NO_MOVE && p0.pieces[0] == -1, "state NO_MOVE: piece clicks are ignored");
        c[0].passClicked();
        check(waitFor(() -> g0(c).turn == 1 && g0(c).phase == Game.Phase.ROLL), "state NO_MOVE: OK – continue passes the turn");

        // MOVE: only a click on a pulsing piece of the current player is accepted
        g = easy(c); p0 = g.players.get(0); p1 = g.players.get(1); p0.pieces[0] = 5; p1.pieces[0] = 20;
        c[0].roll(new int[]{3});
        c[0].rollClicked(); c[0].passClicked(); Thread.sleep(50);
        check(g.phase == Game.Phase.MOVE && g.roll == 3 && p0.pieces[0] == 5, "state MOVE: Roll and OK – continue are ignored");
        c[0].pieceClicked(p1, 0); Thread.sleep(50);
        check(g.phase == Game.Phase.MOVE && p1.pieces[0] == 20, "state MOVE: a click on an opponent's piece is ignored");
        c[0].pieceClicked(p0, 0);
        check(waitFor(() -> g0(c).players.get(0).pieces[0] == 8), "state MOVE: a click on a pulsing piece moves it (5 → 8)");

        // CHOOSE: "Move an opponent back" – only the chosen opponent's offered pieces are accepted
        FakeUI clicks = new FakeUI() { @Override public Integer choosePieceDirectly(Player o, List<Integer> ks) { return null; } };  // the player clicks on the board
        c[0] = opponentSurprise(clicks, 2); Game gc = c[0].game(); p0 = gc.players.get(0); p1 = gc.players.get(1);
        p1.pieces[0] = 30; p1.pieces[1] = 40;
        GameController cc = c[0]; cc.roll(new int[]{3, 2});
        Thread mover = new Thread(() -> cc.move(0)); mover.setDaemon(true); mover.start();   // the game-flow thread waits for the click
        waitFor(() -> gc.phase == Game.Phase.CHOOSE);
        cc.pieceClicked(p0, 1); cc.pieceClicked(p1, 2); cc.rollClicked(); Thread.sleep(50);
        check(gc.phase == Game.Phase.CHOOSE && p1.pieces[0] == 30 && p1.pieces[1] == 40, "state CHOOSE: other pieces and Roll are ignored");
        cc.pieceClicked(p1, 1); mover.join(3000);
        check(p1.pieces[1] == 37 && p1.pieces[0] == 30, "state CHOOSE: the clicked piece moves back half the roll (5 → 3 steps)");

        // a bot never waits for "OK – continue": NoMoveState's entry action continues for it
        List<Player> ps = new ArrayList<>(); ps.add(new Player("Bot", Animal.CAT, true)); ps.add(new Player("P1", Animal.BIRD));
        Game gb = new Game(Difficulty.EASY, ps, new Random(3)); gb.turn = botIndex(gb);
        for (Cell cl : gb.board.cells()) cl.special = Cell.Special.NONE;
        GameController cb = new GameController(gb, new FakeUI(), bank, repo, r -> last = r);
        int botTurn = gb.turn; cb.roll(new int[]{5});
        boolean neverNoMove = gb.phase != Game.Phase.NO_MOVE;
        check(neverNoMove && waitFor(() -> gb.turn != botTurn && gb.phase == Game.Phase.ROLL), "state NO_MOVE: a bot does not wait for OK – continue, it continues by itself");
        cb.shutdown();

        // OVER: a finished game cannot end (and be saved) twice
        int[] results = {0};
        g = new Game(Difficulty.EASY, new ArrayList<>(List.of(new Player("P0", Animal.CAT), new Player("P1", Animal.BIRD))), new Random());
        GameController co = new GameController(g, new FakeUI(), bank, repo, r -> results[0]++);
        int rows = repo.load().records.size();
        co.finish(true); co.finish(true); co.rollClicked();
        check(results[0] == 1 && repo.load().records.size() == rows + 1 && g.phase == Game.Phase.OVER, "state OVER: a finished game ends and is saved only once");
    }
    static Game g0(GameController[] c) { return c[0].game(); }

    /** Keyboard shortcuts: every key follows the same rules as the mouse, and does nothing when it must not. */
    static void keyChecks() throws Exception {
        int R = java.awt.event.KeyEvent.VK_R, ENTER = java.awt.event.KeyEvent.VK_ENTER, P = java.awt.event.KeyEvent.VK_P, H = java.awt.event.KeyEvent.VK_H,
            K1 = java.awt.event.KeyEvent.VK_1, K2 = java.awt.event.KeyEvent.VK_2, N1 = java.awt.event.KeyEvent.VK_NUMPAD1, X = java.awt.event.KeyEvent.VK_X;
        GameController[] c = new GameController[1];
        Game g = easy(c); Player p0 = g.players.get(0), p1 = g.players.get(1);
        check(View.GamePanel.keyAction(R, g, false).kind() == View.GamePanel.KeyKind.ROLL, "keys: R rolls when the game waits for a roll");
        check(View.GamePanel.keyAction(ENTER, g, false).kind() == View.GamePanel.KeyKind.NONE, "keys: Enter does nothing when a roll is expected");
        check(View.GamePanel.keyAction(R, g, true).kind() == View.GamePanel.KeyKind.NONE && View.GamePanel.keyAction(P, g, true).kind() == View.GamePanel.KeyKind.NONE,
              "keys: no key works while a card (question, surprise, pause) is open");
        check(View.GamePanel.keyAction(P, g, false).kind() == View.GamePanel.KeyKind.PAUSE && View.GamePanel.keyAction(H, g, false).kind() == View.GamePanel.KeyKind.RULES,
              "keys: P opens the pause menu and H the rules");
        check(View.GamePanel.keyAction(X, g, false).kind() == View.GamePanel.KeyKind.NONE, "keys: other keys do nothing");
        p0.pieces[0] = 5; c[0].roll(new int[]{3});                                   // piece 0 can move, the others are in the castle
        View.GamePanel.KeyAction a = View.GamePanel.keyAction(K1, g, false);
        check(a.kind() == View.GamePanel.KeyKind.MOVE && a.piece() == 0 && View.GamePanel.keyAction(N1, g, false).piece() == 0,
              "keys: 1 (or numpad 1) moves piece 1 when it pulses");
        check(View.GamePanel.keyAction(K2, g, false).kind() == View.GamePanel.KeyKind.NONE, "keys: the key of a piece that cannot move does nothing");
        check(View.GamePanel.keyAction(R, g, false).kind() == View.GamePanel.KeyKind.NONE, "keys: R does nothing after the dice were rolled");
        c[0].pieceClicked(p0, a.piece());
        check(waitFor(() -> g0(c).players.get(0).pieces[0] == 8), "keys: the key's action moves the piece through the controller (5 → 8)");
        g = easy(c); c[0].roll(new int[]{5});                                        // all pieces in the castle, no 6: no move
        check(View.GamePanel.keyAction(ENTER, g, false).kind() == View.GamePanel.KeyKind.CONTINUE, "keys: Enter continues when no move is possible");
        g.phase = Game.Phase.CHOOSE; g.chooserPlayer = g.players.get(1); g.chooserPieces = new ArrayList<>(List.of(1));
        check(View.GamePanel.keyAction(K2, g, false).kind() == View.GamePanel.KeyKind.CHOOSE && View.GamePanel.keyAction(K1, g, false).kind() == View.GamePanel.KeyKind.NONE,
              "keys: in the 'move an opponent back' surprise only an offered piece can be chosen");
        List<Player> ps = new ArrayList<>(); ps.add(new Player("Bot", Animal.CAT, true)); ps.add(new Player("P1", Animal.BIRD));
        Game gb = new Game(Difficulty.EASY, ps, new Random(2)); gb.turn = botIndex(gb);
        check(View.GamePanel.keyAction(R, gb, false).kind() == View.GamePanel.KeyKind.NONE && View.GamePanel.keyAction(P, gb, false).kind() == View.GamePanel.KeyKind.PAUSE,
              "keys: during a bot's turn the player cannot roll, but can still pause");
        gb.phase = Game.Phase.OVER;
        check(View.GamePanel.keyAction(P, gb, false).kind() == View.GamePanel.KeyKind.NONE, "keys: no key works after the game is over");
        int U = java.awt.event.KeyEvent.VK_UNDEFINED; char NO = java.awt.event.KeyEvent.CHAR_UNDEFINED;
        check(View.GamePanel.normalizeKey(java.awt.event.KeyEvent.VK_NUMPAD3, '3') == java.awt.event.KeyEvent.VK_3 && View.GamePanel.normalizeKey(U, '2') == K2,
              "keys: the numeric keypad and a typed digit both count as 1–4");
        check(View.GamePanel.normalizeKey(U, '\u05E8') == R && View.GamePanel.normalizeKey(U, '\u05E4') == P && View.GamePanel.normalizeKey(U, '\u05D9') == H,
              "keys: R, P and H also work with a Hebrew keyboard layout (ר, פ, י)");
        check(View.GamePanel.normalizeKey(X, 'x') == 0 && View.GamePanel.normalizeKey(java.awt.event.KeyEvent.VK_5, '5') == 0 && View.GamePanel.normalizeKey(U, NO) == 0,
              "keys: other keys (also 5 and keys without a character) are ignored");
    }

    /** Bonus (iteration 3): save and resume – the snapshot, the database slot and continuing in the right state. */
    static void saveChecks() throws Exception {
        GameController[] c = new GameController[1];
        Game g = easy(c); Player p0 = g.players.get(0), p1 = g.players.get(1);
        p0.pieces[0] = 12; p0.pieces[1] = 30; p1.pieces[2] = 7; p1.skipNextTurn = true; p0.questionsAsked = 3; p0.questionsCorrect = 2; p1.capturesMade = 1;
        String q = g.board.route(p0.animal).get(20); g.board.cell(q).special = Cell.Special.QUESTION; g.board.cell(q).questionLevel = Difficulty.HARD;
        g.usedQuestions.get(Difficulty.HARD).add(31); g.say("P0 moved a piece."); g.sixes = 1; c[0].roll(new int[]{3});
        GameSnapshot.Restored r = GameSnapshot.read(GameSnapshot.write(g, g.phase));
        Game h = r.game;
        check(Arrays.equals(h.players.get(0).pieces, p0.pieces) && Arrays.equals(h.players.get(1).pieces, p1.pieces) && h.turn == g.turn,
              "save: a saved game loads back with the same pieces and the same player to move");
        check(h.board.cell(q).special == Cell.Special.QUESTION && h.board.cell(q).questionLevel == Difficulty.HARD && h.board.count(Cell.Special.QUESTION) == g.board.count(Cell.Special.QUESTION),
              "save: the random special squares of the board are the same after loading");
        check(h.roll == 3 && h.sixes == 1 && h.players.get(1).skipNextTurn && h.usedQuestions.get(Difficulty.HARD).contains(31) && h.players.get(0).questionsCorrect == 2 && h.players.get(1).capturesMade == 1,
              "save: dice, rule-of-6 counter, lost turn, used questions and statistics are kept");
        check(h.log().equals(g.log()) && Math.abs(h.elapsedMillis() - g.elapsedMillis()) < 2000, "save: the move log and the game time are kept");
        boolean refused;
        try { GameSnapshot.read("version=1\ndifficulty=EASY\n"); refused = false; } catch (IllegalArgumentException e) { refused = true; }
        check(refused, "save: a damaged saved game is refused with a reason");

        GameController rc = new GameController(h, new FakeUI(), bank, repo, x -> last = x);
        rc.resume(r.phase);
        check(h.phase == Game.Phase.MOVE && h.moves.containsKey(0) && h.moves.get(0).target == 15, "resume: the game continues in the Move state with the saved roll (piece 12 → 15)");
        check(rc.savablePhase() == Game.Phase.MOVE && c[0].savablePhase() == Game.Phase.MOVE, "save: a game waiting for a move can be saved");
        int rows = repo.load().records.size();
        rc.finish(true);
        check(repo.load().records.size() == rows + 1, "resume: a continued game is saved to the history when it ends");
        rc.shutdown();

        List<Player> ps = new ArrayList<>(); ps.add(new Player("Bot", Animal.CAT, true)); ps.add(new Player("P1", Animal.BIRD));
        Game gb = new Game(Difficulty.EASY, ps, new Random(4)); gb.turn = botIndex(gb);
        for (Cell cl : gb.board.cells()) cl.special = Cell.Special.NONE;
        GameSnapshot.Restored rb = GameSnapshot.read(GameSnapshot.write(gb, Game.Phase.ROLL));
        GameController cb = new GameController(rb.game, new FakeUI(), bank, repo, x -> last = x);
        int dice[] = {0}; rb.game.addObserver(e -> { if (e.type == GameEvent.Type.DICE_ROLLED) dice[0]++; });
        cb.resume(rb.phase);
        check(waitFor(() -> dice[0] > 0), "resume: a bot whose turn it was rolls by itself (State pattern)");
        cb.shutdown();

        SavedGameStore st = new SavedGameStore(tmp.resolve("saves.accdb"));
        String a1 = GameSnapshot.write(g, Game.Phase.MOVE), a2 = GameSnapshot.write(gb, Game.Phase.ROLL);
        st.save(a1); st.save(a2);
        check(st.load() != null && st.load().snapshot.equals(a2) && st.load().summary.startsWith("Easy"), "save: the database keeps one saved game – saving again replaces it");
        st.delete();
        check(st.load() == null, "resume: a continued game is removed from the database, so it cannot be continued twice");
    }

    static Game easy(GameController[] out) { FakeUI ui = new FakeUI(); out[0] = newGame(Difficulty.EASY, 2, ui); Game g = out[0].game(); g.turn = 0; for (Cell c : g.board.cells()) c.special = Cell.Special.NONE; return g; }

    /**
     * The 3D board (bonus): it draws every level, every movable piece can be clicked in every view, a click elsewhere
     * changes nothing, and it unregisters like the classic board. Painted off screen, so no window is needed.
     */
    static void board3dChecks() throws Exception {
        for (Difficulty d : Difficulty.values()) {
            FakeUI ui = new FakeUI(); GameController c = newGame(d, 4, ui); Game g = c.game();
            View.BoardView3D b = new View.BoardView3D(g, c); b.setSize(700, 700);
            java.awt.image.BufferedImage im = paint3d(b);
            int filled = 0; for (int y = 0; y < 700; y += 7) for (int x = 0; x < 700; x += 7) if ((im.getRGB(x, y) >>> 24) != 0) filled++;
            check(filled > 100 * 100 / 2, "3D board: the " + d.label + " board is drawn (" + filled + " of 10000 sample points)");
            b.stop();
            String[] views = {"table view", "top view", "table view turned right"};
            for (int v = 0; v < 3; v++) {
                int clicked = 0, movable = 0;
                for (int k = 0; k < 4; k++) {
                    GameController[] cc = new GameController[1]; Game gk = clickable(d, cc);
                    if (!gk.moves.containsKey(k)) continue;
                    movable++;
                    View.BoardView3D bk = new View.BoardView3D(gk, cc[0]); bk.setSize(700, 700); bk.setView(v == 1, v == 2 ? 1 : 0);
                    paint3d(bk);
                    java.awt.geom.Point2D.Double at = bk.movablePiecePoint(gk.players.get(0), k);
                    int piece = k, before = gk.players.get(0).pieces[k];
                    if (at != null) clickAt(bk, at);
                    if (at != null && waitFor(() -> gk.players.get(0).pieces[piece] != before)) clicked++;
                    bk.stop();
                }
                check(movable == 4 && clicked == movable, "3D board, " + d.label + ", " + views[v] + ": every movable piece can be clicked (" + clicked + " of " + movable + ")");
            }
        }
        GameController[] cc = new GameController[1]; Game g = clickable(Difficulty.EASY, cc);
        int observers = g.observerCount();
        View.BoardView3D b = new View.BoardView3D(g, cc[0]); b.setSize(700, 700); paint3d(b);
        int[] before = g.players.get(0).pieces.clone();
        clickAt(b, new java.awt.geom.Point2D.Double(350, 330)); Thread.sleep(100);              // the pyramid in the middle
        check(g.phase == Game.Phase.MOVE && Arrays.equals(before, g.players.get(0).pieces), "3D board: a click away from the pieces moves nothing");
        check(g.observerCount() == observers + 1, "3D board: registers as an observer of the game");
        b.stop();
        check(g.observerCount() == observers, "3D board: stop() unregisters it (Observer pattern)");
        b.onClassicBoard(() -> {}); paint3d(b);                                                  // with the 2D button: four round view buttons
        boolean allClick = true; for (int i = 0; i < 4; i++) allClick &= b.playsClickAt(10 + 18 + i * 44, 700 - 10 - 18);
        check(allClick, "3D board: the TOP / 3D, turn left, turn right and 2D buttons play the button click");
        check(!b.playsClickAt(350, 330) && !b.playsClickAt(10 + 18 + 4 * 44, 700 - 28), "3D board: a press on the board itself does not play the button click");
        boolean mine = View.BoardView3D.chosen();                                              // the player's own setting is put back
        View.BoardView3D.choose(false); boolean off = !View.BoardView3D.chosen();
        View.BoardView3D.choose(true); boolean on = View.BoardView3D.chosen();
        View.BoardView3D.choose(mine);
        check(off && on, "3D board: the choice of 3D or classic board is remembered");
    }
    /** A game of the level where player 0 rolled a 6 and can move all four pieces (one in the castle, three on the track). */
    static Game clickable(Difficulty d, GameController[] out) {
        out[0] = newGame(d, 4, new FakeUI()); Game g = out[0].game(); g.turn = 0;
        for (Cell c : g.board.cells()) c.special = Cell.Special.NONE;
        int[] pos = {-1, 3, 9, 15}; for (int k = 0; k < 4; k++) g.players.get(0).pieces[k] = pos[k];
        out[0].roll(new int[]{6, 2});                                          // 6 × (2 − 1) = 6 steps on every level
        return g;
    }
    static java.awt.image.BufferedImage paint3d(javax.swing.JComponent b) {
        java.awt.image.BufferedImage im = new java.awt.image.BufferedImage(b.getWidth(), b.getHeight(), java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D gr = im.createGraphics(); b.paint(gr); gr.dispose(); return im;
    }
    static void clickAt(javax.swing.JComponent b, java.awt.geom.Point2D.Double at) {
        int x = (int) Math.round(at.x), y = (int) Math.round(at.y); long t = System.currentTimeMillis();
        b.dispatchEvent(new java.awt.event.MouseEvent(b, java.awt.event.MouseEvent.MOUSE_PRESSED, t, 0, x, y, 1, false, java.awt.event.MouseEvent.BUTTON1));
        b.dispatchEvent(new java.awt.event.MouseEvent(b, java.awt.event.MouseEvent.MOUSE_RELEASED, t, 0, x, y, 1, false, java.awt.event.MouseEvent.BUTTON1));
    }

    /** Bugs found in the final code review (22/12/2026): each one was reproduced first, then fixed; these checks keep them fixed. */
    static void robustnessChecks() throws Exception {
        Game n = new Game(Difficulty.EASY, List.of(new Player("A|B 50%", Animal.CAT), new Player("C", Animal.BIRD)), new Random(1));
        String snap = GameSnapshot.write(n, Game.Phase.ROLL);
        check(GameSnapshot.read(snap).game.players.stream().anyMatch(p -> p.name.equals("A|B 50%")) && GameSnapshot.summary(snap).contains("A|B 50%"),
              "robust: a game with | and % in a player name can be saved and continued");

        Path db = tmp.resolve("q-locked.accdb"), keep = tmp.resolve("q-locked.keep"); QuestionBank qb = new QuestionBank(db);
        String[] o = {"A", "B", "C", "D"}; int size = qb.all().size(); Question first = qb.all().get(0); String text = first.text;
        Files.move(db, keep); Files.createDirectory(db);                                      // the database cannot be written now
        check(fails(() -> qb.add(Difficulty.EASY, "T", "Never saved?", o, 0)) && qb.all().size() == size, "robust: a question that could not be saved is not kept in memory");
        check(fails(() -> qb.update(first, first.level, "T", "Changed?", o, 0)) && first.text.equals(text), "robust: a change that could not be saved is taken back");
        check(fails(() -> qb.delete(first)) && qb.all().get(0) == first, "robust: a question that could not be deleted stays in its place");
        Files.delete(db); Files.move(keep, db);

        Path csv = tmp.resolve("long-topic.csv");
        Files.writeString(csv, String.join(",", QuestionCsv.HEADER) + "\n1,Easy," + "t".repeat(120) + ",Long topic?,a,b,c,d,A,\n2,Easy,Scrum,Good row?,a,b,c,d,A,\n");
        QuestionBank.ImportResult r = qb.importQuestions(QuestionCsv.parse(csv).rows);
        check(r.added == 1 && r.skipped.size() == 1 && new QuestionBank(db).all().size() == size + 1, "robust: a CSV row with a too long topic is skipped, the other rows are imported");

        GameController[] c = new GameController[1]; Game g = easy(c); Player p0 = g.current(); p0.pieces[0] = 3;
        Cell q = g.board.cell(g.keyOf(p0, 5)); q.special = Cell.Special.QUESTION; q.questionLevel = Difficulty.EASY;
        GameController bad = new GameController(g, new FakeUI() { @Override public boolean askQuestion(Question x) { throw new IllegalStateException("test"); } }, bank, repo, x -> {});
        java.io.PrintStream err = System.err; System.setErr(new java.io.PrintStream(java.io.OutputStream.nullOutputStream()));
        bad.roll(new int[]{2}); bad.pieceClicked(p0, 0);
        boolean on = waitFor(() -> g.turn == 1 && g.phase == Game.Phase.ROLL); System.setErr(err);
        check(on, "robust: an unexpected error ends the turn, the game never stays stuck");

        int twice = 0;
        for (int i = 0; i < 300; i++) {
            Game t = new Game(Difficulty.EASY, List.of(new Player("A", Animal.CAT), new Player("B", Animal.BIRD)), new Random(i));
            java.util.concurrent.atomic.AtomicInteger dice = new java.util.concurrent.atomic.AtomicInteger();
            t.addObserver(e -> { if (e.type == GameEvent.Type.DICE_ROLLED) dice.incrementAndGet(); });
            GameController tc = new GameController(t, new FakeUI(), bank, repo, x -> {});
            java.util.concurrent.CyclicBarrier both = new java.util.concurrent.CyclicBarrier(2);
            Runnable roll = () -> { try { both.await(); } catch (Exception ignored) { } tc.rollClicked(); };
            Thread a = new Thread(roll), b = new Thread(roll); a.start(); b.start(); a.join(); b.join();
            waitFor(() -> dice.get() > 0); Thread.sleep(1); if (dice.get() > 1) twice++; tc.shutdown();
        }
        check(twice == 0, "robust: a click in the same instant as the turn timer rolls only once (" + twice + " double rolls in 300)");

        Path admin = tmp.resolve("admin-bad.dat"); Files.writeString(admin, "not base64!:x");
        check(new AdminAccount(admin).login(AdminAccount.USER, AdminAccount.DEFAULT_PASSWORD) == AdminAccount.LoginResult.OK, "robust: a damaged administrator file does not crash the login");
    }
    static boolean fails(Runnable r) { try { r.run(); return false; } catch (RuntimeException e) { return true; } }

    public static void main(String[] a) throws Exception {
        GameController.FAST = true;
        tmp = Files.createTempDirectory("ludo");
        bank = new QuestionBank(tmp.resolve("questions.accdb"));
        Files.copy(Paths.get("data/History-DataBase_Tempalte - Game.csv"), tmp.resolve("h.csv"));
        repo = new HistoryRepository(tmp.resolve("h.csv"));
        check(bank.all().size() == defaultCount(), "default question bank loaded (" + bank.all().size() + ")");
        check(correctAnswersEncrypted(tmp.resolve("questions.accdb")), "question database: one row per default question in the Questions table, the correct answers are stored encrypted");
        questionBankChecks();
        explanationChecks();
        csvChecks();
        effectEventChecks();
        clickChecks();
        timerChecks();
        botPauseChecks();
        pauseInAMoveChecks();
        botStrategyChecks();
        HistoryRepository.LoadResult lr = repo.load();
        check(lr.invalidRows == 0 && !lr.records.isEmpty() && lr.records.get(0).places[0].equals("Mor"), "template CSV row is read, and every played game after it is valid");

        // board geometry per level
        for (Difficulty d : Difficulty.values()) {
            Board b = d.boardCreator().create(new Random());
            int q = (int) b.count(Cell.Special.QUESTION);
            check(b.size == d.gridSize && b.count(Cell.Special.SAFE) == d.safeSquares && q == 3 * d.questionsPerLevel
                && b.count(Cell.Special.SURPRISE) == d.surpriseSquares && b.arrowCount() == (d == Difficulty.EASY ? 4 : d == Difficulty.MEDIUM ? 8 : 12),
                d.label + " board: " + d.gridSize + "x" + d.gridSize + ", route length " + b.routeLength());
        }
        factoryMethodChecks();
        nfr11Checks();
        GameController[] c = new GameController[1]; Game g;
        g = easy(c); c[0].roll(new int[]{5}); check(g.phase == Game.Phase.NO_MOVE, "no entry without a 6");
        g = easy(c); c[0].roll(new int[]{6}); check(g.moves.size() == 4, "a 6 lets castle pieces enter");
        c[0].move(0); check(g.current().pieces[0] == 0 && g.turn == 0 && g.phase == Game.Phase.ROLL, "piece on start square, same player rolls again");
        g = easy(c); g.current().pieces[0] = 5; g.current().pieces[1] = 20;
        for (int i = 0; i < 2; i++) { c[0].roll(new int[]{6}); c[0].move(1); }
        c[0].roll(new int[]{6}); check(g.turn == 1, "third 6 in a row cancels the turn");
        g = easy(c); Player p0 = g.players.get(0), p1 = g.players.get(1);
        int idx = g.board.route(p1.animal).indexOf(g.board.route(p0.animal).get(10));
        p0.pieces[0] = 7; p1.pieces[0] = idx; c[0].roll(new int[]{3}); c[0].move(0);
        check(p0.pieces[0] == 10 && p1.pieces[0] == -1, "capture sends the opponent to its castle");
        g = easy(c); p0 = g.players.get(0); p1 = g.players.get(1); g.board.cell(g.board.route(p0.animal).get(10)).special = Cell.Special.SAFE;
        p0.pieces[0] = 7; p1.pieces[0] = idx; c[0].roll(new int[]{3}); c[0].move(0);
        check(p0.pieces[0] == 10 && p1.pieces[0] == idx, "no capture on a safe square");
        g = easy(c); p0 = g.players.get(0); p1 = g.players.get(1); p0.pieces[0] = 7; p0.pieces[1] = 30; p1.pieces[0] = idx; p1.pieces[1] = idx;
        c[0].roll(new int[]{5}); check(g.moves.keySet().equals(Set.of(1)), "Double Block: another piece must make the full move");
        g = easy(c); p0 = g.players.get(0); p1 = g.players.get(1); p0.pieces[0] = 7; p1.pieces[0] = idx; p1.pieces[1] = idx;
        c[0].roll(new int[]{5}); c[0].move(0); check(p0.pieces[0] == 9, "Double Block: the only option stops in front of it");
        g = easy(c); g.current().pieces[0] = 54; c[0].roll(new int[]{4}); check(g.phase == Game.Phase.NO_MOVE, "overshooting the finish is not allowed");
        g = easy(c); g.current().pieces[0] = 54; c[0].roll(new int[]{2}); c[0].move(0); check(g.players.get(0).pieces[0] == 56, "exact roll reaches the finish");

        FakeUI ui = new FakeUI(); c[0] = newGame(Difficulty.MEDIUM, 2, ui); g = c[0].game(); g.turn = 0; for (Cell cl : g.board.cells()) cl.special = Cell.Special.NONE;
        g.current().pieces[0] = g.finish() - 5; g.current().pieces[1] = 10; c[0].roll(new int[]{2, 3});
        check(g.moves.get(0).steps == 2 && g.moves.get(1).steps == 4, "home path uses the regular die; shared track 2×(3−1)=4");
        for (boolean right : new boolean[]{true, false}) {
            ui = new FakeUI(); ui.answer = right; c[0] = newGame(Difficulty.MEDIUM, 2, ui); g = c[0].game(); g.turn = 0;
            for (Cell cl : g.board.cells()) cl.special = Cell.Special.NONE;
            Cell q = g.board.cell(g.board.route(g.current().animal).get(20)); q.special = Cell.Special.QUESTION; q.questionLevel = Difficulty.HARD;
            g.current().pieces[0] = 17; c[0].roll(new int[]{3, 2}); c[0].move(0);
            check(g.players.get(0).pieces[0] == (right ? 23 : 17), "hard question " + (right ? "right: +3" : "wrong: −3"));
        }
        for (Surprise s : Surprise.values()) {
            ui = new FakeUI(); c[0] = newGame(Difficulty.MEDIUM, 2, ui); g = c[0].game(); g.turn = 0;
            for (Cell cl : g.board.cells()) cl.special = Cell.Special.NONE;
            g.board.cell(g.board.route(g.current().animal).get(20)).special = Cell.Special.SURPRISE;
            p0 = g.players.get(0); p1 = g.players.get(1); p0.pieces[0] = 17; p1.pieces[0] = 30; c[0].forceSurprise = s;
            c[0].roll(new int[]{3, 2}); c[0].move(0);
            boolean ok;
            switch (s) {
                case FINISH: ok = p0.pieces[0] == g.finish(); break;
                case CASTLE: ok = p0.pieces[0] == -1; break;
                case BACK3: ok = p0.pieces[0] == 17; break;
                case LOSE: ok = p0.skipNextTurn && g.turn == 1; break;
                case ULTRA: ok = g.turn == 0 && g.extraUltra && g.phase == Game.Phase.ROLL; break;
                default: ok = p1.pieces[0] == 27;
            }
            check(ok, "surprise: " + s.title);
        }
        // A 6 that lands on "Extra UltraBoost roll": the UltraBoost roll comes first, the 6's extra roll is still kept
        {
            ui = new FakeUI(); c[0] = newGame(Difficulty.MEDIUM, 2, ui); g = c[0].game(); g.turn = 0;
            for (Cell cl : g.board.cells()) cl.special = Cell.Special.NONE;
            g.board.cell(g.board.route(g.current().animal).get(20)).special = Cell.Special.SURPRISE;
            p0 = g.players.get(0); p0.pieces[0] = 14; c[0].forceSurprise = Surprise.ULTRA;
            c[0].roll(new int[]{6, 2}); c[0].move(0);                                   // 6 × (2 − 1) = 6 steps → surprise square
            boolean ultraFirst = g.turn == 0 && g.extraUltra && g.phase == Game.Phase.ROLL;
            c[0].roll(new int[]{3, 2}); c[0].move(0);                                   // the UltraBoost roll
            boolean sixKept = g.turn == 0 && g.phase == Game.Phase.ROLL && !g.extraUltra;
            c[0].roll(new int[]{2, 2}); c[0].move(0);                                   // the 6's extra roll; then the turn passes
            check(ultraFirst && sixKept && g.turn == 1, "6 + Extra UltraBoost: the extra roll from the 6 is not lost");
        }
        // "Move an opponent back": only pieces that can really move back are offered (FR-SUR-03/04)
        {
            ui = new FakeUI(); c[0] = opponentSurprise(ui, 2); g = c[0].game(); p1 = g.players.get(1);
            int home = g.finish() - 3; p1.pieces[0] = home; c[0].roll(new int[]{3, 2}); c[0].move(0);
            check(p1.pieces[0] == home, "opponent surprise: a piece on the home path is not moved back (cancelled)");

            ui = new FakeUI(); c[0] = opponentSurprise(ui, 2); g = c[0].game(); p1 = g.players.get(1);
            p1.pieces[0] = 0; c[0].roll(new int[]{3, 2}); c[0].move(0);
            check(p1.pieces[0] == 0, "opponent surprise: a piece on its start square is not moved (cancelled)");

            ui = new FakeUI(); c[0] = opponentSurprise(ui, 3); g = c[0].game(); p1 = g.players.get(1); Player p2 = g.players.get(2);
            p1.pieces[0] = g.finish() - 2; p2.pieces[0] = 40; c[0].roll(new int[]{3, 2}); c[0].move(0);
            check(p1.pieces[0] == g.finish() - 2 && p2.pieces[0] == 37, "opponent surprise: an opponent who cannot move is skipped, the next one is moved");

            ui = new FakeUI(); c[0] = opponentSurprise(ui, 2); g = c[0].game(); p0 = g.players.get(0); p1 = g.players.get(1);
            p1.pieces[0] = 80; p1.pieces[1] = 95;                                     // inner 52-square track, shared by every route
            String behind = g.keyOf(p1, 79); int k0 = g.board.route(p0.animal).indexOf(behind);
            p0.pieces[1] = k0; p0.pieces[2] = k0;                                    // p0's Double Block right behind p1's first piece
            check(g.piecesMovableBack(p1).equals(List.of(1)), "opponent surprise: a piece right behind a Double Block is not offered");
        }
        observerChecks();
        stateChecks();
        saveChecks();
        keyChecks();
        board3dChecks();
        robustnessChecks();
        int before = repo.load().records.size();
        play(Difficulty.EASY, 2); play(Difficulty.MEDIUM, 3); play(Difficulty.HARD, 4);
        HistoryRepository.LoadResult after = repo.load();
        check(after.records.size() == before + 3 && after.invalidRows == 0, "3 games appended to the history CSV (template columns)");
        System.out.println(Files.readAllLines(tmp.resolve("h.csv")).get(0).equals(HistoryRepository.HEADER) ? "header unchanged" : "HEADER CHANGED");
        System.out.println(String.join("\n", Files.readAllLines(tmp.resolve("h.csv"))));
        System.out.println("\n" + pass + " passed, " + fail + " failed");
        System.exit(fail == 0 ? 0 : 1);
    }
}
