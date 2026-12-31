import fs from 'fs';
import path from 'path';
const base = path.dirname(new URL(import.meta.url).pathname);
const { load } = await import(base + '/package/compiler.wasm-runtime.js');
const lib = await load(fs.readFileSync(base + '/package/compiler.wasm'));
const compiler = lib.exports.createCompiler();
compiler.setSdk(fs.readFileSync(base + '/package/compile-classlib-teavm.bin'));
compiler.setTeaVMClasslib(fs.readFileSync(base + '/package/runtime-classlib-teavm.bin'));
let errors = 0;
compiler.onDiagnostic(d => {
  if (d.severity === 'error') errors++;
  if (d.severity === 'error' || d.severity === 'warning') console.log(`${d.severity}: ${d.fileName}:${d.lineNumber}: ${d.message}`);
});
function addDir(dir) {
  for (const f of fs.readdirSync(dir)) {
    const p = path.join(dir, f);
    if (fs.statSync(p).isDirectory()) addDir(p);
    else if (p.endsWith('.java')) compiler.addSourceFile(path.basename(p), fs.readFileSync(p, 'utf8'));
  }
}
addDir(base + '/stubs');
addDir('/home/user/Torotonjwka/app/src/main/java/com/ironvanguard/vr');
console.log('COMPILE:', compiler.compile(), 'errors:', errors);
