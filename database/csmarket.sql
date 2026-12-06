-- =====================================================
-- csmarket.sql : CS-market database (PostgreSQL)
-- 1) Create a database named csmarket
-- 2) Run this whole file in it (pgAdmin Query Tool or psql)
-- Part 1 creates the tables, part 2 inserts the sample data.
-- All demo accounts use the password: demo123
-- =====================================================

-- ===================== PART 1: SCHEMA =====================
-- Remove old tables first, so this file can run more than 1 time.
DROP TABLE IF EXISTS offers, reports, transactions, listings, users CASCADE;

CREATE TABLE users (
  id            SERIAL PRIMARY KEY,
  username      VARCHAR(30)  NOT NULL UNIQUE,
  email         VARCHAR(100) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,          -- never store the plain password
  role          VARCHAR(10)  NOT NULL DEFAULT 'MEMBER' CHECK (role IN ('ADMIN','MEMBER')),
  status        VARCHAR(10)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','SUSPENDED')),
  joined_at     TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE listings (
  id         SERIAL PRIMARY KEY,
  name       VARCHAR(100)  NOT NULL,
  category   VARCHAR(20)   NOT NULL CHECK (category IN ('Rifles','Pistols','SMGs','Heavy','Knives','Gloves')),
  condition  VARCHAR(20)   NOT NULL CHECK (condition IN ('Factory New','Minimal Wear','Field-Tested','Well-Worn','Battle-Scarred')),
  wear       NUMERIC(6,4)  NOT NULL CHECK (wear >= 0 AND wear <= 1),
  price      NUMERIC(10,2) NOT NULL CHECK (price > 0),
  seller_id  INT           NOT NULL REFERENCES users(id),
  status     VARCHAR(10)   NOT NULL DEFAULT 'AVAILABLE' CHECK (status IN ('AVAILABLE','SOLD','REMOVED')),
  created_at TIMESTAMP     NOT NULL DEFAULT NOW()
);

CREATE TABLE transactions (
  id         SERIAL PRIMARY KEY,
  listing_id INT           NOT NULL UNIQUE REFERENCES listings(id),  -- UNIQUE: an item can be sold only 1 time
  buyer_id   INT           NOT NULL REFERENCES users(id),
  seller_id  INT           NOT NULL REFERENCES users(id),
  price      NUMERIC(10,2) NOT NULL,          -- price at the time of the sale
  status     VARCHAR(10)   NOT NULL DEFAULT 'COMPLETED',
  created_at TIMESTAMP     NOT NULL DEFAULT NOW()
);

CREATE TABLE reports (
  id          SERIAL PRIMARY KEY,
  listing_id  INT          NOT NULL REFERENCES listings(id),
  reporter_id INT          NOT NULL REFERENCES users(id),
  reason      VARCHAR(50)  NOT NULL,
  details     VARCHAR(500) NOT NULL DEFAULT '',
  status      VARCHAR(10)  NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','RESOLVED','DISMISSED')),
  created_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- A user can have only 1 OPEN report for the same listing.
CREATE UNIQUE INDEX one_open_report ON reports (listing_id, reporter_id) WHERE status = 'OPEN';

-- Make offer: a buyer offers a price, the seller accepts or rejects it.
CREATE TABLE offers (
  id         SERIAL PRIMARY KEY,
  listing_id INT           NOT NULL REFERENCES listings(id),
  buyer_id   INT           NOT NULL REFERENCES users(id),
  price      NUMERIC(10,2) NOT NULL CHECK (price > 0),
  status     VARCHAR(10)   NOT NULL DEFAULT 'PENDING'
             CHECK (status IN ('PENDING','ACCEPTED','REJECTED','CANCELLED')),
  created_at TIMESTAMP     NOT NULL DEFAULT NOW()
);

-- A buyer can have only 1 PENDING offer for the same listing.
CREATE UNIQUE INDEX one_pending_offer ON offers (listing_id, buyer_id) WHERE status = 'PENDING';

-- ===================== PART 2: SAMPLE DATA =====================
-- =====================================================
-- seed.sql : sample data for the CS-market database
-- Run AFTER schema.sql. Data is copied from js/mock-data.js
-- All demo accounts use the password: demo123
-- =====================================================

-- 1) USERS: 1 admin + 5 members
-- PostgreSQL turns 'demo123' into a SHA-256 hash, so we never store the real password
INSERT INTO users (username, email, password_hash, role, joined_at) VALUES
  ('admin', 'admin@market.local', encode(sha256('demo123'::bytea), 'hex'), 'ADMIN',  '2026-09-01 00:00:00'),
  ('nova',  'nova@x.com',         encode(sha256('demo123'::bytea), 'hex'), 'MEMBER', '2026-09-12 00:00:00'),
  ('kiro',  'kiro@x.com',         encode(sha256('demo123'::bytea), 'hex'), 'MEMBER', '2026-09-20 00:00:00'),
  ('mai',   'mai@x.com',          encode(sha256('demo123'::bytea), 'hex'), 'MEMBER', '2026-10-03 00:00:00'),
  ('dung',  'dung@x.com',         encode(sha256('demo123'::bytea), 'hex'), 'MEMBER', '2026-10-15 00:00:00'),
  ('linh',  'linh@x.com',         encode(sha256('demo123'::bytea), 'hex'), 'MEMBER', '2026-10-28 00:00:00');

-- 2) LISTINGS: 12 items for sale (status AVAILABLE by default)
-- seller_id is found by the seller's username, so we do not need to remember id numbers
INSERT INTO listings (name, category, condition, wear, price, seller_id) VALUES
  ('AWP | Medusa',                       'Rifles',  'Field-Tested',   0.3303,  231.00, (SELECT id FROM users WHERE username = 'nova')),
  ('AK-47 | Fire Serpent',               'Rifles',  'Field-Tested',   0.3389,  189.50, (SELECT id FROM users WHERE username = 'kiro')),
  ('Specialist Gloves | Crimson Kimono', 'Gloves',  'Well-Worn',      0.3838,  142.50, (SELECT id FROM users WHERE username = 'mai')),
  ('AK-47 | Fire Serpent',               'Rifles',  'Factory New',    0.0698,  722.22, (SELECT id FROM users WHERE username = 'dung')),
  ('M4A1-S | Welcome to the Jungle',     'Rifles',  'Factory New',    0.0412,   96.80, (SELECT id FROM users WHERE username = 'linh')),
  ('M9 Bayonet | Doppler',               'Knives',  'Factory New',    0.0121,  612.00, (SELECT id FROM users WHERE username = 'nova')),
  ('Karambit | Marble Fade',             'Knives',  'Factory New',    0.0533, 1090.00, (SELECT id FROM users WHERE username = 'kiro')),
  ('Desert Eagle | Blaze',               'Pistols', 'Factory New',    0.0089,  540.00, (SELECT id FROM users WHERE username = 'mai')),
  ('USP-S | Kill Confirmed',             'Pistols', 'Minimal Wear',   0.0921,   58.40, (SELECT id FROM users WHERE username = 'dung')),
  ('P90 | Asiimov',                      'SMGs',    'Battle-Scarred', 0.6120,    9.75, (SELECT id FROM users WHERE username = 'linh')),
  ('Sport Gloves | Vice',                'Gloves',  'Minimal Wear',   0.1104,  880.00, (SELECT id FROM users WHERE username = 'nova')),
  ('Negev | Power Loader',               'Heavy',   'Field-Tested',   0.2210,    4.20, (SELECT id FROM users WHERE username = 'kiro'));

