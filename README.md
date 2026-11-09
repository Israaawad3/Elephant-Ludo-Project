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
| `History-DataBase_Tempalte - Game.csv` | The game history: the CSV file published on the course website, used **unchanged** (same 8 columns). Every finished game appends one row. |
| `questions.dat` | The question bank, **encrypted** (AES-GCM) so the answers cannot be read from the file. Created on the first run from the 48 default questions. |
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
├── data/                     history CSV (course template), questions.dat, admin.dat
├── src/
│   ├── Model/                game state and rules, board factory, questions, CSV history, admin account
│   ├── View/                 Swing screens, board drawing, dialogs and the Elephant look
│   └── Controller/           Main, AppController (navigation) and GameController (turn flow)
├── resources/                artwork, fonts (OFL), default questions
├── test/                     automated tests (EngineTest, GuiPlayTest)
├── build.bat / build.sh      build the JAR
├── run.bat / run.sh          start the game
└── .vscode/                  run configuration and build tasks for VS Code
```

* **Model** – `Game` (state, legal moves, captures, Double Blocks), `Board` + `BoardFactory` (Easy 15×15, Medium 17×17, Hard 19×19 boards, random special squares), `Player`, `Move`, `Difficulty`, `Animal`, `Surprise`, `Question` + `QuestionBank`, `HistoryRecord` + `HistoryRepository`, `AdminAccount`.
* **View** – `MainFrame` and one panel per screen (`HomePanel`, `SetupPanel`, `GamePanel`, `ResultsPanel`, `HistoryPanel`, `RulesPanel`, `LoginPanel`, `QuestionsPanel`, `QuestionFormPanel`), `BoardView`, `PlayerCard`, `DieView`, `GameDialogs`, `Theme`, `Widgets`, `Icons`, `Modal` (in-window cards), `Doodles` (background drawings).
* **Controller** – `Main` (entry point), `AppController` (navigation, setup, admin session), `GameController` (rolling, moving, questions, surprises, extra turns, end of game), `GameUI` (what the game flow asks from the view).

### Design patterns
* **Observer** – the view registers a `GameListener` on `Game`; every change of the model repaints the board and the side panel.
* **Singleton** – `AppController.get()` is the single application controller.
* **Factory Method** – `BoardFactory.create(difficulty, random)` builds the board of each level.
* **Strategy (interface)** – `GameController` talks to the view only through `GameUI`, so the same game flow runs with the Swing dialogs or with the automated test player.

## Interface notes
* Questions, surprises and confirmations open as **cards inside the window** (the game is dimmed behind them), so they are always centered and never hidden behind other windows.
* Screens are centered in the window and adapt to its size. The board scales to the free space and always fits the visible area; the minimum window size is 1100 × 700 (on smaller screens the window shrinks to fit).
* Text widths are corrected at start-up for the screen's resolution, so the layout looks the same on Windows, macOS and Linux.
* Decorative background drawings (stars, mountain, lightning) are painted by `View/Doodles.java`; the animals peeking into the question card are in `resources/art`.

## Game rules implemented
Same rules as the HTML prototype and the SRS: entering on a 6 (multiplier forfeited), clockwise movement, arrows to the inner tracks and the home path,
home path by the regular die only, exact finish, captures (safe: ★, #, home path, surprise), Double Blocks in both directions
(another piece must move if it can; otherwise the piece stops in front of the block), the rule of 6 and the third 6,
steps = regular × (N − 1) for Boost (1–3) and UltraBoost (1–6), questions ±1/2/3 by level (no repetition until a level’s pool is used),
the six surprise outcomes with 10/10/10/30/30/10 % probabilities, ranking and end of game when all players but one have finished.

## Tests
`sh test/run_tests.sh` (or `test\run_tests.bat`) after building: 49 automated checks of the rules and full games on all three levels,
written to a temporary copy of the history file. `GuiPlayTest` plays full games through the real window.

## Notes
* Built and tested with OpenJDK 17 (`javac --release 17`); runs on Java 17 and later.
* Fonts: Karantina and Poppins, SIL Open Font License (see `resources/fonts`).






# CLAUDE.md – Ludo · Educational Edition (Group Elephant)

> Read this file first. It explains what the project is, how it is built, every rule the game implements, how to run and test it,
> the design decisions behind it, and everything that was done so far – so that anyone (or any AI assistant) can continue the work
> without asking the original authors.
>UPDATE THIS SECTION AFETR EVERY CHANGE
> Last updated: November 2026 · Branch this file was written for: `habib` · Repository: `Israaawad3/Elephant-Ludo-Project`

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
| Run engine tests (no window) | `sh test/run_tests.sh` (or `test\run_tests.bat`) – build first |
| Run in VS Code | Open the folder → install *Extension Pack for Java* → *Run and Debug* → **Run Ludo (Controller.Main)** |

* `build.sh` compiles `src/` with `javac --release 17`, copies `resources/` into `bin/`, and creates `LudoElephant.jar` using `MANIFEST.MF` (`Main-Class: Controller.Main`).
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
├── .gitignore                  bin/, test-bin/, data/admin.dat, data/questions.dat
├── .vscode/                    run configuration + build tasks for VS Code
├── data/
│   └── History-DataBase_Tempalte - Game.csv   the course CSV (header + sample row), used UNCHANGED
├── resources/                  packed into the JAR (loaded from the class path)
│   ├── art/                    animal artwork, gift icon, "peek_*" feathered pictures for dialogs
│   ├── fonts/                  Karantina (titles) + Poppins Bold (board symbols), SIL OFL licences
│   └── data/questions_default.tsv   the 48 default questions (tab separated)
├── src/
│   ├── Model/                  game state and rules – no Swing code
│   ├── View/                   Swing screens, board drawing, dialogs, look and feel
│   └── Controller/             Main, AppController (navigation), GameController (turn flow), GameUI
└── test/
    ├── EngineTest.java         49 automated checks of the rules (no window)
    ├── SetupHistoryTest.java   automated checks of setup validation and the history CSV (no window)
    ├── GuiPlayTest.java        plays full games through the real window
    └── run_tests.sh / .bat
```

