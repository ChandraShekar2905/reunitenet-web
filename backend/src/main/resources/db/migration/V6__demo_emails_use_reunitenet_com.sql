-- The project now owns reunitenet.com. DemoUserSeeder only creates missing accounts, so demo accounts
-- created before the switch keep their old @reunitenet.org addresses: move just those three.
UPDATE user_account
SET email = username || '@reunitenet.com'
WHERE username IN ('admin', 'coordinator', 'volunteer')
  AND email = username || '@reunitenet.org';
