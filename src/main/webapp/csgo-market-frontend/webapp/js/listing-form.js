const me = API.user();
const editId = new URLSearchParams(location.search).get('id');
const form = $('#listing-form');

const selfUrl = 'listing-form.html' + (editId ? '?id=' + encodeURIComponent(editId) : '');
if (!me) location.replace('login.html?next=' + encodeURIComponent(selfUrl));

CATS.forEach(c => $('#category').insertAdjacentHTML('beforeend', `<option>${esc(c)}</option>`));

const rules = {
  name:     v => v.length >= 3 && v.length <= 60 ? '' : 'Enter a name of 3–60 characters.',
  category: v => v ? '' : 'Choose a category.',
  wear:     v => /^\d*\.?\d+$/.test(v) && +v >= 0 && +v <= 1 ? '' : 'Enter a number from 0 to 1.',
  price:    v => /^\d+(\.\d{1,2})?$/.test(v) && +v > 0 && +v <= 1000000 ? '' : 'Enter a price above 0 with at most 2 decimals.'
};
const setError = (id, msg) => { $('#' + id + '-error').textContent = msg; $('#' + id).setAttribute('aria-invalid', !!msg); };
Object.keys(rules).forEach(id => $('#' + id).addEventListener('input', () => { setError(id, ''); if (id === 'wear') preview(); }));

// Live exterior + float marker, so the seller sees what buyers will see.
function preview() {
  const v = $('#wear').value.trim(), ok = !rules.wear(v);
  $('#exterior').textContent = ok ? wearInfo(+v).name : 'Exterior';
  $('#marker').hidden = !ok;
  if (ok) $('#marker').style.left = (+v * 100) + '%';
}

const showAlert = text => { $('#form-alert').textContent = text; $('#form-alert').hidden = !text; };

form.addEventListener('submit', async e => {
  e.preventDefault(); showAlert('');
  const v = {name: $('#name').value.trim(), category: $('#category').value, wear: $('#wear').value.trim(), price: $('#price').value.trim()};
  Object.entries(rules).forEach(([id, check]) => setError(id, check(v[id])));
  const bad = $('[aria-invalid="true"]', form);
  if (bad) { bad.focus(); return; }

  const btn = $('#save'); btn.disabled = true;
  const data = {name: v.name, category: v.category, wear: +v.wear, price: +v.price};
  try {
    editId ? await API.updateListing(editId, data) : await API.createListing(data);
    location.href = 'my-listings.html';
  } catch (err) {
    if (err.status === 401) return location.replace('login.html?next=' + encodeURIComponent(selfUrl));
    showAlert(err.message); btn.disabled = false;
  }
});

(async () => {
  if (!me || !editId) return;
  $('#form-title').textContent = 'Edit listing';
  $('#save').textContent = 'Save changes';
  document.title = 'Edit listing · CSGO Market';
  try {
    const l = await API.listing(editId);
    if (l.seller !== me.username) throw Object.assign(new Error('You can only edit your own listings.'), {status: 403});
    if (l.status === 'SOLD') throw Object.assign(new Error('Sold listings cannot be edited.'), {status: 409});
    $('#name').value = l.name; $('#category').value = l.category; $('#wear').value = l.wear; $('#price').value = l.price;
    preview();
  } catch (err) {
    showAlert(err.status === 404 ? 'This listing does not exist.' : err.message);
    $$('input, select, #save', form).forEach(el => el.disabled = true);
  }
})();
