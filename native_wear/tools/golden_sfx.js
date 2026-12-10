// Writes what web/audio.js renders for every effect (length and a hash of the
// 16-bit samples), for SynthTest to compare the Kotlin port against. Run from
// the repo root after changing audio.js:
//   node native_wear/tools/golden_sfx.js
const fs = require("fs");
const vm = require("vm");

const sandbox = { navigator: {}, localStorage: { getItem: () => null }, window: {} };
vm.createContext(sandbox);
vm.runInContext(fs.readFileSync("browser_ver/web/audio.js", "utf8"), sandbox);

const count = vm.runInContext("EFFECTS.length", sandbox);
const lines = [];
for (let id = 0; id < count; id++) {
  const samples = vm.runInContext(`noiseState = 0xace1; renderEffect(${id})`, sandbox);
  let hash = 0x811c9dc5;
  for (const s of samples) {
    const v = Math.round(s * 32767) & 0xffff;
    hash = Math.imul(hash ^ (v & 0xff), 0x01000193) >>> 0;
    hash = Math.imul(hash ^ (v >>> 8), 0x01000193) >>> 0;
  }
  lines.push(`${id} ${samples.length} ${hash.toString(16)}`);
}
fs.writeFileSync("native_wear/app/src/test/resources/sfx_golden.txt", lines.join("\n") + "\n");
console.log(`${lines.length} effects`);
