#!/bin/bash
set -e

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

STRICT_ALL=0
for arg in "$@"; do
    case "$arg" in
        --all|--strict)
            STRICT_ALL=1
            ;;
        -h|--help)
            echo "Usage: ./scripts/package.sh [--all]"
            echo "  (default)  Build portable JAR + native bundle for this machine using only JDK 17+"
            echo "  --all      Require and package all cross-platform release bundles (needs jre/, jre-linux/, Docker)"
            exit 0
            ;;
        *)
            echo "Unknown option: $arg (use --help for usage)"
            exit 1
            ;;
    esac
done

HOST_OS="$(uname -s)"
IS_WINDOWS=0
case "$HOST_OS" in
    CYGWIN*|MINGW*|MSYS*)
        IS_WINDOWS=1
        MVN_EXEC="./mvnw.cmd"
        ;;
    *)
        MVN_EXEC="./mvnw"
        ;;
esac

if [ -f "$MVN_EXEC" ]; then
    chmod +x "$MVN_EXEC" 2>/dev/null || true
else
    echo "Error: Could not find Maven Wrapper ($MVN_EXEC)"
    exit 1
fi

resolve_jdk_tool() {
    local tool="$1"
    if [ -n "$JAVA_HOME" ]; then
        if [ -x "$JAVA_HOME/bin/$tool.exe" ]; then
            echo "$JAVA_HOME/bin/$tool.exe"
            return 0
        elif [ -x "$JAVA_HOME/bin/$tool" ]; then
            echo "$JAVA_HOME/bin/$tool"
            return 0
        fi
    fi
    if command -v "$tool" >/dev/null 2>&1; then
        command -v "$tool"
        return 0
    fi
    return 1
}

JAVA_BIN="$(resolve_jdk_tool java)" || {
    echo "Error: Java 17+ is required (set JAVA_HOME or install JDK 17+ on PATH)."
    exit 1
}
JAVA_MAJOR="$("$JAVA_BIN" -version 2>&1 | awk -F'"' '/version/ {print $2; exit}' | sed -E 's/^1\.([0-9]+).*/\1/; s/^([0-9]+).*/\1/')"
if ! [ "$JAVA_MAJOR" -ge 17 ] 2>/dev/null; then
    echo "Error: Java 17+ is required (found Java ${JAVA_MAJOR:-unknown} at $JAVA_BIN)."
    exit 1
fi

JPACKAGE_BIN="$(resolve_jdk_tool jpackage 2>/dev/null || true)"
JAR_BIN="$(resolve_jdk_tool jar 2>/dev/null || true)"

resolve_linux_jre_dir() {
    if [ -x "jre-linux/bin/java" ]; then
        echo "jre-linux"
        return 0
    fi
    for candidate in jdk-*-jre; do
        if [ -d "$candidate" ] && [ -x "$candidate/bin/java" ]; then
            if command -v file >/dev/null 2>&1; then
                if file "$candidate/bin/java" | grep -qE "ELF.*(x86-64|aarch64)"; then
                    echo "$candidate"
                    return 0
                fi
            else
                echo "$candidate"
                return 0
            fi
        fi
    done
    return 1
}

HAS_WIN_JRE=0
HAS_LINUX_JRE=0

echo "[Build] Checking bundled runtimes..."
chmod +x scripts/setup_jre.sh scripts/setup_jre_linux.sh 2>/dev/null || true
if [ -f "jre/bin/java.exe" ]; then
    ./scripts/setup_jre.sh
    HAS_WIN_JRE=1
elif [ "$STRICT_ALL" -eq 1 ] && [ "$HOST_OS" = "Darwin" ]; then
    ./scripts/setup_jre.sh
fi
# Native Linux pack, or macOS cross-pack via Docker, can use jre-linux/ if provided.
if resolve_linux_jre_dir >/dev/null 2>&1; then
    if [ "$HOST_OS" = "Linux" ] || [ "$HOST_OS" = "Darwin" ]; then
        ./scripts/setup_jre_linux.sh
        HAS_LINUX_JRE=1
    fi
elif [ "$STRICT_ALL" -eq 1 ] && { [ "$HOST_OS" = "Linux" ] || [ "$HOST_OS" = "Darwin" ]; }; then
    ./scripts/setup_jre_linux.sh
fi

