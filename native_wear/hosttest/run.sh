#!/usr/bin/env bash
# Builds the unmodified game core plus the C ABI glue for this machine and
# runs core_test against it (write phase, then read phase in a new process).
set -euo pipefail
cd "$(dirname "$0")/../.."

CXX="${CXX:-g++}"
OUT="$(mktemp -d)"
trap 'rm -rf "$OUT"' EXIT

"$CXX" -std=c++17 \
  -include native_wear/hosttest/fake_time.h \
  -I native_wear/core/shim -I upstream-expanded -I browser_ver/core \
  -I browser_ver/core/shim -I Sources/Core \
  native_wear/hosttest/core_test.cpp \
  browser_ver/core/browser_glue.cpp browser_ver/core/browser_battle.cpp \
  browser_ver/core/browser_card2.cpp Sources/Core/hangul.cpp \
  upstream-expanded/pet.cpp upstream-expanded/i18n.cpp upstream-expanded/battle.cpp \
  -o "$OUT/core_test"

"$OUT/core_test" write "$OUT/save.bin"
"$OUT/core_test" read "$OUT/save.bin"
"$OUT/core_test" away "$OUT/away.bin"
"$OUT/core_test" back "$OUT/away.bin"
"$OUT/core_test" late -
"$OUT/core_test" live -
"$OUT/core_test" frozen -
"$OUT/core_test" need-day -
"$OUT/core_test" need-night -
"$OUT/core_test" texts -
