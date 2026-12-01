const form = $('#login-form');
const setError = (id, msg) => { $('#' + id + '-error').textContent = msg; $('#' + id).setAttribute('aria-invalid', !!msg); };

form.addEventListener('submit', async e => {
  e.preventDefault();
  const email = $('#email').value.trim(), password = $('#password').value;
  $('#form-alert').hidden = true;
  setError('email', /^\S+@\S+\.\S+$/.test(email) ? '' : 'Enter a valid email address.');
  setError('password', password.length >= 6 ? '' : 'Password must be at least 6 characters.');
  if ($$('[aria-invalid="true"]', form).length) return;

  const btn = $('button[type=submit]', form); btn.disabled = true;
  try {
    API.setUser(await API.login(email, password));
    const next = new URLSearchParams(location.search).get('next');
    location.href = /^[\w-]+\.html(\?[\w=&-]*)?$/.test(next || '') ? next : 'marketplace.html';
  } catch (err) {
    $('#form-alert').textContent = err.message; $('#form-alert').hidden = false;
  } finally { btn.disabled = false; }
});
