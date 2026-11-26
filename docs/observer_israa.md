# Observer Pattern — Israa Awad (Israaawad3)

*Section for `iteration2_dp_Elephant` · Elephant Ludo – Educational Edition · Iteration 2*

---

## 1. Quick Reference

| Item | Details |
|---|---|
| **Pattern name** | Observer |
| **Category** | Behavioral |
| **Course source** | Practice Lesson 5 – THE OBSERVER PATTERN |
| **Implemented by** | Israa Awad (Israaawad3) |
| **File(s)** | `src/Model/GameObserver.java` (new) · `src/Model/GameEvent.java` (new) · `src/Model/Game.java` (Subject) · `src/Controller/HistorySaver.java` (new, Concrete Observer) · `src/View/BoardView.java` (Concrete Observer) · `src/View/GamePanel.java` (Concrete Observer) · `src/Controller/GameController.java` (sends the events) · `test/EngineTest.java` (5 new checks) |
| **Calls into** | `Game.notifyObservers(GameEvent.Type)` → `GameObserver.update(GameEvent)` on every registered observer → `BoardView.repaint()`, `GamePanel.refresh()`, `HistorySaver` → `HistoryRepository.append()` |

---

## 2. What Is the Observer Pattern?

The Observer pattern defines a **one-to-many dependency** between objects: when one object (the *Subject*) changes its state, all the objects that depend on it (the *Observers*) are **notified and updated automatically**. The Subject does not know the concrete classes of its observers. It only knows that they implement a common interface. Observers can be added and removed at run time.

**Key roles**

| Role | Meaning | In our game |
|---|---|---|
| **Subject** | Holds the state and a list of observers. Offers methods to register, unregister and notify them. | `Model.Game`: `addObserver()`, `removeObserver()`, `notifyObservers()` |
| **Observer interface** | The single method every observer implements. | `Model.GameObserver` |
| **Concrete Observers** | Classes that implement the interface and react to the notification in their own way. | `View.BoardView`, `View.GamePanel`, `Controller.HistorySaver` |
| **`update()`** | The method the Subject calls on every observer when its state changes. | `update(GameEvent event)`: the event says *what* changed (`DICE_ROLLED`, `PIECE_MOVED`, `MESSAGE`, `TURN_CHANGED`, `STATE_CHANGED`, `GAME_OVER`) |

---

## 3. Why We Chose This Pattern for Our Game

### 3.1 The problem before the refactor

A game of Ludo changes its state all the time: the dice are rolled, a piece moves square by square, a message is shown, the turn passes, the game ends. Several parts of the program must react to each change: the board, the side panel (dice, player cards, status message, move log) and the game history.

Before iteration 2 the project had only a minimal version of this idea:

- One interface `GameListener.gameChanged(Game game)` with **no information about what changed**.
- **Only one listener**, the game screen. It rebuilt the *whole* side panel on every change, including new player cards. This even happened for every single step of a moving piece, although only the board changes during the animation.
- **Saving to the history CSV was a direct call** inside `GameController.finish()`. The turn-flow class was responsible for the turn flow *and* for writing the file.
- The listener list was a plain `ArrayList`. Listeners were added on the Swing thread but notified from the `game-flow` background thread, so the list was not thread-safe.

### 3.2 How Observer solves it

- **`Game` became a real Subject.** It has `addObserver()`, `removeObserver()` and `notifyObservers()`. It does not know who is listening: the Model has **no import from the View** (loose coupling, and the MVC rule of the course).
- **Every notification is a typed `GameEvent`**, so each observer reacts only to what concerns it:
  - **`BoardView`** repaints on every event except `DICE_ROLLED` (the dice are not drawn on the board).
  - **`GamePanel`** ignores `PIECE_MOVED`, so the side panel is no longer rebuilt for every animation step.
  - **`HistorySaver`** reacts only to `GAME_OVER`: it appends the result to the history CSV, opens the results screen and then **unregisters itself**, so a game can never be saved twice.
- `GameController` only *announces* what happened (`DICE_ROLLED`, `PIECE_MOVED`, `TURN_CHANGED`, `GAME_OVER`). It no longer writes the history file itself.
- The observer list is a `CopyOnWriteArrayList`, which is safe across the two threads and lets an observer unregister while it is being notified.

### 3.3 Additional reasons

- **Easy to extend:** a new feature that must react to the game needs only a new class that implements `GameObserver` and one `addObserver()` call. The game logic does not change. Examples are a sound effect on a capture, player statistics or a "last move" highlight.
- **Testable without a window:** the automated tests register a small observer (a lambda) and check which events were sent and in which order. No Swing is needed.
- **Fits the course requirement** of using design patterns and the MVC structure: Model → (events) → View, without the Model depending on the View.
- **Works with Habib's Template Method:** the surprise handlers (`SurpriseHandler`) still call `game.fire()`. `fire()` is now a shortcut for `notifyObservers(STATE_CHANGED)`, so his code did not need to change.

---

## 4. Implementation in the Code

### 4.1 File(s)

