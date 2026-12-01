const $ = (s, el = document) => el.querySelector(s);
const $$ = (s, el = document) => [...el.querySelectorAll(s)];

// Always escape server/user text before putting it in innerHTML (XSS).
const esc = s => String(s).replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const money = n => new Intl.NumberFormat('en-US', {style:'currency', currency:'USD'}).format(n);
const debounce = (fn, ms = 250) => { let t; return (...a) => { clearTimeout(t); t = setTimeout(() => fn(...a), ms); }; };

// Wear ranges follow CS:GO exterior thresholds.
const WEAR = [
  {code:'FN', max:0.07, name:'Factory New'},
  {code:'MW', max:0.15, name:'Minimal Wear'},
  {code:'FT', max:0.38, name:'Field-Tested'},
  {code:'WW', max:0.45, name:'Well-Worn'},
  {code:'BS', max:Infinity, name:'Battle-Scarred'}
];
const wearCode = f => WEAR.find(w => f < w.max).code;
const wearInfo = f => WEAR.find(w => f < w.max);
const CATS = ['Rifles','Pistols','SMGs','Heavy','Knives','Gloves'];
const REPORT_REASONS = ['Scam or fraud', 'Wrong float or exterior', 'Inappropriate content', 'Other'];
const statusLabel = s => s.charAt(0) + s.slice(1).toLowerCase();
const badgeClass = s => ({AVAILABLE:'badge-good', ACTIVE:'badge-good', RESOLVED:'badge-good', OPEN:'badge-warn', SUSPENDED:'badge-bad', REMOVED:'badge-bad'}[s] || '');
