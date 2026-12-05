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

- **Mystery crates** (from 40 m): a random effect, about 60% good (speed
  boost, double points, extra heart, free helmet) and 40% bad (reversed
  controls, bigger rocks, faster rocks).
- **Mountain Rage:** a meter fills as you climb. When it is full the mountain
  roars and throws rocks from every side, then rests and showers you with
  edelweiss.
- **Three hearts**, with a short invincibility flicker after each hit.
- **Dash** with Space for a burst of speed that rocks can't hit, on a cooldown.
- **CLUTCH bonus:** +50 points when a rock only just misses you.
- **No-hit streaks:** a banner every 30 seconds without a hit ("ON A ROLL",
  "UNTOUCHABLE", "LITERALLY GOATED").
- **Game-over quips** such as "SKILL ISSUE" or, on a new best, "YOU ATE. NO
  CRUMBS."
- **Scream:** press B and the goat screams. It does nothing. It's great.
- **Altitude zones:**

  | Altitude | Zone |
  | --- | --- |
  | 0 m | Pine Forest |
  | 150 m | Red Cliffs at sunset |
  | 350 m | Snowfields, with more ice |
  | 600 m | Starry Summit at night |

- **Eight goat skins**, each with its own unlock goal:

  | Skin | Look | How to unlock |
  | --- | --- | --- |
  | Classic | Cream coat | Free |
  | Red Scarf | Red scarf | Reach 100 m |
  | Drip | Pixel shades and a gold chain | Play 10 runs |
  | Shadow | Dark coat, glowing eye | Reach 250 m |
  | Cozy | Pink knit beanie, lavender coat | Collect 25 edelweiss in total |
  | Froggy | Frog hat with googly eyes | Dash 100 times in total |
  | Vaporwave | Pink and cyan coat, purple horns | Survive a Mountain Roar |
  | GOATED | Gold coat with sparkles | Reach 500 m |

  The home screen shows each locked skin's goal and a progress bar.
- **Home screen preview:** behind the menu the game's own cliff scrolls slowly,
  and rocks drop down both sides of it behind flashing warning signs, just
  like in a run.
- **Saved progress:** best score, best altitude, run count, lifetime totals
  (edelweiss, dashes, roars survived), chosen skin and volume settings are
  kept between launches.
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

You need a terminal open in the project folder. Each time you change the code,
compile again (step 2) before running (step 3).

### macOS (Terminal)

1. Go to the project folder (change the path to wherever you put it):

   ```sh
   cd ~/dev/Goatscape
   ```

2. Compile. This deletes the old build first, so renamed or removed classes
   don't linger:

   ```sh
   rm -rf out && javac -d out src/*.java
   ```

3. Run:

   ```sh
   java -Xdock:icon=src/assets/icon.png -Xdock:name=Goatscape -cp "out:src" App
   ```

   The `-Xdock` options show the Goatscape icon and name in the Dock straight
   away. Without them the game still runs, but the Java icon shows for a
   moment first.

### Windows (Command Prompt)

1. Go to the project folder (change the path to wherever you put it):

   ```bat
   cd %USERPROFILE%\dev\Goatscape
   ```

2. Compile, deleting the old build first:

   ```bat
   if exist out rmdir /s /q out
   javac -d out src\*.java
   ```

3. Run:

   ```bat
   java -cp "out;src" App
   ```

### Windows (PowerShell)

```powershell
cd $HOME\dev\Goatscape
if (Test-Path out) { Remove-Item -Recurse -Force out }
javac -d out src\*.java
java -cp "out;src" App
```

### VS Code (macOS or Windows)

Install the **Extension Pack for Java**, open the project folder, and run
`src/App.java` with the **Run** button.

### Notes

- The classpath separator is `:` on macOS and `;` on Windows.
- `src` is on the classpath so the game can find its images, fonts and audio
  in `src/assets`.
- If `javac` is not found, install a JDK (not just a JRE) and open a new
  terminal.

## Controls

| Key | Action |
| --- | --- |
| Arrow keys or W A S D | Move the goat |
| Space | Dash |
| B | Scream (home screen too) |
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
rm -rf out
javac -d out -cp lib/junit-platform-console-standalone-1.14.5.jar src/*.java test/*.java
java -Djava.awt.headless=true -jar lib/junit-platform-console-standalone-1.14.5.jar execute -cp out:src --scan-classpath
```

Windows (Command Prompt; in PowerShell, delete `out` as in the Run section):

```bat
if exist out rmdir /s /q out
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
| `UnlockGoalTest` | Each kind of skin goal, progress, descriptions, accessories |
| `FunFeaturesTest` | CLUTCH near misses, scream, no-hit streaks, quips, lifetime stats and skin unlocks |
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

UnlockGoal (interface)
├── FreeGoal
└── CountGoal (abstract)
    ├── AltitudeGoal
    ├── RunsGoal
    ├── EdelweissGoal
    ├── DashGoal
    └── RoarGoal

ScreenPanel (abstract, extends JPanel)
├── HelpPanel
└── SettingsPanel
```

### OOP principles

| Principle | Where |
| --- | --- |
| Encapsulation | Fields are private. For example, `Player` keeps its hearts, helmet and dash timers private, and only `takeHit()`, `giveHelmet()` and `startDash()` change them. |
| Abstraction | `GameObject`, `Hazard`, `Pickup` and `CountGoal` are abstract classes. `Collidable`, `SoundPlayer` and `UnlockGoal` are interfaces. |
| Inheritance | `Pebble` and `Boulder` extend `Rock`, which extends `Hazard`, which extends `GameObject`. |
| Polymorphism | `GamePanel` draws every object with one `draw()` call, and `CollisionManager` calls `onCollide()` without knowing what was hit. Each `Pickup` overrides `apply()`, each `Hazard` draws its own warning sign, and each `Skin` asks its `UnlockGoal` whether it is met without knowing what the goal counts. |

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
| `src/Player.java`, `src/Skin.java` | The goat, and its skins with their palettes, accessories and goals |
| `src/MenuHazards.java` | Rocks and warning signs falling behind the home screen |
| `src/UnlockGoal.java`, `src/FreeGoal.java`, `src/CountGoal.java`, `src/AltitudeGoal.java`, `src/RunsGoal.java`, `src/EdelweissGoal.java`, `src/DashGoal.java`, `src/RoarGoal.java` | Skin unlock goals |
| `src/MountainArt.java` | Pixel-art renderer for scenery, altitude zones and the goat |
| `src/MusicManager.java`, `src/Sfx.java` | Music, and sound effects generated in code |
| `src/Save.java` | Saved scores, unlocks and settings (Java Preferences) |
| `src/Fonts.java` | Loads the Jersey 10 pixel font |
| `src/assets/` | Icon, fonts and audio |
| `test/` | JUnit tests |
| `lib/` | JUnit 5 standalone runner |
