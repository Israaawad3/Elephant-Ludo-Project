# Ludo – Educational Edition (Group Elephant)

A Java desktop version of our Ludo prototype: 2–4 players, three difficulty levels with their own boards,
Boost / UltraBoost dice, Double Blocks, question squares (software-engineering questions) and surprise squares,
game history saved to the course CSV file, and a password-protected question bank.

## Run the game (no programming tools needed)

Requirement: **Java 17 or later** (JRE or JDK).

* **Windows:** double-click `LudoElephant.jar`, or double-click `run.bat`.
* **macOS / Linux:** run `./run.sh`, or `java -jar LudoElephant.jar` from this folder.

git clone -b main https://github.com/Israaawad3/Elephant-Ludo-Project.git

cd Elephant-Ludo-Project

java -jar LudoElephant.jar

Keep `LudoElephant.jar` and the `data` folder together. The game reads and writes:

| File in `data/` | Content |
|---|---|
| `History-DataBase_Tempalte - Game.csv` | The game history: the CSV file published on the course website, with its name, header, 8 columns and first row **unchanged**. Every finished game appends one row. Rows 2–16 are **15 sample games** (4 Easy, 5 Medium, 6 Hard; 2–4 players, bots of all levels, timers, two games saved and continued): complete games in the real window at normal speed, in which a script pressed the buttons for the human players. |
| `questions.accdb` | The question bank as an **MS Access database** (table `Questions`), read and written through UCanAccess. It holds the 40 default questions from the course material; the correct answers are stored **encrypted** (AES-GCM), so opening the database does not reveal them. Recreated from the defaults if it is missing. The same file keeps the saved game (table `SavedGames`) and the answer counts of the questions (table `QuestionStats`), so playing changes it. |
| `admin.dat` | Only a **salted SHA-256 hash** of the administrator password. Created on the first run. |

Administrator login: **admin / ludo2026** (can be changed in Question management → Change password).
After 3 wrong logins, login is blocked for 60 seconds.

## Open, run and build in VS Code

1. Install a **JDK 17+** and the VS Code **Extension Pack for Java**.
2. *File → Open Folder…* and choose this folder (`LudoElephant`).
3. Run: open the *Run and Debug* view and start **Run Ludo (Controller.Main)** – or open `src/Controller/Main.java` and press *Run*.
4. Build a new runnable JAR: *Terminal → Run Task… → Build runnable JAR* (or run `build.bat` / `./build.sh`).
   The script compiles `src`, copies `resources` and creates `LudoElephant.jar` in this folder.

## Project structure (MVC)

```
LudoElephant/
├── LudoElephant.jar          runnable JAR (java -jar LudoElephant.jar)
├── data/                     history CSV (course template), questions.accdb (question database), admin.dat
├── lib/                      UCanAccess and its libraries (packed into the JAR); lib/test: JUnit 4.13.2 + Hamcrest
├── src/
│   ├── Model/                game state and rules, board factory, questions, CSV history, admin account
│   ├── View/                 Swing screens, board drawing, dialogs and the Elephant look
│   └── Controller/           Main, AppController (navigation) and GameController (turn flow)
├── resources/                artwork, fonts (OFL), default questions
├── test/                     EngineTest, SetupHistoryTest, GuiPlayTest and the JUnit 4 suite AllUnitTests (test/Model, test/View, test/Controller)
├── docs/                     questions_Elephant.xlsx (the 40 questions), the iteration 3 report, Scrum report and tests document, the final-project presentation and bonus summary, and other course documents
├── build.bat / build.sh      build the JAR
├── run.bat / run.sh          start the game
└── .vscode/                  run configuration and build tasks for VS Code
```

