#!/usr/bin/env bash
# Creates a new Gradle subproject module and registers it in settings.gradle.kts.
#
# Usage:
#   ./scripts/new-module.sh [options] [module-name] [package-name]
#
# Options:
#   -t, --type <spring|plain>  Module type. "spring" (default) creates a Spring Boot
#                              web module; "plain" creates a Kotlin JVM module.
#       --spring               Shorthand for --type spring
#       --plain                Shorthand for --type plain
#   -h, --help                 Show this help
#
# Missing arguments are prompted for interactively when stdin is a terminal.
#
# Examples:
#   ./scripts/new-module.sh hello-world
#   ./scripts/new-module.sh --type plain demo me.bossm0n5t3r.demo
set -euo pipefail
export LC_ALL=C

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SETTINGS_FILE="$ROOT_DIR/settings.gradle.kts"
DEFAULT_GROUP="me.bossm0n5t3r"

usage() {
  awk 'NR > 1 {
    if ($0 ~ /^#/) { sub(/^# ?/, ""); print } else { exit }
  }' "${BASH_SOURCE[0]}"
}

die() {
  echo "Error: $*" >&2
  exit 1
}

to_pascal() {
  printf '%s' "$1" | awk -F'[-_]' '{
    for (i = 1; i <= NF; i++) printf "%s%s", toupper(substr($i, 1, 1)), substr($i, 2)
  }'
}

is_kotlin_hard_keyword() {
  case "$1" in
  as | break | class | continue | do | else | false | for | fun | if | in | interface | is | null | object | package | return | super | this | throw | true | try | typealias | typeof | val | var | when | while)
    return 0
    ;;
  *) return 1 ;;
  esac
}

validate_package_name() {
  local pkg="$1" seg
  [[ "$pkg" =~ ^[a-zA-Z_][a-zA-Z0-9_]*(\.[a-zA-Z_][a-zA-Z0-9_]*)*$ ]] ||
    die "invalid package name: $pkg"
  local root_seg="${pkg%%.*}"
  case "$root_seg" in
  java | kotlin)
    die "invalid package name: $pkg (packages under '$root_seg.*' are reserved: 'kotlin.*' is restricted by the Kotlin compiler and 'java.*' is prohibited by the JVM)"
    ;;
  esac
  local IFS='.'
  for seg in $pkg; do
    if is_kotlin_hard_keyword "$seg"; then
      die "invalid package name: $pkg (segment '$seg' is a Kotlin keyword; use a different package)"
    fi
  done
}

insert_include() {
  local settings="$1" module="$2" tmp
  tmp="$(mktemp "${TMPDIR:-/tmp}/settings.gradle.kts.XXXXXX")"
  # Keep the original mode (mktemp creates 0600), since mv replaces the file.
  cp -p "$settings" "$tmp"
  local inserted=0 line existing
  while IFS= read -r line || [[ -n "$line" ]]; do
    if [[ $inserted -eq 0 && "$line" =~ ^include\(\"([^\"]+)\"\) ]]; then
      existing="${BASH_REMATCH[1]}"
      if [[ "$existing" > "$module" ]]; then
        printf 'include("%s")\n' "$module"
        inserted=1
      fi
    fi
    printf '%s\n' "$line"
  done <"$settings" >"$tmp"
  if [[ $inserted -eq 0 ]]; then
    printf 'include("%s")\n' "$module" >>"$tmp"
  fi
  mv "$tmp" "$settings"
}

MODULE_TYPE="spring"
MODULE_NAME=""
PACKAGE_NAME=""

while [[ $# -gt 0 ]]; do
  case "$1" in
  -t | --type)
    [[ $# -ge 2 ]] || die "--type requires an argument (spring or plain)"
    MODULE_TYPE="$2"
    shift 2
    ;;
  --spring)
    MODULE_TYPE="spring"
    shift
    ;;
  --plain)
    MODULE_TYPE="plain"
    shift
    ;;
  -h | --help)
    usage
    exit 0
    ;;
  -*)
    die "unknown option: $1 (use --help)"
    ;;
  *)
    if [[ -z "$MODULE_NAME" ]]; then
      MODULE_NAME="$1"
    elif [[ -z "$PACKAGE_NAME" ]]; then
      PACKAGE_NAME="$1"
    else
      die "unexpected argument: $1"
    fi
    shift
    ;;
  esac
done

case "$MODULE_TYPE" in
spring | plain) ;;
*) die "invalid module type: $MODULE_TYPE (expected spring or plain)" ;;
esac

if [[ -z "$MODULE_NAME" ]]; then
  [[ -t 0 ]] || die "module name is required"
  read -r -p "Module name (e.g. hello-world): " MODULE_NAME
fi
[[ -n "$MODULE_NAME" ]] || die "module name is required"
[[ "$MODULE_NAME" =~ ^[a-z][a-z0-9-]*$ ]] ||
  die "invalid module name: $MODULE_NAME (lowercase letters, digits and '-' only)"

default_package="$DEFAULT_GROUP.$(printf '%s' "$MODULE_NAME" | tr -d '-')"
if [[ -z "$PACKAGE_NAME" ]]; then
  if [[ -t 0 ]]; then
    read -r -p "Package name [$default_package]: " PACKAGE_NAME
  fi
  PACKAGE_NAME="${PACKAGE_NAME:-$default_package}"
fi
validate_package_name "$PACKAGE_NAME"