Files created at run time in `data/` (git-ignored): `questions.dat` (encrypted question bank) and `admin.dat` (password hash).

---

## 4. Architecture (MVC)

```
 View  ── user actions ─▶  Controller  ── updates ─▶  Model
  ▲                                                      │
  └────────────── GameListener (Observer) ◀──────────────┘
```

### 4.1 Model (`src/Model`) – pure Java, no Swing
| Class | Responsibility |
|---|---|
| `Game` | State of one game: players, turn, dice values, phase, ranking, log. Rules: `legalMoves()`, `capture()`, `isSafe()`, `opponentBlock()`. Notifies listeners with `fire()`. |
| `Board`, `Cell` | Board geometry: squares, routes per animal. Created by `BoardFactory`. |
| `BoardFactory` | **Factory Method**: `create(difficulty, random)` builds the board of a level and places safe/question/surprise squares randomly. |
| `Difficulty` | Easy / Medium / Hard configuration (grid size, counts of special squares, multiplier die, question steps). |
| `Animal` | The four characters: Cat (red, crown), Bird (green, star), Rabbit (yellow, crescent), Frog (blue, clover). `BOARD_ORDER` = clockwise from top-left: **Bird, Rabbit, Frog, Cat**. |
| `Player`, `Move` | A player (name, animal, 4 pieces, skip flag); a legal move. |
| `Surprise` | The 6 surprise outcomes and `draw(Random)` with their probabilities. |
| `Question`, `QuestionBank` | Questions + encrypted persistence + validation rules + no-repeat picking. |
| `GameSetup` | The choices made before a game and their validation rules; creates the players. |
| `HistoryRecord`, `HistoryRepository` | One CSV row; read (skipping invalid rows), append and export in the course template format. |
| `AdminAccount` | Admin login: salted SHA-256, lockout after 3 failures, password rule. |
| `DataPaths` | Finds the `data/` folder next to the JAR. |
| `GameListener` | **Observer** interface the View implements. |

