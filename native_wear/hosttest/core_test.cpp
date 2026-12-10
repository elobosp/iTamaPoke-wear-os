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
#include "i18n.h"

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
void tp_resume(uint32_t nowMs);
int tp_fullness();
int tp_joy();
int tp_energy();
int tp_hygiene();
int tp_care_mistakes();
int tp_can_runaway();
int tp_ceremony();
void tp_release();
void tp_set_clock(uint32_t nowMs);
int tp_level();
void tp_feed_berry(int);
void tp_clean();
void tp_caress();
void tp_toggle_light();
int tp_sleeping();
int tp_wants_evolve();
void tp_evolve();
void tp_decline_evolve();
int tp_evolving_now();
int tp_minutes_until_need(int low);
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

static std::vector<uint8_t> readFile(const char *path) {
  std::vector<uint8_t> out;
  if (std::FILE *f = std::fopen(path, "rb")) {
    int c;
    while ((c = std::fgetc(f)) != EOF) out.push_back((uint8_t)c);
    std::fclose(f);
  }
  return out;
}

struct Stats {
  int fullness, joy, energy, hygiene, mistakes, runaway;
  bool operator==(const Stats &o) const {
    return fullness == o.fullness && joy == o.joy && energy == o.energy &&
           hygiene == o.hygiene && mistakes == o.mistakes && runaway == o.runaway;
  }
};
static Stats stats() {
  const Stats s = {tp_fullness(), tp_joy(),           tp_energy(),
                   tp_hygiene(),  tp_care_mistakes(), tp_can_runaway()};
  std::printf("  F=%d J=%d E=%d H=%d mistakes=%d runaway=%d\n", s.fullness, s.joy, s.energy,
              s.hygiene, s.mistakes, s.runaway);
  return s;
}

static const uint32_t kHoursAway = 3;

// Coming back to a process that stayed alive must cost the pet the same as
// coming back to one that was killed: the time away applied once, with the
// offline rules (floor of 15, no neglect), never replayed as live ticks.
static void absence_is_applied_once(const char *path) {
  tp_seed_random(7);
  uint32_t ms = 1000;
  tp_tick(ms);
  tp_choose_starter(258);
  for (int i = 0; i < 5; i++) {  // hatches at three minutes
    ms += 60000;
    g_fake_epoch += 60;
    tp_tick(ms);
  }
  CHECK(tp_is_egg() == 0);
  const std::vector<uint8_t> atPause = exportState();
  std::FILE *f = std::fopen(path, "wb");
  std::fwrite(atPause.data(), 1, atPause.size(), f);
  std::fclose(f);

  // The activity was only paused.
  g_fake_epoch += kHoursAway * 3600;
  ms += kHoursAway * 3600 * 1000;
  tp_resume(ms);
  tp_tick(ms);
  const Stats resumed = stats();
  CHECK(resumed.fullness >= 15);
  CHECK(resumed.joy >= 15);
  CHECK(resumed.mistakes == 0);
  CHECK(resumed.runaway == 0);

  // The activity was destroyed but the process lived: the save is imported
  // again over a core that has already started.
  g_fake_epoch -= kHoursAway * 3600;
  tp_import_state(atPause.data(), (int)atPause.size());
  g_fake_epoch += kHoursAway * 3600;
  ms += 10;
  tp_resume(ms);
  tp_tick(ms);
  CHECK(stats() == resumed);

  std::FILE *m = std::fopen((std::string(path) + ".meta").c_str(), "w");
  std::fprintf(m, "%d %d %d %d %d %d", resumed.fullness, resumed.joy, resumed.energy,
               resumed.hygiene, resumed.mistakes, resumed.runaway);
  std::fclose(m);
}