echo "[Build] Syncing music tracks..."
"$JAVA_BIN" "$ROOT/tools/MusicTracksCodegen.java" \
    "$ROOT/src/main/resources/audio/music" \
    "$ROOT/src/main/java/com/grimidk/formicempire/classes/infrasctructure/registries/MusicTracks.java"

mkdir -p "$ROOT/src/main/resources/maps" "$ROOT/saves/saved_maps"
if [ -f "$ROOT/saves/saved_maps/Earth.json" ] && { [ ! -f "$ROOT/src/main/resources/maps/Earth.json" ] || [ "$ROOT/saves/saved_maps/Earth.json" -nt "$ROOT/src/main/resources/maps/Earth.json" ]; }; then
    cp "$ROOT/saves/saved_maps/Earth.json" "$ROOT/src/main/resources/maps/Earth.json"
elif [ -f "$ROOT/src/main/resources/maps/Earth.json" ] && [ ! -f "$ROOT/saves/saved_maps/Earth.json" ]; then
    cp "$ROOT/src/main/resources/maps/Earth.json" "$ROOT/saves/saved_maps/Earth.json"
fi

VERSION_FILE="$ROOT/src/main/resources/texts/version.txt"
if [ -f "$VERSION_FILE" ]; then
    APP_VERSION_DISPLAY="$(head -n 1 "$VERSION_FILE" | tr -d '\r' | sed 's/^[[:space:]]*//;s/[[:space:]]*$//')"
else
    APP_VERSION_DISPLAY="v0.6.9 (Beta)"
fi

APP_VERSION_NUMERIC="$(echo "$APP_VERSION_DISPLAY" | grep -oE '[0-9]+\.[0-9]+(\.[0-9]+)?' | head -n 1)"
[ -z "$APP_VERSION_NUMERIC" ] && APP_VERSION_NUMERIC="0.6.9"

APP_VERSION_QUAD="$(echo "$APP_VERSION_NUMERIC" | awk -F. '{printf "%d.%d.%d.%d\n", $1, $2, $3, $4}')"

MVN_PROFILE_ARGS=()
if [ "$HAS_WIN_JRE" -eq 1 ] || { [ "$STRICT_ALL" -eq 1 ] && { [ "$HOST_OS" = "Darwin" ] || [ "$IS_WINDOWS" -eq 1 ]; }; }; then
    MVN_PROFILE_ARGS+=(-Pwindows-exe)
fi

echo "[Build] Building Formic Empire ($APP_VERSION_DISPLAY)..."
$MVN_EXEC clean package -DskipTests \
    "${MVN_PROFILE_ARGS[@]}" \
    -Dapp.version.display="$APP_VERSION_DISPLAY" \
    -Dapp.version.numeric="$APP_VERSION_NUMERIC" \
    -Dapp.version.quad="$APP_VERSION_QUAD"

OUTPUT_DIR="outputs"
JAR_NAME="FormicEmpire.jar"
JAR_ZIP="$OUTPUT_DIR/FormicEmpire.jar.zip"
JAR_STAGING="$OUTPUT_DIR/.jar-staging"
WIN_ZIP="$OUTPUT_DIR/FormicEmpire.windows.zip"
WIN_STAGING="$OUTPUT_DIR/.windows-staging"
LINUX_ZIP="$OUTPUT_DIR/FormicEmpire.linux.zip"
LINUX_APP_DIR="$OUTPUT_DIR/FormicEmpire"
MAC_APP="$OUTPUT_DIR/FormicEmpire.app"
BUILD_JAR="target/$JAR_NAME"
BUILD_EXE="target/FormicEmpire.exe"
MAIN_CLASS="com.grimidk.formicempire.FormicEmpire"
ICON_ICO="src/main/resources/meta/icon.ico"
ICON_ICNS="src/main/resources/meta/icon.icns"
ICON_PNG="src/main/resources/meta/icon.iconset/icon_256x256.png"

make_zip() {
    local dest_zip="$1"
    local src_dir="$2"
    shift 2
    local abs_zip
    case "$dest_zip" in
        /*) abs_zip="$dest_zip" ;;
        *) abs_zip="$ROOT/$dest_zip" ;;
    esac
    rm -f "$abs_zip"
    if command -v zip >/dev/null 2>&1; then
        (
            cd "$src_dir"
            zip -r -X "$abs_zip" "$@" \
                -x "*.DS_Store" \
                -x "*/.*"
        )
    elif [ -n "$JAR_BIN" ]; then
        (
            cd "$src_dir"
            "$JAR_BIN" cMf "$abs_zip" "$@"
        )
    else
        echo "Error: Neither zip nor jar was found to create $dest_zip."
        return 1
    fi
}