-- 3) LISTINGS that were already SOLD (needed by the 3 sample transactions below)
INSERT INTO listings (name, category, condition, wear, price, seller_id, status) VALUES
  ('Glock-18 | Fade',  'Pistols', 'Factory New',  0.0213, 320.00, (SELECT id FROM users WHERE username = 'nova'), 'SOLD'),
  ('MP9 | Hypnotic',   'SMGs',    'Minimal Wear', 0.0912,  12.40, (SELECT id FROM users WHERE username = 'mai'),  'SOLD'),
  ('AWP | Redline',    'Rifles',  'Field-Tested', 0.2451,  28.90, (SELECT id FROM users WHERE username = 'nova'), 'SOLD');

-- 4) TRANSACTIONS: 3 completed sales
INSERT INTO transactions (listing_id, buyer_id, seller_id, price, created_at) VALUES
  ((SELECT id FROM listings WHERE name = 'Glock-18 | Fade'),
   (SELECT id FROM users WHERE username = 'kiro'), (SELECT id FROM users WHERE username = 'nova'), 320.00, '2026-11-02 09:15:00'),
  ((SELECT id FROM listings WHERE name = 'MP9 | Hypnotic'),
   (SELECT id FROM users WHERE username = 'nova'), (SELECT id FROM users WHERE username = 'mai'),   12.40, '2026-11-05 14:40:00'),
  ((SELECT id FROM listings WHERE name = 'AWP | Redline'),
   (SELECT id FROM users WHERE username = 'mai'),  (SELECT id FROM users WHERE username = 'nova'),  28.90, '2026-11-08 20:05:00');

-- 5) REPORTS: 2 open reports for the admin page
INSERT INTO reports (listing_id, reporter_id, reason, details, created_at) VALUES
  ((SELECT id FROM listings WHERE name = 'P90 | Asiimov'),
   (SELECT id FROM users WHERE username = 'mai'),
   'Wrong float or exterior', 'Listed float does not match the inspect link.', '2026-11-09 08:30:00'),
  ((SELECT id FROM listings WHERE name = 'Karambit | Marble Fade'),
   (SELECT id FROM users WHERE username = 'dung'),
   'Scam or fraud', 'Price is far below market, seller may not own the item.', '2026-11-10 16:10:00');

-- 6) OFFERS: 2 offers that wait for the seller's answer
INSERT INTO offers (listing_id, buyer_id, price) VALUES
  ((SELECT id FROM listings WHERE name = 'AWP | Medusa'),
   (SELECT id FROM users WHERE username = 'kiro'), 210.00),
  ((SELECT id FROM listings WHERE name = 'Desert Eagle | Blaze'),
   (SELECT id FROM users WHERE username = 'linh'), 500.00);

