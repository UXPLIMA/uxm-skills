-- What uxmSkills keeps.
--
-- Six tables. The names are filled in before this runs, because two servers may share one
-- database and a prefix is what keeps them apart, so a file writes {prefix}progress and never a name.
--
-- The types are written the way MySQL needs them, with a length on every text column that is
-- part of a key. SQLite reads a type name for its affinity and accepts all of these, so one
-- file serves both backends and neither has a spelling of its own to drift from.

-- One row per player per skill. This is the state the whole plugin is about, so it is the
-- narrowest table here and it carries nothing that can be worked out from something else.
--
-- The one exception is "level". It is derived from the curve, and it is stored because the
-- leaderboard of the total is a SUM over it and a database cannot evaluate an operator's
-- formula. It is rewritten on every write, and /uxmskills recalculate rewrites every row after
-- a curve has been changed under players who are not online to be written.
CREATE TABLE IF NOT EXISTS {prefix}progress (
  player CHAR(36) NOT NULL,
  skill VARCHAR(32) NOT NULL,
  experience BIGINT NOT NULL,
  level INT NOT NULL,
  PRIMARY KEY (player, skill)
);

-- The leaderboard reads one skill at a time, ordered. This is that access plan and the only
-- reason this index exists.
CREATE INDEX {prefix}progress_board ON {prefix}progress (skill, experience);

-- The name behind an account id, so a board can print one without asking the network.
CREATE TABLE IF NOT EXISTS {prefix}name (
  player CHAR(36) NOT NULL,
  name VARCHAR(16) NOT NULL,
  PRIMARY KEY (player)
);

-- The things that are paid once and never again: a first-time discovery and a capstone. A row
-- and not a flag on the profile, because a lowered cap must never demote anybody and a raised
-- one must never pay a capstone twice.
CREATE TABLE IF NOT EXISTS {prefix}ledger (
  player CHAR(36) NOT NULL,
  skill VARCHAR(32) NOT NULL,
  kind VARCHAR(16) NOT NULL,
  entry VARCHAR(64) NOT NULL,
  claimed_at BIGINT NOT NULL,
  PRIMARY KEY (player, skill, kind, entry)
);

-- A temporary boost, stored rather than held in memory, because "the double experience hour
-- ended because we restarted" is a refund request and not a design. The whole server's boost
-- is the row under the all-zero account id, which is an id no player can hold.
CREATE TABLE IF NOT EXISTS {prefix}boost (
  owner CHAR(36) NOT NULL,
  multiplier DOUBLE PRECISION NOT NULL,
  expires_at BIGINT NOT NULL,
  PRIMARY KEY (owner)
);

-- Which skills a player chose to earn in, when the operator turned specialisation on.
CREATE TABLE IF NOT EXISTS {prefix}choice (
  player CHAR(36) NOT NULL,
  skill VARCHAR(32) NOT NULL,
  PRIMARY KEY (player, skill)
);

-- A stat modifier a command gave, in one of the four families. An item and an armour modifier
-- live in the item's own data container and never here, so the lore stays free text.
CREATE TABLE IF NOT EXISTS {prefix}modifier (
  player CHAR(36) NOT NULL,
  stat VARCHAR(32) NOT NULL,
  id VARCHAR(48) NOT NULL,
  amount DOUBLE PRECISION NOT NULL,
  expires_at BIGINT NOT NULL,
  PRIMARY KEY (player, stat, id)
);
