cmake_minimum_required(VERSION 3.22.1)
project(tpcore CXX)

# cpp -> main -> src -> app -> native_wear -> repo root
set(ROOT ${CMAKE_CURRENT_SOURCE_DIR}/../../../../..)

# The game core exactly as the web build compiles it (see
# browser_ver/build.sh), plus the JNI bridge instead of Emscripten's.
add_library(tpcore SHARED
    ${ROOT}/browser_ver/core/browser_glue.cpp
    ${ROOT}/browser_ver/core/browser_battle.cpp
    ${ROOT}/browser_ver/core/browser_card2.cpp
    ${ROOT}/Sources/Core/hangul.cpp
    ${ROOT}/upstream-expanded/pet.cpp
    ${ROOT}/upstream-expanded/i18n.cpp
    ${ROOT}/upstream-expanded/battle.cpp
    jni_generated.cpp
    jni_extra.cpp)

target_compile_features(tpcore PRIVATE cxx_std_17)
target_include_directories(tpcore PRIVATE
    ${ROOT}/native_wear/core/shim
    ${ROOT}/upstream-expanded
    ${ROOT}/browser_ver/core
    ${ROOT}/browser_ver/core/shim
    ${ROOT}/Sources/Core)
