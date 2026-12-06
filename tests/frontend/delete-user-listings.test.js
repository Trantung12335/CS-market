// Tests the demo (mock) version of API.deleteUserListings.
// Run: node --test "tests/frontend/*.test.js"
const test = require('node:test');
const assert = require('node:assert');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');

const JS = path.join(__dirname, '../../src/main/webapp/csgo-market-frontend/webapp/js');

// Load mock-data.js, utils.js and api.js like the browser does, with a fake sessionStorage.
function loadApi() {
  const store = new Map();
  const sessionStorage = {
    getItem: k => (store.has(k) ? store.get(k) : null),
    setItem: (k, v) => store.set(k, String(v)),
    removeItem: k => store.delete(k)
  };
  const ctx = vm.createContext({sessionStorage, console, Intl});
  for (const f of ['mock-data.js', 'utils.js', 'api.js']) {
    vm.runInContext(fs.readFileSync(path.join(JS, f), 'utf8'), ctx, {filename: f});
  }
  const API = vm.runInContext('API', ctx);
  API.USE_MOCK = true;                                 // test the demo version, not the real server
  API.setUser({username: 'admin', role: 'ADMIN'});
  return {API, store};
}

const ids = list => list.map(l => l.id);

test('refused while the user is ACTIVE', async () => {
  const {API} = loadApi();
  await assert.rejects(API.deleteUserListings('nova'), {status: 409, message: 'Suspend this user first.'});
});

test('refused for an unknown user', async () => {
  const {API} = loadApi();
  await assert.rejects(API.deleteUserListings('nobody'), {status: 404});
});

test('refused for a member', async () => {
  const {API} = loadApi();
  API.setUser({username: 'kiro', role: 'MEMBER'});
  await assert.rejects(API.deleteUserListings('nova'), {status: 403});
});

test('deletes unsold listings, keeps sold ones', async () => {
  const {API, store} = loadApi();
  API.setUser({username: 'kiro', role: 'MEMBER'});
  await API.purchase(1);                              // nova's listing 1 is now SOLD
  API.setUser({username: 'admin', role: 'ADMIN'});
  await API.setUserStatus('nova', 'SUSPENDED');
  await API.setListingStatus(11, 'REMOVED');          // nova's listing 11 is REMOVED

  assert.strictEqual((await API.deleteUserListings('nova')).deleted, 2);   // 6 and 11
  const left = ids(await API.adminListings());
  assert.ok(!left.includes(6) && !left.includes(11));
  assert.strictEqual((await API.adminListings()).find(l => l.id === 1).status, 'SOLD');
  assert.ok(!JSON.parse(store.get('csgo_removed')).includes(11));
});

test('deletes the reports of the deleted listings', async () => {
  const {API} = loadApi();
  await API.setUserStatus('kiro', 'SUSPENDED');
  await API.deleteUserListings('kiro');               // report 2 is on kiro's listing 7
  assert.ok(!(await API.adminReports()).some(r => r.id === 2));
});

test('a 2nd delete finds nothing', async () => {
  const {API} = loadApi();
  await API.setUserStatus('linh', 'SUSPENDED');
  assert.strictEqual((await API.deleteUserListings('linh')).deleted, 2);
  assert.strictEqual((await API.deleteUserListings('linh')).deleted, 0);
});
