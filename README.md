# Tangle — Timed Multithreaded Word Scramble Game

> **GitHub Repository Description:**  
> *A beginner-friendly, offline Java Swing desktop word-scramble game featuring a Neo-Brutalist UI, Fisher-Yates scrambling, deadline-based multithreaded countdowns, race-condition-safe round transitions, hints, JUnit 5 tests, and local CSV score persistence.*

---

## Overview

**Tangle** is an interactive Java 17 desktop game built with **Java Swing**, **Maven**, **JUnit 5**, and Java's built-in **`java.util.concurrent`** utilities. Players unscramble randomized words across six categories before a drift-free countdown timer hits zero—earning speed bonuses, combo streaks, and local Top-10 leaderboard rankings completely offline.

---

## Features

- **7 Neo-Brutalist Swing Screens**: Home, Game, Pause, Results, How to Play, Settings, and High Scores—styled with warm cream canvas (`#FAF5EE`), bold `2px` `#1A1A1A` outlines, `4px` hard drop shadows, vibrant flat accents, and high-contrast dark typography.
- **Multithreaded Countdown Engine**: `ScheduledExecutorService` + `System.nanoTime()` deadline tracking prevents timer drift and supports accurate Pause/Resume without freezing the Swing UI.
- **Race-Condition-Safe Controller**: Guarded `synchronized` transitions, `roundSequence` generation tokens, and `AtomicBoolean` locks ensure Submit, Skip, Timeout, and Restart never score or advance the same round twice.
- **Smart Word Bank (108 Words)**: Covers **Technology**, **Programming**, **Science**, **Animals**, **Geography**, and **General Knowledge**, preventing duplicate words within a single game.
- **Unbiased Fisher-Yates Scrambling**: Guarantees scrambled letters differ from the original whenever possible while safely handling repeated letters and short/identical-character edge cases without infinite loops.
- **Incremental Capped Hint System**: Reveals Category, First Letter, and random hidden letters for a configurable penalty (`-25` pts) without spoiling the entire word.
- **Configurable Rules (`GameConfig`)**: Customize player name, category filter, difficulty (`Easy` default: 15s / 1×, `Medium`: 12s / 2×, `Hard`: 10s / 3×), rounds per game, combo bonuses, and auto-save.
- **Local Offline Persistence (`FileManager`)**: Stores Top-10 scores in `data/scores.csv` and preferences in `data/settings.properties`, gracefully recovering from missing or corrupted files.

---

## Screenshots & UI Reference

- Design direction reference: [UI.jpg](UI.jpg) (Neo-Brutalism palette & hard-shadow component kit)
- Complete application & concurrency flowcharts: [docs/flowchart.md](docs/flowchart.md)

*(Tip: Once you run the app on Windows, you can capture screenshots of the Home, Game, Pause, and Results screens and place them in `docs/screenshots/`.)*

---

## Architecture Overview

Tangle follows a clean **Layered MVC Architecture**:

| Package | Responsibility |
| :--- | :--- |
| `com.wordscramble.game.model` | Pure domain models (`Word`, `WordCategory`, `Difficulty`, `GameConfig`, `GameState`, `GameStats`, `Player`, `HighScoreEntry`) |
| `com.wordscramble.game.service` | Core logic (`WordProvider`, `WordService`, `ScrambleService`, `AnswerValidationService`, `ScoreService`, `TimerService`) |
| `com.wordscramble.game.controller` | `GameController` state machine, round sequence guards, hint progression, and observer dispatch |
| `com.wordscramble.game.persistence` | `FileManager` for offline CSV high scores and `.properties` settings |
| `com.wordscramble.game.ui` | Custom Neo-Brutalist Swing UI (`NeoBrutalStyle`, `MainFrame`, and 7 screen panels) |
| `com.wordscramble.game.util` | `Constants` for design tokens, dimensions, and default rules |

---

## Thread Architecture

1. **Main Thread**: Starts the JVM and invokes `SwingUtilities.invokeLater(Main::createAndShowApplication)`.
2. **Swing Event Dispatch Thread (EDT)**: Owns all Swing rendering and user input events (`Enter`, `Esc`, button clicks). Background threads never touch Swing components directly.
3. **Timer Thread (`tangle-timer-thread`)**: A daemon `ScheduledExecutorService` ticks every `50 ms` and computes remaining time from `deadlineNanos - System.nanoTime()`. Pause captures exact remaining nanoseconds; Resume creates a fresh deadline.
4. **Transition Thread (`tangle-transition-thread`)**: Schedules the brief `1.4 s` post-round feedback pause before advancing to the next round, guarded by `roundSequence` so restarts cancel pending advances cleanly.
5. **UI Marshaling**: `GameController` dispatches all `GameEventListener` notifications through `SwingUtilities::invokeLater`.

---

## Game Rules & Scoring

1. Each default game runs **10 rounds** in **Easy Mode** (**15 seconds** per round).
2. Type the unscrambled word and press **Enter** or click **Submit Answer**.
3. Scoring formula:
   $$\text{Base Round Points} = (\text{Base Points} + \text{Remaining Seconds} \times 5) \times \text{Difficulty Multiplier}$$
   $$\text{Final Round Points} = \max(0, \text{Base Round Points} - \text{Hint Penalty} + \text{Combo Bonus})$$
   - Default Base Points: `100`
   - Time Bonus: `5` points per remaining second
   - Easy Multiplier: `1` (`Medium`: `2`, `Hard`: `3`)
   - Hint Penalty: `25` points per hint used in that round
   - Combo Bonus: `+20` points for 2+ consecutive correct answers
   - Wrong Answer / Timeout / Skip: `0` points (and resets streak)