if [ ! -f "$ICON_ICO" ]; then
    echo "Error: $ICON_ICO not found (required for .exe and .app icons)."
    exit 1
fi

if [ "$HOST_OS" = "Darwin" ] && [ ! -f "$ICON_ICNS" ]; then
    echo "Error: $ICON_ICNS not found. Commit src/main/resources/meta/icon.icns (build on macOS with iconutil if needed)."
    exit 1
fi

if { [ "$HOST_OS" = "Linux" ] || [ "$HOST_OS" = "Darwin" ]; } && [ ! -f "$ICON_PNG" ]; then
    echo "Error: $ICON_PNG not found (required for Linux jpackage icon)."
    exit 1
fi

if [ ! -f "$BUILD_JAR" ]; then
    echo "Error: $BUILD_JAR not found. Did the build fail?"
    exit 1
fi

rm -rf "$OUTPUT_DIR"
mkdir -p "$OUTPUT_DIR"

HAS_JAR_ZIP=0
HAS_WIN_ZIP=0
HAS_LINUX_ZIP=0
HAS_APP=0

pack_jar_zip() {
    echo "[Pack] JAR zip -> $JAR_ZIP (jar + launcher)..."
    rm -rf "$JAR_STAGING"
    mkdir -p "$JAR_STAGING"
    cp "$BUILD_JAR" "$JAR_STAGING/$JAR_NAME"

    cat > "$JAR_STAGING/FormicEmpire.sh" <<EOF
#!/bin/bash
set -e
cd "\$(dirname "\$0")"
JAVA_BIN=""
if [ -x "./jre/bin/java" ]; then
    JAVA_BIN="./jre/bin/java"
elif command -v java >/dev/null 2>&1; then
    JAVA_BIN="java"
else
    echo "Error: Java 17+ is required."
    exit 1
fi
JAVA_OPTS=()
case "\$(uname -s)" in
    Darwin)
        JAVA_OPTS+=(--add-exports java.desktop/com.apple.eawt=ALL-UNNAMED)
        ;;
esac
exec "\$JAVA_BIN" "\${JAVA_OPTS[@]}" -jar "$JAR_NAME"
EOF
    cat > "$JAR_STAGING/FormicEmpire.bat" <<EOF
@echo off
cd /d "%~dp0"
if exist "jre\bin\java.exe" (
    "jre\bin\java.exe" -jar "$JAR_NAME"
) else (
    java -jar "$JAR_NAME"
)
EOF
    chmod +x "$JAR_STAGING/FormicEmpire.sh"
    make_zip "$JAR_ZIP" "$JAR_STAGING" "$JAR_NAME" "FormicEmpire.sh" "FormicEmpire.bat"
    rm -rf "$JAR_STAGING"
    HAS_JAR_ZIP=1
}

