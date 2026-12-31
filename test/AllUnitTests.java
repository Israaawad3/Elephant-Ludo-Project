import org.junit.runner.RunWith;
import org.junit.runners.Suite;

/**
 * JUnit 4 suite with all unit tests of iteration 3 (Practice 5: "Aggregating tests in suites").
 * Run it from Eclipse (Run As → JUnit Test) or with test/run_tests.sh / test\run_tests.bat.
 */
@RunWith(Suite.class)
@Suite.SuiteClasses({
    Model.GameTest.class,              // Habib Najjar – unit tests of the game rules (Game)
    Controller.DesignedCasesTest.class, // Habib Najjar – WB-01, WB-02, BB-01, BB-02; Samah Hammoud – WB-03, WB-04, BB-03, BB-04; Israa Awad – WB-05, WB-06, BB-05, BB-06; Samar – WB-07, WB-08, BB-07, BB-08
    Controller.TurnStateTest.class,     // Samah Hammoud – unit tests of the State pattern (TurnState)
    Model.HistoryRepositoryTest.class,  // Israa Awad – unit tests of the game history file (HistoryRepository)
    Model.BoardCreatorTest.class,       // Samar – unit tests of the Factory Method boards (BoardCreator)
    Model.HistoryStatsTest.class,       // Israa Awad – bonus: statistics of the saved games (HistoryStats)
    Model.PersonalRecordsTest.class,    // Israa Awad – bonus: personal records on the game-over screen (PersonalRecords)
    Model.QuestionStatsTest.class,      // Samar – bonus: question statistics for the administrator (QuestionStats)
    Model.QuestionStatsStoreTest.class, // Samar – bonus: the QuestionStats table of the database (QuestionStatsStore)
    Controller.QuestionCountingTest.class, // Samar – bonus: the game counts human answers, not bots' (GameController.land)
    Model.PracticeSessionTest.class,    // Samar – bonus: practice mode (PracticeSession)
    Model.CertificateTest.class,        // Samah Hammoud – bonus: winner certificate (Certificate)
    View.CertificateImageTest.class,    // Samah Hammoud – bonus: the certificate picture (CertificateImage)
    Model.QuestionReviewTest.class,     // Samah Hammoud – bonus: question review (QuestionReview)
    View.QuestionReviewCardTest.class,  // Samah Hammoud – bonus: the text of the review card (QuestionReviewCard)
    Model.GameHighlightsTest.class,     // Samah Hammoud – bonus: game highlights (GameHighlights)
    Model.GameRecordingTest.class,      // Samah Hammoud – bonus: game replay (GameRecording)
    View.RaceChartTest.class,           // Samah Hammoud – bonus: race chart (RaceChart)
    View.ReplayPanelTest.class,         // Samah Hammoud – bonus: the speed of the replay (ReplayPanel)
    Model.KeyMomentTest.class,          // Samah Hammoud – bonus: key moments of the replay (KeyMoment)
    Model.GameReportTest.class,         // Samah Hammoud – bonus: game report (GameReport)
    Model.ContinuedSetupTest.class      // Samah Hammoud – bug fix: Play again after a continued game (ContinuedSetup)
})
public class AllUnitTests {
}