---

## Prerequisites & Installation (Windows)

- **Java Development Kit (JDK) 17 or newer**
- **Apache Maven 3.8+** (or IntelliJ IDEA, which includes built-in Maven support)
- **Git** (optional, for version control)

Install JDK 17 and Maven via `winget` in PowerShell:
```powershell
winget install EclipseAdoptium.Temurin.17.JDK
winget install Apache.Maven
```
Restart PowerShell and verify:
```powershell
java -version
javac -version
mvn -version
```

---

## How to Compile, Run, Test & Package

### Using Maven
```powershell
# Compile main sources
mvn compile

# Run all JUnit 5 unit & concurrency tests
mvn test

# Run the desktop application
mvn exec:java

# Package compiled JAR into target/
mvn package
```

### Running the Packaged JAR
```powershell
java -jar target/tangle-word-scramble-1.0.0-SNAPSHOT.jar
```

### Building a Standalone Windows App / Installer (`jpackage`)
Once packaged with Maven, JDK 17+'s built-in `jpackage` tool can bundle a self-contained `.exe` / `.msi` installer (no external dependencies required):
```powershell
jpackage --input target --name Tangle --main-jar tangle-word-scramble-1.0.0-SNAPSHOT.jar --main-class com.wordscramble.game.Main --type app-image --dest dist
```

### Running in IntelliJ IDEA
1. Open the project folder (`pom.xml` -> **Open as Project**).
2. Ensure **Project SDK** is set to **Java 17+**.
3. Right-click `src/main/java/com/wordscramble/game/Main.java` -> **Run 'Main.main()'**.
4. Right-click `src/test/java` -> **Run 'All Tests'**.

---

## Project Folder Structure

```text
Word Scramble/
├── pom.xml
├── .gitignore
├── README.md
├── UI.jpg
├── docs/
│   └── flowchart.md
└── src/
    ├── main/java/com/wordscramble/game/
    │   ├── Main.java
    │   ├── controller/GameController.java
    │   ├── model/
    │   │   ├── Difficulty.java
    │   │   ├── GameConfig.java
    │   │   ├── GameState.java
    │   │   ├── GameStats.java
    │   │   ├── HighScoreEntry.java
    │   │   ├── Player.java
    │   │   ├── Word.java
    │   │   └── WordCategory.java
    │   ├── persistence/FileManager.java
    │   ├── service/
    │   │   ├── AnswerValidationService.java
    │   │   ├── ScrambleService.java
    │   │   ├── ScoreService.java
    │   │   ├── TimerService.java
    │   │   ├── WordProvider.java
    │   │   └── WordService.java
    │   ├── ui/
    │   │   ├── GamePanel.java
    │   │   ├── HighScorePanel.java
    │   │   ├── HomePanel.java
    │   │   ├── HowToPlayPanel.java
    │   │   ├── MainFrame.java
    │   │   ├── NeoBrutalStyle.java
    │   │   ├── PausePanel.java
    │   │   ├── ResultPanel.java
    │   │   └── SettingsPanel.java
    │   └── util/Constants.java
    └── test/java/com/wordscramble/game/
        ├── FileManagerTest.java
        ├── GameControllerTest.java
        ├── ScoreServiceTest.java
        ├── ScrambleServiceTest.java
        ├── SwingEdtIntegrationTest.java
        ├── TimerServiceTest.java
        └── WordServiceTest.java
```

---

## Suggested Git Commit History (Milestones 1–13)

```text
1. chore: initialize Maven project structure, Constants, and Main entry point
2. feat(model,word): add core domain models, WordProvider interface, WordService, and tests
3. feat(scramble): implement Fisher-Yates ScrambleService, AnswerValidationService, and edge-case tests
4. feat(score): implement thread-safe ScoreService with formula, combos, hints, and duplicate-lock tests
5. feat(timer): implement deadline-based ScheduledExecutorService TimerService and concurrency tests
6. feat(controller): implement GameController state machine, capped hints, and integration tests
7. feat(ui): build Neo-Brutalist Swing component kit and all 7 application screens
8. feat(integration): wire MainFrame to GameController via EDT dispatcher and verify Swing EDT tests
9. fix(lifecycle): refine Pause/Resume timer sync, Esc shortcut, and mid-transition Restart safety
10. feat(persistence): implement FileManager CSV high scores and settings persistence with recovery tests
11. style(ui): add feedback pulse animation, tooltips, and polish visual hierarchy
12. test: expand concurrency race-condition tests and full EDT UI smoke verification
13. docs: add README, packaging guide, and complete Mermaid project flowcharts
```

---

## Future Enhancements

- Load custom external word packs from JSON or CSV files via new `WordProvider` implementations.
- Sound effects toggle (keystroke, success chime, countdown tick, timeout buzzer).
- Daily Challenge mode with deterministic seeded word sequences.
- Multiplayer pass-and-play or LAN versus mode.
