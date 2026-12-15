-- What a player has bought in an ability.
--
-- The level, and only the level. What it cost is worked out from the file on every read, so an
-- operator who reprices an ability reprices every player at once and nobody is left holding a
-- balance that no longer adds up. A stored cost would be a second number that disagrees with the
-- file the day somebody edits it.
--
-- The skill is here as well as the ability, because a refund is per skill and a delete by skill
-- must not have to read the catalogue to know which rows it covers. It is denormalised on purpose:
-- the alternative is a refund that breaks the day an ability is moved between skills.
--
-- A player who has bought nothing has no rows. The system ships off, and a server that never turns
-- it on never writes one.
CREATE TABLE IF NOT EXISTS {prefix}points (
  player CHAR(36) NOT NULL,
  skill VARCHAR(32) NOT NULL,
  ability VARCHAR(64) NOT NULL,
  level INT NOT NULL,
  PRIMARY KEY (player, ability)
);

CREATE INDEX {prefix}points_skill ON {prefix}points (player, skill);