| File | New / changed | Role in the pattern |
|---|---|---|
| `src/Model/GameObserver.java` | **new** | Observer interface: `void update(GameEvent event)` |
| `src/Model/GameEvent.java` | **new** | The notification: `Type` (what changed) + the `Game` (the Subject) |
| `src/Model/Game.java` | changed | **Subject**: observer list, `addObserver()`, `removeObserver()`, `notifyObservers()`; `say()` sends `MESSAGE`; `fire()` = `STATE_CHANGED`; new `finalRanking()` |
| `src/Model/GameListener.java` | **deleted** | The old untyped listener interface, replaced by `GameObserver` |
| `src/View/BoardView.java` | changed | **Concrete Observer**: repaints the board; registers in the constructor, unregisters in `stop()` |
| `src/View/GamePanel.java` | changed | **Concrete Observer**: updates dice, player cards, message and move log; registers in the constructor, unregisters in `leaving()` |
| `src/Controller/HistorySaver.java` | **new** | **Concrete Observer**: on `GAME_OVER` saves the game to the history CSV, then unregisters itself |
| `src/Controller/GameController.java` | changed | Registers `HistorySaver`; sends `DICE_ROLLED`, `PIECE_MOVED`, `TURN_CHANGED`, `GAME_OVER` |
| `test/EngineTest.java` | changed | 5 new automated checks of the pattern |

### 4.2 Key code excerpt — the Subject (add/remove/notify)

`src/Model/Game.java`

```java
/** Observer pattern – the registered observers. Thread-safe: observers are added on the Swing thread
 *  and notified from the game-flow thread; an observer may also unregister while it is being notified. */
private final List<GameObserver> observers = new CopyOnWriteArrayList<>();

/* ---------- Observer pattern – Subject ---------- */
public void addObserver(GameObserver o) { if (o != null && !observers.contains(o)) observers.add(o); }

public void removeObserver(GameObserver o) { observers.remove(o); }

public void notifyObservers(GameEvent.Type type) {
    GameEvent e = new GameEvent(type, this);
    for (GameObserver o : observers) o.update(e);
}

/** Shortcut for notifyObservers(GameEvent.Type.STATE_CHANGED): something in the game changed. */
public void fire() { notifyObservers(GameEvent.Type.STATE_CHANGED); }
```

The Observer interface, `src/Model/GameObserver.java`:

```java
public interface GameObserver {
    void update(GameEvent event);
}
```

Where the Controller announces changes, `src/Controller/GameController.java`:

```java
g.notifyObservers(GameEvent.Type.DICE_ROLLED);                        // roll(): the dice were rolled
p.pieces[k] = i; g.notifyObservers(GameEvent.Type.PIECE_MOVED);       // move(): every animation step
g.notifyObservers(GameEvent.Type.TURN_CHANGED);                       // advance(): next player
g.phase = Game.Phase.OVER; g.notifyObservers(GameEvent.Type.GAME_OVER); // finish(): the game ended
```

### 4.3 Key code excerpt — a Concrete Observer and how it is registered

**`src/Controller/HistorySaver.java`** saves the finished game and then unregisters itself:

```java
final class HistorySaver implements GameObserver {
    @Override public void update(GameEvent event) {
        if (event.type != GameEvent.Type.GAME_OVER || saved) return;
        saved = true;
        Game g = event.game;
        g.removeObserver(this);                         // unregister: this observer is done
        List<Player> ranked = g.finalRanking();
        // … build the row and history.append(rec) (with "Try again" if the file is locked) …
        onFinish.accept(new GameController.GameResult(ranked, rec, real, err));
    }
}
```

It is registered when a game starts (`GameController` constructor):

```java
this.saver = new HistorySaver(ui, history, onFinish);
game.addObserver(saver);                                // Observer pattern: register the history saver
```

**`src/View/GamePanel.java`** is the side panel of the game screen:

```java
public class GamePanel extends JPanel implements MainFrame.Screen, …, GameObserver {

    public GamePanel(AppController app, GameController ctl) {
        …
        game.addObserver(this);       // Observer pattern: register with the Subject
    }

    @Override
    public void update(GameEvent event) {
        if (event.type == GameEvent.Type.PIECE_MOVED) return;   // only the board changes during a move
        SwingUtilities.invokeLater(this::refresh);               // Swing work on the Swing thread
    }

    @Override
    public void leaving() {
        game.removeObserver(this);    // Observer pattern: unregister when the screen is left
        …
        board.stop();                 // the board unregisters itself too
    }
}
```

**`src/View/BoardView.java`** is the board:

```java
public class BoardView extends JComponent implements GameObserver {
    public BoardView(Game game, GameController ctl) { … game.addObserver(this); }
    public void stop() { pulse.stop(); game.removeObserver(this); }

    @Override
    public void update(GameEvent event) {
        if (event.type == GameEvent.Type.DICE_ROLLED) return;   // the dice are not drawn on the board
        SwingUtilities.invokeLater(this::repaint);
    }
}
```

---

## 5. How to See It in the Running Application