pack_windows_zip() {
    if [ "$HAS_WIN_JRE" -eq 1 ]; then
        echo "[Pack] Windows zip -> $WIN_ZIP (FormicEmpire.exe + jre/)..."
        if [ ! -f "$BUILD_EXE" ]; then
            echo "Error: $BUILD_EXE not found. launch4j output is missing."
            return 1
        fi
        rm -rf "$WIN_STAGING"
        mkdir -p "$WIN_STAGING"
        cp "$BUILD_EXE" "$WIN_STAGING/FormicEmpire.exe"
        cp -r "jre" "$WIN_STAGING/"
        make_zip "$WIN_ZIP" "$WIN_STAGING" "FormicEmpire.exe" "jre"
        rm -rf "$WIN_STAGING"
        HAS_WIN_ZIP=1
        return 0
    fi

    if [ "$IS_WINDOWS" -eq 1 ] && [ -n "$JPACKAGE_BIN" ]; then
        echo "[Pack] Windows app-image -> $WIN_ZIP (jpackage native runtime)..."
        JPACKAGE_INPUT="$OUTPUT_DIR/.jpackage-input"
        rm -rf "$JPACKAGE_INPUT" "$OUTPUT_DIR/FormicEmpire"
        mkdir -p "$JPACKAGE_INPUT"
        cp "$BUILD_JAR" "$JPACKAGE_INPUT/$JAR_NAME"
        "$JPACKAGE_BIN" \
            --input "$JPACKAGE_INPUT" \
            --name FormicEmpire \
            --main-jar "$JAR_NAME" \
            --main-class "$MAIN_CLASS" \
            --type app-image \
            --dest "$OUTPUT_DIR" \
            --icon "$ICON_ICO" \
            --app-version "$APP_VERSION_NUMERIC" \
            --vendor "GrimIDK" \
            --copyright "Copyright (C) 2026 GrimIDK" \
            --description "An open source strategy and simulation game about ants." \
            --java-options "-Dawt.useSystemAAFontSettings=on" \
            --java-options "-Dswing.aatext=true"
        rm -rf "$JPACKAGE_INPUT"
        make_zip "$WIN_ZIP" "$OUTPUT_DIR" "FormicEmpire"
        rm -rf "$OUTPUT_DIR/FormicEmpire"
        HAS_WIN_ZIP=1
        return 0
    fi

    if [ "$STRICT_ALL" -eq 1 ] && { [ "$HOST_OS" = "Darwin" ] || [ "$IS_WINDOWS" -eq 1 ]; }; then
        echo "Error: Windows jre/ not found (required under --all)."
        return 1
    fi

    echo "[Pack] Skipping Windows zip (optional: add Windows jre/ and re-run with --all)."
    return 0
}

pack_macos_app() {
    if [ "$HOST_OS" != "Darwin" ]; then
        echo "[Pack] Skipping macOS app (run scripts/package.sh on macOS to build $MAC_APP)."
        return 0
    fi

    if [ -z "$JPACKAGE_BIN" ]; then
        echo "Error: jpackage not found (needs JDK 17+ on macOS to build FormicEmpire.app)."
        return 1
    fi

    echo "[Pack] macOS app -> $MAC_APP..."
    JPACKAGE_INPUT="$OUTPUT_DIR/.jpackage-input"
    rm -rf "$JPACKAGE_INPUT"
    mkdir -p "$JPACKAGE_INPUT"
    cp "$BUILD_JAR" "$JPACKAGE_INPUT/$JAR_NAME"

    JPACKAGE_MAC_VERSION="$APP_VERSION_NUMERIC"
    MAJOR_VER="$(echo "$APP_VERSION_NUMERIC" | cut -d. -f1)"
    if [ "$MAJOR_VER" -le 0 ] 2>/dev/null; then
        JPACKAGE_MAC_VERSION="1.0"
    fi

    JPACKAGE_ARGS=(
        --input "$JPACKAGE_INPUT"
        --name FormicEmpire
        --main-jar "$JAR_NAME"
        --main-class "$MAIN_CLASS"
        --type app-image
        --dest "$OUTPUT_DIR"
        --icon "$ICON_ICNS"
        --app-version "$JPACKAGE_MAC_VERSION"
        --vendor "GrimIDK"
        --copyright "Copyright (C) 2026 GrimIDK"
        --description "An open source strategy and simulation game about ants."
        --mac-package-identifier "com.grimidk.formicempire"
        --mac-package-name "FormicEmpire"
        --mac-app-category "games"
        --java-options "-Dapple.awt.application.name=FormicEmpire"
        --java-options "-Dawt.useSystemAAFontSettings=on"
        --java-options "-Dswing.aatext=true"
        --java-options "--add-exports=java.desktop/com.apple.eawt=ALL-UNNAMED"
    )

    if [ -d "jre-mac" ] && [ -x "jre-mac/bin/java" ]; then
        echo "[Pack] Using bundled runtime from jre-mac/ for .app"
        JPACKAGE_ARGS+=(--runtime-image "jre-mac")
    elif [ -d "jre-macos" ] && [ -x "jre-macos/bin/java" ]; then
        echo "[Pack] Using bundled runtime from jre-macos/ for .app"
        JPACKAGE_ARGS+=(--runtime-image "jre-macos")
    else
        echo "[Pack] Embedding JDK runtime via jpackage (optional: add jre-mac/ for a custom macOS JRE)"
    fi

    "$JPACKAGE_BIN" "${JPACKAGE_ARGS[@]}"
    rm -rf "$JPACKAGE_INPUT"

    PLIST="$MAC_APP/Contents/Info.plist"
    if [ -f "$PLIST" ] && command -v /usr/libexec/PlistBuddy >/dev/null 2>&1; then
        /usr/libexec/PlistBuddy -c "Set :CFBundleShortVersionString $APP_VERSION_NUMERIC" "$PLIST" 2>/dev/null || true
        /usr/libexec/PlistBuddy -c "Set :CFBundleVersion $APP_VERSION_NUMERIC" "$PLIST" 2>/dev/null || true
        /usr/libexec/PlistBuddy -c "Add :CFBundleDisplayName string 'Formic Empire'" "$PLIST" 2>/dev/null || \
            /usr/libexec/PlistBuddy -c "Set :CFBundleDisplayName 'Formic Empire'" "$PLIST" 2>/dev/null || true
        /usr/libexec/PlistBuddy -c "Add :CFBundleGetInfoString string 'Formic Empire $APP_VERSION_DISPLAY, Copyright (C) 2026 GrimIDK'" "$PLIST" 2>/dev/null || \
            /usr/libexec/PlistBuddy -c "Set :CFBundleGetInfoString 'Formic Empire $APP_VERSION_DISPLAY, Copyright (C) 2026 GrimIDK'" "$PLIST" 2>/dev/null || true
        /usr/libexec/PlistBuddy -c "Delete :NSMicrophoneUsageDescription" "$PLIST" 2>/dev/null || true
    fi

    HAS_APP=1
}

