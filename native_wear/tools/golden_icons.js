// Prints size and checksum of every icon in web/icons.js as its own drawIcon
// paints it, as the literals IconsTest holds. Run from the repo root:
//   node native_wear/tools/golden_icons.js
const fs = require("fs");
const vm = require("vm");

let pixels, w;
const sandbox = {
  rgb565: (v) => {
    const c = (shift, bits) => Math.round(((v >> shift) & bits) * 255 / bits);
    return (0xff000000 | (c(11, 31) << 16) | (c(5, 63) << 8) | c(0, 31)) >>> 0;
  },
  UI: { ink: 0 },
  ctx: {
    fillStyle: 0,
    fillRect(x, y, rw) { for (let i = 0; i < rw; i++) pixels[y * w + x + i] = this.fillStyle; },
  },
};
vm.createContext(sandbox);
vm.runInContext(fs.readFileSync("browser_ver/web/icons.js", "utf8") + ";globalThis.TPIcon = TPIcon;", sandbox);

for (const [name, map] of Object.entries(sandbox.TPIcon)) {
  w = map[0].length;
  pixels = new Array(w * map.length).fill(0);
  sandbox.drawIcon(map, 0, 0, 1);
  const sum = pixels.reduce((s, v, i) => (s + BigInt(v) * BigInt(i + 1)) % (1n << 32n), 0n);
  console.log(`${name} ${w} ${map.length} ${sum}L`);
}
