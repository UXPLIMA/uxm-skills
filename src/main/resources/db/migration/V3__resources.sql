-- What a player holds of a resource.
--
-- A resource is optional and nearly every server declares none, so this table is usually empty.
-- It exists anyway, and it is created on the first start rather than on the first resource,
-- because a schema that appears when a setting changes is a schema that has to be migrated on a
-- live server by an operator who was only editing a file.
--
-- The amount is a double rather than an integer. A regeneration is an expression, an operator
-- who writes "0.5" per second means half, and rounding that to zero would leave them with a
-- resource that never comes back and no way to see why.
--
-- There is no maximum column. The limit is an expression over the player's total level, worked
-- out on every read, so an operator who retunes it moves every player at once, including the
-- ones who are offline. A stored limit would be a second number that disagrees with the file.
CREATE TABLE IF NOT EXISTS {prefix}resource (
  player CHAR(36) NOT NULL,
  resource VARCHAR(32) NOT NULL,
  amount DOUBLE PRECISION NOT NULL,
  PRIMARY KEY (player, resource)
);
