# Goatscape

*Climb. Dash. Don't look down.*

<img src="src/assets/icon.png" alt="Goatscape icon" width="128" align="right">

A pixel-art Java Swing arcade game. Guide a sure-footed mountain goat up a
cliff and dodge everything the mountain throws down at you.

Made by **Peakfall Arcade**.

## ▶ [Play Goatscape in your browser: goatscape.dcism.org](https://goatscape.dcism.org)

No download needed. Use a computer with a keyboard.

## Project timeline

| Date | What |
| --- | --- |
| 5 Dec 2026 | **Code freeze.** The game code was finished in commit `74f32c1` and the system documentation in `1f3402a`. This is the version submitted for the OOP final project (due 7 Dec 2026). |
| After 5 Dec 2026 | **Deployment and updates only:** promo posters and stickers, the website, and the online high-score board. These were not part of the graded submission. |

To see the submitted version, run `git checkout 1f3402a`; `git checkout main` returns to the latest.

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
- **Arcade high scores:** when a run makes the top 10, type three initials
  at game over, arcade style, and the run goes on the online high scores (see
  [Website and online high scores](#website-and-online-high-scores)). Only
  runs with initials are listed: a first-time player starts with three blanks
  and must choose all three letters to save; Esc skips. No accounts or logins.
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
  - High Scores: one list, the top 10 from the online board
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
| Letters, or Up / Down and Left / Right | Enter initials for a high score; Enter saves (once all three letters are chosen), Esc skips |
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
| `HighScoreTest` | Initials entry (blank until chosen), the top-10 rule, and the online board's JSON (no network needed) |

## Website and online high scores

Goatscape is played in the browser at **https://goatscape.dcism.org**, on
the DCISM server. Opening the address starts the game: the page runs the real
Java game with [CheerpJ](https://cheerpj.com), a Java runtime for the browser
(free for educational and non-commercial use). Nothing to download or install.
The game fills the browser window and adapts to its size, as the desktop game
adapts to its window.

```
Browser:  goatscape.dcism.org  ->  CheerpJ runs /Goatscape.jar (Java 17)
             |  HTTPS, same site: GET and POST /api/scores.php
             v
DCISM:    goatscape.dcism.org   server/public/: index.html, Goatscape.jar, audio/, api/scores.php (PHP)
             |
             v
          DCISM database        PostgreSQL or MySQL/MariaDB: table "scores"
```

Differences in the browser (`App.isWeb()`, set by the web page):

- No title bar and no EXIT button: the page is the window.
- **Sound:** CheerpJ has no Java sound devices, so `MusicManager` sends music
  and effects to `WebAudio`, whose methods are implemented in JavaScript on the
  web page and use the browser's own audio. The page plays
  `server/public/audio/`: the music as AAC (about 2 MB a track instead of
  20 MB) and each synthesised effect as a small WAV. After changing any
  sound, run `sh server/make-web-audio.sh` on a Mac and commit the results.
  Browsers start sound only after the first click or key press.
- **Drawing speed:** in CheerpJ a see-through layer over the whole screen
  costs about 9 ms a frame. So the colour washes (slow motion, rage, roar,
  reversed controls) are blended into the small background image before it is
  scaled up, and the briefing, pause and game-over screens are drawn once and
  reused while nothing on them moves. The washes then tint the mountain but
  not the goat and the hazards.
- **Screen fades:** the desktop game fades from one screen to the next
  itself. In the browser that would be slow, so the game calls `WebScreen`,
  and the web page copies the screen being left onto a layer above the game
  and fades it with the browser's own animation.
- **Short windows:** a browser window can be shorter than the desktop
  minimum (760 px). The menu then moves its key-hint panel into the
  bottom-left corner so it stays in view.
- **New zones (both versions):** each zone's distant scenery is built in the
  background, and the next zone's cliff rows are drawn a few a frame ahead,
  so reaching a new zone doesn't stall a frame.
- **Game speed (both versions):** the game moves in fixed 16 ms steps and
  catches up (up to 4 steps a frame) when a frame comes late, so a slow
  computer or browser shows fewer frames but runs at the same speed.

Until the website address is set, or when a computer is offline, the game
keeps scores on that computer only.

| File | What it is |
| --- | --- |
| `server/public/index.html` | The website, which is the game: loads CheerpJ, runs `Goatscape.jar`, and plays its sounds |
| `server/public/play/index.html` | Sends the old `/play/` address to the home page |
| `server/public/audio/` | The browser version's music (AAC) and sound effects (WAV) |
| `server/make-web-audio.sh`, `server/tools/ExportSfx.java` | Make `server/public/audio/` from the game's sounds |
| `server/tools/MakePreview.java` | Draws `server/public/assets/preview.png`, the link-preview picture (also the dcism.org showcase thumbnail), and with the extra argument `loading` the loading-screen picture `loading.png`, with the game's own art. Run: `javac -d build/tools -sourcepath src server/tools/MakePreview.java && java -cp build/tools:src MakePreview server/public/assets/preview.png` |
| `server/public/api/scores.php` | The API: reads the top scores and adds new ones, with checks and a rate limit |
| `server/schema-postgres.sql`, `server/schema-mysql.sql` | Creates the `scores` table |
| `server/goatscape.env.example` | Template for the database settings file |
| `server/deploy.sh` | Pulls the repo on the server and copies the website, including `Goatscape.jar`, into the subdomain folder |
| `build-jar.sh` | Builds `server/public/Goatscape.jar`, the game the website runs |

### 1. Database (DCISM Admin > Databases)

1. Create a **PostgreSQL** database (or MySQL/MariaDB). Use **Generate** for
   the password and keep it somewhere safe: it is shown only once.
2. Open it in pgAdmin (or phpMyAdmin) from the database's window, and run
   `server/schema-postgres.sql` (or `server/schema-mysql.sql`).

### 2. Subdomain (DCISM Admin > Subdomains)

Create a subdomain, for example `goatscape`, with the **PHP** hosting
environment. Its folder on the server is `~/goatscape.dcism.org`.

### 3. First deploy (DCISM Admin > SSH)

Clone the repository **next to** the subdomain folder, not into it. That way
only the website is served, never the source code or the `.git` folder.

```sh
gh auth login                          # once; see the DCISM "Using Git" guide
git clone https://github.com/matese0o/Goatscape.git ~/goatscape-repo

cp ~/goatscape-repo/server/goatscape.env.example ~/.goatscape.env
nano ~/.goatscape.env                  # fill in DB_DRIVER, DB_NAME, DB_USER, DB_PASS, IP_SALT
chmod 600 ~/.goatscape.env

sh ~/goatscape-repo/server/deploy.sh goatscape
```

The database password lives only in `~/.goatscape.env`, outside the website
folder and outside git. Then open:

- `https://goatscape.dcism.org`: the website. The table says "NO SCORES YET".
- `https://goatscape.dcism.org/api/scores.php`: should show `[]`.

If the page says the scores are resting, open the API address: `not
configured` means the `.env` file wasn't found, and `database unavailable`
means a value in it is wrong. DCISM notes it can take up to 24 hours for a
new project to appear on its project wall.

### 4. The game file

The website runs `server/public/Goatscape.jar`. The DCISM server has no Java
compiler, so build it on your computer and commit it with the website:

```sh
sh build-jar.sh
```

It leaves the music WAVs out (the page plays its own AAC copies), so the jar
is about 2 MB. `src/assets/leaderboard.properties` already points the game at
`https://goatscape.dcism.org`.

### Updating later

After changing the game, run `sh build-jar.sh` (and `sh server/make-web-audio.sh`
if you changed a sound), commit and push. Then on the server:

```sh
sh ~/goatscape-repo/server/deploy.sh goatscape
```

It copies new and changed website files, including the jar. Delete any removed
file from `~/goatscape.dcism.org` by hand. Players get the new version the next
time they open the page.

### Looking after the scores

- To remove a fake or rude score, delete its row in pgAdmin or phpMyAdmin.
- The API accepts only three capital letters, a known skin, and scores that
  are possible for the altitude (at least 10 points per metre). Each computer
  can post at most 20 scores every 10 minutes. IP addresses are stored only
  as a salted hash.
- No accounts or logins: a name is just three letters, arcade style.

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
├── LeaderboardPanel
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
| Singleton | `Save.get()`, `Leaderboard.get()` and `MusicManager.getInstance()` |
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
| `src/Save.java` | Saved scores, this computer's high-score table, unlocks and settings (Java Preferences) |
| `src/ScoreEntry.java`, `src/InitialsEntry.java` | A high-score row, and the arcade initials entry |
| `src/Leaderboard.java`, `src/LeaderboardPanel.java` | The online board client and the High Scores screen |
| `src/WebAudio.java` | Sound in the browser version, played by the web page |
| `src/WebScreen.java` | Screen fades in the browser version, done by the web page |
| `src/assets/leaderboard.properties` | The website address for the online board (blank = offline) |
| `server/` | The website, the high-score API and the database setup (see [Website and online high scores](#website-and-online-high-scores)) |
| `build-jar.sh` | Builds the game for the website (`server/public/Goatscape.jar`) |
| `src/Fonts.java` | Loads the Jersey 10 pixel font |
| `src/assets/` | Icon, fonts and audio |
| `test/` | JUnit tests |
| `lib/` | JUnit 5 standalone runner |
