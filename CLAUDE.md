# CLAUDE.md – Ludo · Educational Edition (Group Elephant)

> Read this file first. It explains what the project is, how it is built, every rule the game implements, how to run and test it,
> the design decisions behind it, and everything that was done so far – so that anyone (or any AI assistant) can continue the work
> without asking the original authors.
> FOR THE AI AGENT WORKING ON THIS PROJECT, UPDATE THIS FILE AFTER EVERY CHANGE
> Last updated: 1 January 2027 (docs only: Samah's four features are counted as two bonuses – game replay and report; end-of-game summary and certificate – so the project has 13; report 9.15–9.16, Elephant_bonus v1.8 sections 12–13) · previous: 31 December 2026 (Samah's bonuses, pushed to `main`: game replay with race chart and highlights, game report, end-of-game summary, winner certificate; *Play again* after a continued game fixed; 111 new JUnit tests, suite 407; report 9.15–9.18, Elephant_bonus v1.7 sections 12–15, presentation, Scrum rows; JAR rebuilt) · previous: 31 December 2026 (Samar's bonus, PR #25: practice mode – `PracticeSession`, `PracticePanel`; *Stop practice* / Esc added by Habib; 36 new JUnit tests, suite 296; report 9.14, Elephant_bonus v1.6 section 11, presentation, Scrum rows; JAR rebuilt) · previous: 31 December 2026 (Samar's bonus, PR #24: question statistics – `QuestionStats`, `QuestionStatsStore`, column *Answered right*; 15 sample games in `data/`; long moves on the 3D board fixed; 75 new JUnit tests, suite 260; report 9.13, Elephant_bonus v1.5 section 10, presentation, Scrum rows; JAR rebuilt) · previous: 31 December 2026 (keyboard on the question card: A–D / 1–4 and Enter; `Modal.onKey`, focus guard, Cancel on "Exit Ludo?" over a question; `DialogKeyTest` 41 checks; report 9.11, Elephant_bonus v1.4, Scrum rows; JAR rebuilt) · previous: 28 December 2026 (final UI: the four animals redrawn, main menu centered with a character on each side, `Icons.Kind.CHART`, compact game-over rows when records are shown; Elephant_bonus v1.3 and presentation updated; JAR rebuilt with the statistics bonus) · previous: 27 December 2026 (Israa's bonus on branch `israa`: Statistics screen `StatsPanel` + `HistoryStats`, personal records on the game-over screen `PersonalRecords`; `HistoryStatsTest` 27 + `PersonalRecordsTest` 22 JUnit tests, suite 185; JAR not rebuilt – Habib builds it) · previous: 26 December 2026 (pause and leave: 4 bugs fixed in `GameController`, Save & leave works in the middle of a move, `EngineTest.pauseInAMoveChecks`, 184 checks) · previous: 22 December 2026 (final code review: 6 bugs fixed, `EngineTest.robustnessChecks`, 176 checks; GitHub Actions; presentation and bonus file revised) · previous: 22 December 2026 (Exercise 7 – final project: `docs/projectClosure_Elephant.pptx/.pdf` and `docs/Elephant_bonus.docx/.pdf`; the submission folder SQAproject_Elephant is built from main with git archive) · previous: 21 December 2026 (the 3D board's round buttons play the button click; EngineTest 168 checks) · previous: 21 December 2026 (bonus after Iteration 3: the 3D board `BoardView3D` – shown by default, top / table view, turn and drag, 2D / 3D buttons on the boards; a visible hop per step in `GameController.move`; EngineTest 168 checks; tag `before-3d-board` = the submitted Iteration 3 code; report and Scrum not updated yet – waiting for the final-project instructions) · previous: 20 December 2026 (keyboard: P / H close their cards, keypad and Hebrew layout, key hints under the board; EngineTest 150 checks) · previous: 20 December 2026 (bonus: keyboard shortcuts R, 1–4, Enter, P, H; EngineTest 147 checks; report section 9.11; Scrum rows) · previous: 18 December 2026 (final version of Iteration 3: 136 JUnit tests, one assert each, for all four members; report counts updated; every Iteration 3 Scrum task completed; submission zip built from main) · previous: 18 December 2026 (Samah's tests: one assert per test – `TurnStateTest` 14 → 37 tests, WB-03 → 4, WB-04 → 2 and BB-04 → 4 tests, suite 136 tests; tests document sections 5–8 and Scrum report updated) · previous: 17 December 2026 (Israa's tests: one assert per test – `HistoryRepositoryTest` 12 → 25 tests, BB-05 → 3 and BB-06 → 4 tests, suite 106 tests; tests document sections 9–12 and Scrum report updated) · previous: 17 December 2026 (Scrum report: Samar's iteration 3 rows split to one task per row, missing tasks added, rows in the order of the Legend – the row numbers changed, find a task by its name) · previous: 16 December 2026 (iteration 3 tests – Samar's part: `Model.BoardCreatorTest` (16 JUnit tests of the Factory Method boards) and the designed cases WB-07, WB-08, BB-07, BB-08 in `DesignedCasesTest`) · previous: 15 December 2026 (bonus: save and resume a game – SavedGames table, Save & leave / Continue saved game) · previous: 15 December 2026 (Scrum report: a task for every game feature – Iteration 1 feedback) · previous: 14 December 2026 (Habib's tests: one assert per test, 67 JUnit tests; Scrum report split into one task per row; no AI co-author lines in commits – TA feedback; iteration 3 documents added to `docs/` – binary files: pull before editing, one editor at a time) · previous: 13 December 2026 (iteration 3 tests – Israa's part: `Model.HistoryRepositoryTest` (12 JUnit tests of the history file) and the designed cases WB-05, WB-06, BB-05, BB-06 in `DesignedCasesTest`) · previous: 13 December 2026 (iteration 3 tests – Samah's part: `Controller.TurnStateTest` (14 JUnit tests of the State pattern) and the designed cases WB-03, WB-04, BB-03, BB-04 in `DesignedCasesTest`) · previous: 8 December 2026 (UI polish: themed scroll bars, tooltips, drop-down lists, focus frames, row hover, system file windows; rules screen rewritten to explain the whole game flow; sound bonus extended: a click for every button and a sound on / off button on every screen; iteration 3: questions in an MS Access database via UCanAccess, exactly 40 default questions from the course material, JUnit 4 tests – Habib's part) · previous: 3 December 2026 (State pattern `TurnState`) · previous: 30 November 2026 (bot levels rebuilt as `BotStrategy` – Strategy pattern; Hard bot = one-ply expectimax with exact dice probabilities) · Branch this file was written for: `main` · Repository: `Israaawad3/Elephant-Ludo-Project`

---

## 1. What this project is

**Ludo – Educational Edition** is a desktop board game written in **Java (Swing)** for the course
*Agile Software Engineering and Software Quality Assurance in Information Systems* (University of Haifa, Dept. of Information Systems).

It is classic Ludo for **2–4 players on one computer**, extended with the course's special features:

| Feature | Summary |
|---|---|
| 3 difficulty levels | Each level has its own, bigger board (Easy 15×15, Medium 17×17, Hard 19×19) |
| Special dice | Boost (1–3) on Medium, UltraBoost (1–6) on Hard; steps = regular die × (N − 1) |
| Question squares | Multiple-choice software-engineering questions in 3 levels; right = forward, wrong = back |
| Surprise squares | 6 random outcomes with fixed probabilities |
| Double Block | Two pieces of one player on a square block opponents in both directions |
| Game history | Every finished game is appended to the **course CSV template** |
| Admin area | Password-protected wizard to view / add / edit / delete questions |
| Question database | The questions are stored in an **MS Access database** (`data/questions.accdb`, read through UCanAccess); 40 default questions from the course material |

Group: **Elephant** – GitHub accounts: `Israaawad3`, `samahhammoud37`, `samar1611`, `HabibNajjar11`.

### Course requirements this code must keep satisfying
1. **Java** project, version control on **GitHub**, every member commits weekly.
2. **MVC with packages named exactly `Model`, `View`, `Controller`** (capital letters, do not rename).
3. A **runnable `LudoElephant.jar`** must be submitted with the code (zip). *A submission that does not run or compile gets 0.* It must run on more than one computer.
4. History is stored in the **fixed CSV template** from the course (see §7) – never change its columns.
5. The question bank has **at least 30 questions** on the course topics (Agile, Scrum, SRS, MVC, Design Patterns, QA…).
6. The question-management screen must be **protected from regular players**.
7. Use of **design patterns**, clear documentation, edge-case handling, clean UI (these are graded).

---

## 2. Quick start

Requirement: **Java 17 or later** (use Eclipse Temurin from adoptium.net or Oracle JDK 17+; *not* the old Java 8 from java.com).

| Task | Command |
|---|---|
| Run the game | `java -jar LudoElephant.jar` (or double-click the JAR, `run.bat`, or `./run.sh`) |
| Build the JAR | `./build.sh` (macOS/Linux) or `build.bat` (Windows) |
| Run all automated tests (no window) | `sh test/run_tests.sh` (or `test\run_tests.bat`) – build first; runs EngineTest, SetupHistoryTest and the JUnit 4 suite `AllUnitTests` |
| Run the JUnit tests in Eclipse | Add JUnit 4 to the build path (or the jars in `lib/test`), right-click `test/AllUnitTests.java` → Run As → JUnit Test |
| Run in VS Code | Open the folder → install *Extension Pack for Java* → *Run and Debug* → **Run Ludo (Controller.Main)** |

* `build.sh` compiles `src/` with `javac --release 17` against the jars in `lib/`, unpacks those jars into `bin/` (merging the two `META-INF/services/java.sql.Driver` files of UCanAccess and HSQLDB), copies `resources/` into `bin/`, and creates `LudoElephant.jar` using `MANIFEST.MF` (`Main-Class: Controller.Main`). So the JAR still runs alone with a double-click – no classpath, no installation.
* **Keep `LudoElephant.jar` and the `data/` folder together.** The game finds `data/` next to the JAR (or in the project folder when started from an IDE). If you move only the JAR, a new empty `data/` is created.
* **macOS warning "Apple could not verify LudoElephant.jar":** click *Done*, then *System Settings → Privacy & Security → Open Anyway*, or run from Terminal with `java -jar LudoElephant.jar`, or remove the flag: `xattr -dr com.apple.quarantine .`
* **Default administrator login:** user `admin`, password `ludo2026`.
* **Always rebuild the JAR before a submission** so it matches the source (the JAR is committed on purpose because the course requires it).

---

## 3. Repository layout

```
LudoElephant/
├── LudoElephant.jar            runnable JAR (committed on purpose – required by the course)
├── MANIFEST.MF                 Main-Class: Controller.Main
├── build.sh / build.bat        build the JAR           run.sh / run.bat   start the game
├── README.md                   short user-facing readme
├── CLAUDE.md                   this file
├── .gitignore                  bin/, test-bin/, data/admin.dat, data/questions.dat (old format), data/*.laccdb, data/*.bad
├── lib/                        UCanAccess 5.0.1, Jackcess 3.0.1, HSQLDB 2.5.0, Commons Lang 3.8.1, Commons Logging 1.2 – packed into the JAR
│   └── test/                   JUnit 4.13.2 + Hamcrest 3.0 – only for compiling and running the tests (not in the JAR)
├── .github/workflows/tests.yml   GitHub Actions: build and all tests on Linux and Windows, GuiPlayTest on a virtual display, JaCoCo coverage
├── .vscode/                    run configuration + build tasks for VS Code
├── data/
│   └── History-DataBase_Tempalte - Game.csv   the course CSV (header + sample row UNCHANGED), then 15 sample games
├── docs/
│   ├── iteration1_scrumReport_Elephant.xlsx   HW4 SCRUM report of iteration 1 (course template columns)
│   ├── iteration3_report_Elephant.docx        system report (Iterations 1–2 report continued; Iteration 3 = section 9)
│   ├── iteration3_scrumReport_Elephant.xlsx   SCRUM report with the Iteration03 rows
│   ├── iteration3_tests_Elephant.docx         tests document: WB / BB cases and JUnit results tables of every member
│   ├── projectClosure_Elephant.pptx / .pdf    Exercise 7: project-closure presentation (5 min, parts a–f; script, presenter and facts in the speaker notes)
│   └── Elephant_bonus.docx / .pdf             Exercise 7: bonus summary – each bonus, where to see it, its code and tests; quality work beyond the requirements
├── resources/                  packed into the JAR (loaded from the class path)
│   ├── art/                    animal pictures (vector drawings exported as PNG, 2x size): cat_die, bird_edge, frog_cheer, rabbit_sit, portrait_*; gift icons
│   ├── fonts/                  Karantina (titles) + Poppins Bold (board symbols), SIL OFL licences
│   └── data/questions_default.tsv   the 40 default questions (tab separated) – the same as docs/questions_Elephant.xlsx
├── src/
│   ├── Model/                  game state and rules – no Swing code
│   ├── View/                   Swing screens, board drawing, dialogs, look and feel
│   └── Controller/             Main, AppController (navigation), GameController (turn flow), GameUI
└── test/
    ├── AllUnitTests.java       JUnit 4 suite (@RunWith(Suite.class)) with the unit-test classes below
    ├── Model/GameTest.java     JUnit: 26 unit tests of the game rules in Game, one assert each (Habib)
    ├── Controller/DesignedCasesTest.java  JUnit: the designed white-box / black-box cases of iteration3_tests_Elephant (Habib: WB-01, WB-02, BB-01, BB-02; Samah: WB-03, WB-04, BB-03, BB-04; Israa: WB-05, WB-06, BB-05, BB-06; Samar: WB-07, WB-08, BB-07, BB-08)
    ├── Controller/TurnStateTest.java      JUnit: 37 unit tests of the State pattern TurnState, one assert each (Samah, ST-01 … ST-37)
    ├── Model/HistoryRepositoryTest.java  JUnit: 25 unit tests of the game history file in HistoryRepository, one assert each (Israa, HT-01 … HT-25)
    ├── Model/BoardCreatorTest.java      JUnit: 16 unit tests of the Factory Method boards in BoardCreator, one assert each (Samar, BT-01 … BT-16)
    ├── Model/HistoryStatsTest.java      JUnit: 27 unit tests of the statistics bonus HistoryStats, one assert each (Israa, HS-01 … HS-27)
    ├── Model/PersonalRecordsTest.java   JUnit: 22 unit tests of the personal records bonus PersonalRecords, one assert each (Israa, PR-01 … PR-22)
    ├── Model/QuestionStatsTest.java     JUnit: 35 unit tests of the question statistics bonus QuestionStats (Samar, QS-01 … QS-35)
    ├── Model/QuestionStatsStoreTest.java JUnit: 32 unit tests of the table QuestionStats and of the counts in QuestionBank (Samar, SS-01 … SS-32)
    ├── Controller/QuestionCountingTest.java JUnit: 8 unit tests of the counting in the game (Samar, QC-01 … QC-08)
    ├── Model/PracticeSessionTest.java   JUnit: 36 unit tests of the practice mode bonus PracticeSession, one assert each (Samar PS-01 … PS-28, Habib PS-29 … PS-36)
    ├── Model/GameRecordingTest.java     JUnit: 28 unit tests of the game replay recorder GameRecording, one assert each (Samah, GR-01 … GR-28)
    ├── Model/KeyMomentTest.java         JUnit: 13 unit tests of the highlights of the replay KeyMoment (Samah, KM-01 … KM-13)
    ├── View/RaceChartTest.java          JUnit: 6 unit tests of the race chart (Samah, RC-01 … RC-06)
    ├── View/ReplayPanelTest.java        JUnit: 3 unit tests of the "30 s" speed (Samah, RP-01 … RP-03)
    ├── Model/GameReportTest.java        JUnit: 11 unit tests of the game report (Samah, RE-01 … RE-11)
    ├── Model/QuestionReviewTest.java    JUnit: 8 unit tests of the questions of a game (Samah, QR-01 … QR-08)
    ├── View/QuestionReviewCardTest.java JUnit: 4 unit tests of the text of the review card (Samah, QC-R1 … QC-R4)
    ├── Model/GameHighlightsTest.java    JUnit: 11 unit tests of the awards (Samah, GH-01 … GH-11)
    ├── Model/CertificateTest.java       JUnit: 15 unit tests of the certificate texts (Samah, CT-01 … CT-15)
    ├── View/CertificateImageTest.java   JUnit: 2 unit tests of the certificate picture (Samah, CI-01, CI-02)
    ├── Model/ContinuedSetupTest.java    JUnit: 10 unit tests of Play again after a continued game (Samah, CS-01 … CS-10)
    ├── EngineTest.java         184 automated checks of the rules, the Observer, Factory Method and State patterns, the bot levels, the 3D board and NFR-11 (no window)
    ├── SetupHistoryTest.java   automated checks of setup validation and the history CSV (no window)
    ├── GuiPlayTest.java        plays full games through the real window
    └── run_tests.sh / .bat
```

`data/questions.accdb` – the question database (MS Access 2010) – is in the repository with the 40 default questions; the game creates it again from the defaults if it is missing. Created at run time (git-ignored): `admin.dat` (password hash) and the lock file `questions.laccdb` while Access has the database open. An older `questions.dat` (encrypted file of iterations 1–2) is imported once if `questions.accdb` is missing.

---

## 4. Architecture (MVC)

```
 View  ── user actions ─▶  Controller  ── updates ─▶  Model
  ▲                                                      │
  └──────── GameObserver.update(GameEvent) ◀─────────────┘
```

### 4.1 Model (`src/Model`) – pure Java, no Swing
| Class | Responsibility |
|---|---|
| `Game` | State of one game: players, turn, dice values, phase, ranking, log. Rules: `legalMoves()`, `capture()`, `isSafe()`, `opponentBlock()`, `finalRanking()`. **Observer – Subject**: `addObserver()`, `removeObserver()`, `notifyObservers(type)`; `say()` sends `MESSAGE`, `fire()` is a shortcut for `STATE_CHANGED`. |
| `Board`, `Cell` | Board geometry: squares, routes per animal. `Board` is **abstract** (Factory Method product) and holds the shared 52-square inner track, home path and geometry helpers (`ring`, `off`, `rotate`). |
| `EasyBoard`, `MediumBoard`, `HardBoard` | Concrete products: each overrides `outerTrack()` and `outerArrows()` with the outer track(s) of its level (Easy: none). |
| `BoardCreator` | **Factory Method** creator: `create(random)` calls the factory method `createBoard()`, then lays out the routes and places safe/question/surprise squares randomly. |
| `EasyBoardCreator`, `MediumBoardCreator`, `HardBoardCreator` | Concrete creators: `createBoard()` returns the board of their level. `Difficulty.boardCreator()` gives the creator of a level. |
| `Difficulty` | Easy / Medium / Hard configuration (grid size, counts of special squares, multiplier die, question steps). |
| `Animal` | The four characters: Cat (red, crown), Bird (green, star), Rabbit (yellow, crescent), Frog (blue, clover). `BOARD_ORDER` = clockwise from top-left: **Bird, Rabbit, Frog, Cat**. |
| `Player`, `Move` | A player (name, animal, 4 pieces, skip flag); a legal move. |
| `Surprise` | The 6 surprise outcomes and `draw(Random)` with their probabilities. |
| `QuestionCsv` | CSV export / import of the question bank (format above in §6); `ParseResult` = rows + line errors. |
| `Question`, `QuestionBank` | Questions, validation rules, no-repeat picking, and persistence in the MS Access database `data/questions.accdb` (table `Questions`: ID, QuestionLevel, Topic, QuestionText, Answer1–4, CorrectAnswer, Explanation) through the UCanAccess JDBC driver. The whole bank is kept in memory; every add / edit / delete rewrites the table in one transaction. `CorrectAnswer` is AES-GCM of "id:index" in Base64. |
| `QuestionStats` | **Question statistics (bonus)**: immutable counts of one question (`asked`, `correct`), `ratePercent()`, `text()` = "60 % (12/20)", and `warning(level)`: from `MIN_ANSWERS` = 10 answers *Too hard?* (Easy < 40 %, Medium < 25 %) or *Too easy?* (Medium ≥ 90 %, Hard ≥ 80 %). |
| `QuestionStatsStore` | The table `QuestionStats` (QuestionID, Asked, Correct) of `data/questions.accdb`, through UCanAccess; created by the first answer. `record`, `loadAll`, `get`, `remove`, `resetAll`. Used only through `QuestionBank` (`recordAnswer`, `stats`, `resetStats`). |
| `PracticeSession` | **Practice mode (bonus)**: one round of up to `LENGTH` = 10 questions of a level (random order, no repeats) without a game: `current()`, `answer(right)`, `stop()` (ends the round early, the answers so far count), `stopped()`, `wrong()`, `scoreText()`, `verdict()`. Saves nothing. |
| `GameSnapshot` | **Save and resume (bonus)**: `write(game, phase)` turns an unfinished game into `key=value` text (level, the random special squares, players with pieces / skip flag / statistics, turn, dice, rule-of-6 counters, used questions, timers, elapsed time, move log); `read(text)` builds the `Game` again (refuses a damaged text with `IllegalArgumentException`); `summary(text)` = "Medium · Habib, Robo". |
| `SavedGameStore` | One saved game in the table `SavedGames` (Slot, SavedAt, Summary, Snapshot MEMO) of `data/questions.accdb`, through UCanAccess; `save` replaces the old save, `load`, `delete`. |
| `GameSetup` | The choices made before a game and their validation rules; creates the players. |
| `HistoryRecord`, `HistoryRepository` | One CSV row; read (skipping invalid rows), append and export in the course template format. |
| `HistoryStats` | **Statistics (bonus)**: `of(records, level or null)` – games per level, average / longest / shortest game, and per player (`PlayerStats`) games, wins, win rate, average place, hardest level won, fastest win; `players()` in `LEADERBOARD` order (wins, win rate, average place, name). Players = names compared ignoring case; the newest spelling is shown. Also `seconds("HH:MM:SS")` / `format(seconds)`. |
| `PersonalRecords` | **Personal records (bonus)**: `forGame(history, game)` compares a finished game with the rows *before* it (rows from the same game ID on are ignored) and returns `Record`s (`kind`, `player`, `text`) in `Kind` order: `FIRST_WIN`, `FIRST_WIN_ON_LEVEL`, `WIN_STREAK` (≥ 3 of the winner's own games in a row), `WIN_MILESTONE` (5, 10, 25, every 50th), `FASTEST_WIN` (strictly faster than the winner's earlier wins on the level), `LEVEL_RECORD` (strictly faster than every earlier game on the level), `FIRST_GAME` (newcomers other than the winner, in one record). |
| `GameRecording` | **Game replay (bonus)**: **Concrete Observer** of `Game`; adds a `Frame` (pieces, turn, message) on `PIECE_MOVED` / `MESSAGE` and unregisters on `GAME_OVER`. `copyOfGame()` (through `GameSnapshot`) + `show(copy, i)` put a frame on a copy, never on the real game; `percent`, `leader`, `leadChanges` for the race chart. Kept in memory only. |
| `KeyMoment` | **Highlights of the replay (bonus)**: `of(recording, game)` compares every frame with the one before: a piece lost, a piece at the finish, a new leader; `next(moments, frame)`. |
| `GameReport` | **Game report (bonus)**: `html(...)` = the finished game as one web page without other files; all names and questions are escaped. |
| `QuestionReview`, `GameHighlights` | **End-of-game summary (bonus)**: the questions of a game (from `Game.usedQuestions`), and the awards *Most captures*, *Quiz master*, *All answers right* (≥ 2 questions); no award on a tie. |
| `Certificate` | **Winner certificate (bonus)**: its texts and a safe file name. |
| `ContinuedSetup` | Fills the setup with the players, level and timers of a continued game, so *Play again* works. |
| `AdminAccount` | Admin login: salted SHA-256, lockout after 3 failures, password rule. |
| `DataPaths` | Finds the `data/` folder next to the JAR. |
| `GameObserver`, `GameEvent` | **Observer** interface (`update(GameEvent)`) and the event the Subject sends: `DICE_ROLLED`, `PIECE_MOVED`, `MESSAGE`, `TURN_CHANGED`, `STATE_CHANGED`, `GAME_OVER`, and (iteration 3, for sounds and animations) `CAPTURE`, `PIECE_FINISHED` (both with `GameEvent.key` = the square), `ANSWER_RIGHT`, `ANSWER_WRONG`, `SURPRISE`. `Game.notifyObservers(type, key)` sends an event about a square. |

### 4.2 View (`src/View`) – Swing
| Class | Role |
|---|---|
| `MainFrame` | The window: top bar with breadcrumbs and the **sound on / off button** (top-right, every screen), background doodles, toast messages, **centered stage layout**. Marker interfaces `TopAligned`, `FillHeight`, `Plain` control how a screen is placed. |
| `HomePanel`, `SetupPanel`, `GamePanel`, `ResultsPanel`, `HistoryPanel`, `StatsPanel`, `PracticePanel`, `RulesPanel`, `LoginPanel`, `QuestionsPanel`, `QuestionFormPanel` | One class per screen. `HomePanel` shows *Continue saved game* only when a save exists; the pause menu of `GamePanel` has *Save & leave*. |
| `BoardView` | The classic flat board: draws the board and the pieces; handles clicks on movable pieces (pulsing ring). **Concrete Observer**: repaints on every event except `DICE_ROLLED`; unregisters in `stop()`. |
| `BoardView3D` | **The 3D board (bonus, 21 December 2026), shown by default**: the same squares, symbols, pieces, rings and clicks as `BoardView`, drawn from a camera (castles with towers and flags, pyramid, pawns, hops). Same Observer role and `stop()`. See §8. |
| `PlayerCard`, `DieView` | Player card in the side panel; a die face (`roll()` = tumble animation, ~0.4 s, then the value). |
| `Sound`, `SoundEffects` | **Sound effects (bonus)**: `Sound` synthesizes short PCM effects in code (dice, step, capture, finish, right, wrong, surprise, fanfare, button click – no audio files) and plays them on one daemon thread; silent if there is no audio device; mute is stored with `java.util.prefs`. `SoundEffects` is a **Concrete Observer** registered by `GamePanel` (with the board) that maps each `GameEvent` type to a sound. |
| `Modal` | **In-window dialog card** (dimmed background, centered, animals peeking in). `open()` blocks like a modal dialog using `SecondaryLoop`. |
| `GameDialogs` | Implements `GameUI`: question, surprise, opponent choice, die roll for the surprise; plus `confirm()` / `info()` and `practiceQuestion(round)` (the same question card for practice mode, with *Stop practice*). |
| `ReplayPanel`, `RaceChart` | **Game replay (bonus)**: route `"replay"`; the classic `BoardView` on a copy of the game, the chart, the controls and *Save report*. `leaving()` stops the timer and the board. The chart has a line style per animal, not only a color. |
| `QuestionReviewCard`, `CertificateImage` | **After a game (bonus)**: the card with the questions of the game; the 1600×1100 PNG of the certificate. Opened from `ResultsPanel`. |
| `ThemedScrollBarUI` | The scroll bar of every screen + the UIManager look (tooltips, text selection); installed by `MainFrame`. |
| `Theme`, `Widgets`, `Icons`, `Doodles` | Palette, fonts, images; ticket buttons, torn paper, scrap titles, badges, tables, combos; vector icons; background drawings. |

### 4.3 Controller (`src/Controller`)
| Class | Role |
|---|---|
| `Main` | Entry point. |
| `AppController` | **Singleton**. Owns the models (question bank, history, admin), the setup state and **navigation** (`go("home" \| "setup" \| "game" \| "results" \| "history" \| "stats" \| "rules" \| "login" \| "questions" \| "qform")`). Leaving the admin screens ends the admin session. |
| `TurnState` | **State pattern** – one class per phase of the turn: `RollState`, `MoveState`, `NoMoveState`, `ChooseState`, `BUSY`, `OVER`. `GameController` (Context) passes Roll / OK – continue / piece clicks to the current state; `setState(s)` copies `s.phase()` into `Game.phase` for the View and runs `s.enter()`. |
| `GameController` | The **turn flow**: roll → legal moves → move → capture → question/surprise → extra roll / next player → end of game (sends `GAME_OVER`). Sends `DICE_ROLLED`, `PIECE_MOVED`, `TURN_CHANGED`. |
| `HistorySaver` | **Concrete Observer** registered by `GameController`: on `GAME_OVER` appends the result to the history CSV (with *Try again*), passes the `GameResult` to the results screen, then **unregisters itself** (a game is saved exactly once; a left game never sends `GAME_OVER`, so it is never saved). |
| `BotStrategy` | **Strategy pattern** – how a bot plays: `pickMove`, and for the *Move an opponent back* surprise `pickOpponent` / `pickPieceToPushBack`. Implementations `Easy`, `Medium`, `Hard` (+ `Eval`, the Hard bot's board evaluation); `BotStrategy.forLevel(player.botLevel)`. |
| `GameUI` | Interface of what the game flow needs from the view (ask a question, show a surprise, choose an opponent…). The window implements it; the tests use a fake. |

### 4.4 Design patterns used
| Pattern | Where | Who |
|---|---|---|
| **Observer** | Subject `Game` (`addObserver/removeObserver/notifyObservers`), interface `GameObserver.update(GameEvent)`; concrete observers `BoardView` (or `BoardView3D`), `GamePanel`, `HistorySaver`, `SoundEffects` (iteration 3) (iteration 2 refactor, see below) | Isra'a |
| **Singleton** | `AppController.get()` – single application controller | Isra'a |
| **Factory Method** | `BoardCreator` + 3 concrete creators → `Board` + 3 concrete boards; `Difficulty.boardCreator().create(random)` (iteration 2, replaced the static `BoardFactory`) | Samar |
| **Strategy (interface)** | `GameUI` – same game-flow code runs with Swing dialogs or the test fake | Samar |
| **Strategy** | `BotStrategy` – one strategy per bot level (`Easy`, `Medium`, `Hard`); `GameController.botPickMove()` and `SurpriseHandler.OpponentHandler` only call the interface | Habib |
| **State** | `TurnState` – the phase of the turn decides what Roll, OK – continue and a piece click do; bots play from the entry actions (`enter()`) of `RollState`, `MoveState`, `NoMoveState` (pattern not taught – approved by TA Ali) | Samah |
| **Template Method** | `SurpriseHandler` – `handle()` is the final skeleton; each of the 6 `Surprise` types overrides `applyEffect()` | Habib |

**Template Method detail** (`src/Controller/SurpriseHandler.java`):
Every surprise type shares two invariant steps — showing the announcement dialog (skipped for bots) and logging the message — followed by one type-specific board effect. `handle()` is declared `final` and enforces this order; `applyEffect()` is `abstract` and overridden by six inner classes: `FinishHandler`, `CastleHandler`, `Back3Handler`, `LoseHandler`, `UltraHandler`, `OpponentHandler`. `GameController.surprise()` now delegates entirely to `SurpriseHandler.forType(s, …).handle(p, k)` instead of a switch block.

**Observer detail** (Isra'a, iteration 2 – replaced the old untyped `GameListener.gameChanged(Game)`):
`Game` (Subject) keeps its observers in a `CopyOnWriteArrayList` (registered on the EDT, notified from the `game-flow` thread; an observer may unregister while being notified). Every notification is a `GameEvent` with a `Type`, so each observer reacts only to what it needs: `GamePanel` skips `PIECE_MOVED` (the side panel is no longer rebuilt for every animation step), `BoardView` skips `DICE_ROLLED`, `HistorySaver` handles only `GAME_OVER`. View observers switch to the EDT with `invokeLater`. Every observer unregisters (`GamePanel.leaving()`, `BoardView.stop()`, `HistorySaver` itself after saving). `fire()` was kept as a shortcut for `STATE_CHANGED`, so `SurpriseHandler` did not need to change. Write-up: `docs/observer_israa.md`.

### 4.5 Threading model – important when you change anything
* All Swing code runs on the **Event Dispatch Thread (EDT)**.
* Long actions (piece animation, waiting for the player's answers) run on **one background thread** named `game-flow` (see `GameController.worker`). It never touches Swing directly: it changes the `Game` model and calls `game.notifyObservers(type)` (or `game.fire()`); the observers in the view repaint on the EDT. Observers are called synchronously on the notifying thread – `HistorySaver` therefore saves on the game thread, before the results screen opens.
* Dialogs are called from the game thread through `SwingUtilities.invokeAndWait` (`GameDialogs.onEdt`). `Modal.open()` then pumps events with a `SecondaryLoop` until `dispose()` – the game thread stays blocked until the player answers, exactly like a modal dialog.
* **Piece clicks during "move an opponent"**: `SurpriseHandler.OpponentHandler` switches to `TurnState.ChooseState` (phase `CHOOSE`) and waits on its `CompletableFuture`; a click on an offered piece completes it.
* **State pattern and threads**: the state is a `volatile` field changed by the EDT (clicks) and the game thread. Every accepted input first switches to `BUSY`, then hands the work to the game thread, so a double click can never roll or move twice.
* Tests set `GameController.FAST = true` to remove animation delays.

---

## 5. Game rules as implemented

### 5.1 Boards and special squares
All boards are built from one **52-square inner track** (the classic cross). The route of the top-left animal is built once per level and **rotated 90° clockwise** for the other three castles.

| | Easy | Medium | Hard |
|---|---|---|---|
| Grid | 15×15 | 17×17 | 19×19 |
| Tracks | 52-square track | + 64-square outer track | + 64 and 72-square outer tracks |
| Route length per animal (incl. finish) | 57 | 116 | 188 |
| Dice | regular | regular + **Boost** (1–3) | regular + **UltraBoost** (1–6) |
| Start squares `#` | 4 | 4 | 4 |
| Arrow squares | 4 | 8 | 12 |
| Safe squares ★ | 4 | 8 | 12 |
| Question squares | 0 | 6 (2 easy, 2 medium, 2 hard) | 9 (3 + 3 + 3) |
| Surprise squares 🎁 | 0 | 2 | 3 |

* Safe, question and surprise squares are placed **randomly at the start of every game**, only on regular shared-track squares (never on start, arrow or home-path squares), no overlaps.
* Colors on the board: Bird = green (top-left), Rabbit = yellow (top-right), Frog = blue (bottom-right), Cat = red (bottom-left). Question squares are drawn with a colored `?` (green easy, yellow medium, red hard).
* **Home path**: the last 5 squares before the finish are private to the owner. **Safe squares:** star, start, home path, surprise square and finish. **Question squares are not safe.**
* Route positions: `-1` = castle, `0` = start square, last index = finish (`Board.finishIndex()`).

### 5.2 A turn
1. The first player is chosen **randomly**; turns then go clockwise by castle position (Bird → Rabbit → Frog → Cat, skipping animals not playing and finished players).
2. **Roll**: regular die 1–6. Medium/Hard also roll the multiplier die; **steps on the shared track = regular × (N − 1)**. Pieces on the **home path move by the regular die only**. A Boost/UltraBoost result of 1 gives 0 steps.
3. **Leaving the castle** needs a **regular 6**; the multiplier is forfeited for that piece (the player may instead use the multiplied result for a piece already on the board). Not possible while an opponent Double Block sits on the player's start square.
4. **Legal moves** (`Game.legalMoves`): exactly one piece moves per roll, steps are not split. The finish needs an **exact** count. A piece whose path crosses an opponent **Double Block** may only move *if no other piece can make the full move*; then it stops on the square before the block ("partial" move). A move is mandatory when one exists. If nothing can move, the turn passes (a 6 still gives another roll).
5. **Capture**: landing (by any movement: normal, backward, question, surprise) on an **unsafe** square that holds **exactly one** opponent piece sends it to its castle. No extra turn for a capture or for reaching the finish.
6. **Double Block**: two or more pieces of one player on a square block opponents in **both directions** (cannot pass or land). The owner's pieces may pass. Moving one piece breaks the block.
7. **Rule of 6**: a regular 6 gives another roll (even if no move was possible). A **third 6 in a row cancels that roll and ends the turn**. The extra UltraBoost roll from a surprise does not count in the sequence of sixes.
8. Moving **backward** never goes behind the player's own start square (the piece stops there and does not return to the castle that way).
9. Landing on a **question or surprise square** triggers it immediately, whatever caused the movement; chains are followed up to depth 5; a zero-step move does not re-trigger.

### 5.3 Questions (`QuestionBank`, `GameController.land`)
* A random question of the square's level; no repeat in the same game until all questions of that level were used.
* Correct answer: **+1 / +2 / +3** steps forward for easy / medium / hard; wrong answer: the same number back. No time limit. After answering, the correct answer is shown, then **Continue**.
* A forward question move past the finish is not possible (the piece stays).

### 5.4 Surprise squares (`Surprise`) – probabilities
| Outcome | % | Effect |
|---|---|---|
| Move to finish | 10 | The piece goes directly into the finish (ignores blocks and the exact-finish rule) |
| Move an opponent back | 10 | Choose an opponent who has a piece that can move back (on the shared track, not on its start square or the home path, not right behind a Double Block), roll the regular die, then **click one of that opponent's pieces**: it moves back **half the roll, rounded up** (1→1, 3→2, 5→3). Cancelled with a message if no opponent has such a piece. |
| Back to castle | 10 | The landing piece returns to its castle |
| Back 3 steps | 30 | The piece moves back 3 steps (stops at its start square) |
| Lose next turn | 30 | The player's next turn is skipped (and any pending extra roll is cancelled) |
| Extra UltraBoost roll | 10 | Immediate extra roll with the regular die + UltraBoost die (works on every level) |

### 5.5 End of the game
* A player who brings all four pieces to the finish gets the next rank and is skipped from then on.
* The game ends when **all players but one have finished**; the last player gets the last rank.
* The game-over screen shows the ranking, duration and difficulty, and the result is **appended to the history CSV**.
* **Leaving a game** or closing the window does **not** save anything (unfinished games are never saved, FR-END-04). The prototype's "End game (demo)" button was removed because it saved unfinished games to the history.

### 5.6 Setup rules (`Model.GameSetup`)
Players 2–4; each name **1–15 characters, no commas, unique (case-insensitive)**; each player a different animal. Defaults: 4 players, Medium. The start button is disabled until everything is valid.
Each player row shows its own message (FR-SET-05). A duplicate animal (`GameSetup.animalError`) is reported on the later of the two players, e.g. *"Player 1 has this animal – choose another."* – this happens when the player count is raised and the new player's default animal is already taken; the hint next to the start button then says *"Each player needs a different animal."*

### 5.7 Bot players
Each player slot on the setup screen has a **Human / Bot** toggle (green = Bot, cream = Human). **At least one player must be Human** – `GameSetup.valid()` returns false otherwise (the "Let's play" button stays disabled with the hint *"At least one player must be Human, not Bot."*).

When a slot is set to Bot, three difficulty buttons appear next to the toggle: **E** (Easy), **M** (Medium, default), **H** (Hard). The selected level is stored in `GameSetup.botLevels[i]` and carried to `Player.botLevel` (0/1/2). Question answers are always random (50 %) regardless of level; only *movement selection* differs.

Bot names follow the same validation rules as human names and can be customised freely.

**How a bot turn works** (all auto-play runs on the same `game-flow` background thread; no EDT work):

| Step | Delay | Behaviour |
|---|---|---|
| Start of turn | 600 ms | entry action of `RollState(600)` (`advance()`, `checkInitialBot()`) → `GameController.botStep` |
| Roll → moves exist | 500 ms | entry action of `MoveState`: `botPickMove()` dispatches to the right strategy for the bot's level |
| Roll → no moves | 400 ms | entry action of `NoMoveState`: `afterMove()` (the bot never waits for "OK – continue") |
| Extra roll (6, UltraBoost, pending six) | 400 ms | entry action of `RollState(400)` |
| Question square | — | Answers **randomly** (50 % chance); no dialog shown; outcome is logged |
| Surprise square | — | Modal is **skipped** (outcome is logged). For the *Move opponent back* surprise the bot's `BotStrategy` picks the opponent and the piece (`pickOpponent`, `pickPieceToPushBack`), bypassing the CHOOSE phase |

**Bot levels** (`Controller/BotStrategy.java`, Strategy pattern – `GameController.botPickMove()` calls `BotStrategy.forLevel(p.botLevel).pickMove(game)`):

| Level | Class | Moves | *Move an opponent back* surprise |
|---|---|---|---|
| **Easy** | `BotStrategy.Easy` | A **random** legal move | Random opponent, random piece |
| **Medium** | `BotStrategy.Medium` | Fixed priorities: capture (+500) > safe square (+300) > leave the castle (+200) > route position (furthest piece) | The leading opponent (`Game.progress`), its furthest piece |
| **Hard** | `BotStrategy.Hard` | **One-ply expectimax**: for every legal move it builds a copy of the board after the move (capture rule applied) and scores it with `Eval.score`; surprise squares add their expected value (`Eval.surpriseValue`) | Tries every eligible piece of every opponent and keeps the best resulting board (so it never pushes an opponent onto its own lone piece) |

**How `Eval.score` works** (all in "steps" units; `avg` = average steps per turn of the level: 3.5 / 3.5 / 8.75):
* Piece value: castle 0; on the board `4·avg + position` (leaving the castle is worth ~4 turns), `+avg` on the home path (safe forever), `+2·avg` in the finish; all four finished = +10 000.
* **Risk**: for each own piece on an unsafe square, the probability that some opponent captures it before our next turn × its value is subtracted. The probability uses the **exact step distribution** of the level (Easy: 1–6; Medium: regular × (Boost − 1); Hard: regular × (UltraBoost − 1)), including the extra roll after a 6 and a castle piece that rolls a 6 and then moves from its start square. Opponents who already finished or lose their next turn are ignored; a path through a Double Block (of anyone but the attacker) is closed; a square with our own Double Block, or with two other players' pieces, cannot be captured.
* **Opponents**: their total piece value is subtracted with weight `0.5 + 0.5/active opponents` (a capture is worth more in a 2-player game than in a 4-player game), so capturing an advanced piece is worth more than capturing a piece that just left its castle.
* **Threat**: + 0.3 × weight × the chance that we capture an opponent piece on our next turn × its value.
* **Blocks**: + 0.5·avg for every opponent piece within one roll behind one of our Double Blocks.
* Surprise square: 10 % finish, 10 % castle, 30 % back 3, 30 % lose a turn (≈ avg), 10 % extra UltraBoost roll (8.75), 10 % opponent back.

Measured strength (bot vs bot, seats alternating, `EngineTest` checks the first three on every run): Hard beats Easy ≈ 91 %, Medium beats Easy ≈ 87 %, Hard beats Medium ≈ 61 % (Easy, Medium and Hard boards alike); in a 4-player game (Hard, Medium, Easy, Medium) Hard wins ≈ 42 % from one seat. Ludo is mostly luck, so no bot wins every game.

The setup line under a bot and its player card show the level (*"Bird · green · Hard bot"*, `Theme.botLevelName`).

**Pause**: the whole game flow holds while `Game.pausedAt != 0`. Every wait of `GameController` goes through `pausePoint()`: `pace()` after each step of a moving piece (human or bot), before a question, a surprise and the end of the turn, and `botWait()` before a bot's step – after *Resume* a bot waits `AFTER_RESUME_MS` (1 s) before it acts. **A new wait in the flow must use `pace()`, not `sleep()`.** When the game was left, `pausePoint()` throws `GameLeft`, so the rest of the move does not run (`Game.pausedAt` is `volatile` because the bot thread reads it).

`PlayerCard` shows **BOT** / **BOT'S TURN** tags for bot players and adds `· Bot` to the subtitle line.

---

## 6. Admin area and question bank

* Entry: *Main menu → Question management → login* (`admin` / `ludo2026`). **3 wrong logins block login for 60 seconds** (kept in memory, resets when the program restarts). Leaving the admin screens ends the session.
* Change password: needs the current password; the new one needs **8+ characters with a letter and a digit**.
* **Explanations (bonus, iteration 3):** every question has an optional `Question.explanation` (≤ 300 characters, `QuestionBank.MAX_EXPLANATION`), stored in the `Explanation` column, edited in the question form and shown as *"Why: …"* in the question card after the player answers. All 40 default questions have one (10th field of `questions_default.tsv`, column K of `docs/questions_Elephant.xlsx`). A database without the column (first iteration-3 version) still opens; the column is added on the next save (`ALTER TABLE`).
* **Import / export CSV (bonus, iteration 3):** the question bank screen has *Import CSV* and *Export CSV*. `Model.QuestionCsv` writes UTF-8 with BOM (opens in Excel; Hebrew works), columns ID, Level, Topic, Question, Answer A–D, Correct answer (A–D), Explanation, RFC-4180 quoting; it also reads semicolon files saved by Excel. On import the ID is ignored; `QuestionBank.importQuestions` checks every row with `check()` (same rules as the form, duplicates – also inside the file – skipped), adds the valid rows with one save, and the screen lists skipped rows with their line and reason.
* **Question statistics (bonus, Samar – 31 December 2026):** `GameController.land` calls `bank.recordAnswer(q, ok)` after a human's answer (not for bots, not when the game was left; a timeout counts as wrong). `QuestionsPanel` shows the column *Answered right* and *Reset statistics*. Deleting a question or changing its text, answers or correct answer removes its counts; a change of level, topic or explanation keeps them. If the database cannot be written, the game goes on without counting.
* Question rules (`QuestionFormPanel`, `QuestionBank`): text 1–300 characters, four **different** answers of 1–150 characters, exactly one correct answer, no duplicate question text, topic optional (stored as "General").
* **Deletion rules**: blocked if fewer than **30 questions in total** or fewer than **5 in a level** would remain. Changing a question's level is blocked by the same rule when the old level would drop below 5 (`QuestionBank.levelChangeBlockedReason`). All question checks are in `QuestionBank.check()` (Model); the form only shows the messages. A damaged line in `questions.dat` is skipped; an unreadable file is kept as `questions.dat.bad` and the defaults are loaded.
* The bank starts with **exactly 40 default questions** (13 easy, 14 medium, 13 hard) from `resources/data/questions_default.tsv`, all from the course material (development methods, requirements, reviews, architecture and design, testing, maintenance – Exercise 6 part 5); `docs/questions_Elephant.xlsx` has the same 40 with their sources. The bank is stored in `data/questions.accdb`. A database that cannot be opened is kept as `questions.accdb.bad` and a new one is created from the defaults; a damaged row is skipped and counted.

### Security notes (be honest in the documentation / presentation)
* In `questions.accdb` the questions and answers are readable (e.g. in MS Access), but the **correct answer** of every row is encrypted with **AES-GCM** (bound to the question ID, so it cannot be copied to another row). The key is derived from a constant in the source code (`QuestionBank.KEY`): it stops players from finding the answers by opening the database; it is **not** protection against someone who has the source. A stronger design would derive the key from the admin password.
* The admin password is stored only as a **salted SHA-256 hash** in `data/admin.dat`.
* During a game only the asked question is held in the dialog; the correct answer is revealed only after answering.

---

## 7. History CSV (course template) – do not change

`data/History-DataBase_Tempalte - Game.csv` (the misspelling "Tempalte" is from the course file – keep the name).

Header (exactly):
```
gameID,difficulty,timestamp(DD/MM/YYYY; HH:MM:SS),1st_place_name,2nd_place_name,3rd_place_name,4rd_place_name,game_duration(HH:MM:SS)
```
The committed file has the course header and row 1 unchanged, then rows 2–16: **15 sample games** (4 Easy, 5 Medium, 6 Hard; 2–4 players, bots of all levels, timers, two games saved and continued). They were played on 31 December 2026 in the real window at normal speed; a script pressed the buttons for the human players, and their answers are in the table `QuestionStats` of `questions.accdb`. The games ran in separate copies of the data folder and were added in the order they finished through `HistoryRepository` and `QuestionStatsStore`.

Example rows (written with CRLF line endings):
```
1,hard,19/10/2026;12:01:00 ,Mor,Noy,Safa,Muhammed,01:05:04
2,easy,03/11/2026;13:25:13,P1,P0,,,00:00:13
```
* `gameID` continues from the highest existing ID; `difficulty` is `easy|medium|hard`; timestamp `dd/MM/yyyy;HH:mm:ss`; places in finishing order, **empty when fewer than 4 players**; duration `HH:MM:SS`.
* Reading (`HistoryRepository.load`) **skips invalid rows and counts them** (the History screen shows a warning). A row is invalid unless it has exactly 8 columns, a positive ID, a known difficulty, a real date and time, a valid duration, and at least two places with no gaps. If the file exists but cannot be read, the History screen shows an error and saving is refused so that no game ID is reused. A missing file is recreated with the template header when the program starts (NFR-12, `HistoryRepository.createIfMissing`, called by `AppController`; an existing file is never changed) and, if that was not possible, on the first save; if writing fails (for example the file is open in Excel) a *Try again* dialog appears.
* The History screen shows names only (the template has no color columns). Names cannot contain commas, so a row can never break.
* The History screen also has a difficulty filter (newest games first), a name search (part of a name, any place column, case-insensitive) and an **Export CSV** button that saves a copy of the file. When filters hide every game it shows *"No games match"* with a *Clear filters* button (not *"No games played yet"*).
* **Statistics screen (bonus, Israa – 27 December 2026)**: `StatsPanel` (breadcrumb *Statistics*, `go("stats")`), opened by *Statistics* next to *Game history* on the main menu (two tickets in one row, so the menu keeps its height) and by the lime *Statistics* ticket of the History screen; it has a *Game history* ticket back. It reads the same CSV (read-only) through `HistoryStats` and **shares the difficulty filter** with the History screen (`AppController.historyFilter`). Cards: games per level (bars in the level colors), average, longest and shortest game; then a **leaderboard** table (#, Player, Games, Wins, Win rate, Avg. place, Hardest win, Fastest win) – click a column title to sort (▲ / ▼ in the header); places 1–3 in gold / silver / bronze circles as on the game-over screen. Invalid rows are skipped with the same note as on the History screen; with no games: *"No games played yet"* + *New game*, or *"No games on this level"* + *Show all levels*.
* **Personal records (bonus)**: the game-over screen (`ResultsPanel.RecordsBox`, lime strip) shows up to 3 records of the game from `AppController.personalRecords(record)` → `PersonalRecords.forGame` (the history is read after `HistorySaver` appended the row, so the game itself is skipped by its ID); the tooltip lists all of them. At 1100×700 the game-over screen now scrolls a little when there are records (it already did with 4 players).

---

## 8. User interface notes

* **Look**: dark plum background, cream "torn paper", ticket-shaped buttons, pink "scrap" titles, Karantina titles and Arial body text, animal portraits. Palette and fonts are in `Theme`; reusable components in `Widgets`.
* **Window**: fits the screen, minimum 1100 × 700. `MainFrame.StageLayout` centers each screen (max width 1260). A screen can implement `MainFrame.TopAligned` (tables, forms), `FillHeight` (game, question bank – uses the full height) or `Plain` (no background doodles – game).
* **Dialogs**: always `Modal` cards inside the window (never separate OS windows) – dimmed backdrop, centered, title overlapping the corner. The question card shows the frog / rabbit / bird (`frog_cheer`, `rabbit_sit`, `bird_edge`: cut-outs with a paper edge, no fading).
* **No default Swing look anywhere (8 December 2026)**: `ThemedScrollBarUI.install()` (called first in `MainFrame`) sets the UIManager so **every scroll bar** is a slim rounded bar without arrows (cream on the dark background, plum on paper, brighter on hover/drag), **tooltips** are cream with a dark frame, and **selected text** is pink. Drop-down lists (`Widgets.combo`) open as a themed list (roomy rows, pink hovered row, dark frame); fields made with `Widgets.styleField` / `textField` / `combo` get a **pink frame while focused**; paper tables (`Widgets.paperTable`) **highlight the row under the mouse**; file windows use the system's own dialog (`Widgets.chooseFile` → `java.awt.FileDialog`, Finder / Explorer) instead of `JFileChooser`. New screens get all of this automatically – do not create plain `JTextField`s or `JFileChooser`s.
* **Board**: drawn by `BoardView3D` (3D, the default) or `BoardView` (classic flat board), both with Java2D (not images). Movable pieces pulse; Double Blocks get a dark ring; stacked pieces share a square side by side.
* **3D board (bonus after Iteration 3, 21 December 2026):** `View/BoardView3D.java`. Everything is a list of flat 3D faces (`build()`: board and wooden frame, one raised box per `Cell` with its symbol – # start, arrow, ★, `BoardView.questionMark`, gift – four castles at `BoardView.castle(a, offset)` with walls in short pieces, a gate facing the center, battlements, four 12-sided towers with cone roofs, the outer tower with a flag of the animal's symbol, faded castles for animals not playing, and the four-colored pyramid). A camera (`yaw`, `pitch`, `TABLE` 60°, `TOP` 89.4°, distance scaled with the grid) projects the corners; faces turned away are skipped, the rest are shaded by one light and painted far to near. `bake()` paints the whole still board once into an image (again only after a resize or a camera change); each frame `paintComponent` adds the pieces, shadows, rings and flags as `Item`s sorted by depth, and `overdraw()` repaints, clipped to an item's rectangle, the wall / tower faces nearer than the item – so a piece behind a wall is hidden correctly at a few ms per frame. Pieces: `spot()` gives the same places as `BoardView` (castle spots, side by side on a shared square, finished pieces on their color of the pyramid); `animate()` makes the move visible from what the board observes – a hop per square as fast as the game steps, one high arc for long moves (castle exit, capture, surprise), a slide when only the place on a shared square changes; movable pieces get a pulsing ring and their key number 1–4 in a badge (keyboard). Clicks: `hits` from the last paint → `ctl.pieceClicked` (the State pattern still decides). View buttons painted in the bottom-left corner: TOP / 3D, turn left, turn right (a quarter), and 2D (switches to the classic board, `onClassicBoard`, set by `GamePanel`); the round buttons are painted, so a press on them plays `Sound.Effect.CLICK` itself (`playsClickAt` – the program-wide click listener only reaches real buttons; the classic board's 3D button is a real `JButton` and gets it from there); dragging the board turns and tilts it (pitch 32°–89.4°); the camera glides (`glide()`). The 3D / classic choice is remembered with `java.util.prefs` (`BoardView3D.chosen()` / `choose()`, key `board3d`, default 3D). `GamePanel.newBoard` / `switchBoard` swap the board during a game (the old board stops and unregisters); on the classic board a round 3D button (`GamePanel.to3dButton`) sits just under its bottom-left corner beside the key hints, because on Medium and Hard the board corners are start squares. `GameController.move` now waits `max(60, min(180, 1800 / steps))` ms per step (was 70) so a hop is visible and a long move still takes under 2 s. **When you change what `BoardView` shows (a new symbol, a new piece marker), change `BoardView3D` too** – both boards must show the same game.
* **Cross-platform text width – read before editing labels**: Swing renders CSS `px` as *points*, so a `width:400px` HTML label is about 33 % wider on Windows (96 dpi) than on macOS (72 dpi). **Always use `Theme.css(px)`** for widths inside HTML labels (`Modal.text`, `Widgets.Note`, … already do). Forgetting this makes text clip on one platform.
* **Layout pitfalls we hit**: (1) mixing `alignmentX` values in a `BoxLayout` clips children – set `setAlignmentX(0)` consistently (`Scrap` does it itself); (2) `GridBagLayout` shrinks components to 1 px if the group is wider than the window – give pictures/titles a minimum size (done in `Picture` and `Scrap`) and keep preferred widths under ~1100; (3) a label with long HTML text and no width reports a huge preferred width.
* **Keyboard shortcuts in the game (bonus, 20 December 2026):** R roll, 1–4 move that piece (numpad too; in CHOOSE: an offered piece), Enter OK – continue, P pause, H rules. `GamePanel.keyAction(keyCode, game, cardOpen)` is the single decision (pure, checked by `EngineTest.keyChecks`, 13 checks): nothing while `Modal.shownCard` is open, after OVER, or – except P/H – during a bot's turn; R only in ROLL, Enter only in NO_MOVE, 1–4 only for `game.moves` / `game.chooserPieces`. `installKeys()` binds the keys with `WHEN_IN_FOCUSED_WINDOW` and passes the action to the controller (the State pattern still decides). `BoardView.pieceNumber` draws the key number on movable pieces; `GamePanel.KeyHints` shows the keys as key caps under the board; keys are bound with `WHEN_IN_FOCUSED_WINDOW` (not a `KeyEventDispatcher`: that stops receiving keys while a `Modal` card is open) by key code and by typed character – `normalizeKey` maps the number row, the numeric keypad and the Hebrew letters ר / פ / י to R / P / H – and `onKey` ignores the same press arriving twice within 150 ms; while the pause card is open P closes it and H closes / opens the rules (`closeCard`, `showRulesCard`); tooltips, the board legend, the move message and the rules screen (part 10) show the keys. Report section 9.11.
* Keyboard: the first button of a card gets focus; Tab stays inside the card. **Esc** closes a card when it calls `Modal.onEscape(...)`: confirm boxes (= Cancel), info and surprise cards (= OK), the pause menu (= Resume), the "Change password" card (= Cancel). Question and opponent-choice cards ignore Esc on purpose, so a question cannot be skipped (`test/DialogKeyTest`); only on a practice question Esc = *Stop practice*.
* **Keyboard on the question card (bonus, 31 December 2026):** A–D or 1–4 (keypad; Hebrew ש / נ / ב / ג) choose, Enter = Confirm, then Continue. `GameDialogs.answerKey(keyCode, ch)` is the mapping; the keys are bound with `Modal.onKey` (`WHEN_IN_FOCUSED_WINDOW`, only the card on top, never with Ctrl / Alt / Cmd). `GameDialogs.EnterKey` ignores a held Enter and any Enter in the first 600 ms after the answer appears (Confirm or time up), so the explanation is never skipped. `Modal.focusGuard` / `onReturn` keep the focus on the open card (locking the focused answer while the window was inactive moved it to the sound button behind the card). `Modal.dispose` shows a card again that was covered by another one ("Exit Ludo?" over a question; before, Cancel left the game stuck). `DialogKeyTest` needs a display and is not run by `run_tests.sh`; one of its 41 checks is skipped when the game window is not the active one.

---

## 9. Tests

| Test | What it covers | How |
|---|---|---|
| `EngineTest` (184 checks) | NFR-11: every die face and surprise outcome within ±2 pp over 10,000 rolls/draws (fixed seed), board squares per level, the Factory Method (right creator and board class per level, same seed → same board, special squares only on shared tracks), castle exit on 6, third six, capture, safe squares, both Double Block cases, exact finish, home-path dice, Boost × 0, right/wrong answers, all 6 surprises, bots wait while the game is paused, pausing and leaving in the middle of a move (`pauseInAMoveChecks`, 8 checks), bot levels (setup carries the level, capture preferred, Hard moves the threatened piece, Hard never pushes an opponent onto its own piece, win rates Hard > Easy 75 %, Medium > Easy 65 %, Hard > Medium 50 % over 300 games each, every chosen move legal), Observer pattern (event order, removed observer, `GAME_OVER` once and saved once, `HistorySaver` unregisters, Model has no View/Swing imports), State pattern (`stateChecks`: each phase ignores the wrong inputs and accepts its own, Roll pressed three times rolls once, CHOOSE moves the clicked piece back, a bot never waits for OK – continue, a game ends once), 3D board (`board3dChecks`, 18 checks: every level is drawn; on every level, in the table view, the top view and a turned view, every movable piece can be clicked and moves; a click away from the pieces changes nothing; registers / unregisters as an observer; the four round view buttons play the button click and a press on the board does not; the 3D / classic choice is remembered and the player's own setting is put back), the bugs of the final review (`robustnessChecks`, 8 checks), full games on all levels, history appended in the template format, encrypted question bank | `sh test/run_tests.sh` – runs on a temporary copy of the CSV, never touches `data/` |
| `AllUnitTests` (JUnit 4 suite) | **Habib:** `Model.GameTest` – 26 unit tests of `Game`, one assert each (legal moves, exact finish, home path, capture, Double Block, safe squares, ranking, `expected` exception, `timeout`); `Controller.DesignedCasesTest` – the designed cases WB-01, WB-02, BB-01, BB-02 of `iteration3_tests_Elephant`. **Samah:** `Controller.TurnStateTest` – 37 unit tests of the State pattern, one assert each (each state accepts only its own input, a triple Roll click rolls once, a 6 gives a new Roll state, OVER ends the game once, a bot continues from NoMoveState by itself); in `DesignedCasesTest` the cases WB-03 (`AdminAccount.login` lockout; 4 tests), WB-04 (`GameSetup.nameError` duplicate name; 2 tests), BB-03 (new password rule, FR-AUT-04) and BB-04 (third 6, FR-DIC-04; 4 tests), one assert each. **Israa:** `Model.HistoryRepositoryTest` – 25 unit tests of `HistoryRepository`, one assert each (missing file, valid and invalid rows, next game ID, saving, `createIfMissing`; temporary folder only); in `DesignedCasesTest` the cases WB-05 (`GameSetup.animalError`), WB-06 (`HistoryRepository.nextGameId`), BB-05 (number of players, FR-SET-01; 3 tests) and BB-06 (invalid history row, FR-HIS-02; 4 tests), one assert each. **Samar:** `Model.BoardCreatorTest` – 16 unit tests of the Factory Method boards, one assert each (board class per level, route lengths, home path, special squares, placement); in `DesignedCasesTest` the cases WB-07 (`Game.piecesMovableBack`), WB-08 (`QuestionBank.duplicateText`), BB-07 (deletion limit, FR-QM-06) and BB-08 (identical answers, FR-QM-05). **Israa – statistics bonus (27 December 2026):** `Model.HistoryStatsTest` – 27 tests of `HistoryStats` (HS-01 … HS-27: counts per level, average / longest / shortest game, names ignoring case, leaderboard order, win rate, average place, hardest and fastest win, level filter, no games, the `HH:MM:SS` conversion) and `Model.PersonalRecordsTest` – 22 tests of `PersonalRecords` (PR-01 … PR-22: each record kind, its text, the boundary cases equal time / first game on a level / a loss breaks the streak, milestones, ordinals, newcomers, the game itself already in the history), one assert each, in memory only. **Samar – question statistics bonus (31 December 2026):** `Model.QuestionStatsTest` (35), `Model.QuestionStatsStoreTest` (32) and `Controller.QuestionCountingTest` (8), databases in a temporary folder only. **Practice mode bonus (31 December 2026):** `Model.PracticeSessionTest` – 36 tests (Samar PS-01 … PS-28, Habib PS-29 … PS-36: stopping a round), one assert each, in memory only. **Samah (bonuses and a fix):** `GameRecordingTest` 28, `KeyMomentTest` 13, `RaceChartTest` 6, `ReplayPanelTest` 3, `GameReportTest` 11, `QuestionReviewTest` 8, `QuestionReviewCardTest` 4, `GameHighlightsTest` 11, `CertificateTest` 15, `CertificateImageTest` 2, `ContinuedSetupTest` 10, one assert each. Suite total: 407 tests. | `sh test/run_tests.sh`, or Eclipse → Run As → JUnit Test |
| `SetupHistoryTest` (61 checks) | Setup validation (`GameSetup`: names, duplicate animals, bots), history CSV reading, invalid rows, game IDs, appending, write failures, export, and recreating a missing file at startup (NFR-12) | `sh test/run_tests.sh` – uses a temporary folder only |
| `GuiPlayTest` | Plays complete Easy, Medium and Hard games through the real window (buttons, background thread, in-window dialogs, answers, surprises) | Needs a display (on Linux: `xvfb-run`); run from a folder that contains `LudoElephant.jar` and a `data/` copy, because it writes to history |

Test hooks in production code: `GameController.FAST`, `GameController.forceSurprise`, `GameUI.choosePieceDirectly` (default `null`; the fake test UI picks a piece directly), `Modal.shownCard(frame)`, `Game.observerCount()`, `BoardView3D.movablePiecePoint(player, k)`, `BoardView3D.setView(top, quarterTurns)`, `BoardView3D.playsClickAt(x, y)`.

**Note on tests and the board choice:** `GuiPlayTest` and the window use the board the player chose last (3D by default). `board3dChecks` changes the saved choice for a moment and puts the player's own value back.

**Windows note (26/11/2026):** if `java -jar` / `jar` are not found in a shell, the JDK is in `C:\Program Files\Java\jdk-19\bin`. On a PC where double-clicking a `.jar` opens WinRAR (a per-user "Open with" choice), use `run.bat` or *Open with → Java(TM) Platform SE binary*; the JAR itself is fine.

Verified so far on **OpenJDK 17, Linux (headless / Xvfb)**, and on **Windows 10 with JDK 19** (13/11/2026: EngineTest, SetupHistoryTest, DialogKeyTest; History and Setup screens checked at 1100×700 and 1440×900). On Windows use `test\run_tests.bat` – `run_tests.sh` uses `:` as the class-path separator, which fails in Git Bash. `EngineTest` expects `data/History-DataBase_Tempalte - Game.csv` to contain only the template row, so remove locally played games before running it. Since 22/12/2026 GitHub Actions builds and tests every push on Linux and Windows (in a folder with a space in its name); macOS is tested on our own computers (GitHub's free macOS machines queue for too long).

---

## 10. How the project got here (history of the work)

**Assignment 1 (due 18/10/2026)** – requirements analysis (entities: Game, Player, Piece, Board, Cell, Dice, Question, Game History; actors: Player, Administrator), GitHub repo with the TAs invited.

**Assignment 2 (due 25/10/2026) – SRS (IEEE 830)**
* Organized by **template A.5 – by feature** (a single template, as the lecturer required). Section 3.2 has 11 features: menu, setup, board, turns & dice, movement, surprise squares, question squares, game end, history, admin authentication, question management.
* ~70 **functional requirements** `FR-xxx-nn` written as *"The system shall …"* with a priority 1–3 and a one-sentence rationale; **20 non-functional requirements** `NFR-01…20` in category tables (performance, constraints, security, reliability, usability…).
* Rule clarifications from the course staff's Q&A file were written into the requirements (for example half-steps are rounded up, Double Blocks block in both directions, capture happens before the question).
* Edge cases left to the team were decided explicitly: a piece moving backward stops at its start square; the first player is random; questions do not repeat until the pool is used; deleting a question is blocked below 30 total / 5 per level.
* Code comments and tests refer to these IDs (for example `FR-MOV-…`, `NFR-13`).

**Assignment 3 (due 01/11/2026, demo 02/11) – SDP (IEEE 1058) + prototype**
* SDP: 3 Scrum iterations; iteration 1 = a playable Easy game on the MVC skeleton, iteration 2 = all levels + questions + admin + JUnit, iteration 3 = surprises, security, design patterns, polish; user stories US-1…US-19 traced to SRS IDs; task table for iteration 1; Definition of Done; review plan; 8 risks; roles rotate (Scrum Master / Product Owner).
* Interactive prototype (HTML): first a click-through demo, then rebuilt with a **real game engine** (the rules in §5), then re-skinned into the team's own **Elephant UI** (dark plum, animals, torn paper). The board design shown today was chosen by the team from that prototype.

**Java implementation (this repository)**
* The final HTML prototype was converted 1-to-1 into Java Swing/MVC: same rules, texts, messages and screens; history in the course CSV; encrypted question bank; hashed admin password; runnable JAR.
* A later **UI polish pass** (no rule changes): dialogs as in-window cards, centered layouts, background doodles, responsive board, readable rules page, per-row Edit/Delete in the question bank, table look like the prototype, and the Windows/Mac text-width fix (§8).

**Documents that live outside this repository** (ask the team, or add them under `docs/`): `Elephant_SRS.pdf`, `SDP_Elephant.pdf`, `prototype_Elephant.pdf`, the HTML prototype `ludo_elephant.html` (it is the reference for rules and look), the course PDFs (project description V2, IEEE 830 / 1058, lectures).

---

## 11. Where to change things (recipes)

| I want to… | Change |
|---|---|
| Change the number of special squares or dice of a level | `Model/Difficulty.java` (single place) and check `BoardCreator.placeSpecials` |
| Add / change a surprise | `Model/Surprise.java` (enum + probability, must sum to 100), add a new concrete inner class in `Controller/SurpriseHandler.java`, and add the `case` to `SurpriseHandler.forType()` |
| Change question rewards | `Difficulty.questionSteps` |
| Change a board shape | Outer tracks: `outerTrack()` / `outerArrows()` in `EasyBoard`, `MediumBoard`, `HardBoard`; inner track: `Board.INNER`, `Board.baseRoute` (route of the top-left animal; others are rotated) |
| Add a difficulty level | New `XBoard extends Board` + `XBoardCreator extends BoardCreator`, and a new `Difficulty` constant with `XBoardCreator::new` – no other code changes (Factory Method) |
| Add a game rule | `Game.legalMoves` / `capture` (pure rules) and `GameController` (flow); add a case to `EngineTest` |
| Add a screen | New `JPanel implements MainFrame.Screen` in `View/`, add a `case` in `AppController.go` and a breadcrumb in `CRUMBS` |
| Add a dialog | Use `Modal` + `GameDialogs` patterns; widths via `Theme.css` |
| Change colors / fonts | `View/Theme.java` |
| Change the 3D board (shapes, camera, view buttons, hop timing) | `View/BoardView3D.java` (`build()`, `TABLE` / `TOP`, `viewButtons`, `animate`); the step pause in `GameController.move`; whatever you add to the classic `BoardView`, add to `BoardView3D` too |
| Add default questions | `resources/data/questions_default.tsv` (id, level, topic, text, 4 answers, correct index 0–3, explanation) and `docs/questions_Elephant.xlsx`. Then rebuild `data/questions.accdb`: delete it, start the game (or `new QuestionBank(path)`), and commit the new file. Keep the bank at 40 questions (Exercise 6) unless the staff say otherwise |
| Change the question database | `QuestionBank` storage section (`connect`, `readDatabase`, `save`); the driver jars are in `lib/` and are packed into the JAR by `build.sh` / `build.bat` |
| Add a statistic or a personal record | Calculation in `Model/HistoryStats.java` (a field of `PlayerStats` or of the whole history) or a new `Kind` in `Model/PersonalRecords.java` (the enum order = the order on the game-over screen); show it in `View/StatsPanel.java`; add a test to `HistoryStatsTest` / `PersonalRecordsTest` (one assert). Keep it computed from the CSV – no new columns |
| Change the history format | **Do not** – the template is fixed by the course (if the staff change it: `HistoryRepository`, `HistoryPanel`, README, SRS §3.6.1) |
| Change bot behaviour | `Controller/BotStrategy.java` (one class per level; Hard: weights in `Eval`), add a level = new `BotStrategy` class + a case in `forLevel` and a button in `SetupPanel`; `GameController.land()` (question answer logic), `GameController.surprise()` (surprise handling), sleep delays throughout |

---

## 12. Conventions for contributors

* **Branches**: one branch per member (`habib`, …) merged into `main` by pull request; commit at least weekly (graded per member).
* **No AI co-author lines** (TA feedback, 14/12/2026): commits show only the member who pushes – never add `Co-Authored-By: Claude` or "Generated with …" lines.
* **One assert per JUnit test** (TA feedback, 14/12/2026): a failing assert stops the test, so later asserts never run – split a test with several asserts into several tests (done for all four members: `GameTest`, `BoardCreatorTest`, `HistoryRepositoryTest`, `TurnStateTest` and all designed cases).
* **Scrum report = one task per row** (TA feedback, 14/12/2026): never put several tasks in one row (e.g. WB-01, WB-02, BB-01 and GameTest are separate rows); split a task that has several parts.
* **Every game feature needs its own Scrum task** (Iteration 1 grade: −2 for each feature without one – capture, safe squares, Double Block, Medium/Hard boards, Boost/UltraBoost dice, question squares, surprise squares, admin login + question management, pause). When you add or change a feature, add a row for it in the Scrum report; a feature may not hide inside a big task or appear only as a fix or a test.
* **Commit messages**: short imperative summary; mention the SRS ID when relevant (for example `FR-MOV-09: stop in front of an opponent Double Block`).
* **Before every push / submission**: build (`./build.sh`), run `sh test/run_tests.sh`, start the JAR and play a short Easy game and a few Medium turns, make sure `LudoElephant.jar` is rebuilt and committed.
* **Never commit** `bin/`, `test-bin/`, `data/admin.dat`, `data/questions.dat` (already in `.gitignore`). `data/questions.accdb` **is** committed (the 40 default questions); do not commit it after testing admin edits on it **or after playing** – a human's answer to a question writes to its table `QuestionStats`.
* **Code style**: Javadoc on public classes/methods; the existing code uses compact one-line statements – keep it consistent or reformat a whole file at once, not half of it.
* **Do not**: rename the `Model` / `View` / `Controller` packages; touch the CSV schema; put Swing code in `Model`; block the EDT with the game flow.

---

## 13. Known limitations and ideas

**Known limitations**
* Admin lockout counters are in memory only (reset on restart); the question-bank key is not secret (§6).
* Only one unfinished game can be saved at a time (save and resume, bonus); no network play.
* Medium and Hard games are long by design (routes of 116 and 188 steps and many multiplier results of 0 or 1); use Easy for a quick full game.
* The main window itself is not closed with Esc (only dialog cards are).

**Bug fixes (Habib – November 2026)**
Three status messages in `GameController.afterMove()` used the second-person pronoun "You" instead of the active player's name:
* "You rolled a 6: roll again!" → `p.name + " rolled a 6 – roll again!"`
* "You still have the extra roll from your 6: roll again!" → `p.name + " still has the extra roll from the 6 – roll again!"`
* "Roll again with the UltraBoost die!" → `p.name + " rolls again with the UltraBoost die!"`

In multiplayer the wrong-person message was confusing (Bob watches Alice roll a 6 and sees "You rolled a 6"). The same bug appeared for bots since bots and humans share the same code path.

**Results-screen stats fix (Samah – 27 November 2026)**
`ResultsPanel.RankRow` showed `Q: 2/3  ★1`; on Windows the ★ was an empty box (Arial has no such glyph) and the text was small and grey. It now reads **"Questions 2/3 · Captures 1"** in bold ink; when a long name would touch it, the short form "Q 2/3 · C 1" is used. The text keeps a margin from the torn right edge of the ticket.

**History "no match" message (Samah – 27 November 2026)**
When saved games exist but the difficulty / name filters hide all of them, the History screen said *"No games played yet"*. It now says **"No games match"** with a **Clear filters** button (`HistoryPanel.emptyMessage(missing, filtered)`). Checked on Windows 11 / JDK 25 together with the name filter (`sam` finds Samah and Samar – the search is "contains", case-insensitive) and name + difficulty combined.

**State pattern (Samah – iteration 2, approved by the TA; finished 3 December 2026, PR #12)**
The phase of a turn is a `TurnState` object (see §4.3, §4.4). Bots play from the states' entry actions, so the six copies of the bot code in `GameController` are gone. Two bugs were found by the new tests and fixed: `SurpriseHandler.OpponentHandler` crashed with a NullPointerException when a human had to click an opponent's piece (a `? :` unboxed the window's `null`), and `finish()` did not block input (now it switches to `OVER`).

**Iteration 3 (Samar – 16 December 2026, Exercise 6 part 2)**
* **Personal tests:** `test/Model/BoardCreatorTest.java` (BT-01 … BT-16) and the designed cases WB-07, WB-08, BB-07, BB-08 in `test/Controller/DesignedCasesTest.java`; sections 13–16 of `iteration3_tests_Elephant`. No production code was changed. 16 bugs were put in a copy of the code, one at a time: every one made a test fail.

**Iteration 3 (Samah – one assert per test, TA feedback, 18 December 2026)**
* `TurnStateTest` 14 → 37 tests (ST-01 … ST-37, renumbered in the old order, same inputs and expected values; tests of one situation share a helper such as `clickPulsingPiece()`); WB-03 → 4 tests, WB-04 → 2, BB-04 → 4 (BB-03 already had one assert). Suite 136/136. Tests document sections 5–8 and the Scrum report (5 new rows, one task per row; the results table and the automation of WB-03, WB-04, BB-03 and BB-04 also have their own rows) updated. The JAR was not rebuilt (no production code changed).

**Iteration 3 (Israa – 13 December 2026, Exercise 6 part 2)**
* **Personal tests:** `test/Model/HistoryRepositoryTest.java` (HT-01 … HT-12) and the designed cases WB-05, WB-06, BB-05, BB-06 in `test/Controller/DesignedCasesTest.java`. No production code was changed. Each test was checked by putting a matching bug in a copy of the code: the test failed as it should.
* **One assert per test (TA feedback, 17 December 2026):** `HistoryRepositoryTest` 12 → 25 tests (HT-01 … HT-25, renumbered in the old order; a test with several asserts became one test per expected value, same inputs, helpers `load(...)` and `loadGoodRow()`); BB-05 → 3 tests (`bb05_onePlayerIsNotValid`, `bb05_onePlayerCreatesNoPlayers`, control `bb05_sameSetupWithTwoPlayersIsValid`), BB-06 → 4 tests (`bb06_onlyTheValidGameIsLoaded`, `bb06_theLoadedGameIsGame1`, `bb06_oneInvalidRowIsCounted`, `bb06_noReadError`). Suite 106/106. Tests document sections 9–12 and the Scrum report (new row after the HistoryRepositoryTest row) updated. The JAR was not rebuilt (no production code changed).

**Iteration 3 (Habib – 8 December 2026, Exercise 6)**
* **Questions in a database** (the exercise requires it): `QuestionBank` now stores the bank in the MS Access database `data/questions.accdb` through UCanAccess (the same driver the course's other projects use). The libraries are in `lib/` and packed into the JAR, so the double-click still works. The correct answers stay encrypted.
* **Exactly 40 questions** (part 5), all from the lectures and practices up to Exercise 6; the Excel `docs/questions_Elephant.xlsx` and the database hold the same questions.
* **JUnit 4 tests** (part 2c): `test/AllUnitTests.java` (suite), `test/Model/GameTest.java` (26 tests, one assert each), `test/Controller/DesignedCasesTest.java` (Habib's white-box and black-box cases). The test document `iteration3_tests_Elephant` has the control-flow graphs, equivalence classes and the results table.
* **Bonus – explanations (8 December 2026):** after answering, the question card explains why the correct answer is right (see §6).
* **Bonus – import / export of questions as CSV (8 December 2026)** for the administrator (see §6).
* **Bonus – timers (8 December 2026):** setup screen *Turn timer* (Off/15/30/60 s) and *Question timer* (Off/30/60 s), default Off. A question not answered in time counts as wrong (`GameDialogs.askQuestion(q, seconds)`, `GameUI.askQuestion(q, seconds)`). The turn timer (`GameController.tick/timeUp`, thread `turn-timer`) counts only in Roll/Move/NoMove/Choose states of a human player, stands still while paused, and on time-out gives the normal input through the State pattern (roll, Medium-bot move, continue, first offered piece). `Game.turnSecondsLeft` is shown in place of the level name while it counts (short, so the clock and the three round buttons fit at 1100 px).
* **Bonus – sound effects and animations (8 December 2026):** synthesized sounds for the game events, a sound on / off button (remembered between runs) in the top-right corner of every screen (`MainFrame.muteButton`, in the top bar), the dice tumble for ~0.4 s, and the board shows a fading ring where a piece was captured (red) or reached the finish (gold) – `BoardView.flash`. The round buttons of the side panel (? and pause) are 40 px.
* **Sound bonus – button clicks (extension of the sound effects, 8 December 2026):** every button of the program (menus, setup, game, dialogs, admin screens, drop-down lists) plays a soft click. One application-wide listener, `Sound.installButtonClicks()` (a `Toolkit` `AWTEventListener`, installed by `MainFrame`), plays `Sound.Effect.CLICK` on a left mouse press – or Space / Enter – on an enabled `AbstractButton` or `JComboBox` (`Sound.isClickTarget`, also true for a label inside a button; false when the button or a parent is disabled). The painted Edit / Delete buttons of the question table play it in `QuestionsPanel`. New buttons get the sound automatically; the sound on / off button silences clicks too. 6 EngineTest checks (`clickChecks`).
* **Rules screen rewritten (8 December 2026):** `RulesPanel.RULES` (also shown by ? in the pause menu) now explains the whole game flow in ten parts – before the game, the boards, a turn step by step, moving, captures / safe squares / Double Blocks (with the partial move), questions, surprises (what each one does), timers, bots, during and after the game. It was checked against §5, the code and the project description V2 line by line (board squares per level, random placement only on shared tracks, exact finish, the extra UltraBoost roll outside the three-6 rule); **when a rule or a button name changes, update `RulesPanel.RULES` too.**
* **Bonus – save and resume (15 December 2026):** pause menu *Save & leave* → `AppController.saveAndLeave()`: `GameController.savablePhase()` allows a save only while the game waits for a roll / move / continue (a human's, or a bot's while `botStep` is still waiting – `stable` and `botWaiting` in `GameController`), never in the middle of a move, question or surprise – if the player chooses *Save & leave* then, `GamePanel.saveAfterThisMove()` lets the move finish (with its question or surprise) and saves as soon as the game waits again; `GameSnapshot.write` → `SavedGameStore.save` (replaces the older save after a confirmation). Main menu *Continue saved game* → `AppController.continueSaved()`: `GameSnapshot.read`, the save is **deleted before** the game starts (so it can never be continued or written to the history twice; if it cannot be deleted the game is not continued), then `GameController.resume(phase)` sets the Roll / Move (legal moves recomputed from the saved dice) / No-move state – a bot plays on by itself. A damaged save is removed with a message. The history CSV is not touched. 11 checks in `EngineTest.saveChecks`. Report section 9.10 (Figures 9.10a/b), rules screen part 10, Scrum rows.
* **Fix:** leaving a game while a bot step was pending printed a `RejectedExecutionException` (the bot tried to schedule work on the stopped game thread); `GameController.runLater` now ignores work after the game was left.

**Bonus after Iteration 3 – the 3D board (Habib – 21 December 2026)**
* Done on `habib` in small commits and merged into `main`; the code of the submitted Iteration 3 zip is the tag **`before-3d-board`** (`d3fbecb`, also on GitHub). To take the 3D board out again: on `main`, revert the 3D merges (`git revert -m 1` of each, newest first – no force-push), or restore the files of the tag in one commit; `habib` can be moved back to the tag.
* New class `View/BoardView3D` (§8); `GamePanel` chooses the board and swaps it (`newBoard`, `switchBoard`, `to3dButton`); `GameController.move` gives each step time for a hop. The rules, the turn flow, the Model, the classic `BoardView` and every JUnit test are unchanged.
* Tests: `EngineTest.board3dChecks` (18 checks, 150 → 168); all 168 + 61 checks and 136 JUnit tests pass; `GuiPlayTest` plays full Easy, Medium and Hard games with the 3D board; checked in the real window at 1440×900 and 1100×700 (real clicks on pieces in every view, switching boards leaves no extra observers).
* **Where it is written up:** the system report and the Scrum report do not mention the 3D board; it is described in `docs/Elephant_bonus` and on the rules screen. The Iteration 3 documents and the submitted zip stay as they were submitted.

**Final project – Exercise 7 (due 01/01/2027 23:59; closing meeting 04/01/2027, attendance required)**
* Submission (names from the exercise PDF): `projectClosure_Elephant.pdf` (presentation, at most 5 minutes, parts a–f: plan vs reality, Scrum / roles / GitHub, QA with a bug the process found, tools including AI and their cost, course material that helped or not, what we would change), the folder `SQAproject_Elephant` (source that compiles and runs with an executable – a `git archive` of main with the JAR), and `Elephant_bonus` (Word or PDF: every bonus and where to see it).
* The facts in the presentation come from the SDP (`SDP_Elephant.pdf`, sections 5.2.2, 5.4, 6.1), the Scrum report (roles per iteration), GitHub (21 pull requests, 20 merged) and `git log --all` (180 commits until 20/12, commits per week); the bug example is commit `26e792a` (Samah, 03/12) fixing a line from `278fa6f` (30/11). The speaker notes keep a "Facts" line for the questions.
* There is no Iteration 4: the Iteration 3 documents (report, Scrum, tests) are not changed for the final project; the 3D board is described in the bonus file.
* The editable `.pptx` is left out of the submission folder (`.gitattributes`, export-ignore).

**Final code review (22 December 2026)** – every bug was reproduced first, then fixed; `EngineTest.robustnessChecks` keeps them fixed:
* `GameController.step` / `recover`: an unexpected error in the turn flow used to leave the game in BUSY for ever; now the turn ends and the next player continues.
* `rollClicked` / `passClicked` / `pieceClicked` / `timeUp` are synchronized: a click in the same instant as the turn timer could roll twice.
* `GameSnapshot`: a `|` in a player name (now `%7C`, and `%` = `%25`) made the saved game unreadable.
* `QuestionBank.saveOr`: a change that cannot be written to the database is taken back in memory, and the admin screens say so.
* `QuestionBank.importQuestions`: a topic over `MAX_TOPIC` (60) characters is skipped with its line, instead of failing the whole import.
* `AdminAccount`: a damaged `admin.dat` is replaced by the default account instead of crashing the login.
* `build.bat` / `run_tests.bat` use relative paths, so a folder name with spaces works.

**Pause and leave (Habib – 26 December 2026)** – found by playing, reproduced on a copy (37 situations × 12 pauses, compared with the same game without a pause), then fixed; `EngineTest.pauseInAMoveChecks` keeps them fixed:
* Pausing while a piece was moving did not stop the game: the turn could pass behind the Paused card, so it looked skipped after Resume.
* A question or surprise card could open on top of the Paused card.
* After Resume a bot acted at once (about 10 ms), so its turn looked skipped or rolled again; the roll itself was never lost.
* A game left during the winning move was still written to the history (FR-END-04).

**Bonus – statistics and personal records (Israa – 27 December 2026, branch `israa`, PR into `main`)**
* Chosen from three ideas (statistics, achievements as a new Observer, personal records) because it builds on Israa's part (`HistoryRepository`), keeps MVC clean and cannot break the game: everything is **read-only** from the history CSV – no new file, no new table, the template is unchanged, no change to `GameController`, the threads or the boards.
* Model: `HistoryStats`, `PersonalRecords` (§4.1). View: `StatsPanel`, `ResultsPanel.RecordsBox`, a *Statistics* button in `HomePanel` and `HistoryPanel`. Controller: `AppController` route `"stats"` and `personalRecords(...)`. Rules screen part 10 mentions both.
* Tests: `HistoryStatsTest` (27) and `PersonalRecordsTest` (22), one assert each, in `AllUnitTests` (136 → 185); all 184 + 61 checks still pass. Screens checked at 1100×700 and 1440×900 (statistics with all levels and with one level, main menu, history, game-over screen).
* The JAR was **not** rebuilt on `israa` (Habib builds it after the merge). Report section and Scrum row: written after the code (text given to Israa).

**Bonus – question statistics (Samar – 31 December 2026, branch `samar`, PR #24)**
* The administrator sees how players answer each question and which ones do not fit their level (§4.1, §6). No game rule, no CSV and no existing table was changed.
* Checked after the merge (Habib): 184 + 61 checks and 260 JUnit tests pass, full games on 3 levels in the real window, the questions and the saved game are unchanged by counting and resetting. Two connections writing to the database at exactly the same moment can lose a write; the game never does this (it cannot be saved while a question is open).

**Bonus – practice mode (Samar – 31 December 2026, branch `samar`, PR #25)**
* *Practice* on the main menu (route `"practice"`, next to *Game rules*) asks 10 questions of one level without a game (§4.1). No game rule, no CSV and no table was changed; practice answers are **not** counted in `QuestionStats`.
* Habib, after the review: a round could not be left before its last question, so *Stop practice* and Esc were added to every practice question. The score of the answers so far is shown; with no answer yet the Practice screen opens again.
* Checked in the real window at 1100×700 and 1440×853 (stop at question 1, Esc at question 3, stop after an answer, last question, Try again); 184 + 61 checks, 296 JUnit tests, `DialogKeyTest` and full games on 3 levels pass; the data folder is unchanged by practising.

**Bonus – replay, report, end-of-game summary and certificate (Samah – 31 December 2026, branch `samah`, pushed to `main`)**
* Two bonuses that start on the game-over screen – (1) game replay and report, (2) end-of-game summary and certificate: *Watch replay* (with the race chart and *Next highlight*), *Save report* on the replay screen, *Review questions* + awards on the ranking, *Save certificate* (§4.1, §4.2). No game rule, no CSV and no table was changed.
* Changed existing files: `AppController` (records every game, route `"replay"`), `ResultsPanel` (buttons and awards), `RulesPanel` (part 10). `GameController`, `GamePanel`, the boards, the dice and the bots were not changed.
* Known limits: the replay is not saved, only the last game can be watched; a continued game is recorded from the moment it was continued; the review does not show what each player chose.
* Fixed: *Play again* after a continued saved game threw `IllegalStateException` when the program had been started again (the setup was empty). Reproduced first; `ContinuedSetup` and 10 tests.
* Checked in the real window at 1100×700 and 1280×720; the replay of one full bot game per level ended with the same positions as the game; 184 + 61 checks, 407 JUnit tests and full games on 3 levels pass.

**3D board: long moves (31 December 2026)**
* On a long move (6 and 6 on Hard = 30 squares, 60 ms each) `BoardView3D.animate` could fall behind and take the next step for a jump, so the piece flew in high arcs. Now it compares route positions: up to `STEPS_BEHIND` = 5 squares between two paints are steps (low hops), more is a jump. Only the drawing changed. Leaving the castle, a capture and a surprise that sends a piece to the castle or the finish keep their arc. The classic board has no hop animation.

**Ideas for the bonus points**
* Sound effects and piece animations; an "explanation" text after each question; player statistics from the history file (done – statistics bonus); import / export of questions; key derived from the admin password; localization (the course material is bilingual).

---

## 14. Notes for AI assistants (Claude Code and similar)

1. Read §4, §5 and §8 before editing. Behavior of the rules is covered by `EngineTest` – run it after **every** change to `Model/` or `GameController`.
2. Do not change game rules, the CSV schema or the package names unless the user explicitly asks.
3. UI edits: respect §8 (use `Theme.css`, set alignments, keep screens under the window width). Verify visually at 1440×900 **and** 1100×700.
4. The game flow runs on a background thread; any new dialog must go through `GameDialogs.onEdt`.
5. After changing source, rebuild the JAR (`build.sh`) – a stale JAR is a graded error.
6. When unsure about a rule, the authority order is: course staff answers → project description V2 → SRS → this file.
7. Bot-aware code: wherever `GameController` shows a dialog (`ui.askQuestion`, `ui.showSurprise`, `ui.chooseOpponent`, `ui.rollForOpponent`), check `p.isBot` first and bypass the dialog. A bot plays from the entry actions of `TurnState` (`GameController.botStep` → worker thread, flat call stack, see §5.7) – do not add new `if (p.isBot) worker.submit(...)` blocks after a change of phase, use `setState(new TurnState.RollState(delay))`.
8. Observer pattern (§4.4): to react to the game, implement `Model.GameObserver`, register with `game.addObserver(this)` and **always** `removeObserver` when done. `update()` may run on the `game-flow` thread – Swing work goes through `SwingUtilities.invokeLater`. Send a specific `GameEvent.Type` with `game.notifyObservers(type)` instead of `fire()` when the change has a name. Never import `View` in `Model`.
9. Two boards: `BoardView` (classic) and `BoardView3D` (3D, default) show the same game – keep them in step (§8). Never change the game flow to make the 3D board look better; it only follows what the game already did.
