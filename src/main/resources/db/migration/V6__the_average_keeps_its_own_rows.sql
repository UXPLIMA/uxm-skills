-- The average is a board of its own on the shared board module: the levels gained in a month, a
-- week and a day, the same as the total's, shown divided by the skills that are on.
--
-- It read the total's rows before. They are copied, so this month's, this week's and today's
-- average keep what was gained before this version.
INSERT INTO {prefix}board (board_name, board_period, window_start, player_id, score, reached_at)
    SELECT 'average', board_period, window_start, player_id, score, reached_at FROM {prefix}board
    WHERE board_name = 'total';
