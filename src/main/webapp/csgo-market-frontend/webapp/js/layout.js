// Renders the shared top bar so every page stays in sync.
(function () {
  const here = location.pathname.split('/').pop();
  const links = [['marketplace.html','Market'], ['my-listings.html','My listings'], ['transactions.html','Transactions']];
  const user = API.user();
  if (user && user.role === 'ADMIN') links.push(['admin.html', 'Admin']);
  $('#topbar').outerHTML = `
  <header class="topbar"><div class="container">
    <a class="logo" href="marketplace.html" aria-label="CSGO Market home">M</a>
    <nav class="nav" aria-label="Main">
      ${links.map(([h, t]) => `<a href="${h}" ${h === here || (h === 'my-listings.html' && here === 'listing-form.html') ? 'class="active" aria-current="page"' : ''}>${t}</a>`).join('')}
    </nav>
    <div class="topbar-right">
      ${user
        ? `<span class="avatar" title="${esc(user.username)}">${esc(user.username[0].toUpperCase())}</span><button class="btn" id="logout">Log out</button>`
        : `<a class="btn" href="login.html">Log in</a><a class="btn btn-primary" href="register.html">Sign up</a>`}
    </div>
  </div></header>`;
  const out = $('#logout');
  if (out) out.onclick = () => { API.logout(); location.reload(); };
})();
