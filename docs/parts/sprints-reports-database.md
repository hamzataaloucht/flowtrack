# Database, users, sprints and reports (Yahya)

Classes: `db/`, `user/`, `sprint/`, `report/`, `ui/sprint/`. Class diagram: [uml/sprint.puml](../uml/sprint.puml).

![Classes of the sprint part](../img/sprint.svg)

## Database

One SQLite file, created and updated by numbered SQL migrations (`src/main/resources/db/migration`).
`Database` gives a connection or a transaction; a repository only writes SQL.

![Database](../img/er-database.svg)

## Users

Passwords are never stored: `PasswordHasher` keeps a PBKDF2 hash with a random salt. On the first start
`BootstrapService` creates the account admin / admin1234.

## User administration

The "Users" tab (admins only) lists the accounts, creates new ones, changes roles and (de)activates
accounts; `UserAdminModel` adds two safety rules: an admin cannot remove his own Admin role nor
deactivate his own account. Everybody can change his own password.

## Sprints

![Life of a sprint](../img/state-sprint.svg)

![Closing a sprint](../img/seq-close-sprint.svg)

## Reports

| Report | What it shows |
|---|---|
| Velocity | committed and completed points of each closed sprint, and the average |
| Sprint progress | points done / total and open issues of the sprints in progress |
| Burndown | ideal line and points still open, day by day, for the active sprint |
| Lead time | days from creation to resolution, by issue type |

## Design patterns

| Pattern | Class | Why |
|---|---|---|
| State | `SprintState`: `PlannedState`, `ActiveState`, `ClosedState` | each status says itself what is allowed, no `if (status == ...)` everywhere |
| Template Method | `SprintReport` | the reports share the same steps, only the row differs |
| Iterator | `SqlScriptSplitter` | a migration file is read one SQL statement at a time |
| Adapter | `PasswordHasher` | a simple API in front of `javax.crypto` |

## Tests

- `MigrationRunnerTest`, the JDBC repository tests on a real in-memory database, `PasswordHasherTest`,
  `SprintServiceImplTest`, `SprintStateTest`, `SprintReportsTest`, `BurndownReportTest`, `LeadTimeReportTest`, `UserAdminModelTest`.
- Acceptance scenario `SprintLifecycleIT`: a whole sprint from planning to closing, with the burndown,
  the velocity and the lead time checked on the way.