* **Model** – `Game` (state, legal moves, captures, Double Blocks), `Board` (abstract) + `EasyBoard` / `MediumBoard` / `HardBoard` (15×15, 17×17, 19×19), built by `BoardCreator` + `EasyBoardCreator` / `MediumBoardCreator` / `HardBoardCreator` (routes and random special squares), `Player`, `Move`, `Difficulty`, `Animal`, `Surprise`, `Question` + `QuestionBank`, `QuestionStats` + `QuestionStatsStore` (how players answer each question – bonus), `PracticeSession` (one practice round: 10 questions of a level and the score – bonus), `HistoryRecord` + `HistoryRepository`, `HistoryStats` + `PersonalRecords` (statistics and records from the history – bonus), `GameRecording` + `KeyMoment` (the replay and its highlights – bonus), `GameReport`, `QuestionReview`, `GameHighlights`, `Certificate` (after a game – bonus), `ContinuedSetup` (Play again after a continued game), `AdminAccount`.
* **View** – `MainFrame` and one panel per screen (`HomePanel`, `SetupPanel`, `GamePanel`, `ResultsPanel`, `HistoryPanel`, `StatsPanel`, `PracticePanel`, `RulesPanel`, `LoginPanel`, `QuestionsPanel`, `QuestionFormPanel`, `ReplayPanel`), `RaceChart` (progress of every player), `QuestionReviewCard`, `CertificateImage`, `BoardView` (classic board), `BoardView3D` (3D board), `PlayerCard`, `DieView`, `GameDialogs`, `Theme`, `Widgets`, `Icons`, `Modal` (in-window cards), `Doodles` (background drawings).
* **Controller** – `Main` (entry point), `AppController` (navigation, setup, admin session), `GameController` (rolling, moving, questions, surprises, extra turns, end of game), `TurnState` (the phases of a turn – State pattern), `BotStrategy` (how Easy / Medium / Hard bots choose their moves), `GameUI` (what the game flow asks from the view).

### Design patterns
* **Observer** – `Game` is the Subject (`addObserver` / `removeObserver` / `notifyObservers`); it sends a typed `GameEvent` (dice rolled, piece moved, message, turn changed, game over) to every `GameObserver`. Four concrete observers react: `BoardView` / `BoardView3D` repaints the board (and flashes captures), `GamePanel` updates the dice, player cards, message and move log, `HistorySaver` appends the finished game to the history CSV, and `SoundEffects` plays the sounds. The Model never imports the View.
* **Singleton** – `AppController.get()` is the single application controller.
* **Factory Method** – `BoardCreator.create(random)` builds a board and calls the factory method `createBoard()`; each level's creator (`EasyBoardCreator`, `MediumBoardCreator`, `HardBoardCreator`, given by `Difficulty.boardCreator()`) decides which board class is created (`EasyBoard`, `MediumBoard`, `HardBoard`), and each board knows its own outer tracks. A new level needs new classes only, no `if`/`switch` on the level.
* **Strategy (interface)** – `GameController` talks to the view only through `GameUI`, so the same game flow runs with the Swing dialogs or with the automated test player.
* **Strategy** – `BotStrategy` decides how a bot plays; `Easy`, `Medium` and `Hard` are interchangeable strategies chosen by the bot's level (`BotStrategy.forLevel`). The game flow only calls the interface.
* **Template Method** – `SurpriseHandler.handle()` defines the fixed skeleton for every surprise square (announce → log → apply); the six concrete inner classes (`FinishHandler`, `CastleHandler`, `Back3Handler`, `LoseHandler`, `UltraHandler`, `OpponentHandler`) each override `applyEffect()` with their specific board effect.
* **State** – `TurnState`: each phase of a turn is its own class (`RollState`, `MoveState`, `NoMoveState`, `ChooseState`, `BUSY`, `OVER`). `GameController` is the Context: Roll, OK – continue and piece clicks are passed to the current state, which accepts only its own inputs (so a double click cannot roll or move twice), and bots play from the states' entry actions.

## Interface notes
* Every part of the window uses the game's own look – no default Java widgets: slim themed scroll bars, cream tooltips, themed drop-down lists, a pink frame on the field being typed in, a highlight on the table row under the mouse, and the system's own file window for import / export.
* Questions, surprises and confirmations open as **cards inside the window** (the game is dimmed behind them), so they are always centered and never hidden behind other windows.
* Screens are centered in the window and adapt to its size. The board scales to the free space and always fits the visible area; the minimum window size is 1100 × 700 (on smaller screens the window shrinks to fit).
* Text widths are corrected at start-up for the screen's resolution, so the layout looks the same on Windows, macOS and Linux.
* Decorative background drawings (stars, mountain, lightning) are painted by `View/Doodles.java`; the pictures of the four animals (cut-outs with a transparent background) are in `resources/art`.
* The main menu has the LUDO title and the buttons in the center, with the cat on the left and the bird on the right.

