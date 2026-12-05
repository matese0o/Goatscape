# Goatscape

*Climb. Dash. Don't look down.*

<img src="src/assets/icon.png" alt="Goatscape icon" width="128" align="right">

A pixel-art Java Swing arcade game. Guide a sure-footed mountain goat up a
cliff and dodge everything the mountain throws down at you.

Made by **Peakfall Arcade**.

## Features

- **Hazards:** pebbles, rocks, huge boulders that bounce off the cliff edges,
  avalanches with one safe gap, and slippery ice patches. Rocks get faster and
  more frequent as you climb.
- **Warnings:** a flashing hazard sign at the top marks where each rock will
  drop. Avalanches flash red, with the safe gap in green.
- **Pickups:**

  | Pickup | Effect |
  | --- | --- |
  | Edelweiss | +250 points |
  | Helmet | Blocks one hit |
  | Hourglass | 5 seconds of slow motion |

- **Three hearts**, with a short invincibility flicker after each hit.
- **Dash** with Space for a burst of speed that rocks can't hit, on a cooldown.
- **Altitude zones:**

  | Altitude | Zone |
  | --- | --- |
  | 0 m | Pine Forest |
  | 150 m | Red Cliffs at sunset |
  | 350 m | Snowfields, with more ice |
  | 600 m | Starry Summit at night |

- **Goat skins** unlocked by best altitude: Classic, Red Scarf (100 m),
  Shadow (250 m) and Golden (500 m).
- **Saved progress:** best score, best altitude, run count, chosen skin and
  volume settings are kept between launches.
- **Juice:** retro sound effects generated in code (rumbles, hoof clatter, a
  goat bleat), screen shake, dust and snow particles, and a 3-2-1 countdown.
- **Briefing card:** after PLAY, a quick how-to-play card appears. The
  countdown starts when you press START CLIMB or Enter.
- **Screens:**
  - Home, with stats and a skin picker
  - How to Play
  - Settings, with music and sound volume and a progress reset
- **Fits any window:** opens full-window, the cliff stretches to fit, and wider
  cliffs get proportionally more rocks.

## Requirements

- Java JDK 14 or newer. Check with `java -version` and `javac -version`.
  If you don't have it, install a JDK such as [Eclipse Temurin](https://adoptium.net).

## Run

### VS Code (macOS or Windows)

Install the **Extension Pack for Java**, open the project folder, and run
`src/App.java` with the **Run** button.

### macOS (Terminal)

```sh
cd path/to/Goatscape
javac -d out src/*.java
java -Xdock:icon=src/assets/icon.png -Xdock:name=Goatscape -cp "out:src" App
```

The `-Xdock` options show the Goatscape icon and name in the Dock as soon as
the game starts. Without them, the game still runs, but the Java icon shows
for a moment before the Goatscape icon replaces it.

### Windows (Command Prompt or PowerShell)

```bat
cd path\to\Goatscape
javac -d out src\*.java
java -cp "out;src" App
```

The classpath separator is `:` on macOS and `;` on Windows. `src` is on the
classpath so the game can find its images, fonts and audio in `src/assets`.

You only need to run `javac` again after changing the code.

## Controls

| Key | Action |
| --- | --- |
| Arrow keys or W A S D | Move the goat |
| Space | Dash |
| Esc or P | Pause or resume |
| Enter | Play (home screen) or play again (game over) |
| A / D or arrow keys (home screen) | Change goat skin |
| Esc (Settings, How to Play) | Back to the home screen |
| Green window button or Ctrl+Cmd+F (macOS) | Toggle full screen |
| Maximize button (Windows) | Fill the screen |

## Tests

The JUnit 5 runner is included in `lib/`, so there is nothing to install. The
tests run without opening a window and use their own save store, so they never
touch your real scores.

macOS:

```sh
javac -d out -cp lib/junit-platform-console-standalone-1.14.5.jar src/*.java test/*.java
java -Djava.awt.headless=true -jar lib/junit-platform-console-standalone-1.14.5.jar execute -cp out:src --scan-classpath
```

Windows:

```bat
javac -d out -cp lib\junit-platform-console-standalone-1.14.5.jar src\*.java test\*.java
java -Djava.awt.headless=true -jar lib\junit-platform-console-standalone-1.14.5.jar execute -cp "out;src" --scan-classpath
```

In VS Code, the tests also show up in the **Testing** panel.

