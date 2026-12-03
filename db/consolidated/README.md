# Consolidated database setup scripts

One script per dialect that creates the **whole current schema plus the seed data** in a single file, for a **new**
environment:

| File | Target |
|---|---|
| `postgresql/cr-qa-management-postgresql.sql` | PostgreSQL (the `postgres` / `prod` profile) |
| `oracle/cr-qa-management-oracle.sql` | Oracle (the `oracle` profile) |

They are **not** migrations and are not on Flyway's classpath: the application, `start.sh` and every existing
environment keep using `db/migration`, `db/postgresql` and `db/oracle` exactly as before. Run one of these only when
standing a database up from scratch.

## Use it

PostgreSQL:

```bash
createdb crqa
psql -d crqa -f postgresql/cr-qa-management-postgresql.sql
```

Oracle (as the schema owner):

```bash
sqlplus mytelco/password@//host:1524/SERVICE @oracle/cr-qa-management-oracle.sql
```

Then start the application **once** with the baseline switch, so Flyway does not replay the migrations on top of the
schema you just created:

```
SPRING_FLYWAY_BASELINE_ON_MIGRATE=true SPRING_FLYWAY_BASELINE_VERSION=36    # 37 for Oracle
```

or in `application.yml`:

```yaml
spring:
  flyway:
    baseline-on-migrate: true
    baseline-version: 36      # 37 for Oracle
```

Flyway then records the schema as already being at that version and applies only **future** migrations — which is what
makes a database created from these scripts stay upgradeable. Leaving the setting on is harmless: baselining only
happens when a non-empty schema has no history table yet.

## What is inside, and how each was produced

* **PostgreSQL** (schema at **V36**) — generated with `pg_dump` (no owner, no privileges, column-named inserts) from a
  database built by loading the previous consolidated script (V27) and applying `db/postgresql` V28..V36 on top, so it
  is the migration chain's own result: 32 tables, 16 sequences, indexes, constraints, a `setval` per sequence and the
  50 seed rows. Verified on PostgreSQL 16 by:
  * loading it into an empty database and diffing schema **and** data dumps against the migration-built one
    (identical);
  * checking every `*_archive` table has exactly its live table's columns, in order, followed by `archived_at`,
    `archived_by` (ArchiveService copies rows with `SELECT t.*`);
  * checking every column and sequence the JPA entities map exists (what `ddl-auto: validate` checks at start-up);
  * re-running V28..V36 against it to confirm they are idempotent.
* **Oracle** (schema at **V37**) — the Oracle migration chain concatenated verbatim, in version order: V1..V26, then
  V29..V37 (Oracle has no V27/V28), so every statement is one the chain runs. Tables are created with their pre-`IT_`
  names and renamed by V13, exactly as the chain does. V37 is Oracle's counterpart of PostgreSQL's V28: `IT_bug_archive`
  was created (V15) before `IT_bug.sla_escalated_at` existed (V23), so archiving a bug failed on Oracle until now. It
  has **not** been executed against a live Oracle in this repository, so run it on a scratch schema first and compare
  with a migration-built one before using it in anger.

## The one fix both scripts carry

The chain's seed inserts call the `IT_*` sequences, but the chain only creates them later (PostgreSQL V15; Oracle
V14/V16/V17), so **a fresh database cannot finish the migration chain** — those inserts fail with
`relation "it_users_seq" does not exist`. Both scripts therefore create every sequence **before** the first insert.
Case differs per dialect and is deliberate: PostgreSQL folds unquoted names down (`it_users_seq`), Oracle folds them up
(`IT_USERS_SEQ`) — which is what both the seed inserts and Hibernate's
`@SequenceGenerator(sequenceName = "IT_USERS_SEQ")` resolve to. Do not "tidy" the case.

## Regenerating after new migrations

Regenerate rather than hand-editing: build a scratch database with the migration chain, dump it (PostgreSQL), or
concatenate the chain files (Oracle) — then **diff the result against the migration-built database** before shipping
it. The important part of that recipe is the diff; the rest is bookkeeping.

## Development is unchanged

H2/dev still applies `db/migration` with Flyway on first start and `DevDataInitializer` seeds the users. These scripts
exist for real environments.
