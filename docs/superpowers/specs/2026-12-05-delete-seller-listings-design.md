# Admin: delete all unsold listings of a suspended seller

## Why
A seller can leave, or Steam can ban the seller's game account. Then the seller
cannot deliver any item, so all of the seller's unsold listings are useless.
The admin must be able to clear them in 1 step.

## Goals
- In the admin panel, Users tab: a suspended member gets a **Delete listings** button.
- 1 click (after a confirm box) deletes all unsold listings of that seller:
  AVAILABLE and REMOVED listings, with their reports and offers.
- SOLD listings stay, so the transaction history stays correct.
- The panel shows a message: "Deleted N listings of <username>."

## Non-goals
- No automatic delete when the admin suspends a user (approach C was rejected).
- No undo. The delete is permanent.
- No "Make offer" pages (separate feature).

## Approaches
- A. A Delete button on each listing: simple, but slow for a seller with many items.
- **B. A Delete listings button on a suspended user (chosen):** 1 click for the whole
  seller; the admin must suspend first, so a mistake is less likely.
- C. Suspend deletes the items automatically: Reactivate cannot bring them back.

## Design
- **UI** (`js/admin.js`): a suspended MEMBER row shows `Reactivate` and `Delete listings`
  (red). `confirm()` asks first. After the call, the panel reloads.
- **API** (`js/api.js`): `API.deleteUserListings(username)` →
  `DELETE /api/admin/users/{username}/listings` → `{deleted: n}`.
  The mock version does the same with the demo data.
- **Server rules:** the caller must be ADMIN (403). The user must exist (404) and
  must be SUSPENDED (409: "Suspend this user first.").
- **Database:** no schema change. The DAO runs 3 DELETEs in 1 JDBC transaction:
  offers, then reports, then listings, where `seller_id = ?` and `status <> 'SOLD'`.

## Left to the builder
- Exact text of the confirm box and of the messages.
