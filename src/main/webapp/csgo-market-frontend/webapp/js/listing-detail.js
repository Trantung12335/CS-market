const listingId = new URLSearchParams(location.search).get('id');
const root = $('#detail');
const dlg = $('#confirm');
let current = null;

function buyControl(l) {
  const user = API.user();
  if (l.status === 'SOLD')               return '<button class="btn btn-block" disabled>Sold</button>';
  if (!user)                             return `<a class="btn btn-primary btn-block" href="login.html?next=${encodeURIComponent('listing-detail.html?id=' + l.id)}">Log in to buy</a>`;
  if (user.username === l.seller)        return '<button class="btn btn-block" disabled>This is your listing</button>';
  return '<button class="btn btn-primary btn-block" id="buy">Purchase</button>';
}

function render(l) {
  current = l;
  const w = WEAR.find(x => x.code === wearCode(l.wear));
  document.title = l.name + ' · CSGO Market';
  root.innerHTML = `
    <div class="detail">
      <div class="hero"><div class="thumb" aria-hidden="true">${esc(l.name.split(' ')[0].replace('★', ''))}</div></div>
      <div class="detail-info">
        <section class="panel">
          <h1>${esc(l.name)}</h1>
          <p class="muted">${esc(l.condition)}</p>
          <p class="price-lg">${money(l.price)}</p>
          <div id="buy-area">${buyControl(l)}</div>
          <p class="notice" id="buy-msg" role="alert" hidden></p>
        </section>

        <section class="panel">
          <h2>Float</h2>
          <div class="float-bar float-lg" role="img" aria-label="Wear ${l.wear.toFixed(6)}, ${w.name}">
            <span class="float-marker" style="left:${Math.min(l.wear, 1) * 100}%"></span>
            <span class="tick" style="left:7%"></span><span class="tick" style="left:15%"></span>
            <span class="tick" style="left:38%"></span><span class="tick" style="left:45%"></span>
          </div>
          <div class="float-scale"><span>0</span><span>0.07</span><span>0.15</span><span>0.38</span><span>0.45</span><span>1</span></div>
          <p class="float-value">${l.wear.toFixed(10)} <span class="badge">${w.code}</span></p>
        </section>

        <section class="panel">
          <h2>Details</h2>
          <dl class="specs">
            <dt>Category</dt><dd>${esc(l.category)}</dd>
            <dt>Exterior</dt><dd>${esc(w.name)}</dd>
            <dt>Seller</dt><dd>${esc(l.seller)}</dd>
            <dt>Status</dt><dd>${l.status === 'SOLD' ? 'Sold' : 'Available'}</dd>
          </dl>
        </section>
      </div>
    </div>`;
  const buy = $('#buy');
  if (buy) buy.onclick = () => {
    $('#confirm-text').textContent = `Buy ${current.name} (${current.condition}) for ${money(current.price)}?`;
    dlg.showModal();
  };
}

function showMsg(text) { const m = $('#buy-msg'); m.textContent = text; m.hidden = !text; }

dlg.addEventListener('close', async () => {
  if (dlg.returnValue !== 'ok') return;
  const buy = $('#buy'); buy.disabled = true; showMsg('');
  try {
    await API.purchase(current.id);
    $('#buy-area').innerHTML = '<a class="btn btn-primary btn-block" href="transactions.html">Purchase complete. View transactions</a>';
    current.status = 'SOLD';
  } catch (err) {
    if (err.status === 409) { render({...current, status: 'SOLD'}); showMsg('Someone else just bought this item.'); }
    else if (err.status === 401) location.href = 'login.html?next=' + encodeURIComponent('listing-detail.html?id=' + current.id);
    else { buy.disabled = false; showMsg(err.message); }
  }
});

(async () => {
  if (!listingId) { root.innerHTML = '<p class="empty">No listing selected. <a href="marketplace.html">Browse the market</a>.</p>'; return; }
  try { render(await API.listing(listingId)); }
  catch (err) {
    root.innerHTML = `<p class="empty">${err.status === 404 ? 'This listing does not exist or was removed.' : 'Could not load listing: ' + esc(err.message)} <a href="marketplace.html">Back to market</a></p>`;
  }
})();