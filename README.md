# FlowTrack

A desktop issue tracker in the spirit of Jira or Trello, built with Java 17 and JavaFX.
Projects have issues (bugs, stories, tasks) that move across a Kanban board. Each project
follows a workflow you can design yourself: which columns exist, which moves are allowed,
and which rules a move must pass (for example "a bug can only be closed after a review").

Other things it does:

- searches with a small query language, e.g. `type = bug AND priority >= high AND assignee = me`, and saved filters
- sprints with a capacity, a burndown chart, cycle time and lead time
- a history of every change, and roles (reporter, developer, reviewer, admin)

Everything is stored in a local SQLite file.

## Team

| Part | Who |
|---|---|
| Workflow engine, guard rules, reviews, workflow designer | Houssam |
| Projects, issues, history, comments, attachments, Kanban board | Amine |
| Query language, search, saved filters, app shell, Jenkins | Hamza |
| Database and migrations, users and roles, sprints, reports | Yahya |

## Getting started

You need JDK 17. Maven comes with the project (`./mvnw`).

```bash
./mvnw verify        # compile, run all tests, coverage report
./mvnw javafx:run    # start the app
```

The coverage report is in `target/site/jacoco/index.html`.

## Layout

```
src/main/java/com/flowtrack/
  api/        shared contract used by every part
  db/         database, transactions, migrations
  workflow/   workflow engine and designer
  issue/      projects, issues, board
  query/      query language and search
  user/  sprint/  report/
  app/        start-up and main window
src/test/java/...   same packages, *Test = unit tests, *IT = tests with a real database
```

## How we work

See [CONTRIBUTING.md](CONTRIBUTING.md). Short version: never commit on `main`, one branch and
one pull request per task, a teammate reviews before merging, and Jenkins must be green.
