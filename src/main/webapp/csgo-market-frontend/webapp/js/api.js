// Single place that talks to the backend. Flip USE_MOCK to false when the Servlets are ready.
const API = {
  USE_MOCK: false,
  BASE: '/csmarket/api',   // the app runs at /csmarket (see META-INF/context.xml)

  async request(path, options = {}) {
    const res = await fetch(this.BASE + path, {
      credentials: 'same-origin',
      headers: {'Content-Type': 'application/json'},
      ...options
    });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) throw Object.assign(new Error(data.message || 'Request failed (' + res.status + ')'), {status: res.status});
    return data;
  },

  // ---------- auth ----------
  async login(email, password) {
    if (!this.USE_MOCK) return this.request('/auth/login', {method:'POST', body:JSON.stringify({email, password})});
    const username = email.split('@')[0];
    const pw = JSON.parse(sessionStorage.getItem('csgo_pw') || '{}');   // mock only: a real server stores a BCrypt hash
    if (password !== (pw[username] || 'demo123')) throw new Error('Email or password is incorrect.');
    let u = this._users().find(x => x.username === username);
    if (!u) {   // demo convenience: any new email gets an account so the profile page has data
      const extra = JSON.parse(sessionStorage.getItem('csgo_newusers') || '[]');
      u = {username, email, role: 'MEMBER', joinedAt: new Date().toISOString()};
      extra.push(u); sessionStorage.setItem('csgo_newusers', JSON.stringify(extra));
    }
    if (u.status === 'SUSPENDED') throw Object.assign(new Error('This account has been suspended.'), {status: 403});
    return {username, role: u.role};
  },

  async register(data) {
    if (!this.USE_MOCK) return this.request('/auth/register', {method:'POST', body:JSON.stringify(data)});
    if (this._users().some(u => u.username.toLowerCase() === data.username.toLowerCase()))
      throw Object.assign(new Error('That username is already taken.'), {status: 409});
    const extra = JSON.parse(sessionStorage.getItem('csgo_newusers') || '[]');
    extra.push({username: data.username, email: data.email, role: 'MEMBER', joinedAt: new Date().toISOString()});
    sessionStorage.setItem('csgo_newusers', JSON.stringify(extra));
    const pw = JSON.parse(sessionStorage.getItem('csgo_pw') || '{}');
    pw[data.username] = data.password;
    sessionStorage.setItem('csgo_pw', JSON.stringify(pw));
    return {username: data.username, role: 'MEMBER'};
  },

  // ---------- listings ----------
  async listings(f) {
    if (!this.USE_MOCK) return this.request('/listings?' + new URLSearchParams(f));
    const sold = this._sold();
    const r = this._db().filter(l =>
      !sold.has(l.id) && !this._removed().has(l.id) &&
      (!f.category || l.category === f.category) &&
      (!f.q || l.name.toLowerCase().includes(f.q.toLowerCase())) &&
      (f.min === '' || l.price >= +f.min) &&
      (f.max === '' || l.price <= +f.max) &&
      (!f.wear || f.wear.split(',').includes(wearCode(l.wear))));
    const sorts = {price_asc:(a,b)=>a.price-b.price, price_desc:(a,b)=>b.price-a.price, wear_asc:(a,b)=>a.wear-b.wear, wear_desc:(a,b)=>b.wear-a.wear, newest:(a,b)=>b.id-a.id};
    return r.sort(sorts[f.sort] || sorts.newest);
  },

  async listing(id) {
    if (!this.USE_MOCK) return this.request('/listings/' + encodeURIComponent(id));
    const l = this._db().find(x => x.id === +id);
    if (!l) throw Object.assign(new Error('Listing not found.'), {status: 404});
    return {...l, status: this._status(l.id)};
  },

  async myListings() {
    if (!this.USE_MOCK) return this.request('/listings/mine');
    const me = this._need();
    return this._db().filter(l => l.seller === me.username)
      .map(l => ({...l, status: this._status(l.id)}))
      .sort((a, b) => b.id - a.id);
  },

  // data = {name, category, wear, price}. The server derives the exterior (condition) from wear.
  async createListing(d) {
    if (!this.USE_MOCK) return this.request('/listings', {method:'POST', body:JSON.stringify(d)});
    const me = this._need(), db = this._db();
    const l = {id: Math.max(0, ...db.map(x => x.id)) + 1, name: d.name, category: d.category,
               condition: wearInfo(d.wear).name, wear: d.wear, price: d.price, seller: me.username};
    db.push(l); this._save(db);
    return {id: l.id};
  },

  async updateListing(id, d) {
    if (!this.USE_MOCK) return this.request('/listings/' + encodeURIComponent(id), {method:'PUT', body:JSON.stringify(d)});
    const {db, l} = this._owned(id);
    Object.assign(l, {name: d.name, category: d.category, wear: d.wear, price: d.price, condition: wearInfo(d.wear).name});
    this._save(db);
    return {id: l.id};
  },

  async deleteListing(id) {
    if (!this.USE_MOCK) return this.request('/listings/' + encodeURIComponent(id), {method:'DELETE'});
    const {db, l} = this._owned(id);
    this._save(db.filter(x => x.id !== l.id));
    return {};
  },

  // ---------- transactions ----------
  async purchase(listingId) {
    if (!this.USE_MOCK) return this.request('/transactions', {method:'POST', body:JSON.stringify({listingId})});
    const me = this.user();
    if (!me) throw Object.assign(new Error('Log in to buy this item.'), {status: 401});
    const sold = this._sold();
    if (sold.has(+listingId)) throw Object.assign(new Error('Someone else just bought this item.'), {status: 409});
    if (this._removed().has(+listingId)) throw Object.assign(new Error('This listing is no longer available.'), {status: 409});
    const l = this._db().find(x => x.id === +listingId);
    sold.add(l.id);
    sessionStorage.setItem('csgo_sold', JSON.stringify([...sold]));
    const stored = JSON.parse(sessionStorage.getItem('csgo_tx') || '[]');
    stored.push({id: Date.now(), itemName: l.name, condition: l.condition, price: l.price,
                 buyer: me.username, seller: l.seller, status: 'COMPLETED', createdAt: new Date().toISOString()});
    sessionStorage.setItem('csgo_tx', JSON.stringify(stored));
    return {transactionId: stored[stored.length - 1].id};
  },

  async transactions() {
    if (!this.USE_MOCK) return this.request('/transactions/mine');
    const me = this._need();
    const stored = JSON.parse(sessionStorage.getItem('csgo_tx') || '[]');
    return [...SEED_TX, ...stored]
      .filter(t => t.buyer === me.username || t.seller === me.username)
      .sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt));
  },

  // ---------- profile (always the logged-in user; the server reads the user from the session) ----------
  async profile() {
    if (!this.USE_MOCK) return this.request('/profile');
    const me = this._need(), u = this._users().find(x => x.username === me.username);
    if (!u) throw Object.assign(new Error('Account not found.'), {status: 404});
    return u;
  },

  async updateProfile(d) {                  // d = {email}; username cannot change
    if (!this.USE_MOCK) return this.request('/profile', {method:'PUT', body:JSON.stringify(d)});
    const me = this._need();
    if (this._users().some(u => u.username !== me.username && u.email.toLowerCase() === d.email.toLowerCase()))
      throw Object.assign(new Error('That email is already in use.'), {status: 409});
    const emails = JSON.parse(sessionStorage.getItem('csgo_emails') || '{}');
    emails[me.username] = d.email;
    sessionStorage.setItem('csgo_emails', JSON.stringify(emails));
    return {};
  },

  async changePassword(d) {                 // d = {currentPassword, newPassword}
    if (!this.USE_MOCK) return this.request('/profile/password', {method:'PUT', body:JSON.stringify(d)});
    const me = this._need(), pw = JSON.parse(sessionStorage.getItem('csgo_pw') || '{}');
    if (d.currentPassword !== (pw[me.username] || 'demo123'))
      throw Object.assign(new Error('Current password is incorrect.'), {status: 403});
    pw[me.username] = d.newPassword;
    sessionStorage.setItem('csgo_pw', JSON.stringify(pw));
    return {};
  },

  // ---------- reports ----------
  // d = {listingId, reason, details}
  async createReport(d) {
    if (!this.USE_MOCK) return this.request('/reports', {method:'POST', body:JSON.stringify(d)});
    const me = this._need(), l = this._db().find(x => x.id === +d.listingId);
    if (!l) throw Object.assign(new Error('Listing not found.'), {status: 404});
    const all = this._reports();
    if (all.some(r => r.listingId === l.id && r.reporter === me.username && r.status === 'OPEN'))
      throw Object.assign(new Error('You have already reported this listing.'), {status: 409});
    all.push({id: Math.max(0, ...all.map(r => r.id)) + 1, listingId: l.id, listingName: l.name, reporter: me.username,
              reason: d.reason, details: d.details || '', status: 'OPEN', createdAt: new Date().toISOString()});
    sessionStorage.setItem('csgo_reports', JSON.stringify(all));
    return {};
  },

  // ---------- admin (the server must enforce ADMIN on every /api/admin/* route) ----------
  async adminUsers() {
    if (!this.USE_MOCK) return this.request('/admin/users');
    this._needAdmin();
    return this._users();
  },

  async adminListings() {
    if (!this.USE_MOCK) return this.request('/admin/listings');
    this._needAdmin();
    return this._db().map(l => ({...l, status: this._status(l.id)})).sort((a, b) => b.id - a.id);
  },

  async adminReports() {
    if (!this.USE_MOCK) return this.request('/admin/reports');
    this._needAdmin();
    const open = r => r.status === 'OPEN' ? 0 : 1;
    return this._reports().sort((a, b) => open(a) - open(b) || new Date(b.createdAt) - new Date(a.createdAt));
  },

  async setUserStatus(username, status) {   // status: ACTIVE | SUSPENDED
    if (!this.USE_MOCK) return this.request('/admin/users/' + encodeURIComponent(username) + '/status', {method:'PUT', body:JSON.stringify({status})});
    this._needAdmin();
    const u = this._users().find(x => x.username === username);
    if (!u) throw Object.assign(new Error('User not found.'), {status: 404});
    if (u.role === 'ADMIN') throw Object.assign(new Error('Administrator accounts cannot be suspended.'), {status: 409});
    const s = new Set(JSON.parse(sessionStorage.getItem('csgo_suspended') || '[]'));
    status === 'SUSPENDED' ? s.add(username) : s.delete(username);
    sessionStorage.setItem('csgo_suspended', JSON.stringify([...s]));
    return {};
  },

  async setListingStatus(id, status) {      // status: REMOVED | AVAILABLE
    if (!this.USE_MOCK) return this.request('/admin/listings/' + encodeURIComponent(id), {method:'PUT', body:JSON.stringify({status})});
    this._needAdmin();
    if (!this._db().some(x => x.id === +id)) throw Object.assign(new Error('Listing not found.'), {status: 404});
    if (this._sold().has(+id)) throw Object.assign(new Error('Sold listings cannot be changed.'), {status: 409});
    const r = this._removed();
    status === 'REMOVED' ? r.add(+id) : r.delete(+id);
    sessionStorage.setItem('csgo_removed', JSON.stringify([...r]));
    return {};
  },

  // Deletes all unsold listings of a SUSPENDED seller (with their reports). SOLD listings stay.
  async deleteUserListings(username) {
    if (!this.USE_MOCK) return this.request('/admin/users/' + encodeURIComponent(username) + '/listings', {method:'DELETE'});
    this._needAdmin();
    const u = this._users().find(x => x.username === username);
    if (!u) throw Object.assign(new Error('User not found.'), {status: 404});
    if (u.status !== 'SUSPENDED') throw Object.assign(new Error('Suspend this user first.'), {status: 409});
    const sold = this._sold(), db = this._db();
    const gone = new Set(db.filter(l => l.seller === username && !sold.has(l.id)).map(l => l.id));
    this._save(db.filter(l => !gone.has(l.id)));
    sessionStorage.setItem('csgo_reports', JSON.stringify(this._reports().filter(r => !gone.has(r.listingId))));
    sessionStorage.setItem('csgo_removed', JSON.stringify([...this._removed()].filter(id => !gone.has(id))));
    return {deleted: gone.size};
  },

  async resolveReport(id, action) {         // action: REMOVE_LISTING | DISMISS
    if (!this.USE_MOCK) return this.request('/admin/reports/' + encodeURIComponent(id), {method:'PUT', body:JSON.stringify({action})});
    this._needAdmin();
    const all = this._reports(), rep = all.find(x => x.id === +id);
    if (!rep) throw Object.assign(new Error('Report not found.'), {status: 404});
    if (rep.status !== 'OPEN') throw Object.assign(new Error('This report was already reviewed.'), {status: 409});
    if (action === 'REMOVE_LISTING') {
      try { await this.setListingStatus(rep.listingId, 'REMOVED'); }
      catch (e) { throw Object.assign(new Error('This item was already sold, so it cannot be removed. Dismiss the report instead.'), {status: 409}); }
      all.filter(r => r.listingId === rep.listingId && r.status === 'OPEN').forEach(r => r.status = 'RESOLVED');
    } else rep.status = 'DISMISSED';
    sessionStorage.setItem('csgo_reports', JSON.stringify(all));
    return {};
  },

  // ---------- session (mock only; the real app uses the server session) ----------
  user()    { try { return JSON.parse(sessionStorage.getItem('csgo_user')); } catch { return null; } },
  setUser(u){ sessionStorage.setItem('csgo_user', JSON.stringify(u)); },
  logout()  {
    sessionStorage.removeItem('csgo_user');
    // keepalive: the request still finishes when the page reloads right after this call
    if (!this.USE_MOCK) fetch(this.BASE + '/auth/logout', {method: 'POST', credentials: 'same-origin', keepalive: true});
  },

  // ---------- mock helpers ----------
  _need() {
    const u = this.user();
    if (!u) throw Object.assign(new Error('Log in to continue.'), {status: 401});
    return u;
  },
  _db()      { try { return JSON.parse(sessionStorage.getItem('csgo_listings')) || MOCK_LISTINGS.map(l => ({...l})); } catch { return MOCK_LISTINGS.map(l => ({...l})); } },
  _save(arr) { sessionStorage.setItem('csgo_listings', JSON.stringify(arr)); },
  _sold()    { try { return new Set(JSON.parse(sessionStorage.getItem('csgo_sold')) || []); } catch { return new Set(); } },
  _removed() { try { return new Set(JSON.parse(sessionStorage.getItem('csgo_removed')) || []); } catch { return new Set(); } },
  _status(id) { return this._removed().has(id) ? 'REMOVED' : this._sold().has(id) ? 'SOLD' : 'AVAILABLE'; },
  _users() {
    const s = new Set(JSON.parse(sessionStorage.getItem('csgo_suspended') || '[]'));
    const extra = JSON.parse(sessionStorage.getItem('csgo_newusers') || '[]');
    const emails = JSON.parse(sessionStorage.getItem('csgo_emails') || '{}');
    return [...MOCK_USERS, ...extra].map(u => ({...u, email: emails[u.username] || u.email, status: s.has(u.username) ? 'SUSPENDED' : 'ACTIVE'}));
  },
  _reports() { try { return JSON.parse(sessionStorage.getItem('csgo_reports')) || SEED_REPORTS.map(r => ({...r})); } catch { return SEED_REPORTS.map(r => ({...r})); } },
  _needAdmin() {
    const u = this._need();
    if (u.role !== 'ADMIN') throw Object.assign(new Error('Administrator access required.'), {status: 403});
    return u;
  },
  _owned(id) {
    const me = this._need(), db = this._db(), l = db.find(x => x.id === +id);
    if (!l) throw Object.assign(new Error('Listing not found.'), {status: 404});
    if (l.seller !== me.username) throw Object.assign(new Error('You can only change your own listings.'), {status: 403});
    if (this._removed().has(l.id)) throw Object.assign(new Error('Removed listings cannot be changed.'), {status: 409});
    if (this._sold().has(l.id)) throw Object.assign(new Error('Sold listings cannot be changed.'), {status: 409});
    return {db, l};
  }
};
