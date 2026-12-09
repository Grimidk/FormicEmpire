#!/bin/bash
set -e

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

DO_CLEAN=0
DO_TEST=0
for arg in "$@"; do
    case "$arg" in
        --clean)
            DO_CLEAN=1
            ;;
        --test)
            DO_TEST=1
            ;;
        -h|--help)
            echo "Usage: ./scripts/run.sh [--clean] [--test]"
            echo "  --clean   Run Maven clean before packaging"
            echo "  --test    Run full test suite before launching"
            exit 0
            ;;
        *)
            echo "Unknown option: $arg (use --help for usage)"
            exit 1
            ;;
    esac
done

resolve_java_bin() {
    if [ -n "$JAVA_HOME" ]; then
        if [ -x "$JAVA_HOME/bin/java.exe" ]; then
            echo "$JAVA_HOME/bin/java.exe"
            return 0
        elif [ -x "$JAVA_HOME/bin/java" ]; then
            echo "$JAVA_HOME/bin/java"
            return 0
        fi
    fi
    if command -v java >/dev/null 2>&1; then
        command -v java
        return 0
    fi
    return 1
}

JAVA_BIN="$(resolve_java_bin)" || {
    echo "Error: Java 17+ is required (set JAVA_HOME or install JDK 17+ on PATH)."
    exit 1
}
JAVA_MAJOR="$("$JAVA_BIN" -version 2>&1 | awk -F'"' '/version/ {print $2; exit}' | sed -E 's/^1\.([0-9]+).*/\1/; s/^([0-9]+).*/\1/')"
if ! [ "$JAVA_MAJOR" -ge 17 ] 2>/dev/null; then
    echo "Error: Java 17+ is required (found Java ${JAVA_MAJOR:-unknown} at $JAVA_BIN)."
    exit 1
fi

case "$(uname -s)" in
    CYGWIN*|MINGW*|MSYS*)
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

MVN_ARGS=()
[ "$DO_CLEAN" -eq 1 ] && MVN_ARGS+=(clean)
MVN_ARGS+=(package)
[ "$DO_TEST" -eq 0 ] && MVN_ARGS+=(-DskipTests)

echo "[Build] Building Formic Empire..."
$MVN_EXEC "${MVN_ARGS[@]}"

SAVES_DIR="saves"
TARGET_SAVES="target/saves"
mkdir -p "$SAVES_DIR"
if [ -d "$TARGET_SAVES" ]; then
    for f in "$TARGET_SAVES"/*; do
        [ -e "$f" ] || continue
        base=$(basename "$f")
        if [ ! -e "$SAVES_DIR/$base" ]; then
            echo "[Run] Moving $f -> $SAVES_DIR/$base"
            mv "$f" "$SAVES_DIR/$base"
        fi
    done
    rmdir "$TARGET_SAVES" 2>/dev/null || true
fi

echo "[Run] Starting the Game..."
JAVA_OPTS=()
case "$(uname -s)" in
    Darwin)
        JAVA_OPTS+=(--add-exports java.desktop/com.apple.eawt=ALL-UNNAMED)
        ;;
esac
exec "$JAVA_BIN" "${JAVA_OPTS[@]}" -jar target/FormicEmpire.jar