| Test class | What it checks |
| --- | --- |
| `PlayerTest` | Hearts, helmet, invincibility, walking, ice sliding, dash and cooldown |
| `GameStateTest` | Which state changes are allowed |
| `GameSessionTest` | Whole runs: countdown, pause, scoring, collisions, pickups, game over and saving, plus a 20,000-frame random run |
| `HazardSpawnerTest` | The hazard factory: rock kinds by altitude, speeds, positions, avalanche gaps |
| `MysteryCrateTest` | Crate effects and their timers |
| `SaveTest` | Best scores, volume limits, progress reset and skin unlocks |

## Design

The code follows Model-View-Controller:

- **Model:** `GameSession` holds one run: the goat, everything on the cliff,
  the score and the `GameState`. It has no Swing code.
- **View:** each `GameObject` draws itself, and `HudRenderer` draws the HUD
  and overlays.
- **Controller:** `GamePanel` runs the 60 fps timer, turns keys into input and
  shows the right buttons for the state.

### Class hierarchy

```
GameObject (abstract)
├── Player
├── IcePatch
├── Particle
├── Hazard (abstract, implements Collidable)
│   ├── Rock
│   │   ├── Pebble
│   │   └── Boulder
│   └── Avalanche
└── Pickup (abstract, implements Collidable)
    ├── Edelweiss
    ├── Helmet
    ├── Hourglass
    └── MysteryCrate

ScreenPanel (abstract, extends JPanel)
├── HelpPanel
└── SettingsPanel
```

### OOP principles

| Principle | Where |
| --- | --- |
| Encapsulation | Fields are private. For example, `Player` keeps its hearts, helmet and dash timers private, and only `takeHit()`, `giveHelmet()` and `startDash()` change them. |
| Abstraction | `GameObject`, `Hazard` and `Pickup` are abstract classes. `Collidable` and `SoundPlayer` are interfaces. |
| Inheritance | `Pebble` and `Boulder` extend `Rock`, which extends `Hazard`, which extends `GameObject`. |
| Polymorphism | `GamePanel` draws every object with one `draw()` call, and `CollisionManager` calls `onCollide()` without knowing what was hit. Each `Pickup` overrides `apply()`, and each `Hazard` draws its own warning sign. |

### Design patterns

| Pattern | Where |
| --- | --- |
| Factory | `HazardSpawner.createRock()` returns a `Pebble`, `Rock` or `Boulder` for the altitude. `createPickup()` does the same for pickups. |
| Singleton | `Save.get()` and `MusicManager.getInstance()` |
| State | `GameState` lists the states and which changes between them are allowed. `GameSession` refuses any other change. |
| Template method | `Pickup.onCollide()` plays the shared chime and sparkle, then calls each subclass's `apply()`. |
| Strategy (dependency injection) | `GameSession` gets a `SoundPlayer` and a `Random` passed in: the real ones in the game, and a silent player and a seeded `Random` in tests. |

## Project layout

| Path | Contents |
| --- | --- |
| `src/App.java` | Entry point |
| `src/GameFrame.java` | Window setup, full-window mode, app icon and screen switching |
| `src/MenuPanel.java` | Home screen: stats, skin picker and main buttons |
| `src/HelpPanel.java`, `src/SettingsPanel.java` | How to Play and Settings screens |
| `src/ScreenPanel.java` | Shared base for the menu screens |
| `src/PixelButton.java` | Pixel-art 3D buttons with icons |
| `src/GamePanel.java` | Game screen controller: timer, keys, buttons and drawing |
| `src/GameSession.java`, `src/GameState.java` | One run's rules and state (the model) |
| `src/HazardSpawner.java`, `src/CollisionManager.java` | Hazard and pickup factory, collision checks |
| `src/HudRenderer.java` | HUD, banners, briefing card and overlays |
| `src/GameObject.java`, `src/Collidable.java`, `src/SoundPlayer.java` | Base class and interfaces |
| `src/Hazard.java`, `src/Rock.java`, `src/Pebble.java`, `src/Boulder.java`, `src/Avalanche.java`, `src/Warning.java` | Hazards and their warnings |
| `src/Pickup.java`, `src/Edelweiss.java`, `src/Helmet.java`, `src/Hourglass.java`, `src/MysteryCrate.java`, `src/CrateEffect.java` | Pickups and crate effects |
| `src/IcePatch.java`, `src/Particle.java` | Ice and visual effects |
| `src/Player.java`, `src/Skin.java` | The goat and its skins |
| `src/MountainArt.java` | Pixel-art renderer for scenery, altitude zones and the goat |
| `src/MusicManager.java`, `src/Sfx.java` | Music, and sound effects generated in code |
| `src/Save.java` | Saved scores, unlocks and settings (Java Preferences) |
| `src/Fonts.java` | Loads the Jersey 10 pixel font |
| `src/assets/` | Icon, fonts and audio |
| `test/` | JUnit tests |
| `lib/` | JUnit 5 standalone runner |
