SELECT table_name, column_name, data_type, is_nullable
FROM information_schema.columns
WHERE table_schema = 'Angelbot'
  AND table_name IN ('BitsLog', 'Chatter', 'DonoLogs', 'Message', 'RaffleWinners', 'SubLogs')
ORDER BY table_name, ordinal_position;
