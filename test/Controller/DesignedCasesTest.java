package Controller;

import static org.junit.Assert.*;

import Model.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * Runs the white-box and black-box test cases designed in iteration3_tests_Elephant. Each method gives the
 * input of the designed case and checks its expected output, so the "actual value" in the document comes from
 * the real code. Habib Najjar: WB-01, WB-02 (white box), BB-01, BB-02 (black box) – one assert per test, so a
 * case with two expected results has two tests. Samah Hammoud: WB-03, WB-04, BB-03, BB-04 – one assert per test. Israa Awad: WB-05, WB-06,
 * BB-05, BB-06 – one assert per test. Samar: WB-07, WB-08, BB-07, BB-08.
 */
public class DesignedCasesTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private Game g;
    private Player p0, p1;
    private GameController ctl;
    private boolean answerRight;

    /** A view that answers questions with {@link #answerRight}. */
    private class FakeUI implements GameUI {
        public boolean askQuestion(Question q) { return answerRight; }
        public void showSurprise(String t, String x) { }
        public Player chooseOpponent(List<Player> o) { return o.get(0); }
        public int rollForOpponent(Player o) { return 4; }
        public boolean saveFailed(String e) { return false; }
    }

    /** Fixture: an Easy game Habib (Cat) vs Israa (Bird), no special squares, Habib to move. */
    @Before
    public void setUp() throws Exception {
        GameController.FAST = true;
        g = new Game(Difficulty.EASY, new ArrayList<>(List.of(new Player("Habib", Animal.CAT), new Player("Israa", Animal.BIRD))), new Random(5));
        for (Cell c : g.board.cells()) c.special = Cell.Special.NONE;
        g.turn = 0;
        p0 = g.players.get(0); p1 = g.players.get(1);
        ctl = new GameController(g, new FakeUI(), new QuestionBank(tmp.getRoot().toPath().resolve("q.accdb")),
                new HistoryRepository(tmp.getRoot().toPath().resolve("h.csv")), r -> { });
    }

    @After
    public void tearDown() { ctl.shutdown(); }

    private int sameSquare(Player owner, int pos) { return g.board.route(owner.animal).indexOf(g.keyOf(p0, pos)); }

    /* ======================= white box ======================= */

    /** WB-01 (Habib) Game.capture: Habib lands on square 10 where Israa has one piece → capture() returns Israa. */
    @Test
    public void wb01_captureReturnsTheOpponent() {
        p0.pieces[0] = 10; p1.pieces[0] = sameSquare(p1, 10);
        assertSame(p1, g.capture(p0, 0));
    }

    /** WB-01 (Habib) Game.capture, same input → Israa's piece returns to its castle (position −1). */
    @Test
    public void wb01_capturedPieceGoesToCastle() {
        p0.pieces[0] = 10; p1.pieces[0] = sameSquare(p1, 10);
        g.capture(p0, 0);
        assertEquals(-1, p1.pieces[0]);
    }

    /** WB-02 (Habib) GameController.moveBy: a wrong hard answer moves a piece at position 2 back 3 steps → moveBy reports that the piece moved. */
    @Test
    public void wb02_moveBackReportsAMove() {
        p0.pieces[0] = 2;
        assertTrue(ctl.moveBy(p0, 0, -3));
    }

    /** WB-02 (Habib) GameController.moveBy, same input → the piece stops at its start square (0), not behind it. */
    @Test
    public void wb02_moveBackStopsAtStartSquare() {
        p0.pieces[0] = 2;
        ctl.moveBy(p0, 0, -3);
        assertEquals(0, p0.pieces[0]);
    }

    /* ======================= black box ======================= */

    /** BB-01 (Habib) question reward: hard question, wrong answer, piece 2 squares from its start → the piece stops at its start square. */
    @Test
    public void bb01_wrongHardAnswerNearStart() {
        Cell q = g.board.cell(g.keyOf(p0, 2)); q.special = Cell.Special.QUESTION; q.questionLevel = Difficulty.HARD;
        p0.pieces[0] = 0; answerRight = false;
        ctl.roll(new int[]{2});
        ctl.move(0);
        assertEquals(0, p0.pieces[0]);
    }

    /** BB-02 (Habib) exact finish: the piece is 2 squares from the finish, the roll is 3, no other piece is on the board → no legal move. */
    @Test
    public void bb02_noLegalMoveWhenTheRollIsTooBig() {
        p0.pieces[0] = g.finish() - 2;
        ctl.roll(new int[]{3});
        assertEquals(Game.Phase.NO_MOVE, g.phase);
    }

    /** BB-02 (Habib) exact finish, same input → the piece stays 2 squares before the finish. */
    @Test
    public void bb02_pieceStaysBeforeTheFinish() {
        p0.pieces[0] = g.finish() - 2;
        ctl.roll(new int[]{3});
        assertEquals(g.finish() - 2, p0.pieces[0]);
    }

    /* ======================= Samah Hammoud: WB-03, WB-04, BB-03, BB-04 ======================= */

    /** @return the WB-03 account: a new administrator account after the given number of wrong passwords */
    private AdminAccount adminAfterWrongLogins(int wrong) {
        AdminAccount admin = new AdminAccount(tmp.getRoot().toPath().resolve("admin.dat"));
        for (int i = 1; i <= wrong; i++) admin.login("admin", "guess" + i);
        return admin;
    }

    /** WB-03 (Samah) AdminAccount.login: two wrong passwords already, a third wrong password → login() returns LOCKED. */
    @Test
    public void wb03_thirdWrongPasswordLocksLogin() {
        assertEquals(AdminAccount.LoginResult.LOCKED, adminAfterWrongLogins(2).login("admin", "guess3"));
    }

    /** WB-03 (Samah) AdminAccount.login, same input → the account is locked after the third wrong password. */
    @Test
    public void wb03_accountIsLockedAfterTheThirdWrongPassword() {
        assertTrue(adminAfterWrongLogins(3).isLocked());
    }

    /** WB-03 (Samah) the input of the case: the first wrong password returns WRONG, not LOCKED. */
    @Test
    public void wb03_firstWrongPasswordIsOnlyWrong() {
        assertEquals(AdminAccount.LoginResult.WRONG, adminAfterWrongLogins(0).login("admin", "guess1"));
    }

    /** WB-03 (Samah) the input of the case: the second wrong password returns WRONG, not LOCKED. */
    @Test
    public void wb03_secondWrongPasswordIsOnlyWrong() {
        assertEquals(AdminAccount.LoginResult.WRONG, adminAfterWrongLogins(1).login("admin", "guess2"));
    }

    /** @return the WB-04 setup: player 1 is "Samah", player 2 types "samah" */
    private static GameSetup setupWithDuplicateName() {
        GameSetup setup = new GameSetup();
        setup.count = 2;
        setup.names[0] = "Samah";
        setup.names[1] = "samah";
        return setup;
    }

    /** WB-04 (Samah) GameSetup.nameError: player 1 is "Samah", player 2 types "samah" → "This name is already used." */
    @Test
    public void wb04_duplicateNameIgnoringCase() {
        assertEquals("This name is already used.", setupWithDuplicateName().nameError(1));
    }

    /** WB-04 (Samah) GameSetup.nameError, same input → the name of player 1 is valid (no message). */
    @Test
    public void wb04_firstPlayerNameIsValid() {
        assertEquals("", setupWithDuplicateName().nameError(0));
    }

    /** BB-03 (Samah) new administrator password: "elephant" (8 letters, no digit) is refused. */
    @Test
    public void bb03_passwordWithoutDigitIsRefused() {
        assertFalse(AdminAccount.validNewPassword("elephant"));
    }

    /** The BB-04 input: Samah (player 0) rolls 6, 6 and then a third 6 in the same turn. */
    private void rollThreeSixes() {
        p0.pieces[0] = 5;
        ctl.roll(new int[]{6}); ctl.move(0);          // first 6: 5 → 11, roll again
        ctl.roll(new int[]{6}); ctl.move(0);          // second 6: 11 → 17, roll again
        ctl.roll(new int[]{6});                       // third 6: cancelled
    }

    /** BB-04 (Samah) rule of 6: a third 6 in the same turn → the roll is cancelled and the piece stays at 17. */
    @Test
    public void bb04_thirdSixDoesNotMoveThePiece() {
        rollThreeSixes();
        assertEquals(17, p0.pieces[0]);
    }

    /** BB-04 (Samah) rule of 6, same input → the message says that the roll is cancelled. */
    @Test
    public void bb04_thirdSixShowsTheMessage() {
        rollThreeSixes();
        assertTrue(g.message().contains("rolled a third 6 in a row – the roll is cancelled and the turn passes."));
    }

    /** BB-04 (Samah) rule of 6, same input → it is the next player's turn. */
    @Test
    public void bb04_thirdSixPassesTheTurn() {
        rollThreeSixes();
        assertSame(p1, g.current());
    }

    /** BB-04 (Samah) rule of 6, same input → the next player can roll (phase ROLL). */
    @Test
    public void bb04_phaseIsRollAfterTheThirdSix() {
        rollThreeSixes();
        assertEquals(Game.Phase.ROLL, g.phase);
    }

    /* ======================= Israa Awad: WB-05, WB-06, BB-05, BB-06 ======================= */

    /** @return a history file in the temporary folder with the template header and the given rows */
    private HistoryRepository historyWith(String... rows) throws Exception {
        Path f = tmp.getRoot().toPath().resolve("history.csv");
        Files.write(f, (HistoryRepository.HEADER + "\r\n" + String.join("\r\n", rows) + "\r\n").getBytes(StandardCharsets.UTF_8));
        return new HistoryRepository(f);
    }

    /** WB-05 (Israa) GameSetup.animalError: animals Cat, Bird, Bird → player 3 is told that player 2 already has the Bird. */
    @Test
    public void wb05_duplicateAnimalNamesTheEarlierPlayer() {
        GameSetup s = new GameSetup();
        s.count = 3;
        s.animals[0] = Animal.CAT; s.animals[1] = Animal.BIRD; s.animals[2] = Animal.BIRD;
        assertEquals("Player 2 has this animal – choose another.", s.animalError(2));
    }

    /** WB-06 (Israa) HistoryRepository.nextGameId: the file has the games 7 and 3, in this order → the next ID is 8. */
    @Test
    public void wb06_nextIdIsHighestPlusOne() throws Exception {
        HistoryRepository repo = historyWith("7,hard,19/10/2026;12:01:00,Mor,Noy,Safa,Muhammed,01:05:04",
                "3,easy,03/11/2026;13:25:13,P1,P0,,,00:00:13");
        assertEquals(8, repo.nextGameId());
    }

    /** @return the BB-05 setup: valid names (Israa, Samah) and animals, with the given number of players */
    private static GameSetup setupWithPlayers(int count) {
        GameSetup s = new GameSetup();
        s.names[0] = "Israa"; s.names[1] = "Samah";
        s.count = count;
        return s;
    }

    /** BB-05 (Israa) number of players: 1 player, everything else in the setup is valid → the setup is not valid. */
    @Test
    public void bb05_onePlayerIsNotValid() {
        assertFalse(setupWithPlayers(1).valid());
    }

    /** BB-05 (Israa) number of players, same input → no players are created, so no game can start. */
    @Test
    public void bb05_onePlayerCreatesNoPlayers() {
        assertThrows(IllegalStateException.class, setupWithPlayers(1)::players);
    }

    /** BB-05 (Israa) control: the same setup with 2 players is valid, so in the two tests above only the number of players is wrong. */
    @Test
    public void bb05_sameSetupWithTwoPlayersIsValid() {
        assertTrue(setupWithPlayers(2).valid());
    }

    /** @return the BB-06 history file loaded: one valid row (game 1) and one row with the level "expert" */
    private HistoryRepository.LoadResult loadHistoryWithUnknownLevel() throws Exception {
        return historyWith("1,hard,19/10/2026;12:01:00,Mor,Noy,Safa,Muhammed,01:05:04",
                "2,expert,19/10/2026;12:01:00,Mor,Noy,Safa,Muhammed,01:05:04").load();
    }

    /** BB-06 (Israa) history file: one valid row and one row with the level "expert" → exactly 1 game is loaded. */
    @Test
    public void bb06_onlyTheValidGameIsLoaded() throws Exception {
        assertEquals(1, loadHistoryWithUnknownLevel().records.size());
    }

    /** BB-06 (Israa) history file, same input → the loaded game is game 1 (the valid row). */
    @Test
    public void bb06_theLoadedGameIsGame1() throws Exception {
        assertEquals(1, loadHistoryWithUnknownLevel().records.get(0).gameId);
    }

    /** BB-06 (Israa) history file, same input → 1 invalid row is counted. */
    @Test
    public void bb06_oneInvalidRowIsCounted() throws Exception {
        assertEquals(1, loadHistoryWithUnknownLevel().invalidRows);
    }

    /** BB-06 (Israa) history file, same input → the bad row is not a read error: the program goes on (no crash). */
    @Test
    public void bb06_noReadError() throws Exception {
        assertNull(loadHistoryWithUnknownLevel().readError);
    }

    /* ======================= Samar: WB-07, WB-08, BB-07, BB-08 ======================= */

    /** @return the question bank with the 40 default questions, in the temporary folder */
    private QuestionBank bank() { return new QuestionBank(tmp.getRoot().toPath().resolve("samar.accdb")); }

    /** @return a bank with {@code total} questions; they are deleted from the largest level, so every level keeps far more than 5 */
    private QuestionBank bankWith(int total) {
        QuestionBank b = bank();
        while (b.all().size() > total) {
            Difficulty most = Difficulty.EASY;
            for (Difficulty d : Difficulty.values()) if (b.count(d) > b.count(most)) most = d;
            for (Question q : b.all()) if (q.level == most) { b.delete(q); break; }
        }
        return b;
    }

    /** WB-07 (Samar) Game.piecesMovableBack: a free piece, one on its start square, one right behind a Double Block and one in the castle → only piece 0. */
    @Test
    public void wb07_onlyTheFreePieceCanMoveBack() {
        p1.pieces[0] = 20; p1.pieces[1] = 0; p1.pieces[2] = 10; p1.pieces[3] = -1;
        int block = g.board.route(p0.animal).indexOf(g.keyOf(p1, 9));       // the square behind Israa's piece 2
        p0.pieces[0] = block; p0.pieces[1] = block;
        List<Integer> expected = List.of(0);
        List<Integer> movable = g.piecesMovableBack(p1);
        assertEquals(expected, movable);
    }

    /** WB-08 (Samar) QuestionBank.duplicateText: question 1 is edited and gets the text of question 2 in capitals with spaces around it → duplicate. */
    @Test
    public void wb08_textOfAnotherQuestionIsADuplicate() {
        QuestionBank b = bank();
        Question first = b.all().get(0), second = b.all().get(1);
        boolean duplicate = b.duplicateText("  " + second.text.toUpperCase() + " ", first.id);
        assertTrue(duplicate);
    }

    /** BB-07 (Samar) deletion limit: the bank has exactly 30 questions → deleting one is blocked, with the reason. */
    @Test
    public void bb07_deletingFromThirtyQuestionsIsBlocked() {
        QuestionBank b = bankWith(30);
        String reason = b.deletionBlockedReason(b.all().get(0));
        assertEquals("Deleting this question would leave only 29 questions (minimum 30). Add a question first.", reason);
    }

    /** BB-07 (Samar) deletion limit, the valid side of the boundary: the bank has 31 questions → deleting one is allowed. */
    @Test
    public void bb07_deletingFromThirtyOneQuestionsIsAllowed() {
        QuestionBank b = bankWith(31);
        String reason = b.deletionBlockedReason(b.all().get(0));
        assertNull(reason);
    }

    /** BB-08 (Samar) new question with two identical answers (Scrum, Kanban, scrum, XP), everything else valid → refused, with the reason. */
    @Test
    public void bb08_identicalAnswersAreRefused() {
        String[] answers = {"Scrum", "Kanban", "scrum", "XP"};
        String reason = bank().check(null, Difficulty.EASY, "Which framework uses sprints?", answers, 0).toString();
        assertEquals("The four answers must be different.", reason);
    }
}
