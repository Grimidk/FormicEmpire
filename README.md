GAME DESCRIPTION:

Formic Empire is an open-source ant management and simulation game completely made in Java by a single developer. This game is equal parts grand strategy, colony management, and incremental. Grow your ant dynasty from a few ants to millions and then billions by conquering more territory and assimilating new abilities that allow you to expand further. Think of it as an unholy cross between Rimworld, Stellaris, and Spore.

All the assets from writing, images, animations, music, sounds effects, UI elements, promotional material, localization (unless stated otherwise in a language I don't speak) and even the font were made by me, and so I give it freely to whoever wants to use it. Including a package of core reusable classes with code-gen tools so it's easier to make more games in the future; read the license for details, but in general just don't sell my stuff without permission. Tools used include: Aseprite to make pixelart, Antigravity to code, LMMS to make audio, GitHub to host the project, and Java as the sole programming language with the relevant development tools. Very little agentic LLM coding assistance was used to streamline testing, find obscure bugs and quickly refactor as big features are implemented rapidly but all ideas, design patterns, logic, workflows and implementation are mine. No vibe-coding or blind programming was done, LLM tools where used as such and not as a crutch.

Formic Empire will eventually release on Steam for a few dollars at most; I'm aiming for Q4 of 2026, while the itch.io version will always stay at a donation-based price. Please be on the lookout for a demo version and wishlist on Steam soon. After the 1.0 release, there will be regular but not common major updates for as long as I have ideas; these may include community ideas or even forks. The project does not have a budget other than my own time and money spent on my vices, so all donations and Steam income will go to pay the fees and fuel the further development of Formic Empire and other projects.

Please enjoy Formic Empire, and send feedback to: thegrimidk@gmail.com or leave a comment here. I'll answer every single inquiry I get, but please do be kind since this is my very first game.

Check the roadmap to see planned features, known bugs, and credits for acknowledgments. If you want to help out, let me know, and I'll add you to the credits.

Note that there is a version for each operating system. If you want to, you can add the App to your application folder or manage it through Steam; future updates will not overwrite your save files.

DEVELOPMENT INSTRUCTIONS:

This are instructions to modify or test the game, if you are instered in just playing please go to: https://grimidk.itch.io/formic-empire 

Use 'production' branch for a stable version and 'development' branch for unstable beta features.

Requirements:
    Java 17+ JDK (no extra tools or runtime downloads needed for local dev or host packaging)
    Electricity (optional)

Running the game from source:

    ./scripts/run.sh        (macOS / Linux / Git Bash; optional: --clean, --test)
    scripts\run.bat         (Windows Command Prompt; optional: --clean, --test)

Uses your system JDK 17+ and saves in `./saves/` (dev / project checkout).

Generating a release bundle (bash):

    ./scripts/package.sh          (portable JAR zip + native bundle for this machine using only JDK 17+)
    ./scripts/package.sh --all    (strict cross-platform release set — requires jre/, jre-linux/, Docker)

`scripts/package.sh` builds the shaded JAR and packages available platform bundles into **`outputs/`** without requiring extra downloads on a fresh checkout. When optional bundled runtimes (`jre/`, `jre-linux/`) and Docker Desktop are present, **`--all`** produces and verifies **all four** release artifacts on macOS (or JAR + Linux zip on Linux; macOS `.app` still needs a Mac).

| Path | Contents |
|------|----------|
| `outputs/FormicEmpire.jar.zip` | JAR + `FormicEmpire.sh` — **JAR download** (needs Java 17+ installed) |
| `outputs/FormicEmpire.windows.zip` | `FormicEmpire.exe` (game embedded) + `jre/` — **Windows download** |
| `outputs/FormicEmpire.linux.zip` | jpackage app-image (`FormicEmpire/bin/FormicEmpire` + embedded runtime) — **Linux download** |
| `outputs/FormicEmpire.app` | macOS app bundle (built on macOS via `jpackage`) |

**Packaged saves/settings** are stored outside the app so replacing the `.app` / zip does not wipe progress:

| Platform | Path |
|----------|------|
| macOS | `~/Library/Application Support/GrimIDK/FormicEmpire/saves/` |
| Windows | `%APPDATA%\GrimIDK\FormicEmpire\saves\` |
| Linux | `~/.local/share/GrimIDK/FormicEmpire/saves/` |

On first launch after an upgrade, any older `saves/` files still found next to the previous install are copied into that folder **only when the destination file is missing** (existing App Support files are never overwritten).

### Bundled runtimes (not committed to git)

| Folder | Platform | Required? |
|--------|----------|-----------|
| `jre/` | **Windows x64** Temurin 17 JRE | Yes on macOS, for Windows zip |
| `jre-linux/` or `jdk-*-jre/` | **Linux x64** Temurin 17 JRE | Yes on macOS (Docker pack) and on Linux |
| System JDK 17 | **macOS** dev + `.app` build via `jpackage` | Yes on Mac (already installed) |
| System JDK 17 | **Linux** native `.linux.zip` via `jpackage` | Yes on Linux (or use Docker from macOS instead) |
| Docker Desktop | **macOS** cross-build of `.linux.zip` (`linux/amd64`) | Yes on Mac for the Linux zip |
| `jre-mac/` | Optional custom macOS runtime for `.app` | No — only if you want a specific embedded JRE |

**Windows JRE setup (once):**

1. Download [Temurin 17 JRE — Windows x64](https://adoptium.net/temurin/releases/?version=17&os=windows&arch=x64&package=jre)
2. Extract into the project root as **`jre/`** (must contain `jre/bin/java.exe`)
3. Run `./scripts/package.sh` (validates `jre/` automatically)

**Linux JRE setup (once):**

1. Download [Temurin 17 JRE — Linux x64](https://adoptium.net/temurin/releases/?version=17&os=linux&arch=x64&package=jre)
2. Extract into the project root as **`jre-linux/`** (or leave as `jdk-*-jre/` — `setup_jre_linux.sh` detects both)
3. On **macOS**: install/start [Docker Desktop](https://www.docker.com/products/docker-desktop/), then run `./scripts/package.sh` (builds `.linux.zip` in a `linux/amd64` container via `jpackage`)
4. On **Linux**: run `./scripts/package.sh` natively (requires `jpackage` from JDK 17+; Docker not needed)

**macOS:** No separate macOS JRE download is required. `./scripts/run.sh` and the `.app` use your installed JDK 17. `jpackage` embeds a runtime when building `outputs/FormicEmpire.app`. For a full release set (JAR + Windows + Linux + `.app`), also set up `jre/`, `jre-linux/`, and Docker Desktop as above.

**App icons:** `src/main/resources/meta/icon.ico` (Windows) and `icon.icns` (macOS) are committed assets. To refresh `icon.icns` after editing PNGs in `icon.iconset/` on macOS:

    iconutil -c icns src/main/resources/meta/icon.iconset -o src/main/resources/meta/icon.icns

Run on macOS: `open outputs/FormicEmpire.app`  
Run on Linux: ship `outputs/FormicEmpire.linux.zip` (unzip, then run `FormicEmpire/bin/FormicEmpire`).  
Run on Windows: ship `outputs/FormicEmpire.windows.zip` (unzip, then run `FormicEmpire.exe`).  
Run anywhere with Java 17+: unzip `outputs/FormicEmpire.jar.zip` and run `./FormicEmpire.sh`

In order to add new ant assets you need to use these colors in order to properly map the species: 
    	head FF0000, torso 00FF00, abdomen 0000FF, wingPrimary FFFF00, wingSecondary 00FFFF, 
        drone FF00FF, droneWingPrimary FF8000, droneWingSecondary 8000FF, honeypot FF0080;
		borders (and appendages) 000000

In case of wanting to edit or add new languages, please look into the translation_sheet.csv, there you can look for the string or add a new column (you still need to declare it in the codegen tool and for the settings).

You can add new .mp3 to the audio/music/base in order to add them to the random track selection, the compile will add them as unknown artists, you will have to add that manually in the MusicTracks.java repository