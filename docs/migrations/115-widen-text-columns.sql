-- #115: widen the text columns whose validation allows more than 255 characters.
--
-- spring.jpa.hibernate.ddl-auto=update creates new columns with the right length, but it never widens
-- existing ones, so a database created before #115 (e.g. Neon in the Render deployment) keeps them as
-- varchar(255) and rejects longer texts with a 409. Run this once on such a database.
-- Widening a varchar is safe: no row is rewritten or truncated.

ALTER TABLE demo_group   ALTER COLUMN description TYPE varchar(500);
ALTER TABLE demo_group   ALTER COLUMN avatar_url  TYPE varchar(512);
ALTER TABLE demo_user    ALTER COLUMN password    TYPE varchar(256);
ALTER TABLE demo_user    ALTER COLUMN bio         TYPE varchar(500);
ALTER TABLE demo_user    ALTER COLUMN avatar_url  TYPE varchar(2048);
ALTER TABLE meetup       ALTER COLUMN description TYPE varchar(2000);
ALTER TABLE review       ALTER COLUMN text        TYPE varchar(500);
ALTER TABLE comment      ALTER COLUMN text        TYPE varchar(500);
ALTER TABLE chat_message ALTER COLUMN text        TYPE varchar(500);
