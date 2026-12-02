// Run with: node luna/tests/browser-storage.cjs
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const run = new Function('document', 'localStorage',
  fs.readFileSync(path.join(__dirname, '../web/app.js'), 'utf8'));

for (const scenario of ['normal', 'malformed', 'primitive', 'denied', 'quota']) {
  const nodes = {}, buttons = [];
  const notice = { setAttribute() {}, textContent: '' };
  const document = {
    getElementById(id) {
      return nodes[id] ??= { value: id === 'ram' ? '3' : '', options: [0,1,2,3], selectedIndex: 0, textContent: '' };
    },
    querySelector(selector) {
      return selector === '.chips' ? { append(button) { buttons.push(button); } } : notice;
    },
    querySelectorAll() { return buttons; },
    createElement() { return { setAttribute() {} }; },
    body: { classList: { toggle() { return true; } } }
  };
  let stored = scenario === 'malformed' ? '{' : scenario === 'primitive' ? '42' :
    '{"name":"Test","tone":"Funny","language":2,"light":true}';
  const storage = {
    getItem() {
      if (scenario === 'denied') throw Error('denied');
      return stored;
    },
    setItem(key, value) {
      if (['denied','quota'].includes(scenario)) throw Error('unavailable');
      assert.equal(key, 'luna-studio');
      stored = value;
    }
  };
  run(document, storage);
  nodes.name.value = 'Updated';
  nodes.name.oninput();
  assert.equal(nodes.caption.textContent, 'Updated');
  const unavailable = ['denied','quota'].includes(scenario);
  assert.equal(notice.textContent.includes('unavailable'), unavailable);
  if (!unavailable) assert.equal(JSON.parse(stored).name, 'Updated');
  console.log(scenario + ': PASS');
}
