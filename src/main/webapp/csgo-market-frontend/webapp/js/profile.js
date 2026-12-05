const me = API.user();
if (!me) location.replace('login.html?next=profile.html');

const fmtMonth = d => new Intl.DateTimeFormat('en-GB', {month:'long', year:'numeric'}).format(new Date(d));
const setError = (id, msg) => { $('#' + id + '-error').textContent = msg; $('#' + id).setAttribute('aria-invalid', !!msg); };
const note = (id, text, ok) => { const el = $('#' + id); el.textContent = text; el.hidden = !text; el.classList.toggle('alert-ok', !!ok); };

const emailRule = v => /^\S+@\S+\.\S+$/.test(v) ? '' : 'Enter a valid email address.';
const pwRules = {
  current: v => v ? '' : 'Enter your current password.',
  newpw:   v => v.length < 8 || !/[A-Za-z]/.test(v) || !/\d/.test(v) ? 'Use at least 8 characters, with a letter and a number.'
                : v === $('#current').value ? 'Choose a password different from the current one.' : '',
  confirm: v => v === $('#newpw').value ? '' : 'Passwords do not match.'
};
$('#email').addEventListener('input', () => setError('email', ''));
Object.keys(pwRules).forEach(id => $('#' + id).addEventListener('input', () => setError(id, '')));

function showProfile(p) {
  $('#p-avatar').textContent = p.username[0].toUpperCase();
  $('#p-name').textContent = p.username;
  $('#p-badges').innerHTML =
    `<span class="badge">${p.role === 'ADMIN' ? 'Administrator' : 'Member'}</span>` +
    `<span class="badge ${badgeClass(p.status)}">${statusLabel(p.status)}</span>`;
  $('#p-since').textContent = 'Member since ' + fmtMonth(p.joinedAt);
  $('#username').value = p.username;
  $('#email').value = p.email;
}

$('#info-form').addEventListener('submit', async e => {
  e.preventDefault(); note('info-msg', '');
  const email = $('#email').value.trim();
  setError('email', emailRule(email));
  if (emailRule(email)) return $('#email').focus();
  const btn = $('button[type=submit]', e.target); btn.disabled = true;
  try { await API.updateProfile({email}); note('info-msg', 'Your information was saved.', true); }
  catch (err) {
    if (err.status === 409) { setError('email', err.message); $('#email').focus(); }
    else if (err.status === 401) location.replace('login.html?next=profile.html');
    else note('info-msg', err.message);
  } finally { btn.disabled = false; }
});

$('#pw-form').addEventListener('submit', async e => {
  e.preventDefault(); note('pw-msg', '');
  const v = {current: $('#current').value, newpw: $('#newpw').value, confirm: $('#confirm').value};
  Object.entries(pwRules).forEach(([id, check]) => setError(id, check(v[id])));
  const bad = $('[aria-invalid="true"]', e.target);
  if (bad) return bad.focus();
  const btn = $('button[type=submit]', e.target); btn.disabled = true;
  try {
    await API.changePassword({currentPassword: v.current, newPassword: v.newpw});
    e.target.reset(); note('pw-msg', 'Your password was updated.', true);
  } catch (err) {
    if (err.status === 403) { setError('current', err.message); $('#current').focus(); }
    else if (err.status === 401) location.replace('login.html?next=profile.html');
    else note('pw-msg', err.message);
  } finally { btn.disabled = false; }
});

(async () => {
  if (!me) return;
  try {
      showProfile(await API.profile());
    $('#state').hidden = true; $('#profile').hidden = false;
  } catch (err) {
    if (err.status === 401) return location.replace('login.html?next=profile.html');
    $('#state').textContent = 'Could not load your profile: ' + err.message;
  }
})();
