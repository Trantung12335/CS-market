// Renders the shared top bar so every page stays in sync.
(function () {
  const here = location.pathname.split('/').pop();
  const links = [['marketplace.html','Market'], ['my-listings.html','My listings'], ['transactions.html','Transactions']];
  const user = API.user();
  const isAdmin = !!user && user.role === 'ADMIN';
  if (isAdmin) links.push(['admin.html', 'Admin']);

  const account = user ? `
    <div class="menu-wrap">
      <button class="avatar" id="avatar-btn" type="button" aria-label="Account menu" aria-haspopup="menu" aria-expanded="false" aria-controls="account-menu">${esc(user.username[0].toUpperCase())}</button>
      <div class="menu" id="account-menu" role="menu" aria-label="Account" hidden>
        <div class="menu-head"><strong>${esc(user.username)}</strong><span class="muted">${isAdmin ? 'Administrator' : 'Member'}</span></div>
        <a role="menuitem" href="profile.html">Profile</a>
        <a role="menuitem" href="my-listings.html">My listings</a>
        <a role="menuitem" href="transactions.html">Transactions</a>
        ${isAdmin ? '<a role="menuitem" href="admin.html">Admin</a>' : ''}
        <hr>
        <button role="menuitem" class="danger" id="logout" type="button">Log out</button>
      </div>
    </div>`
    : `<a class="btn" href="login.html">Log in</a><a class="btn btn-primary" href="register.html">Sign up</a>`;

  $('#topbar').outerHTML = `
  <header class="topbar"><div class="container">
    <a class="logo" href="marketplace.html" aria-label="CSGO Market home">M</a>
    <nav class="nav" aria-label="Main">
      ${links.map(([h, t]) => `<a href="${h}" ${h === here || (h === 'my-listings.html' && here === 'listing-form.html') ? 'class="active" aria-current="page"' : ''}>${t}</a>`).join('')}
    </nav>
    <div class="topbar-right">${account}</div>
  </div></header>`;

  const btn = $('#avatar-btn');
  if (!btn) return;
  const pop = $('#account-menu'), items = $$('[role="menuitem"]', pop);
  const open  = () => { pop.hidden = false; btn.setAttribute('aria-expanded', 'true'); };
  const close = refocus => { pop.hidden = true; btn.setAttribute('aria-expanded', 'false'); if (refocus) btn.focus(); };

  btn.addEventListener('click', () => pop.hidden ? open() : close());
  btn.addEventListener('keydown', e => { if (e.key === 'ArrowDown') { e.preventDefault(); open(); items[0].focus(); } });
  pop.addEventListener('keydown', e => {
    const i = items.indexOf(document.activeElement);
    if (e.key === 'ArrowDown') { e.preventDefault(); items[(i + 1) % items.length].focus(); }
    if (e.key === 'ArrowUp')   { e.preventDefault(); items[(i - 1 + items.length) % items.length].focus(); }
  });
  document.addEventListener('click', e => { if (!pop.hidden && !e.target.closest('.menu-wrap')) close(); });
  document.addEventListener('keydown', e => { if (e.key === 'Escape' && !pop.hidden) close(true); });
  $('#logout').addEventListener('click', () => { API.logout(); location.href = 'marketplace.html'; });
})();
