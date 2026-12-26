CREATE ROLE "pgcache-user" LOGIN PASSWORD 'pgcache-user';
CREATE ROLE "pgcache-write" LOGIN PASSWORD 'pgcache-write';
CREATE ROLE "pgcache-admin" LOGIN PASSWORD 'pgcache-admin';

GRANT CONNECT ON DATABASE pgcache
    TO "pgcache-user", "pgcache-write", "pgcache-admin";

REVOKE CREATE ON SCHEMA public FROM PUBLIC;
GRANT USAGE ON SCHEMA public TO "pgcache-user", "pgcache-write", "pgcache-admin";
GRANT CREATE ON SCHEMA public TO "pgcache-admin";

ALTER DEFAULT PRIVILEGES FOR ROLE "pgcache-admin" IN SCHEMA public
    GRANT SELECT ON TABLES TO "pgcache-user";
ALTER DEFAULT PRIVILEGES FOR ROLE "pgcache-admin" IN SCHEMA public
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO "pgcache-write";
