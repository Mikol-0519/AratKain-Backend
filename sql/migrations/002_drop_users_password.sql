-- Legacy `users.password` column.
--
-- The backend used to have its own auth endpoints (/api/auth/register,
-- /api/auth/login) and issued its own JWTs, which meant it needed a
-- password hash. No client ever called those endpoints - all three apps
-- authenticate against Supabase - so the column collected three
-- incompatible values (a BCrypt hash, the literal '—' from the web app,
-- and NULL from Android) and nothing could read any of them.
--
-- The backend's auth path is now gone, so nothing reads this column.
--
-- ORDER MATTERS:
--   1. run step 1 now (it is safe and idempotent)
--   2. deploy the client change that stops writing the column
--   3. optionally run step 2 later
--
-- Step 1 alone is enough to make the column optional. If the column is
-- dropped while a client still writes it, that client's inserts fail.

-- 1. make it optional
alter table public.users
    alter column password drop not null;

-- 2. optional: remove it entirely, once no client writes it
-- alter table public.users drop column if exists password;