find_docker() {
    if command -v docker >/dev/null 2>&1; then
        command -v docker
        return 0
    fi
    for candidate in \
        /usr/local/bin/docker \
        /opt/homebrew/bin/docker \
        "/Applications/Docker.app/Contents/Resources/bin/docker"
    do
        if [ -x "$candidate" ]; then
            echo "$candidate"
            return 0
        fi
    done
    return 1
}

pack_linux_app_native() {
    if [ -z "$JPACKAGE_BIN" ]; then
        echo "Error: jpackage not found (needs JDK 17+ on Linux to build the Linux app-image)."
        return 1
    fi

    LINUX_JRE="$(resolve_linux_jre_dir 2>/dev/null || true)"
    JPACKAGE_INPUT="$OUTPUT_DIR/.jpackage-input"
    rm -rf "$JPACKAGE_INPUT" "$LINUX_APP_DIR"
    mkdir -p "$JPACKAGE_INPUT"
    cp "$BUILD_JAR" "$JPACKAGE_INPUT/$JAR_NAME"

    LINUX_JPACKAGE_ARGS=(
        --input "$JPACKAGE_INPUT"
        --name FormicEmpire
        --main-jar "$JAR_NAME"
        --main-class "$MAIN_CLASS"
        --type app-image
        --dest "$OUTPUT_DIR"
        --icon "$ICON_PNG"
        --app-version "$APP_VERSION_NUMERIC"
        --vendor "GrimIDK"
        --copyright "Copyright (C) 2026 GrimIDK"
        --description "An open source strategy and simulation game about ants."
        --java-options "-Dawt.useSystemAAFontSettings=on"
        --java-options "-Dswing.aatext=true"
    )
    if [ -n "$LINUX_JRE" ]; then
        echo "[Pack] Linux app-image -> $LINUX_ZIP (runtime from $LINUX_JRE/)..."
        LINUX_JPACKAGE_ARGS+=(--runtime-image "$LINUX_JRE")
    else
        echo "[Pack] Linux app-image -> $LINUX_ZIP (embedding host JDK runtime via jpackage)..."
    fi

    "$JPACKAGE_BIN" "${LINUX_JPACKAGE_ARGS[@]}"

    rm -rf "$JPACKAGE_INPUT"
    if [ ! -x "$LINUX_APP_DIR/bin/FormicEmpire" ]; then
        echo "Error: jpackage did not produce $LINUX_APP_DIR/bin/FormicEmpire"
        return 1
    fi

    make_zip "$LINUX_ZIP" "$OUTPUT_DIR" "FormicEmpire"
    rm -rf "$LINUX_APP_DIR"
    HAS_LINUX_ZIP=1
}

