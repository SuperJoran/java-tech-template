-- Spring Modulith 2.2 event publication registry (spring-modulith-events-jpa).
-- Columns follow the official v2 PostgreSQL schema of spring-modulith-events-jdbc
-- (schemas/v2/schema-postgresql.sql and schema-postgresql-archive.sql): 2.x added
-- status, completion_attempts and last_resubmission_date to the 1.x layout. Only the names of the
-- primary keys and indexes differ (pk_/ix_ convention); the JPA entities don't depend on them.
-- The archive table is only used with spring.modulith.events.completion-mode=archive,
-- but is created up front so switching modes needs no further migration.
-- Lives in public together with flyway_schema_history (infrastructure, not owned by a module), which is
-- where the JPA entities of spring-modulith-events-jpa map by default.
CREATE TABLE public.event_publication
(
    id                     UUID                     NOT NULL,
    listener_id            TEXT                     NOT NULL,
    event_type             TEXT                     NOT NULL,
    serialized_event       TEXT                     NOT NULL,
    publication_date       TIMESTAMP WITH TIME ZONE NOT NULL,
    completion_date        TIMESTAMP WITH TIME ZONE,
    status                 TEXT,
    completion_attempts    INT,
    last_resubmission_date TIMESTAMP WITH TIME ZONE,
    CONSTRAINT pk_event_publication PRIMARY KEY (id)
);
CREATE INDEX ix_event_publication_serialized_event ON public.event_publication USING hash (serialized_event);
CREATE INDEX ix_event_publication_completion_date ON public.event_publication (completion_date);

CREATE TABLE public.event_publication_archive
(
    id                     UUID                     NOT NULL,
    listener_id            TEXT                     NOT NULL,
    event_type             TEXT                     NOT NULL,
    serialized_event       TEXT                     NOT NULL,
    publication_date       TIMESTAMP WITH TIME ZONE NOT NULL,
    completion_date        TIMESTAMP WITH TIME ZONE,
    status                 TEXT,
    completion_attempts    INT,
    last_resubmission_date TIMESTAMP WITH TIME ZONE,
    CONSTRAINT pk_event_publication_archive PRIMARY KEY (id)
);
CREATE INDEX ix_event_publication_archive_serialized_event ON public.event_publication_archive USING hash (serialized_event);
CREATE INDEX ix_event_publication_archive_completion_date ON public.event_publication_archive (completion_date);
