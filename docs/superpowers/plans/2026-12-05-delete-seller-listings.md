# Delete Seller Listings Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The admin can delete all unsold listings of a suspended seller with 1 click.

**Architecture:** A new `API.deleteUserListings(username)` in `js/api.js` (real call + mock version), a new button in the Users tab of `js/admin.js`, and a reference SQL file for the DAO team. No schema change.

**Tech Stack:** Plain HTML/JS (no build), Node 18+ `node:test` + `vm` for the mock test, PostgreSQL SQL.

**Spec:** `docs/superpowers/specs/2026-12-05-delete-seller-listings-design.md`

## Global Constraints

- Endpoint: `DELETE /api/admin/users/{username}/listings` → `{deleted: n}`.
- Errors: not ADMIN → 403; user not found → 404 `User not found.`; user not SUSPENDED → 409 `Suspend this user first.`
- SOLD listings are never deleted.
- Confirm text: `Delete all unsold listings of <username>? You cannot undo this.`
- Success text: `Deleted <n> listings of <username>.`
- Keep code small and simple: the teacher reads it.

## Review Focus

- A seller with 0 unsold listings → `{deleted: 0}`, message "Deleted 0 listings of X.", no error.
- A listing bought in this session (in `csgo_sold`) stays after the delete.
- Open reports on deleted listings disappear from the Reports tab (no row that links to a missing listing).
- A REMOVED listing of the seller is deleted too, and its id leaves `csgo_removed`.
- Cancel in the confirm box changes nothing and re-enables the button.

---

### Task 1: `API.deleteUserListings` (mock + real)

**Files:**
- Modify: `src/main/webapp/csgo-market-frontend/webapp/js/api.js` (admin section, after `setListingStatus`)
- Test: `tests/frontend/delete-user-listings.test.js` (outside `webapp/`, so the server never sends it)

**Interfaces:**
- Produces: `API.deleteUserListings(username: string) → Promise<{deleted: number}>`

- [ ] **Step 1: Write the failing test.** The test loads `mock-data.js`, `utils.js`, `api.js` into a `vm` context with a fake `sessionStorage` (a Map), logs in as `{username:'admin', role:'ADMIN'}`, and checks:
  - `delete nova's listings when nova is ACTIVE` → rejects with status 409, message `Suspend this user first.`
  - `unknown user` → rejects with status 404.
  - `member caller` (role MEMBER) → rejects with status 403.
  - After `setUserStatus('nova','SUSPENDED')` and `purchase(1)` (as kiro, then back to admin) and `setListingStatus(11,'REMOVED')`: result is `{deleted: 2}`; listings 6 and 11 are gone from `adminListings()`; listing 1 is still there with status `SOLD`; `csgo_removed` no longer holds 11.
  - Reports: after suspending kiro and deleting kiro's listings, report id 2 (listing 7) is gone from `adminReports()`.
  - `linh` with 0 unsold listings after deleting twice → second call returns `{deleted: 0}`.
- [ ] **Step 2: Run it.** `node --test "tests/frontend/*.test.js"` → FAIL (`API.deleteUserListings is not a function`).
- [ ] **Step 3: Implement** `async deleteUserListings(username)`: real path `this.request('/admin/users/' + encodeURIComponent(username) + '/listings', {method:'DELETE'})`; mock path checks admin, 404, 409, then removes the seller's unsold listings from `csgo_listings`, their reports from `csgo_reports`, their ids from `csgo_removed`, and returns `{deleted: n}`.
- [ ] **Step 4: Run it.** Same command → all PASS.
- [ ] **Step 5: Commit** `feat: admin can delete unsold listings of a suspended user (api)`.

### Task 2: Button in the Users tab

**Files:**
- Modify: `src/main/webapp/csgo-market-frontend/webapp/js/admin.js:46` (users row) and `:77-87` (click handler)

**Interfaces:**
- Consumes: `API.deleteUserListings(username)` from Task 1.

- [ ] **Step 1: Implement.** A SUSPENDED member row shows `btn('reactivate', …)` and `btn('delete-listings', u.username, 'Delete listings', true)`. In the click handler, for `delete-listings`: `confirm(...)` with the exact text; on cancel re-enable the button and return; on OK call the API and `showMsg` the exact success text.
- [ ] **Step 2: Check in the browser.** Start `python -m http.server 8080` in `webapp/`, log in as `admin@market.local` / `demo123`, suspend nova, click Delete listings → OK. Expected: message `Deleted 3 listings of nova.`; Listings tab has no nova items; Cancel path changes nothing.
- [ ] **Step 3: Commit** `feat: Delete listings button for suspended users`.

### Task 3: DAO function (was: reference SQL file)

> Changed during the build: the DAO now exists, so the SQL went straight into
> `ListingDAO.deleteUnsoldListingsOf(String username) → int`, tested by `ProfileAndAdminDAOTest`.

**Files (original plan):**
- Create: `database/delete-seller-listings.sql`

- [ ] **Step 1: Write** the 3 DELETEs, with `?` for the seller id, in this order: `offers`, `reports` (both `WHERE listing_id IN (SELECT id FROM listings WHERE seller_id = ? AND status <> 'SOLD')`), then `listings WHERE seller_id = ? AND status <> 'SOLD'`. A comment says: run all 3 in 1 JDBC transaction (`setAutoCommit(false)` … `commit()`), check SUSPENDED first.
- [ ] **Step 2: Check** with the PostgreSQL parser: replace each `?` with `1`, then `pglast.parse_sql` → 3 statements, no error.
- [ ] **Step 3: Commit** `docs: SQL for deleting a seller's unsold listings`.