## Game rules implemented
Same rules as the HTML prototype and the SRS: entering on a 6 (multiplier forfeited), clockwise movement, arrows to the inner tracks and the home path,
home path by the regular die only, exact finish, captures (safe: ★, #, home path, surprise), Double Blocks in both directions
(another piece must move if it can; otherwise the piece stops in front of the block), the rule of 6 and the third 6,
steps = regular × (N − 1) for Boost (1–3) and UltraBoost (1–6), questions ±1/2/3 by level (no repetition until a level’s pool is used),
the six surprise outcomes with 10/10/10/30/30/10 % probabilities, ranking and end of game when all players but one have finished.

## Tests
`sh test/run_tests.sh` (or `test\run_tests.bat`) after building: 245 automated checks — 184 engine/rules tests (`EngineTest`, including the Observer, Factory Method, State, bot-level, question-database, explanation, CSV import/export, sound/animation event, 3D-board and NFR-11 10,000-roll probability checks) and 61 setup and history tests (`SetupHistoryTest`) — all written to a temporary copy of the history file, followed by the **JUnit 4** suite `AllUnitTests` (407 tests, one check per test: `GameTest`, `TurnStateTest`, `HistoryRepositoryTest`, `BoardCreatorTest`, the designed white-box / black-box cases in `DesignedCasesTest`, `HistoryStatsTest` + `PersonalRecordsTest` for the statistics bonus, and `QuestionStatsTest` + `QuestionStatsStoreTest` + `QuestionCountingTest` for the question statistics, `PracticeSessionTest` for practice mode, `GameRecordingTest` + `KeyMomentTest` + `RaceChartTest` + `ReplayPanelTest` for the game replay, `GameReportTest`, `QuestionReviewTest` + `QuestionReviewCardTest` + `GameHighlightsTest` and `CertificateTest` + `CertificateImageTest` for the other bonuses after a game, and `ContinuedSetupTest`). In Eclipse: add JUnit 4 to the build path and run `test/AllUnitTests.java` as a JUnit test. `GuiPlayTest` plays full games through the real window. **GitHub Actions** (`.github/workflows/tests.yml`) builds the game and runs all of this on Linux and Windows on every push (we run it on macOS ourselves), and measures the code coverage (Model 95 % of the lines, Controller 76 %).

## Notes
* Built and tested with OpenJDK 17 (`javac --release 17`); runs on Java 17 and later.
* Libraries (in `lib/`, packed into `LudoElephant.jar` by the build scripts): UCanAccess 5.0.1, Jackcess 3.0.1, HSQLDB 2.5.0, Apache Commons Lang 3.8.1 and Commons Logging 1.2 (Apache 2.0 / BSD licences). JUnit 4.13.2 and Hamcrest 3.0 in `lib/test` are used only by the tests.
* Fonts: Karantina and Poppins, SIL Open Font License (see `resources/fonts`).

## Bug fixes
* **Status messages used "You" instead of the player's name** (`GameController.afterMove`): "You rolled a 6: roll again!", "You still have the extra roll from your 6", and "Roll again with the UltraBoost die!" all replaced with messages that include `p.name`. In multiplayer, the previous wording was confusing — a spectating player would see "You rolled a 6" on another player's turn. Also affected bot turns.

## Improvements (iteration 2 – Habib)
* **Bot levels (Strategy pattern)** – when a player is set to Bot, three buttons appear on the setup screen: **E** (Easy), **M** (Medium, default), **H** (Hard); the level is shown under the player and on its game card. Question answers stay random for every level; only board decisions differ:
  * **Easy** – random legal moves.
  * **Medium** – fixed priorities: capture > safe square > leave the castle > furthest piece; on *Move an opponent back* it targets the leader's furthest piece.
  * **Hard** – one-ply **expectimax**: it tries every legal move on a copy of the board and scores the result: its pieces' value minus the **exact probability** of being captured before its next turn (computed from the level's dice, including the extra roll after a 6, Double Blocks in the way and opponents who lose their turn), minus the opponents' pieces' value (so capturing an advanced piece counts more), plus chances to capture next turn and Double Blocks in opponents' way. Surprise squares count by their expected value.
  * Measured over hundreds of bot-vs-bot games: Hard beats Medium ≈ 61 %, Hard beats Easy ≈ 91 %, Medium beats Easy ≈ 87 % (checked automatically by `EngineTest`).