1. Start `LudoElephant.jar` → **New game** → choose players and a level → **Let's play**. The game screen opens: `GamePanel` and `BoardView` register with the new `Game`, and `HistorySaver` was registered by `GameController`.
2. **Press "Roll dice".** Two events are sent:
   - **`DICE_ROLLED`:** `GamePanel` shows the dice values and the "Steps = …" hint. `BoardView` **ignores** this event, because the dice are not drawn on the board.
   - **`MESSAGE`:** `GameController` first finds the legal moves and sets the phase to *MOVE*. Then `say()` sends `MESSAGE`. `GamePanel` shows the message ("Select a pulsing piece…"), and `BoardView` repaints, so the movable pieces now get their ring. While the phase stays *MOVE*, the board's own animation timer keeps them pulsing.
3. **Click a pulsing piece.** One `PIECE_MOVED` per square → `BoardView` repaints, and the piece walks square by square. The side panel is *not* rebuilt for each step. Then `MESSAGE` → the move log gets a new line.
4. **Land on a question `?` or a surprise 🎁 square.** After the answer or the surprise card, the piece moves forward or back (`PIECE_MOVED`), and the result appears in the message and the move log (`MESSAGE` / `STATE_CHANGED`).

   **[Screenshot 1: surprise card]**

   **[Screenshot 2: board after the surprise — piece moved back, message updated, turn passed]**

5. **End of a turn.** `TURN_CHANGED` → the "YOUR TURN" tag moves to the next player card.
6. **Finish the game** (an Easy game with 2 players is quickest). `GAME_OVER` → `HistorySaver` appends one row to `data/History-DataBase_Tempalte - Game.csv` and opens the **Game over** screen. Open **Game history** to see the new row.
7. **Leave a game before the end** (pause ⏸ → *Main menu* → *Leave*). The game screen unregisters its observers. No `GAME_OVER` is sent, so nothing is saved (FR-END-04).

Automated proof: `test\run_tests.bat` runs the 5 Observer checks in `EngineTest`:
- the event order of a roll and a move;
- a removed observer gets nothing;
- `GAME_OVER` is sent once and saved once;
- `HistorySaver` unregisters itself;
- no Model class imports View, Swing or AWT.

---

## 6. Relation to Course Material

### 6.1 From the Observer slides

**Advantages**

- **Loose coupling:** the Subject (`Game`) only knows the `GameObserver` interface, never `BoardView`, `GamePanel` or `HistorySaver`. The Model has no dependency on the View, which is exactly the MVC separation required by the course. An automated test checks this. Observers can also be added or removed at run time without changing the Subject: each game screen registers when it opens and unregisters when it closes.
- **Broadcast communication:** one `notifyObservers()` call reaches every interested part of the program. Each observer decides for itself how to react (repaint, refresh the panel, save the file).

**Disadvantages and how we handled them**

- **Harder debugging:** the control flow is indirect. `notifyObservers()` calls code that cannot be seen from the place that changes the state, and the order of the observers matters. *How we handled it:* the event `Type` makes every notification explicit, every role is marked in the code with a comment ("Observer pattern – Subject" / "Concrete Observer"), and an automated test checks the order of the events.
- **Memory: observers must be unregistered.** Otherwise the Subject keeps them alive (a memory leak), and they keep reacting to a game that is no longer on the screen. *How we handled it:* `GamePanel.leaving()` and `BoardView.stop()` call `removeObserver()`, `HistorySaver` unregisters itself after `GAME_OVER`, and a test checks it with `Game.observerCount()`.

### 6.2 Additional points from our implementation

- **Open/Closed (advantage):** a new reaction to the game, for example sound or statistics, is a new observer class, with no change to `Game` or `GameController`.
- **Too many updates (disadvantage):** a simple "something changed" notification makes every observer redo all its work. *How we handled it:* typed events let `GamePanel` skip the per-step `PIECE_MOVED` events, and `BoardView` skips `DICE_ROLLED`.
- **Threading (disadvantage):** notifications come from the `game-flow` thread, not the Swing thread. *How we handled it:* the View observers pass their work to the Swing thread with `SwingUtilities.invokeLater`, and the observer list is a thread-safe `CopyOnWriteArrayList`.

---

### Lines for "What Changed in Iteration 2" (iteration2_report_Elephant)

> - **Observer pattern (Israa):** refactored the old single `GameListener` into a full Observer design. `Game` is the Subject (`addObserver` / `removeObserver` / `notifyObservers`) and sends typed `GameEvent`s (dice rolled, piece moved, message, turn changed, game over) to three Concrete Observers: `BoardView` (repaints the board), `GamePanel` (dice, player cards, message, move log) and the new `HistorySaver` (appends the finished game to the history CSV, then unregisters itself).
> - Saving the history moved out of `GameController` into the `GAME_OVER` observer. The side panel is no longer rebuilt on every animation step, the observer list is thread-safe, and the Model has no dependency on the View.
> - Added 5 automated Observer tests: **117 automated checks now pass (was 112)** (EngineTest 56 + SetupHistoryTest 61). Full Easy/Medium/Hard games through the real window (GuiPlayTest) also pass. `LudoElephant.jar` was rebuilt.
