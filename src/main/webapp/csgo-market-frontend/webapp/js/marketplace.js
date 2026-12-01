const state = {q:'', category:'', min:'', max:'', wear:new Set(), sort:'newest'};

function renderCategories() {
  $('#categories').innerHTML = [['', 'All'], ...CATS.map(c => [c, c])].map(([v, t]) =>
    `<button class="subnav-item ${v === state.category ? 'active' : ''}" data-cat="${v}">${t}</button>`).join('');
}

function renderWearChips() {
  $('#wear-chips').innerHTML = WEAR.map(w =>
    `<button class="chip" data-wear="${w.code}" title="${w.name}" aria-pressed="${state.wear.has(w.code)}">${w.code}</button>`).join('');
}

const card = l => `
  <article class="item">
    <a href="listing-detail.html?id=${l.id}" aria-label="${esc(l.name)}, ${esc(l.condition)}, ${money(l.price)}">
      <div class="item-head">
        <div class="item-name">${esc(l.name)}</div>
        <div class="item-cond">${esc(l.condition)}</div>
      </div>
      <div class="thumb" aria-hidden="true">${esc(l.name.split(' ')[0].replace('★',''))}</div>
      <div class="item-body">
        <div class="price-row"><span class="price">${money(l.price)}</span><span class="badge">${wearCode(l.wear)}</span></div>
        <div class="float-bar" role="img" aria-label="Wear ${l.wear.toFixed(4)}"><span class="float-marker" style="left:${Math.min(l.wear, 1) * 100}%"></span></div>
        <div class="meta-row"><strong>${l.wear.toFixed(6)}</strong><span>by ${esc(l.seller)}</span></div>
      </div>
    </a>
  </article>`;

async function load() {
  const grid = $('#grid');
  try {
    const items = await API.listings({...state, wear:[...state.wear].join(',')});
    $('#count').textContent = items.length + (items.length === 1 ? ' listing' : ' listings');
    grid.innerHTML = items.length ? items.map(card).join('')
      : '<p class="empty">No listings match these filters. Try a wider price range or clear the wear filter.</p>';
  } catch (e) {
    grid.innerHTML = `<p class="empty">Could not load listings: ${esc(e.message)}</p>`;
  }
}

$('#categories').addEventListener('click', e => {
  const b = e.target.closest('[data-cat]'); if (!b) return;
  state.category = b.dataset.cat; renderCategories(); load();
});
$('#wear-chips').addEventListener('click', e => {
  const b = e.target.closest('[data-wear]'); if (!b) return;
  state.wear.has(b.dataset.wear) ? state.wear.delete(b.dataset.wear) : state.wear.add(b.dataset.wear);
  renderWearChips(); load();
});
$('#price-chips').addEventListener('click', e => {
  const b = e.target.closest('[data-min]'); if (!b) return;
  $('#min').value = state.min = b.dataset.min; $('#max').value = state.max = b.dataset.max; load();
});
$('#q').addEventListener('input', debounce(e => { state.q = e.target.value.trim(); load(); }));
$('#min').addEventListener('input', debounce(e => { state.min = e.target.value; load(); }));
$('#max').addEventListener('input', debounce(e => { state.max = e.target.value; load(); }));
$('#sort').addEventListener('change', e => { state.sort = e.target.value; load(); });
$('#reset').addEventListener('click', () => {
  Object.assign(state, {q:'', category:'', min:'', max:'', sort:'newest'}); state.wear.clear();
  $('#q').value = $('#min').value = $('#max').value = ''; $('#sort').value = 'newest';
  renderCategories(); renderWearChips(); load();
});

renderCategories(); renderWearChips(); load();
