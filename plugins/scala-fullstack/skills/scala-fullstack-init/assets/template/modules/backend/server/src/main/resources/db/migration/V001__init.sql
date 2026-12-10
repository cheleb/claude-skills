--@when magnum
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
--@if auth

CREATE TABLE users(
    id uuid NOT NULL DEFAULT uuid_generate_v4(),
    firstname text NOT NULL,
    lastname text NOT NULL,
    email text NOT NULL UNIQUE,
    hashed_password text NOT NULL,
    creation_date timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (id)
);
--@end
--@if todo

CREATE TABLE todos(
    id uuid NOT NULL DEFAULT uuid_generate_v4(),
    title text NOT NULL,
    done boolean NOT NULL DEFAULT false,
    creation_date timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (id)
);
--@end
