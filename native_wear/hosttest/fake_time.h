// Force-included (-include) into the host test build so the core's
// std::time(nullptr) reads a clock the test can move.
#pragma once
#include <time.h>

#include <cstdint>
#include <ctime>

inline int64_t g_fake_epoch = 1765000000;
inline time_t tp_fake_time(time_t *) { return (time_t)g_fake_epoch; }
namespace std {
using ::tp_fake_time;
}
#define time(x) tp_fake_time(x)
