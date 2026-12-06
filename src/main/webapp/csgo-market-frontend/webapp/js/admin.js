const me = API.user();
if (!me) location.replace('login.html?next=admin.html');

const data = {users: [], listings: [], reports: []};
let tab = 'reports';

const fmt   = d => new Intl.DateTimeFormat('en-GB', {dateStyle:'medium'}).format(new Date(d));
const badge = s => `<span class="badge ${badgeClass(s)}">${statusLabel(s)}</span>`;
const dash  = '<span class="muted">–</span>';
const btn   = (act, id, text, danger) => `<button class="btn btn-sm ${danger ? 'btn-danger' : ''}" data-act="${act}" data-id="${esc(id)}">${text}</button>`;
const cell  = (...buttons) => `<td><div class="actions">${buttons.join('') || dash}</div></td>`;
const showMsg = (text, ok) => { $('#msg').textContent = text; $('#msg').hidden = !text; $('#msg').classList.toggle('alert-ok', !!ok); };

const views = {
  reports: {
    head: ['Listing', 'Reported by', 'Reason', 'Date', 'Status', ''],
    empty: 'No reports.',
    rows: () => data.reports.map(r => `<tr>
      <td><a href="listing-detail.html?id=${r.listingId}"><strong>${esc(r.listingName)}</strong></a></td>
      <td>${esc(r.reporter)}</td>
      <td class="stack"><strong>${esc(r.reason)}</strong>${r.details ? `<div class="muted">${esc(r.details)}</div>` : ''}</td>
      <td class="when">${fmt(r.createdAt)}</td>
      <td>${badge(r.status)}</td>
      ${r.status === 'OPEN' ? cell(btn('resolve', r.id, 'Remove listing', true), btn('dismiss', r.id, 'Dismiss')) : cell()}
    </tr>`)
  },
  listings: {
    head: ['Item', 'Seller', 'Status', 'Price', ''],
    empty: 'No listings.',
    rows: () => data.listings.map(l => `<tr>
      <td><strong>${esc(l.name)}</strong><div class="muted">${esc(l.condition)}</div></td>
      <td>${esc(l.seller)}</td>
      <td>${badge(l.status)}</td>
      <td class="num">${money(l.price)}</td>
      ${l.status === 'AVAILABLE' ? cell(btn('remove', l.id, 'Remove', true)) : l.status === 'REMOVED' ? cell(btn('restore', l.id, 'Restore')) : cell()}
    </tr>`)
  },
  users: {
    head: ['User', 'Role', 'Joined', 'Status', ''],
    empty: 'No users.',
    rows: () => data.users.map(u => `<tr>
      <td><strong>${esc(u.username)}</strong><div class="muted">${esc(u.email)}</div></td>
      <td>${esc(statusLabel(u.role))}</td>
      <td class="when">${fmt(u.joinedAt)}</td>
      <td>${badge(u.status)}</td>
      ${u.role === 'ADMIN' ? cell() : u.status === 'ACTIVE' ? cell(btn('suspend', u.username, 'Suspend', true))
        : cell(btn('reactivate', u.username, 'Reactivate'), btn('delete-listings', u.username, 'Delete listings', true))}
    </tr>`)
  }
};

function render() {
  const v = views[tab], rows = v.rows();
  $('#head').innerHTML = '<tr>' + v.head.map(h =>
    `<th${h === 'Price' ? ' class="num"' : ''}>${h || '<span class="sr-only">Actions</span>'}</th>`).join('') + '</tr>';
  $('#rows').innerHTML = rows.length ? rows.join('') : `<tr><td colspan="${v.head.length}" class="empty">${v.empty}</td></tr>`;
  $$('#tabs .chip').forEach(c => c.setAttribute('aria-pressed', c.dataset.tab === tab));
  $('#count-reports').textContent = data.reports.filter(r => r.status === 'OPEN').length;
}

async function load() {
  try {
    [data.users, data.listings, data.reports] = await Promise.all([API.adminUsers(), API.adminListings(), API.adminReports()]);
    $('#state').hidden = true; $('#admin').hidden = false;
    render();
  } catch (err) {
    if (err.status === 401) return location.replace('login.html?next=admin.html');
    $('#admin').hidden = true; $('#state').hidden = false;
    $('#state').textContent = err.status === 403 ? 'You do not have access to this page.' : 'Could not load the admin panel: ' + err.message;
  }
}

$('#tabs').addEventListener('click', e => {
  const b = e.target.closest('[data-tab]'); if (!b) return;
  tab = b.dataset.tab; showMsg(''); render();
});

$('#rows').addEventListener('click', async e => {
  const b = e.target.closest('[data-act]'); if (!b) return;
  const {act, id} = b.dataset;
  if (act === 'delete-listings' && !confirm(`Delete all unsold listings of ${id}? You cannot undo this.`)) return;
  b.disabled = true; showMsg('');
  try {
    if (act === 'delete-listings') {
      const r = await API.deleteUserListings(id);
      showMsg(`Deleted ${r.deleted} listings of ${id}.`, true);
    }
    else if (act === 'suspend' || act === 'reactivate') await API.setUserStatus(id, act === 'suspend' ? 'SUSPENDED' : 'ACTIVE');
    else if (act === 'remove' || act === 'restore')  await API.setListingStatus(+id, act === 'remove' ? 'REMOVED' : 'AVAILABLE');
    else                                             await API.resolveReport(+id, act === 'resolve' ? 'REMOVE_LISTING' : 'DISMISS');
  } catch (err) { showMsg(err.message); }
  await load();   // always refresh: another admin (or a sale) may have changed things
});

if (me) load();
