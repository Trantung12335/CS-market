const me = API.user();
if (!me) location.replace('login.html?next=my-listings.html');

const dlg = $('#confirm');
let target = null;

const showMsg = text => { $('#msg').textContent = text; $('#msg').hidden = !text; };

function row(l) {
  const open = l.status === 'AVAILABLE';
  return `<tr>
    <td><strong>${esc(l.name)}</strong><div class="muted">${esc(l.condition)}</div></td>
    <td>${esc(l.category)}</td>
    <td class="when">${l.wear.toFixed(6)}</td>
    <td><span class="badge ${badgeClass(l.status)}">${statusLabel(l.status)}</span></td>
    <td class="num">${money(l.price)}</td>
    <td>${open ? `<div class="actions">
      <a class="btn btn-sm" href="listing-form.html?id=${l.id}" aria-label="Edit ${esc(l.name)}">Edit</a>
      <button class="btn btn-sm btn-danger" data-del="${l.id}" aria-label="Delete ${esc(l.name)}">Delete</button>
    </div>` : '<span class="muted">–</span>'}</td>
  </tr>`;
}

let items = [];
function render() {
  $('#rows').innerHTML = items.length ? items.map(row).join('')
    : '<tr><td colspan="6" class="empty">You have not listed anything yet. <a href="listing-form.html">Create your first listing</a>.</td></tr>';
}

async function load() {
  try { items = await API.myListings(); render(); }
  catch (err) {
    if (err.status === 401) return location.replace('login.html?next=my-listings.html');
    $('#rows').innerHTML = `<tr><td colspan="6" class="empty">Could not load listings: ${esc(err.message)}</td></tr>`;
  }
}

$('#rows').addEventListener('click', e => {
  const b = e.target.closest('[data-del]'); if (!b) return;
  target = items.find(l => l.id === +b.dataset.del);
  $('#confirm-text').textContent = `Delete ${target.name} (${money(target.price)})? This cannot be undone.`;
  dlg.showModal();
});

dlg.addEventListener('close', async () => {
  if (dlg.returnValue !== 'ok' || !target) return;
  showMsg('');
  try { await API.deleteListing(target.id); }
  catch (err) { showMsg(err.message); }
  await load();   // always refresh: the item may have just been sold
});

if (me) load();