// The same save and the same absence, in a process that starts from nothing.
static void killed_process_matches(const char *path) {
  const std::vector<uint8_t> save = readFile(path);
  Stats expected{};
  std::FILE *m = std::fopen((std::string(path) + ".meta").c_str(), "r");
  CHECK(m && std::fscanf(m, "%d %d %d %d %d %d", &expected.fullness, &expected.joy,
                         &expected.energy, &expected.hygiene, &expected.mistakes,
                         &expected.runaway) == 6);
  if (m) std::fclose(m);
  g_fake_epoch += 300 + kHoursAway * 3600;  // the write phase's five minutes too
  tp_import_state(save.data(), (int)save.size());
  tp_resume(1000);  // before the first tick: must do nothing
  tp_tick(1000);
  CHECK(stats() == expected);
}

// A decision dialog freezes the pet's clock by not ticking. What the player
// then decides must start now, not when the dialog opened.
static void a_late_goodbye_is_not_already_over() {
  tp_seed_random(5);
  uint32_t ms = 1000;
  tp_tick(ms);
  tp_choose_starter(258);
  for (int i = 0; i < 5; i++) {
    ms += 60000;
    g_fake_epoch += 60;
    tp_tick(ms);
  }
  ms += 30000;  // thirty seconds reading the dialog
  tp_set_clock(ms);
  tp_release();
  tp_tick(ms + 100);
  CHECK(tp_ceremony() == 3);
}

// Time with the app open is played once: ten hours are ten levels, not the
// twenty that also replaying them as "time away" would give.
static void open_time_counts_once() {
  tp_seed_random(9);
  uint32_t ms = 1000;
  tp_tick(ms);
  tp_choose_starter(258);
  for (int i = 0; i < 600; i++) {
    ms += 60000;
    g_fake_epoch += 60;
    tp_tick(ms);
  }
  std::printf("  level after ten hours open: %d\n", tp_level());
  CHECK(tp_level() == 11);
}

