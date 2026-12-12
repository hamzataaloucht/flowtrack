# FlowTrack – architecture

This page explains how the application is put together. Each part has its own page in [parts/](parts),
and every diagram is in [uml/](uml) (PlantUML source) and [img/](img) (rendered SVG).

## What the users can do

![Use cases](img/use-cases.svg)

Four roles: a **Reporter** creates and follows issues, a **Developer** also plans sprints, a **Reviewer**
approves the work, and an **Admin** can do everything, including designing workflows and creating projects.

## The parts and how they depend on each other

![Parts and dependencies](img/components.svg)

| Package | Content | Who |
|---|---|---|
| `api` | the interfaces and records every part shares (`IssueService`, `WorkflowEngine`, `Issue`, `User`...) | everyone |
| `db` | `Database` (connections, transactions), SQL migrations | Yahya |
| `user` | users, roles, password hashing, the session | Yahya |
| `workflow` | workflows, the engine that checks a move, guard rules, reviews, the designer | Houssam |
| `issue` | projects, issues, history, the board (model and controller) | Amine |
| `query` | the query language (lexer, parser, syntax tree, SQL translator), search, saved filters | Hamza |
| `sprint`, `report` | sprints and their states, velocity, progress, burndown, lead time | Yahya |
| `app` | `AppContext`, start-up, login, the mediator of the main window | Hamza |
| `ui` | the JavaFX screens, one package per part | everyone |

## SOLID in FlowTrack

- **Single responsibility** – a screen only draws; its logic is in a model class
  (`LoginModel`, `BoardModel`, `BoardController`, `IssueFormModel`, `WorkflowDesigner`, `SprintPlanningModel`).
  A repository only does SQL, a service only applies the rules.
- **Open/closed** – a new transition rule is a new `GuardRule` class, a new validation rule a new
  `IssueCheck`, a new card badge a new `CardDecorator`, a new report a new `SprintReport` subclass.
  Nothing existing has to change.
- **Liskov substitution** – `CachingWorkflowRepository` can replace `JdbcWorkflowRepository` anywhere;
  the in-memory fakes of the tests replace the real services.
- **Interface segregation** – small interfaces: `IssueChangeListener` has one method, the mediator
  talks to four small panel interfaces instead of one big window.
- **Dependency inversion** – the parts depend on `api/`, never on each other's classes.
  `AppContext` is the only place where the real classes are created and connected.

## Start-up and login

![Login](img/seq-login.svg)

`MainApp` opens the SQLite file in the user's home folder, runs the migrations, installs the built-in
workflows and the first admin account, then shows the login screen.

## Search

![Search](img/seq-search.svg)

## The main window

The panels never call each other: they go through `ScreenMediator`. The board, the list, the sprint
screen and the reports all follow the selected project, so they are grouped behind one `ProjectViews`
(Composite) and the mediator only sees one panel.

## Database

![Database](img/er-database.svg)

## Build and continuous integration

![CI pipeline](img/ci-pipeline.svg)

- Maven wrapper, Java 17, JavaFX 21, SQLite, JUnit 5, JaCoCo.
- `./mvnw verify` runs the unit tests (`*Test`), the acceptance scenarios (`*IT`) and the coverage gate
  (80 % of the lines, the JavaFX screens excluded).
- Jenkins runs in Docker and builds every pull request merged with `main`. GitHub only allows the merge
  when Jenkins is green and a teammate approved.
