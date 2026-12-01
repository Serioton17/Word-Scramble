# Tangle — Complete Project Flowchart

This document visualizes the end-to-end architecture, gameplay loop, screen navigation, and multithreaded concurrency model of **Tangle – Timed Multithreaded Word Scramble Game**.

---

## 1. Application & Screen Navigation Flowchart

```mermaid
flowchart TD
    Start(["Launch Main.main"]) --> EDT["SwingUtilities.invokeLater"]
    EDT --> LoadData["FileManager loads settings.properties & scores.csv"]
    LoadData --> InitMVC["Create GameController & MainFrame"]
    InitMVC --> Home["Home Screen (HOME)"]

    Home -->|"Play Game"| StartGame["GameController.startGame()"]
    Home -->|"How to Play"| HowTo["How to Play Screen (HOW_TO_PLAY)"]
    Home -->|"High Scores"| LoadScores["FileManager.loadHighScores()"] --> HighScores["High Scores Table (HIGH_SCORES)"]
    Home -->|"Settings"| Settings["Settings Screen (SETTINGS)"]
    Home -->|"Exit / Close Window"| Shutdown["Save config + controller.shutdown() + Exit"]

    HowTo -->|"Play Game"| StartGame
    HowTo -->|"Main Menu"| Home
    HighScores -->|"Clear Scores"| ClearCSV["FileManager.clearHighScores()"] --> HighScores
    HighScores -->|"Main Menu"| Home
    Settings -->|"Save / Reset"| SaveProps["FileManager.saveConfig()"] --> Settings
    Settings -->|"Main Menu"| Home

    StartGame --> GameScreen["Game Screen (GAME / PLAYING)"]
    GameScreen -->|"Pause / Esc"| PauseScreen["Pause Screen (PAUSE / PAUSED)"]
    PauseScreen -->|"Resume / Esc"| GameScreen
    PauseScreen -->|"Restart"| StartGame
    PauseScreen -->|"Main Menu"| ReturnMenu["controller.returnToMenu()"] --> Home

    GameScreen -->|"All Rounds Finished"| SaveScore["FileManager.saveHighScore() (if auto-save)"] --> Results["Results Screen (RESULT / GAME_OVER)"]
    Results -->|"Play Again"| StartGame
    Results -->|"Main Menu"| ReturnMenu
```

---

## 2. Core Round Loop & Race-Condition Guard Flowchart

```mermaid
flowchart TD
    NextRound["startNextRoundInternal()"] --> CheckRounds{"currentRound >= totalRounds?"}
    CheckRounds -->|"Yes"| GameOver["finishGameInternal() -> GAME_OVER"]
    CheckRounds -->|"No"| DrawWord["WordService.selectRandomWord() (no repeats)"]

    DrawWord --> Scramble["ScrambleService.scramble() (Fisher-Yates)"]
    Scramble --> ResetRoundState["Increment roundSequence; roundFinished = false; reset hints"]
    ResetRoundState --> StartTimer["TimerService.start() (System.nanoTime deadline)"]
    StartTimer --> Playing["State = PLAYING"]

    Playing -->|"Enter / Submit"| Validate["AnswerValidationService.validateAnswer()"]
    Validate -->|"EMPTY or INCORRECT"| ShowFeedback["Show feedback banner; keep playing"] --> Playing
    Validate -->|"CORRECT"| AtomicWin1{"roundFinished.compareAndSet(false, true)?"}

    Playing -->|"Hint"| HintCheck{"More hints allowed?"}
    HintCheck -->|"Yes"| GrantHint["Reveal Category / First Letter / Random Letter (+penalty)"] --> Playing
    HintCheck -->|"No (capped)"| MaxHint["Show max hints notice"] --> Playing

    Playing -->|"Skip"| AtomicWin2{"roundFinished.compareAndSet(false, true)?"}
    Playing -->|"Pause"| FreezeTimer["TimerService.pause() -> PAUSED"]
    FreezeTimer -->|"Resume"| ResumeTimer["TimerService.resume() -> PLAYING"]

    TimerThread["tangle-timer-thread tick (every 50ms)"] --> CheckGen{"taskGeneration == generation?"}
    CheckGen -->|"No (stale)"| IgnoreTick["Ignore stale tick"]
    CheckGen -->|"Yes"| CalcRemaining["remaining = deadlineNanos - System.nanoTime()"]
    CalcRemaining -->|"> 0"| UpdateUI["SwingUtilities.invokeLater -> GamePanel.updateTimer()"]
    CalcRemaining -->|"== 0"| AtomicTimeout{"timeoutFired.compareAndSet(false, true)?"}
    AtomicTimeout -->|"Yes"| AtomicWin3{"roundFinished.compareAndSet(false, true)?"}

    AtomicWin1 -->|"Won"| AwardScore["Stop timer; ScoreService.recordCorrectAnswer()"] --> RoundDone
    AtomicWin2 -->|"Won"| RecordSkip["Stop timer; ScoreService.recordSkip()"] --> RoundDone
    AtomicWin3 -->|"Won"| RecordTimeout["ScoreService.recordTimeout()"] --> RoundDone

    AtomicWin1 -->|"Lost race"| IgnoreDup["Ignore duplicate action"]
    AtomicWin2 -->|"Lost race"| IgnoreDup
    AtomicWin3 -->|"Lost race"| IgnoreDup

    RoundDone["State = ROUND_COMPLETED; reveal original word"] --> DelayTask["transitionScheduler.schedule (1.4s)"]
    DelayTask --> CheckSeq{"roundSequence matches & state == ROUND_COMPLETED?"}
    CheckSeq -->|"Yes"| NextRound
    CheckSeq -->|"No (restarted / menu)"| IgnoreAdvance["Ignore cancelled transition"]
```

---

## 3. Thread Architecture Sequence

```mermaid
sequenceDiagram
    participant User as Player (GUI)
    participant EDT as Swing EDT (MainFrame / GamePanel)
    participant GC as GameController (synchronized)
    participant Timer as TimerService (tangle-timer-thread)
    participant Trans as transitionScheduler (tangle-transition-thread)

    User->>EDT: Clicks "Play Game"
    EDT->>GC: startGame()
    GC->>Timer: start(15s, TimerListener)
    GC-->>EDT: invokeLater(onRoundStarted)

    loop Every 50ms while PLAYING
        Timer->>Timer: remaining = deadlineNanos - nanoTime()
        Timer-->>EDT: invokeLater(onTimerTick)
    end

    par Player submits & Timer expires simultaneously
        User->>EDT: Presses Enter -> submitAnswer()
        EDT->>GC: submitAnswer() [acquires lock]
        GC->>GC: roundFinished.compareAndSet(false, true) -> TRUE
        GC->>Timer: stop()
        GC-->>EDT: invokeLater(onRoundCompleted SOLVED)
        GC->>Trans: schedule(advanceAfterRound, 1400ms)
    and Timer reaches 0
        Timer->>GC: handleTimeout(roundSequence) [waits for lock]
        GC->>GC: roundFinished == true -> ignored!
    end

    Trans->>GC: advanceAfterRound(roundSequence)
    GC->>Timer: start(15s) for next round
    GC-->>EDT: invokeLater(onRoundStarted)
```