// The app answers an evolve dialog before replaying the minutes it sat open
// (replaying them first would wear the bars and refuse it). The resume that
// follows re-reads the store, so the answer must survive it.
static void an_answer_survives_the_resume_after_it() {
  tp_seed_random(11);
  uint32_t ms = 1000;
  tp_tick(ms);
  tp_choose_starter(258);
  for (int i = 0; i < 20000 && !tp_wants_evolve(); i++) {
    ms += 60000;
    g_fake_epoch += 60;
    tp_tick(ms);
    if (tp_sleeping()) {
      if (tp_energy() >= 95) tp_toggle_light();
      continue;
    }
    if (tp_energy() < 50) { tp_toggle_light(); continue; }
    if (tp_fullness() < 80) tp_feed_berry(0);
    if (tp_hygiene() < 80) tp_clean();
    if (tp_joy() < 80) tp_caress();
  }
  CHECK(tp_wants_evolve() == 1);
  const std::vector<uint8_t> offered = exportState();
  const uint32_t opened = ms;
  const int64_t openedEpoch = g_fake_epoch;

  ms += 180000;  // three minutes with the dialog open
  g_fake_epoch += 180;
  tp_set_clock(ms);
  tp_evolve();
  tp_resume(ms);
  tp_tick(ms + 100);
  CHECK(tp_species_id() == 259);
  CHECK(tp_evolving_now() == 1);

  g_fake_epoch = openedEpoch;
  tp_import_state(offered.data(), (int)offered.size());
  tp_resume(opened);
  tp_tick(opened + 100);
  CHECK(tp_wants_evolve() == 1);
  g_fake_epoch += 180;
  tp_set_clock(opened + 180000);
  tp_decline_evolve();
  tp_resume(opened + 180000);
  tp_tick(opened + 180100);
  CHECK(tp_wants_evolve() == 0);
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

// The notice must come when the offline rules really drop a bar, and not before.
static int lowest() {
  int low = tp_fullness();
  for (int v : {tp_joy(), tp_energy(), tp_hygiene()}) low = v < low ? v : low;
  return low;
}

static void need_matches_the_offline_rules(int64_t start) {
  tp_resume(1000);  // forget whatever the previous run left
  g_fake_epoch = start;
  tp_import_state(nullptr, 0);
  tp_resume(1000);
  tp_tick(1000);
  CHECK(tp_awaiting_starter() == 1);
  CHECK(tp_minutes_until_need(25) == -1);  // nobody to care for yet
  tp_choose_starter(258);
  const int hatch = tp_minutes_until_need(25);
  CHECK(tp_is_egg() == 1 && hatch >= 1 && hatch <= 3);
  g_fake_epoch += 180;
  tp_resume(181000);
  CHECK(tp_is_egg() == 0);

  const int n = tp_minutes_until_need(25);
  const std::vector<uint8_t> blob = exportState();
  const int64_t left = g_fake_epoch;
  CHECK(n >= 2);

  g_fake_epoch = left + (n - 1) * 60;
  tp_resume(200000);
  CHECK(lowest() >= 25);

  g_fake_epoch = left;
  tp_import_state(blob.data(), (int)blob.size());
  tp_resume(300000);
  g_fake_epoch = left + n * 60;
  tp_resume(400000);
  CHECK(lowest() < 25);
  CHECK(tp_minutes_until_need(25) == 0);  // already low

  tp_toggle_light();
  CHECK(tp_sleeping() == 1 && tp_minutes_until_need(25) == -1);
}

// The glue formats into 64-byte buffers: every string must fit with what goes
// into it, or an accented letter is cut in half.
static void texts_fit_their_buffers() {
  for (int lang = 0; lang < LANG_COUNT; ++lang) {
    setLang((Lang)lang);
    for (int id = 0; id < STR_COUNT; ++id) {
      const char *s = T((StrId)id);
      const size_t room = std::strstr(s, "%s") ? 24 : 8;
      if (std::strlen(s) + room >= 64) {
        std::printf("  too long [%d][%d] %s\n", lang, id, s);
        g_failures++;
      }
    }
  }
  setLang((Lang)0);
  CHECK(std::strstr(T(S_PROGRESS), "PROGRESO") != nullptr);
}

// The Spanish row is the one the player reads.
static void spanish_is_written_properly() {
  setLang((Lang)0);
  CHECK(std::strcmp(T(S_EVO_LABEL), "EVOLUCI\xC3\x93N") == 0);
  CHECK(std::strstr(T(S_NEEDS_BATH), "ba\xC3\xB1o") != nullptr);
}

int main(int argc, char **argv) {
  if (argc != 3) {
    std::printf("usage: core_test write|read|away|back <save file>\n");
    return 2;
  }
  std::printf("core_test %s\n", argv[1]);
  if (std::strcmp(argv[1], "write") == 0) writePhase(argv[2]);
  else if (std::strcmp(argv[1], "read") == 0) readPhase(argv[2]);
  else if (std::strcmp(argv[1], "need-day") == 0)
    need_matches_the_offline_rules(1765000000 + 5 * 3600);   // 10:00 UTC
  else if (std::strcmp(argv[1], "need-night") == 0)
    need_matches_the_offline_rules(1765000000 + 18 * 3600);  // 23:00 UTC
  else if (std::strcmp(argv[1], "texts") == 0) {
    texts_fit_their_buffers();
    spanish_is_written_properly();
  }
  else if (std::strcmp(argv[1], "late") == 0) a_late_goodbye_is_not_already_over();
  else if (std::strcmp(argv[1], "live") == 0) open_time_counts_once();
  else if (std::strcmp(argv[1], "frozen") == 0) an_answer_survives_the_resume_after_it();
  else if (std::strcmp(argv[1], "away") == 0) absence_is_applied_once(argv[2]);
  else killed_process_matches(argv[2]);
  std::printf(g_failures ? "  %d FAILED\n" : "  OK\n", g_failures);
  return g_failures ? 1 : 0;
}
