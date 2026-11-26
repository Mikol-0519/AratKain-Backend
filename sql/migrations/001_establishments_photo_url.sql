-- 001 · establishments.photo_url
--
-- The JPA entity declares this column, and `spring.jpa.hibernate.ddl-auto=validate`
-- refuses to start the application when the live schema does not have it.
-- The ALTER used to live as a comment inside Establishment.java, which meant
-- the only record of it was a source file nobody runs. It lives here now.
--
-- Idempotent: safe to run more than once.

ALTER TABLE public.establishments
    ADD COLUMN IF NOT EXISTS photo_url TEXT;
