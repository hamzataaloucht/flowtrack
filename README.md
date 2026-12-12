# FlowTrack

A desktop issue tracker in the spirit of Jira or Trello, built with Java 17 and JavaFX.
Projects have issues (bugs, stories, tasks) that move across a Kanban board. Each project
follows a workflow you can design yourself: which columns exist, which moves are allowed,
and which rules a move must pass (for example "a bug can only be closed after a review").

Version 1.0.0.

## What it does

- **Kanban board**: drag a card to another column. While you drag, the column turns green or red
  depending on the workflow rules; a refused move shows every reason ("Field 'Assignee' must be filled").
- **Issues**: create and edit with live validation, a side panel with details, "Move to" buttons, comments,
  the full history of changes, export of the board to CSV.
- **Home tab**: my open issues over every project (most urgent first), urgent issues nobody took, sprints in progress.
- **Workflow designer**: add, rename, move and delete states, add transitions and their rules,
  edit the rules of a transition with check boxes, warnings for columns nobody can reach or leave,
  undo / redo everything, save, copy a workflow, copy it as a PlantUML diagram.
  Two workflows come built in: *Scrum* (with a code review before Done) and *Bug tracking*.
- **Search** with a small query language, checked while you type, and saved filters you can share:
  ```
  type = bug AND priority >= high AND assignee = me
  sprint = current AND NOT label = ui
  text ~ "login" ORDER BY priority DESC
  ```
- **Sprints**: plan from the backlog with a capacity, start and close (unfinished issues go back to the backlog).
- **Reports**: velocity, progress of the active sprint, burndown, lead time.
- **Users and roles**: reporter, developer, reviewer, admin; an admin screen to create accounts, change roles and
  deactivate accounts; everyone can change his password. Passwords are hashed (PBKDF2).
- **Projects**: an admin creates a project with its key and workflow from the "New project" dialog.

Everything is stored in a local SQLite file: `~/.flowtrack/flowtrack.db`.

## Getting started

You need JDK 17. Maven comes with the project (`./mvnw`).

```bash
./mvnw verify        # compile, unit tests, acceptance tests, coverage check
./mvnw javafx:run    # start the app
```

The first start creates the account **admin / admin1234** (change the password afterwards) and a small
demo project, so the board is not empty.

## Design

The code follows SOLID: every part depends on the interfaces of `api/`, and all the real classes are
created in one place, `AppContext` (composition root), so tests can build the same graph on an
in-memory database. Screens contain no logic: each one has a model class that is unit tested
(`LoginModel`, `BoardModel` / `BoardController`, `IssueFormModel`, `WorkflowDesigner`, `SprintPlanningModel`).

| Pattern | Where |
|---|---|
| Builder, Prototype | `Issue.builder()`, `Issue.copy()`, `Workflow.copy()` |
| Observer | `IssueChangeListener`: the board refreshes when an issue changes |
| Chain of Responsibility | `IssueCheck`: the validation rules of an issue |
| Decorator | `CardDecorator` / `Badges`: the badges of a card |
| MVC | `BoardModel`, `BoardController`, `BoardView` |
| Strategy | `GuardRule`: the rules of a transition |
| Factory Method | `WorkflowFactory`: the built-in workflows |
| Proxy | `CachingWorkflowRepository` in front of the database |
| Command + Memento | `DesignerCommand`, `WorkflowMemento`: undo / redo in the designer |
| Interpreter + Composite | `query/ast`: the syntax tree of a query |
| Visitor | `ExprVisitor`, `SqlTranslator`: from the tree to SQL |
| Facade | `QueryCompiler` |
| Mediator | `ScreenMediator`: the panels of the main window |
| Composite | `ProjectViews`: the tabs that follow the selected project |
| Template Method | `SprintReport`: velocity and progress reports |
| State | `SprintState`: planned, active, closed |
| Iterator | `SqlScriptSplitter`: the statements of a migration |
| Adapter | `PasswordHasher` around `javax.crypto` |

## Documentation

- [Architecture](docs/ARCHITECTURE.md): use cases, parts and dependencies, SOLID, database, CI.
- One page per part: [search and app shell](docs/parts/search-and-app.md),
  [issues and board](docs/parts/issues-and-board.md), [workflows](docs/parts/workflows.md),
  [database, sprints and reports](docs/parts/sprints-reports-database.md).
- Every diagram: PlantUML source in [docs/uml](docs/uml), rendered SVG in [docs/img](docs/img)
  (class, use case, sequence, activity, state and database diagrams).

![Parts and dependencies](docs/img/components.svg)

## Tests

- `*Test`: unit tests (JUnit 5), written before the code (TDD).
- `*IT`: acceptance scenarios on the real services and a real SQLite database in memory,
  e.g. a bug going from To Do to Done with a review, a whole sprint, a custom workflow.
- JaCoCo: the build fails under **80 %** of the lines covered. The JavaFX screens (`ui/`) and the
  start-up class are excluded, which is why their logic lives in the tested model classes.

The report is in `target/site/jacoco/index.html`.

## Continuous integration

Jenkins builds every pull request (`Jenkinsfile`): compile, unit tests, `verify` with the acceptance
tests and the coverage gate. GitHub only allows a merge into `main` when Jenkins is green and a
teammate approved the pull request.

## Team

| Part | Who |
|---|---|
| Workflow engine, guard rules, reviews, workflow designer | Houssam |
| Projects, issues, history, Kanban board, issue form | Amine |
| Query language, search, saved filters, app shell, Jenkins | Hamza |
| Database and migrations, users and roles, sprints, reports | Yahya |

## Layout

```
src/main/java/com/flowtrack/
  api/        shared contract used by every part
  db/         database, transactions, migrations
  workflow/   workflow engine and designer
  issue/      projects, issues, board
  query/      query language and search
  user/  sprint/  report/
  app/        start-up, AppContext, main window logic
  ui/         JavaFX screens
src/test/java/...   same packages
docs/uml/           class diagrams
```

## How we work

See [CONTRIBUTING.md](CONTRIBUTING.md). Short version: never commit on `main`, one branch and
one pull request per task, a teammate reviews before merging, and Jenkins must be green.
