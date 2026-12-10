// Host-side tests of the game core through the same C ABI the apps call.
// Built and run by run.sh. Two phases, so "close the app and open it again"
// is a real second process, not a reload of the same one:
//   core_test write <file>   fresh game, picks a starter, writes the save
//   core_test read  <file>   imports it before the first tick, checks it
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <string>
#include <vector>

#include "audio.h"

extern "C" {
void tp_seed_random(uint32_t seed);
void tp_tick(uint32_t nowMs);
int tp_awaiting_starter();
void tp_choose_starter(int dex);
int tp_species_id();
int tp_is_egg();
int tp_export_state();
uint8_t *tp_export_ptr();
void tp_import_state(const uint8_t *data, int len);
}
extern void (*tp_sfx_hook)(int);

static int g_failures = 0;
#define CHECK(cond)                                                      \
  do {                                                                   \
    if (!(cond)) {                                                       \
      std::printf("  FAIL %s:%d  %s\n", __FILE__, __LINE__, #cond);      \
      g_failures++;                                                      \
    }                                                                    \
  } while (0)

static std::vector<uint8_t> exportState() {
  const int len = tp_export_state();
  const uint8_t *p = tp_export_ptr();
  return std::vector<uint8_t>(p, p + len);
}

static bool contains(const std::vector<uint8_t> &hay, const std::string &needle) {
  const std::string s(hay.begin(), hay.end());
  return s.find(needle) != std::string::npos;
}

static int g_lastSfx = -1;
static void recordSfx(int id) { g_lastSfx = id; }

static void sfx_reaches_the_hook() {
  tp_sfx_hook = nullptr;
  sfxPlay(3);  // no hook installed: must be a safe no-op
  tp_sfx_hook = recordSfx;
  sfxPlay(7);
  CHECK(g_lastSfx == 7);
  tp_sfx_hook = nullptr;
}

static void imported_keys_survive_export() {
  // count=1, key "zz_test", type 1 (int64), 8 bytes
  std::vector<uint8_t> blob = {1, 0, 0, 0, 7};
  for (char c : std::string("zz_test")) blob.push_back((uint8_t)c);
  const uint8_t tail[] = {1, 8, 0, 0, 0, 42, 0, 0, 0, 0, 0, 0, 0};
  blob.insert(blob.end(), tail, tail + sizeof(tail));
  tp_import_state(blob.data(), (int)blob.size());
  CHECK(contains(exportState(), "zz_test"));
  tp_import_state(nullptr, 0);
  CHECK(!contains(exportState(), "zz_test"));
}

static void writePhase(const char *path) {
  sfx_reaches_the_hook();
  imported_keys_survive_export();

  tp_seed_random(1234);
  tp_tick(1000);
  CHECK(tp_awaiting_starter() == 1);  // fresh_core_awaits_starter
  tp_choose_starter(258);
  CHECK(tp_awaiting_starter() == 0);  // choosing_starter_clears_wait
  std::printf("  state after choosing: species=%d egg=%d\n", tp_species_id(), tp_is_egg());

  const std::vector<uint8_t> a = exportState();
  CHECK(!a.empty());
  std::FILE *f = std::fopen(path, "wb");
  CHECK(f != nullptr);
  if (f) {
    std::fwrite(a.data(), 1, a.size(), f);
    std::fclose(f);
  }
  std::FILE *m = std::fopen((std::string(path) + ".meta").c_str(), "w");
  CHECK(m != nullptr);
  if (m) {
    std::fprintf(m, "%d %d", tp_species_id(), tp_is_egg());
    std::fclose(m);
  }
}

static std::vector<uint8_t> readFile(const char *path) {
  std::vector<uint8_t> out;
  if (std::FILE *f = std::fopen(path, "rb")) {
    int c;
    while ((c = std::fgetc(f)) != EOF) out.push_back((uint8_t)c);
    std::fclose(f);
  }
  return out;
}

static void readPhase(const char *path) {
  const std::vector<uint8_t> a = readFile(path);
  int species = 0, egg = 0;
  bool haveMeta = false;
  if (std::FILE *m = std::fopen((std::string(path) + ".meta").c_str(), "r")) {
    haveMeta = std::fscanf(m, "%d %d", &species, &egg) == 2;
    std::fclose(m);
  }
  CHECK(!a.empty());
  CHECK(haveMeta);  // species is -1 while still an egg, so it cannot flag this

  // import_ignores_garbage: junk and a truncated save must not crash.
  const uint8_t junk[3] = {9, 9, 9};
  tp_import_state(junk, 3);
  tp_import_state(a.data(), (int)a.size() / 2);

  // state_survives_restart: the full save, before the first tick.
  tp_import_state(a.data(), (int)a.size());
  tp_tick(1000);
  CHECK(tp_awaiting_starter() == 0);
  CHECK(tp_species_id() == species);
  CHECK(tp_is_egg() == egg);
}

int main(int argc, char **argv) {
  if (argc != 3) {
    std::printf("usage: core_test write|read <save file>\n");
    return 2;
  }
  const bool write = std::strcmp(argv[1], "write") == 0;
  std::printf("core_test %s\n", argv[1]);
  if (write) writePhase(argv[2]);
  else readPhase(argv[2]);
  std::printf(g_failures ? "  %d FAILED\n" : "  OK\n", g_failures);
  return g_failures ? 1 : 0;
}
