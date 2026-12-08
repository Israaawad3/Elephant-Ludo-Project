import org.junit.runner.RunWith;
import org.junit.runners.Suite;

/**
 * JUnit 4 suite with all unit tests of iteration 3 (Practice 5: "Aggregating tests in suites").
 * Run it from Eclipse (Run As → JUnit Test) or with test/run_tests.sh / test\run_tests.bat.
 */
@RunWith(Suite.class)
@Suite.SuiteClasses({
    Model.GameTest.class,              // Habib Najjar – unit tests of the game rules (Game)
    Controller.DesignedCasesTest.class // Habib Najjar – white-box WB-01, WB-02 and black-box BB-01, BB-02
    // the other members add their test classes here
})
public class AllUnitTests {
}
