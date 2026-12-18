#!/usr/bin/env bash
# Runs the Android tests under JaCoCo and prints line coverage as a whole percentage.
# Outputs: build/reports/coverage/{coverage.xml,html/}. Covers Android tests only.
set -euo pipefail

cd "$(cd "$(dirname "$0")/.." && pwd)"

JACOCO_VERSION=0.8.15
TOOLS=build/coverage-tools
COVERAGE=build/coverage
CLASSES="$COVERAGE/classes"
REPORTS=build/reports/coverage
EXEC="$PWD/$COVERAGE/test.exec"
LOG="${TMPDIR:-/tmp}/donatello-coverage.log"

fail() {
  echo "$1" >&2
  if [ -s "$LOG" ]; then
    echo "--- Last 60 lines of $LOG ---" >&2
    tail -n 60 "$LOG" >&2
  fi
  echo "Full log: $LOG" >&2
  exit 1
}

fetch() { # url destination
  if [ ! -s "$2" ]; then
    curl -fsSL -o "$2.part" "$1" && mv "$2.part" "$2"
  fi
}

# 1. JaCoCo tools, downloaded once from Maven Central.
mkdir -p "$TOOLS"
MAVEN=https://repo1.maven.org/maven2/org/jacoco
fetch "$MAVEN/org.jacoco.agent/$JACOCO_VERSION/org.jacoco.agent-$JACOCO_VERSION-runtime.jar" "$TOOLS/jacocoagent.jar"
fetch "$MAVEN/org.jacoco.cli/$JACOCO_VERSION/org.jacoco.cli-$JACOCO_VERSION-nodeps.jar" "$TOOLS/jacococli.jar"

# 2. Run the Android tests with the agent attached. A fresh exec file each run.
rm -rf "$COVERAGE"
mkdir -p "$COVERAGE"
set +e
./kotlin test -p android --jvm-args="-javaagent:$PWD/$TOOLS/jacocoagent.jar=destfile=$EXEC,append=true,inclnolocationclasses=true,excludes=jdk.internal.*" > "$LOG" 2>&1
TEST_STATUS=$?
set -e
if [ "$TEST_STATUS" -ne 0 ]; then
  # A test class that can't start counts as a failed container, not a failed test. "=>" lines give each failure's reason.
  grep -E "^e: |error:|ERROR:|FAILED|What went wrong|[1-9][0-9]* (tests|containers) failed|=> " "$LOG" | head -40 >&2 || true
  fail "Tests failed (exit $TEST_STATUS)."
fi
[ -s "$EXEC" ] || fail "No coverage data was written to $EXEC."

# 3. Stage the first-party main classes of the modules listed in project.yaml,
#    leaving out generated code. Stale build outputs from removed modules never enter.
rm -rf "$CLASSES"
mkdir -p "$CLASSES"
while IFS= read -r module_path; do
  case "$module_path" in
    androidApp|iosApp) continue ;; # app shells, not library code
    core/ui) continue ;; # UI library left out of the figure by decision
  esac
  dir="build/artifacts/CompiledJvmArtifact/$(basename "$module_path")androiddebug/kotlin-output"
  [ -d "$dir" ] || fail "No compiled classes for $module_path at $dir."
  cp -R "$dir/." "$CLASSES/"
done < <(sed -n 's/^  - //p' project.yaml)
find "$CLASSES" -type f \( \
  -name '*_Impl.class' -o -name '*_Impl$*.class' \
  -o -name 'ComposableSingletons*.class' \
  -o -name 'BuildConfig.class' \
  -o -name 'Res.class' -o -name 'Res$*.class' \
  -o -path '*/koin/plugin/hints/*' \) -delete

# 4. Source folders for the HTML report: each library's src/ (Kotlin packages sit directly under it).
SOURCES=()
while IFS= read -r src; do
  SOURCES+=(--sourcefiles "$src")
done < <(find core shared -type d \( -name build -o -name .claude \) -prune -o \
  -type d -name src -print)

# 5. Report, then read the total LINE counter from the XML.
XML="$REPORTS/coverage.xml"
rm -rf "$REPORTS"
mkdir -p "$REPORTS"
java -jar "$TOOLS/jacococli.jar" report "$EXEC" --classfiles "$CLASSES" ${SOURCES[@]+"${SOURCES[@]}"} \
  --xml "$XML" --html "$REPORTS/html" > "$LOG" 2>&1 || fail "JaCoCo report failed."
[ -s "$XML" ] || fail "JaCoCo wrote no XML report."

# The XML is a single line. Report-level counters come last, so the last LINE element is the total.
line=$(grep -oE '<counter type="LINE"[^>]*>' "$XML" | tail -1)
covered=$(echo "$line" | sed -E 's/.*covered="([0-9]+)".*/\1/')
missed=$(echo "$line" | sed -E 's/.*missed="([0-9]+)".*/\1/')
total=$((covered + missed))
[ "$total" -gt 0 ] || fail "No line counters found in $XML."

echo "coverage: $((covered * 100 / total))"
