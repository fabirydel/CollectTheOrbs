#!/bin/bash
# Drives the desktop build in a Pixel 8 Pro shaped window (448x997, 20:9).
#   tools/dev/desktop.sh start            launch the game with the test harness
#   tools/dev/desktop.sh send "tap 224 400" "wait 1500" "shot menu"   run commands, wait until done
#   tools/dev/desktop.sh stop
# CTO_IOS=1 shows the iPhone layout. CTO_NO_CONTROLS=1 hides the control overlay, for screenshots. CTO_SIZE=1320x2868 opens another size (taps stay in 448x997 coordinates); add
# the "smooth" command before the shots when the computer cannot draw that size at full speed. The glow then never switches
# off for being slow. CTO_WORKDIR runs the game on a copy of the assets and saves (see tools/ios/screenshots.py).
# Screenshots are written to $CTO_DEV_DIR (default /tmp/cto_dev) as NAME.png.
export CTO_DEV_DIR="${CTO_DEV_DIR:-/tmp/cto_dev}"
# Java: an existing JAVA_HOME wins, then a java already on PATH, then the macOS
# java_home tool, then Homebrew's openjdk@17.
if [ -z "$JAVA_HOME" ] && ! command -v java >/dev/null 2>&1; then
  if [ -x /usr/libexec/java_home ] && /usr/libexec/java_home -v 17 >/dev/null 2>&1; then
    JAVA_HOME="$(/usr/libexec/java_home -v 17)"
  else
    for d in /opt/homebrew/opt/openjdk@17 /usr/local/opt/openjdk@17; do
      [ -x "$d/bin/java" ] && JAVA_HOME="$d" && break
    done
  fi
fi
if [ -n "$JAVA_HOME" ]; then
  export JAVA_HOME
  export PATH="$JAVA_HOME/bin:$PATH"
fi
command -v java >/dev/null 2>&1 || { echo "No Java found: set JAVA_HOME or put java on PATH"; exit 1; }
cd "$(dirname "$0")/../.."
# Gradle: use an installed gradle, otherwise the project's wrapper.
if command -v gradle >/dev/null 2>&1; then GRADLE=gradle; else GRADLE=./gradlew; fi
case "$1" in
  start)
    rm -rf "$CTO_DEV_DIR"; mkdir -p "$CTO_DEV_DIR"
    nohup $GRADLE :desktop:run -q > "$CTO_DEV_DIR/run.log" 2>&1 &
    for i in $(seq 1 90); do [ -f "$CTO_DEV_DIR/idle" ] && exit 0; sleep 1; done
    echo "game did not start"; tail -20 "$CTO_DEV_DIR/run.log"; exit 1 ;;
  send)
    shift; rm -f "$CTO_DEV_DIR/idle"
    printf '%s\n' "$@" > "$CTO_DEV_DIR/cmd.tmp"; mv "$CTO_DEV_DIR/cmd.tmp" "$CTO_DEV_DIR/cmd"
    for i in $(seq 1 120); do [ -f "$CTO_DEV_DIR/idle" ] && exit 0; sleep 0.5; done
    echo "timed out"; exit 1 ;;
  stop)
    pkill -f DesktopLauncher; sleep 1 ;;
esac
