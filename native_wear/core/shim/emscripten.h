// Stand-in for <emscripten.h> so browser_ver/core/*.cpp builds unchanged for
// the native app and for the host tests. The exports keep their C linkage
// from the glue's own `extern "C"` blocks; this only keeps them visible.
#pragma once

#define EMSCRIPTEN_KEEPALIVE __attribute__((visibility("default")))

// browser_glue.cpp guards its one EM_JS block with __EMSCRIPTEN__, so nothing
// should expand this; it exists so a stray use declares rather than breaks.
#define EM_JS(ret, name, params, ...) extern ret name params
