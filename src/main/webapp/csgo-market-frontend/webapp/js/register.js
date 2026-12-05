const form = $('#register-form');

const rules = {
  username: v => /^\w{3,20}$/.test(v) ? '' : 'Use 3–20 characters: letters, numbers or underscore.',
  email:    v => /^\S+@\S+\.\S+$/.test(v) ? '' : 'Enter a valid email address.',
  password: v => v.length >= 8 && /[A-Za-z]/.test(v) && /\d/.test(v) ? '' : 'Use at least 8 characters, with a letter and a number.',
  confirm:  v => v === $('#password').value ? '' : 'Passwords do not match.'
};

const setError = (id, msg) => { $('#' + id + '-error').textContent = msg; $('#' + id).setAttribute('aria-invalid', !!msg); };

// Clear a field's error as soon as the user edits it.
Object.keys(rules).forEach(id => $('#' + id).addEventListener('input', () => setError(id, '')));

$('#show-pw').addEventListener('change', e => {
  $('#password').type = $('#confirm').type = e.target.checked ? 'text' : 'password';
});

form.addEventListener('submit', async e => {
  e.preventDefault();
  $('#form-alert').hidden = true;

  const data = {
    username: $('#username').value.trim(),
    email:    $('#email').value.trim(),
    password: $('#password').value
  };
  const values = {...data, confirm: $('#confirm').value};
  Object.entries(rules).forEach(([id, check]) => setError(id, check(values[id])));
  const firstBad = $('[aria-invalid="true"]', form);
  if (firstBad) { firstBad.focus(); return; }

  const btn = $('button[type=submit]', form); btn.disabled = true;
  try {
    API.setUser(await API.register(data));
    const next = new URLSearchParams(location.search).get('next');
    location.href = /^[\w-]+\.html(\?[\w=&-]*)?$/.test(next || '') ? next : 'marketplace.html';
  } catch (err) {
    if (err.status === 409) { setError('username', err.message); $('#username').focus(); }
    else { $('#form-alert').textContent = err.message; $('#form-alert').hidden = false; }
  } finally { btn.disabled = false; }
});
