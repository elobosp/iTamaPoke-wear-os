// Watch shell only: imports the player's own mons/ files, which they put on
// the device with `adb push` (a watch has no file picker). MainActivity
// serves the app's external files dir at extmons/ and lists it in
// extmons/index.json. Files go through the very same importers the pickers
// use, into the same IndexedDB stores -- nothing is bundled or fetched from
// anywhere else, same "never distributed" rule as sprites.js.

const EXT_SIG_KEY = "tp-extmons-sig";
const EXT_BATCH = 16;   // bounds memory: cries are the big ones

// Returns how many files were imported (0 if nothing new / no folder).
async function importExternalMons() {
  let list;
  try {
    const r = await fetch("extmons/index.json", { cache: "no-store" });
    if (!r.ok) return 0;
    list = await r.json();
  } catch { return 0; }
  if (!Array.isArray(list) || list.length === 0) return 0;

  // Re-importing ~800 files on every launch would be slow and pointless:
  // skip when the folder is exactly what was imported last time.
  const sig = list.map((e) => `${e.name}:${e.size}:${e.mtime}`).join("|");
  if (localStorage.getItem(EXT_SIG_KEY) === sig) return 0;

  let n = 0;
  for (let i = 0; i < list.length; i += EXT_BATCH) {
    const files = [];
    for (const e of list.slice(i, i + EXT_BATCH)) {
      try {
        const res = await fetch("extmons/" + encodeURIComponent(e.name), { cache: "no-store" });
        if (res.ok) files.push(new File([await res.blob()], e.name));
      } catch { /* skip an unreadable file, keep going */ }
    }
    n += await importSpriteFiles(files);
    n += await importCryFiles(files);
    n += await importDexEntryFiles(files);
  }
  localStorage.setItem(EXT_SIG_KEY, sig);
  return n;
}