* **Bot thinking pause** – a 900 ms "is thinking…" message appears before the bot answers a question square, so human players can follow the game state.
* **History name filter** – a "Search by name" text box on the history screen filters games by any player's name in real time (case-insensitive substring match across all four place columns).
* **Results screen stats** – each rank row shows the player's question accuracy and captures: "Questions 2/3 · Captures 1" (or "Q 2/3 · C 1" when the player name is long).

## Iteration 3
* **Documents of Iteration 3** in `docs/`: `iteration3_report_Elephant.docx` (system report), `iteration3_scrumReport_Elephant.xlsx` (Scrum report) and `iteration3_tests_Elephant.docx` (white-box, black-box and JUnit tests of every member). Pull before you edit one of them and push right after – Word and Excel files cannot be merged by git, so only one person should edit a file at a time.
* **Questions in a database** – the question bank is stored in the MS Access database `data/questions.accdb` (UCanAccess), and the question management screen adds, edits and deletes rows there.
* **Documents of the final project (Exercise 7)** in `docs/`: `projectClosure_Elephant.pptx` / `.pdf` (the 5-minute project-closure presentation, with a timed script and a suggested presenter in the speaker notes of every slide) and `Elephant_bonus.docx` / `.pdf` (every bonus: what it adds, where to see it in the system, its code and its tests).
* **Exactly 40 questions** from the course material (development methods, requirements, reviews, architecture, testing, maintenance), 13 easy, 14 medium and 13 hard – the same as in `docs/questions_Elephant.xlsx`.
* **Bonus – explanations:** after a question is answered, the card shows *why* the correct answer is right. The administrator edits the explanation in the question form; every default question has one.
* **Bonus – import / export questions:** the administrator can export the whole bank to a CSV file that opens in Excel, and import questions from such a file. Every row is checked with the rules of the question form; skipped rows are listed with the reason.
* **Bonus – sound effects and animations:** sounds for dice, moves, captures, finished pieces, right and wrong answers, surprises and the end of the game (made in code, no audio files), a sound on / off button in the top-right corner of every screen, tumbling dice, and a flash on the board where a piece is captured or finishes. Every button in the program also plays a soft click (muted with the other sounds).
* **Bonus – timers:** optional turn timer (15/30/60 s – the game plays for a human who does not act in time) and question timer (30/60 s – no answer in time counts as wrong), chosen on the setup screen; off by default.
* **Bonus – save and resume:** *Save & leave* in the pause menu keeps an unfinished game in the database (`SavedGames` table of `data/questions.accdb`); *Continue saved game* on the main menu continues it exactly where it was left (same board, pieces, player, dice and clock). One saved game at a time; it is removed when continued, so a game is never saved to the history twice. The history CSV is unchanged.
* **Bonus – keyboard shortcuts:** in the game, **R** rolls, **1–4** moves the piece with that number (the number is shown on every piece that can move; the numeric keypad works too), **Enter** is OK – continue, **P** pauses (P again resumes) and **H** shows the rules (H again closes them). The keys are shown under the board, and the numeric keypad and a Hebrew keyboard layout work too. On a question card, **A–D** (or **1–4**) chooses the answer and **Enter** confirms it, then continues. The keys follow the same rules as the mouse; the game keys do nothing while a card is open or during a bot's turn.
* **Bonus – 3D board:** the game opens with a 3D board – raised squares, castles with walls, towers and waving flags (each with its animal's symbol), a four-colored pyramid in the middle and shaded pawns. Pieces hop square by square, land with a small squash, and a captured piece flies back to its castle. The round buttons in the board's bottom-left corner switch between the **table view** and the **top view** (TOP / 3D), **turn** the board a quarter left or right, and **2D** switches to the classic flat board; the board can also be **dragged** to turn and tilt it. On the classic board a **3D** button under its left corner switches back. The round buttons play the same click as every button of the program. The choice is remembered for the next games. Only the drawing changes: the same squares, rules, clicks, key numbers and keyboard shortcuts on both boards.
* **Bonus – statistics and personal records:** a **Statistics** screen (main menu, next to *Game history*, or the *Statistics* button of the history screen) shows the games per level, the average, longest and shortest game, and a leaderboard of every player – games, wins, win rate, average place, hardest level won and fastest win; click a column title to sort, and filter by difficulty (the same filter as the history screen). The game-over screen shows the new **personal records** of the game: a first win, a first win on a level, a win streak, a 5th / 10th / 25th… win, a player's fastest win on the level, the fastest game ever on the level, and the players who played their first game. Everything is computed from the history CSV, which stays unchanged; players are recognised by name (any case).
* **Bonus – question statistics (for the administrator):** the game counts how human players answer each question (bots are not counted), and the question bank shows it in the column **Answered right**, for example `60 % (12/20)`. From 10 answers it warns **Too hard?** (Easy below 40 %, Medium below 25 %) or **Too easy?** (Medium from 90 %, Hard from 80 %); the tooltip explains it. *Reset statistics* deletes all counts after a confirmation. The counts of a question are removed when it is deleted or its text or answers change.
* **Bonus – practice mode:** **Practice** on the main menu (next to *Game rules*) lets a player practise the course questions without a game. Choose Easy, Medium or Hard and press *Start practice*: 10 questions of that level come in a random order, none twice in a round (fewer if the level has fewer than 10). Each one uses the game's question card (keys A–D / 1–4 and Enter) and shows the correct answer and the explanation after the answer; no piece moves, so the card says nothing about steps. *Stop practice* (or Esc) ends the round at any question. The result card shows the score (for example *8 of 10 right (80 %)*), a comment, and the correct answers of the questions that were missed; *Try again* starts a new round of the same level. Nothing is saved: practice answers are not counted in the question statistics, and the history CSV is unchanged.
* **Bonus – game replay and report:** **Watch replay** on the game-over screen shows the finished game again on the classic board, with the message of every roll, move, capture and answer. *Back*, *Play / Pause* and *Next* go through the game; the speeds are 1x, 8x and *30 s* (any game in half a minute). The race chart shows how far every player was on the way home; click or drag on it to jump. Captures, finished pieces and new leaders are marked, and **Next highlight** jumps to the next one. The recorder is an Observer of the game and the replay works on a copy, so nothing is played or saved again. A continued saved game is recorded from the moment it was continued. **Save report** on the replay screen saves the game as one web page (HTML, opens in every browser): ranking with awards, race chart, key moments and the questions with their answers.
* **Bonus – end-of-game summary and certificate:** **Review questions** on the game-over screen lists the questions of the game (also those of the bots) with the correct answers and explanations, and the ranking shows the awards *Most captures*, *Quiz master* and *All answers right*. *Most captures* and *Quiz master* need a clear winner: with a tie nobody gets them. On Easy there are no questions to review, because the board has no question squares. **Save certificate** on the game-over screen saves a PNG picture with the winner's name and animal, the level, the opponents and the date.
* **Fixed – Play again after a continued game:** a saved game is continued without the setup screen, so *Play again* found an empty setup after a new start of the program and failed. It now uses the players, level and timers of the continued game.
* **Rules screen:** rewritten to explain the whole game flow – setup, the boards, a turn step by step, moving, captures and blocks, questions, surprises, timers, bots and the end of the game (also opens from ? during a game).
* **JUnit 4 tests** in `test/` with the suite `AllUnitTests`; the designed white-box and black-box tests are in `iteration3_tests_Elephant`.

## Team (Group Elephant)

| Member | GitHub |
|---|---|
| Israa | `Israaawad3` |
| Samah | `samahhammoud37` |
| Samar | `samar1611` |
| Habib | `HabibNajjar11` |

Repository: https://github.com/Israaawad3/Elephant-Ludo-Project · Developer notes: see `CLAUDE.md`.