pack_linux_app_docker() {
    DOCKER_BIN="$(find_docker)" || {
        if [ "$STRICT_ALL" -eq 1 ]; then
            echo "Error: Docker not found (needed on macOS to build $LINUX_ZIP)."
            echo "Install and start Docker Desktop, then re-run ./scripts/package.sh --all."
            return 1
        fi
        echo "[Pack] Skipping Linux cross-pack (Docker not found; pass --all when Docker + jre-linux/ are ready)."
        return 0
    }
    if ! "$DOCKER_BIN" info >/dev/null 2>&1; then
        if [ "$STRICT_ALL" -eq 1 ]; then
            echo "Error: Docker is installed but not running (needed to build $LINUX_ZIP)."
            echo "Start Docker Desktop, then re-run ./scripts/package.sh --all."
            return 1
        fi
        echo "[Pack] Skipping Linux cross-pack (Docker daemon not running)."
        return 0
    fi

    LINUX_JRE="$(resolve_linux_jre_dir)" || {
        if [ "$STRICT_ALL" -eq 1 ]; then
            echo "Error: Linux JRE not found (jre-linux/ or jdk-*-jre/)."
            return 1
        fi
        echo "[Pack] Skipping Linux cross-pack (jre-linux/ not found)."
        return 0
    }

    echo "[Pack] Linux app-image via Docker (linux/amd64) -> $LINUX_ZIP (runtime from $LINUX_JRE/)..."
    rm -rf "$LINUX_APP_DIR"
    rm -f "$LINUX_ZIP"

    "$DOCKER_BIN" builder prune -a -f --keep-storage 2GB >/dev/null 2>&1 || \
        "$DOCKER_BIN" builder prune -f >/dev/null 2>&1 || true

    "$DOCKER_BIN" run --rm --platform linux/amd64 \
        -v "$ROOT:/work" \
        -v "$ROOT/$BUILD_JAR:/tmp/jpackage-input/$JAR_NAME:ro" \
        -w /work \
        eclipse-temurin:17-jdk \
        bash -euo pipefail -c "
            OUTPUT_DIR='$OUTPUT_DIR'
            JAR_NAME='$JAR_NAME'
            MAIN_CLASS='$MAIN_CLASS'
            ICON_PNG='$ICON_PNG'
            APP_VERSION_NUMERIC='$APP_VERSION_NUMERIC'
            LINUX_JRE='$LINUX_JRE'
            LINUX_APP_DIR=\"\$OUTPUT_DIR/FormicEmpire\"
            JPACKAGE_INPUT=\"/tmp/jpackage-input\"

            rm -rf \"\$LINUX_APP_DIR\"

            jpackage \\
                --input \"\$JPACKAGE_INPUT\" \\
                --name FormicEmpire \\
                --main-jar \"\$JAR_NAME\" \\
                --main-class \"\$MAIN_CLASS\" \\
                --type app-image \\
                --dest \"\$OUTPUT_DIR\" \\
                --runtime-image \"\$LINUX_JRE\" \\
                --icon \"\$ICON_PNG\" \\
                --app-version \"\$APP_VERSION_NUMERIC\" \\
                --vendor \"GrimIDK\" \\
                --copyright \"Copyright (C) 2026 GrimIDK\" \\
                --description \"An open source strategy and simulation game about ants.\" \\
                --java-options \"-Dawt.useSystemAAFontSettings=on\" \\
                --java-options \"-Dswing.aatext=true\"

            test -x \"\$LINUX_APP_DIR/bin/FormicEmpire\"
        "

    if [ ! -x "$LINUX_APP_DIR/bin/FormicEmpire" ]; then
        echo "Error: Docker jpackage did not produce $LINUX_APP_DIR/bin/FormicEmpire"
        return 1
    fi

    make_zip "$LINUX_ZIP" "$OUTPUT_DIR" "FormicEmpire"
    rm -rf "$LINUX_APP_DIR"

    if [ ! -f "$LINUX_ZIP" ]; then
        echo "Error: Docker jpackage did not produce $LINUX_ZIP"
        return 1
    fi
    # Docker may leave root ownership on bind-mounted files; ignore if not permitted.
    chown "$(id -u):$(id -g)" "$LINUX_ZIP" 2>/dev/null || true
    HAS_LINUX_ZIP=1
}

