// The Kotlin tests compare their words and numbers with shared/src/jvmTest/resources/words.json.
// This keeps that file current: it fails if a word in core.js changed and the file was not regenerated.
const { execFileSync } = require('child_process');
const path = require('path');
try {
  execFileSync('node', [path.join(__dirname, '..', 'shared', 'tools', 'export_words.js'), '--check'], { stdio: 'inherit' });
  console.log('words ok');
} catch (e) { process.exit(1); }