MODULE_DIR="$ROOT_DIR/$MODULE_NAME"
[[ ! -e "$MODULE_DIR" ]] || die "directory already exists: $MODULE_DIR"
if grep -q "^include(\"$MODULE_NAME\")" "$SETTINGS_FILE"; then
  die "module already included in settings.gradle.kts: $MODULE_NAME"
fi

PACKAGE_PATH="$(printf '%s' "$PACKAGE_NAME" | tr '.' '/')"
PREFIX="$(to_pascal "$MODULE_NAME")"
MAIN_SRC_DIR="$MODULE_DIR/src/main/kotlin/$PACKAGE_PATH"
TEST_SRC_DIR="$MODULE_DIR/src/test/kotlin/$PACKAGE_PATH"

mkdir -p "$MAIN_SRC_DIR" "$TEST_SRC_DIR"

if [[ "$MODULE_TYPE" == "spring" ]]; then
  cat >"$MODULE_DIR/build.gradle.kts" <<'EOF'
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.plugin.spring)
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.spring.dependency.management)
    alias(libs.plugins.ktfmt)
}

group = "me.bossm0n5t3r"

version = "0.0.1-SNAPSHOT"

java { toolchain { languageVersion = JavaLanguageVersion.of(libs.versions.jdk.get().toInt()) } }

repositories { mavenCentral() }

dependencies {
    implementation(libs.kotlin.stdlib)
    implementation(libs.kotlin.reflect)
    implementation(libs.spring.boot.starter.web)

    testImplementation(libs.spring.boot.starter.test)
    testImplementation(libs.spring.boot.starter.webmvc.test)
    testImplementation(libs.kotlin.test.junit5)
    testRuntimeOnly(libs.junit.platform.launcher)
}

kotlin { compilerOptions { freeCompilerArgs.addAll("-Xjsr305=strict") } }

tasks.withType<Test> { useJUnitPlatform() }

ktfmt { kotlinLangStyle() }
EOF

  cat >"$MAIN_SRC_DIR/${PREFIX}Application.kt" <<EOF
package $PACKAGE_NAME

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication class ${PREFIX}Application

fun main(args: Array<String>) {
    runApplication<${PREFIX}Application>(*args)
}
EOF

  cat >"$MAIN_SRC_DIR/HelloController.kt" <<EOF
package $PACKAGE_NAME

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class HelloController {
    @GetMapping("/hello") fun hello(): String = "Hello, World!"
}
EOF

  cat >"$TEST_SRC_DIR/HelloControllerTest.kt" <<EOF
package $PACKAGE_NAME

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get

@SpringBootTest
@AutoConfigureMockMvc
class HelloControllerTest {
    @Autowired private lateinit var mockMvc: MockMvc

    @Test
    fun hello_returns_greeting() {
        mockMvc.get("/hello").andExpect {
            status { isOk() }
            content { string("Hello, World!") }
        }
    }
}
EOF
else
  cat >"$MODULE_DIR/build.gradle.kts" <<'EOF'
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ktfmt)
    application
}

group = "me.bossm0n5t3r"

version = "0.0.1-SNAPSHOT"

java { toolchain { languageVersion = JavaLanguageVersion.of(libs.versions.jdk.get().toInt()) } }

repositories { mavenCentral() }

dependencies { testImplementation(libs.kotlin.test.junit5) }

application { mainClass.set("PACKAGE_PLACEHOLDER.HelloWorldKt") }

kotlin { compilerOptions { freeCompilerArgs.addAll("-Xjsr305=strict") } }

tasks.withType<Test> { useJUnitPlatform() }

ktfmt { kotlinLangStyle() }
EOF
  # Replace placeholder without sed escaping headaches.
  awk -v pkg="$PACKAGE_NAME" '{ gsub(/PACKAGE_PLACEHOLDER/, pkg); print }' \
    "$MODULE_DIR/build.gradle.kts" >"$MODULE_DIR/build.gradle.kts.tmp"
  mv "$MODULE_DIR/build.gradle.kts.tmp" "$MODULE_DIR/build.gradle.kts"

  cat >"$MAIN_SRC_DIR/HelloWorld.kt" <<EOF
package $PACKAGE_NAME

fun main() {
    println(HelloWorld.greeting())
}

object HelloWorld {
    fun greeting(): String = "Hello, World!"
}
EOF

  cat >"$TEST_SRC_DIR/HelloWorldTest.kt" <<EOF
package $PACKAGE_NAME

import kotlin.test.Test
import kotlin.test.assertEquals

class HelloWorldTest {
    @Test
    fun greeting() {
        assertEquals("Hello, World!", HelloWorld.greeting())
    }
}
EOF
fi

insert_include "$SETTINGS_FILE" "$MODULE_NAME"

echo "Created $MODULE_TYPE module '$MODULE_NAME' (package: $PACKAGE_NAME)"
echo "  $MODULE_NAME/build.gradle.kts"
echo "  $MAIN_SRC_DIR (package: $PACKAGE_NAME)"
echo "  $TEST_SRC_DIR"
echo "Added include(\"$MODULE_NAME\") to settings.gradle.kts"
echo
echo "Next: ./gradlew :$MODULE_NAME:test"
if [[ "$MODULE_TYPE" == "spring" ]]; then
  echo "Run:  ./gradlew :$MODULE_NAME:bootRun   (GET http://localhost:8080/hello)"
else
  echo "Run:  ./gradlew :$MODULE_NAME:run"
fi