pack_linux_app() {
    if [ "$HOST_OS" = "Linux" ]; then
        pack_linux_app_native
        return $?
    fi

    if [ "$HOST_OS" = "Darwin" ]; then
        pack_linux_app_docker
        return $?
    fi

    echo "[Pack] Skipping Linux app-image (run on macOS with Docker, or on Linux, to build $LINUX_ZIP)."
    return 0
}

pack_jar_zip
pack_windows_zip
pack_macos_app
pack_linux_app

echo ""
echo "Outputs in $OUTPUT_DIR/:"
find "$OUTPUT_DIR" -maxdepth 1 -mindepth 1 | sort
echo ""
[ "$HAS_JAR_ZIP" -eq 1 ] && echo "  zip   FormicEmpire.jar.zip (jar + FormicEmpire.sh — needs Java 17+)"
[ "$HAS_WIN_ZIP" -eq 1 ] && echo "  zip   FormicEmpire.windows.zip (FormicEmpire.exe + jre/)"
[ "$HAS_LINUX_ZIP" -eq 1 ] && echo "  zip   FormicEmpire.linux.zip (jpackage app-image — bin/FormicEmpire + embedded runtime)"
[ "$HAS_APP" -eq 1 ] && echo "  app   FormicEmpire.app (macOS only)"
echo ""
echo "Saves/settings (packaged builds) live in the OS user-data folder, not inside the app:"
echo "  macOS:  ~/Library/Application Support/GrimIDK/FormicEmpire/saves/"
echo "  Windows: %APPDATA%\\\\GrimIDK\\\\FormicEmpire\\\\saves\\"
echo "  Linux:  ~/.local/share/GrimIDK/FormicEmpire/saves/"
echo "(Maven build intermediates stay in target/ — ship artifacts under $OUTPUT_DIR/.)"

if [ "$HAS_JAR_ZIP" -ne 1 ]; then
    echo ""
    echo "Error: JAR zip is a required release artifact."
    exit 1
fi

if [ "$HOST_OS" = "Darwin" ]; then
    if [ "$HAS_APP" -ne 1 ]; then
        echo ""
        echo "Error: FormicEmpire.app was not created."
        exit 1
    fi
    if [ "$STRICT_ALL" -eq 1 ]; then
        if [ "$HAS_WIN_ZIP" -ne 1 ]; then
            echo ""
            echo "Error: Windows zip is required when packaging with --all on macOS."
            exit 1
        fi
        if [ "$HAS_LINUX_ZIP" -ne 1 ]; then
            echo ""
            echo "Error: Linux zip is required when packaging with --all on macOS (Docker + jre-linux/)."
            exit 1
        fi
    fi
elif [ "$HOST_OS" = "Linux" ]; then
    if [ "$HAS_LINUX_ZIP" -ne 1 ] && { [ "$STRICT_ALL" -eq 1 ] || [ -n "$JPACKAGE_BIN" ]; }; then
        echo ""
        echo "Error: Linux zip was not created."
        exit 1
    fi
elif [ "$IS_WINDOWS" -eq 1 ]; then
    if [ "$HAS_WIN_ZIP" -ne 1 ] && { [ "$STRICT_ALL" -eq 1 ] || [ -n "$JPACKAGE_BIN" ] || [ "$HAS_WIN_JRE" -eq 1 ]; }; then
        echo ""
        echo "Error: Windows zip was not created."
        exit 1
    fi
fi

if [ "$STRICT_ALL" -eq 0 ] && { [ "$HAS_WIN_ZIP" -eq 0 ] || [ "$HAS_LINUX_ZIP" -eq 0 ] || [ "$HAS_APP" -eq 0 ]; }; then
    echo ""
    echo "Tip: Run ./scripts/package.sh --all to enforce full cross-platform release bundles (requires jre/, jre-linux/, Docker)."
fi

echo ""
echo "Run:"
echo "  JAR:     unzip $JAR_ZIP && ./FormicEmpire.sh"
[ "$HAS_WIN_ZIP" -eq 1 ] && echo "  Windows: unzip $WIN_ZIP && FormicEmpire.exe"
[ "$HAS_LINUX_ZIP" -eq 1 ] && echo "  Linux:   unzip $LINUX_ZIP && FormicEmpire/bin/FormicEmpire"
[ "$HAS_APP" -eq 1 ] && echo "  macOS:   open \"$MAC_APP\""