### 4.2 View (`src/View`) – Swing
| Class | Role |
|---|---|
| `MainFrame` | The window: top bar with breadcrumbs, background doodles, toast messages, **centered stage layout**. Marker interfaces `TopAligned`, `FillHeight`, `Plain` control how a screen is placed. |
| `HomePanel`, `SetupPanel`, `GamePanel`, `ResultsPanel`, `HistoryPanel`, `RulesPanel`, `LoginPanel`, `QuestionsPanel`, `QuestionFormPanel` | One class per screen. |
| `BoardView` | Draws the board and the pieces; handles clicks on movable pieces (pulsing ring). |
| `PlayerCard`, `DieView` | Player card in the side panel; a die face. |
| `Modal` | **In-window dialog card** (dimmed background, centered, animals peeking in). `open()` blocks like a modal dialog using `SecondaryLoop`. |
| `GameDialogs` | Implements `GameUI`: question, surprise, opponent choice, die roll for the surprise; plus `confirm()` / `info()`. |
| `Theme`, `Widgets`, `Icons`, `Doodles` | Palette, fonts, images; ticket buttons, torn paper, scrap titles, badges, tables, combos; vector icons; background drawings. |

### 4.3 Controller (`src/Controller`)
| Class | Role |
|---|---|
| `Main` | Entry point. |
| `AppController` | **Singleton**. Owns the models (question bank, history, admin), the setup state and **navigation** (`go("home" \| "setup" \| "game" \| "results" \| "history" \| "rules" \| "login" \| "questions" \| "qform")`). Leaving the admin screens ends the admin session. |
| `GameController` | The **turn flow**: roll → legal moves → move → capture → question/surprise → extra roll / next player → end of game → save to CSV. |
| `GameUI` | Interface of what the game flow needs from the view (ask a question, show a surprise, choose an opponent…). The window implements it; the tests use a fake. |

### 4.4 Design patterns used
**Observer** (`GameListener`), **Singleton** (`AppController`), **Factory Method** (`BoardFactory`), and an **interface-based strategy** (`GameUI`, so the same game flow runs with the Swing dialogs or with an automated player in tests).

