// Writes the draw operations web/scene.js performs, for SceneTest to compare
// the Kotlin port against. Run from the repo root after changing scene.js:
//   node native_wear/tools/golden_scene.js
const fs = require("fs");
const vm = require("vm");

const ops = [];
let shape = null;
const ctx = {
  fillStyle: 0,
  fillRect(x, y, w, h) { ops.push(["rect", x, y, w, h, this.fillStyle]); },
  beginPath() { shape = null; },
  arc(x, y, r) { shape = ["circle", x, y, r]; },
  moveTo(x, y) { shape = ["tri", x, y]; },
  lineTo(x, y) { shape.push(x, y); },
  closePath() {},
  fill() { ops.push([...shape, this.fillStyle]); },
};
const sandbox = {
  ctx,
  rgb565: (v) => v,  // keep colours in 565
  UI: { white: 0xffff },
  TP: { screen: 466 },
  roundRect: (x, y, w, h, r) => { shape = ["rrect", x, y, w, h, r]; },
};
vm.createContext(sandbox);
vm.runInContext(fs.readFileSync("browser_ver/web/scene.js", "utf8"), sandbox);

const cases = [];
for (const h of [0, 5, 6, 7, 8, 12, 17, 18, 19, 20, 23]) cases.push([0, 12345, h, false]);
for (let biome = -1; biome <= 6; biome++) {
  for (const [h, now] of [[12, 987654], [0, 987654], [19, 40000321], [7, 0]]) cases.push([biome, now, h, false]);
}
cases.push([0, 500, 12, true]);  // asleep at noon

let out = "";
for (const [biome, now, h, sleeping] of cases) {
  const night = sandbox.sceneIsNight(h, sleeping);
  ops.length = 0;
  sandbox.drawScene(biome, now, night, h);
  out += `case ${biome} ${now} ${h} ${sleeping ? 1 : 0} ${night ? 1 : 0}\n`;
  for (const op of ops) out += op.join(" ") + "\n";
}
fs.writeFileSync("native_wear/app/src/test/resources/scene_golden.txt", out);
console.log(`${cases.length} cases`);
