const me = API.user();
if (!me) location.replace('login.html?next=transactions.html');

const fmtDate = d => new Intl.DateTimeFormat('en-GB', {dateStyle:'medium', timeStyle:'short'}).format(new Date(d));
const label = s => s.charAt(0) + s.slice(1).toLowerCase();
let all = [], filter = 'all';

// Type is decided by who the logged-in user is in each row (one account can buy and sell).
const typeOf = t => t.buyer === me.username ? 'buy' : 'sell';

function render() {
  const done = all.filter(t => t.status === 'COMPLETED');
  $('#stat-spent').textContent  = money(done.filter(t => typeOf(t) === 'buy').reduce((s, t) => s + t.price, 0));
  $('#stat-earned').textContent = money(done.filter(t => typeOf(t) === 'sell').reduce((s, t) => s + t.price, 0));
  $('#stat-count').textContent  = all.length;

  const rows = all.filter(t => filter === 'all' || typeOf(t) === filter);
  $('#rows').innerHTML = rows.length ? rows.map(t => {
    const buy = typeOf(t) === 'buy';
    return `<tr>
      <td class="when">${fmtDate(t.createdAt)}</td>
      <td><strong>${esc(t.itemName)}</strong><div class="muted">${esc(t.condition)}</div></td>
      <td><span class="badge ${buy ? 'badge-buy' : 'badge-sell'}">${buy ? 'Bought' : 'Sold'}</span></td>
      <td>${esc(buy ? t.seller : t.buyer)}</td>
      <td>${esc(label(t.status))}</td>
      <td class="num ${buy ? '' : 'amount-in'}">${buy ? '−' : '+'}${money(t.price)}</td>
    </tr>`;
  }).join('') : `<tr><td colspan="6" class="empty">${all.length ? 'Nothing in this view.' : 'No transactions yet. <a href="marketplace.html">Browse the market</a>.'}</td></tr>`;
}

$('#tabs').addEventListener('click', e => {
  const b = e.target.closest('[data-f]'); if (!b) return;
  filter = b.dataset.f;
  $$('#tabs .chip').forEach(c => c.setAttribute('aria-pressed', c === b));
  render();
});

if (me) API.transactions().then(list => { all = list; render(); }).catch(err => {
  if (err.status === 401) return location.replace('login.html?next=transactions.html');
  $('#rows').innerHTML = `<tr><td colspan="6" class="empty">Could not load transactions: ${esc(err.message)}</td></tr>`;
});