### 4.5 Threading model – important when you change anything
* All Swing code runs on the **Event Dispatch Thread (EDT)**.
* Long actions (piece animation, waiting for the player's answers) run on **one background thread** named `game-flow` (see `GameController.worker`). It never touches Swing directly: it changes the `Game` model and calls `game.fire()`; the view repaints on the EDT.
* Dialogs are called from the game thread through `SwingUtilities.invokeAndWait` (`GameDialogs.onEdt`). `Modal.open()` then pumps events with a `SecondaryLoop` until `dispose()` – the game thread stays blocked until the player answers, exactly like a modal dialog.
* **Piece clicks during "move an opponent"**: `GameController` sets `Game.Phase.CHOOSE` and waits on a `CompletableFuture`; `pieceClicked` completes it.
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

---

## 6. Admin area and question bank

* Entry: *Main menu → Question management → login* (`admin` / `ludo2026`). **3 wrong logins block login for 60 seconds** (kept in memory, resets when the program restarts). Leaving the admin screens ends the session.
* Change password: needs the current password; the new one needs **8+ characters with a letter and a digit**.
* Question rules (`QuestionFormPanel`, `QuestionBank`): text 1–300 characters, four **different** answers of 1–150 characters, exactly one correct answer, no duplicate question text, topic optional (stored as "General").
* **Deletion rules**: blocked if fewer than **30 questions in total** or fewer than **5 in a level** would remain. Changing a question's level is blocked by the same rule when the old level would drop below 5 (`QuestionBank.levelChangeBlockedReason`). All question checks are in `QuestionBank.check()` (Model); the form only shows the messages. A damaged line in `questions.dat` is skipped; an unreadable file is kept as `questions.dat.bad` and the defaults are loaded.
* The bank starts with **48 default questions** (16 easy, 16 medium, 16 hard) from `resources/data/questions_default.tsv` and is then persisted in `data/questions.dat`.

### Security notes (be honest in the documentation / presentation)
* `questions.dat` is encrypted with **AES-GCM**, but the key is derived from a constant in the source code (`QuestionBank.KEY`). It stops casual reading of the answers by opening the file; it is **not** protection against someone who has the source. A stronger design would derive the key from the admin password.
* The admin password is stored only as a **salted SHA-256 hash** in `data/admin.dat`.
* During a game only the asked question is held in the dialog; the correct answer is revealed only after answering.

---

## 7. History CSV (course template) – do not change

`data/History-DataBase_Tempalte - Game.csv` (the misspelling "Tempalte" is from the course file – keep the name).

Header (exactly):
```
gameID,difficulty,timestamp(DD/MM/YYYY; HH:MM:SS),1st_place_name,2nd_place_name,3rd_place_name,4rd_place_name,game_duration(HH:MM:SS)
```
Example rows (written with CRLF line endings):
```
1,hard,19/10/2026;12:01:00 ,Mor,Noy,Safa,Muhammed,01:05:04
2,easy,03/11/2026;13:25:13,P1,P0,,,00:00:13
```
* `gameID` continues from the highest existing ID; `difficulty` is `easy|medium|hard`; timestamp `dd/MM/yyyy;HH:mm:ss`; places in finishing order, **empty when fewer than 4 players**; duration `HH:MM:SS`.
* Reading (`HistoryRepository.load`) **skips invalid rows and counts them** (the History screen shows a warning). A row is invalid unless it has exactly 8 columns, a positive ID, a known difficulty, a real date and time, a valid duration, and at least two places with no gaps. If the file exists but cannot be read, the History screen shows an error and saving is refused so that no game ID is reused. A missing file is created with the header on the first save; if writing fails (for example the file is open in Excel) a *Try again* dialog appears.
* The History screen shows names only (the template has no color columns). Names cannot contain commas, so a row can never break.
* The History screen also has a difficulty filter (newest games first) and an **Export CSV** button that saves a copy of the file.

---

## 8. User interface notes

* **Look**: dark plum background, cream "torn paper", ticket-shaped buttons, pink "scrap" titles, Karantina titles and Arial body text, animal portraits. Palette and fonts are in `Theme`; reusable components in `Widgets`.
* **Window**: fits the screen, minimum 1100 × 700. `MainFrame.StageLayout` centers each screen (max width 1260). A screen can implement `MainFrame.TopAligned` (tables, forms), `FillHeight` (game, question bank – uses the full height) or `Plain` (no background doodles – game).
* **Dialogs**: always `Modal` cards inside the window (never separate OS windows) – dimmed backdrop, centered, title overlapping the corner. The question card shows the frog / rabbit / bird (`peek_*.png`, soft edges).
* **Board**: drawn by `BoardView` with Java2D (not images). Movable pieces pulse; Double Blocks get a dark ring; stacked pieces share a square side by side.
* **Cross-platform text width – read before editing labels**: Swing renders CSS `px` as *points*, so a `width:400px` HTML label is about 33 % wider on Windows (96 dpi) than on macOS (72 dpi). **Always use `Theme.css(px)`** for widths inside HTML labels (`Modal.text`, `Widgets.Note`, … already do). Forgetting this makes text clip on one platform.
* **Layout pitfalls we hit**: (1) mixing `alignmentX` values in a `BoxLayout` clips children – set `setAlignmentX(0)` consistently (`Scrap` does it itself); (2) `GridBagLayout` shrinks components to 1 px if the group is wider than the window – give pictures/titles a minimum size (done in `Picture` and `Scrap`) and keep preferred widths under ~1100; (3) a label with long HTML text and no width reports a huge preferred width.
* Keyboard: the first button of a card gets focus; Tab stays inside the card. **Esc** closes a card when it calls `Modal.onEscape(...)`: confirm boxes (= Cancel), info and surprise cards (= OK), the pause menu (= Resume). Question and opponent-choice cards ignore Esc on purpose, so a question cannot be skipped (`test/DialogKeyTest`).

---

## 9. Tests

| Test | What it covers | How |
|---|---|---|
| `EngineTest` (49 checks) | Board squares per level, castle exit on 6, third six, capture, safe squares, both Double Block cases, exact finish, home-path dice, Boost × 0, right/wrong answers, all 6 surprises, full games on all levels, history appended in the template format, encrypted question bank | `sh test/run_tests.sh` – runs on a temporary copy of the CSV, never touches `data/` |
| `SetupHistoryTest` | Setup validation (`GameSetup`), history CSV reading, invalid rows, game IDs, appending, write failures and export | `sh test/run_tests.sh` – uses a temporary folder only |
| `GuiPlayTest` | Plays complete Easy, Medium and Hard games through the real window (buttons, background thread, in-window dialogs, answers, surprises) | Needs a display (on Linux: `xvfb-run`); run from a folder that contains `LudoElephant.jar` and a `data/` copy, because it writes to history |

Test hooks in production code: `GameController.FAST`, `GameController.forceSurprise`, `GameUI.choosePieceDirectly` (default `null`; the fake test UI picks a piece directly), `Modal.shownCard(frame)`.

Verified so far on **OpenJDK 17, Linux (headless / Xvfb)**. **Still to do by the team:** run on macOS and Windows – the course requires that the JAR works on more than one computer.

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
| Change the number of special squares or dice of a level | `Model/Difficulty.java` (single place) and check `BoardFactory` |
| Add / change a surprise | `Model/Surprise.java` (enum + probability, must sum to 100) and the `switch` in `GameController.surprise()` |
| Change question rewards | `Difficulty.questionSteps` |
| Change a board shape | `BoardFactory.INNER`, `baseRoute`, `baseArrows` (route of the top-left animal; others are rotated) |
| Add a game rule | `Game.legalMoves` / `capture` (pure rules) and `GameController` (flow); add a case to `EngineTest` |
| Add a screen | New `JPanel implements MainFrame.Screen` in `View/`, add a `case` in `AppController.go` and a breadcrumb in `CRUMBS` |
| Add a dialog | Use `Modal` + `GameDialogs` patterns; widths via `Theme.css` |
| Change colors / fonts | `View/Theme.java` |
| Add default questions | `resources/data/questions_default.tsv` (id, level, topic, text, 4 answers, correct index 0–3). Existing installs keep their own `data/questions.dat` – delete it to reload defaults |
| Change the history format | **Do not** – the template is fixed by the course (if the staff change it: `HistoryRepository`, `HistoryPanel`, README, SRS §3.6.1) |

---

## 12. Conventions for contributors

* **Branches**: one branch per member (`habib`, …) merged into `main` by pull request; commit at least weekly (graded per member).
* **Commit messages**: short imperative summary; mention the SRS ID when relevant (for example `FR-MOV-09: stop in front of an opponent Double Block`).
* **Before every push / submission**: build (`./build.sh`), run `sh test/run_tests.sh`, start the JAR and play a short Easy game and a few Medium turns, make sure `LudoElephant.jar` is rebuilt and committed.
* **Never commit** `bin/`, `test-bin/`, `data/admin.dat`, `data/questions.dat` (already in `.gitignore`).
* **Code style**: Javadoc on public classes/methods; the existing code uses compact one-line statements – keep it consistent or reformat a whole file at once, not half of it.
* **Do not**: rename the `Model` / `View` / `Controller` packages; touch the CSV schema; put Swing code in `Model`; block the EDT with the game flow.

---

## 13. Known limitations and ideas

**Known limitations**
* Not yet verified by us on macOS and Windows.
* Admin lockout counters are in memory only (reset on restart); the question-bank key is not secret (§6).
* No save / resume of unfinished games, no network play, no computer opponent, no sound (all intentionally out of scope for now).
* Medium and Hard games are long by design (routes of 116 and 188 steps and many multiplier results of 0 or 1); use Easy for a quick full game.
* The main window itself is not closed with Esc (only dialog cards are); the "Change password" card does not use `onEscape` yet.

**Ideas for the bonus points**
* Sound effects and piece animations; an "explanation" text after each question; player statistics from the history file; import / export of questions; save and resume; key derived from the admin password; a computer-controlled player; localization (the course material is bilingual).

---

## 14. Notes for AI assistants (Claude Code and similar)

1. Read §4, §5 and §8 before editing. Behavior of the rules is covered by `EngineTest` – run it after **every** change to `Model/` or `GameController`.
2. Do not change game rules, the CSV schema or the package names unless the user explicitly asks.
3. UI edits: respect §8 (use `Theme.css`, set alignments, keep screens under the window width). Verify visually at 1440×900 **and** 1100×700.
4. The game flow runs on a background thread; any new dialog must go through `GameDialogs.onEdt`.
5. After changing source, rebuild the JAR (`build.sh`) – a stale JAR is a graded error.
6. When unsure about a rule, the authority order is: course staff answers → project description V2 → SRS → this file.
