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