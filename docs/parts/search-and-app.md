# Search, saved filters and the application shell (Hamza)

Classes: `query/`, `query/ast/`, `app/`, the main screens in `ui/`. Class diagram: [uml/app.puml](../uml/app.puml).

![Classes of the app and search part](../img/app.svg)

## The query language

```
type = bug AND priority >= high AND assignee = me
sprint = current AND NOT label = ui
text ~ "login" ORDER BY priority DESC
```

The text goes through a lexer (tokens), a parser (a syntax tree), and a visitor that writes a SQL query
with `?` parameters, so the user can never inject SQL. The query is checked at every key stroke and the
error shows the exact position.

![Search](../img/seq-search.svg)

## Design patterns

| Pattern | Class | Why |
|---|---|---|
| Interpreter + Composite | `query/ast`: `AndExpr`, `OrExpr`, `NotExpr`, `ComparisonExpr` | the query is a tree of expressions |
| Visitor | `ExprVisitor`, `SqlTranslator` | new operations on the tree without changing its classes |
| Facade | `QueryCompiler` | one call hides lexer, parser, checks and translation |
| Mediator | `ScreenMediator` | the panels of the main window do not know each other |
| Composite | `ProjectViews` | the tabs that follow the project are seen as one panel |

## Home tab and new projects

`DashboardModel` gathers my open issues over every project (most urgent first), the urgent issues nobody
took, and the days left in each active sprint. `ProjectFormModel` proposes a key from the project name
("Mobile App" → MA) and shows the errors of the project service.

## Start-up and login

![Login](../img/seq-login.svg)

`AppContext` is the composition root: the only class that creates the real services and connects them.
The tests build the same graph on an in-memory database.

## Continuous integration

![CI pipeline](../img/ci-pipeline.svg)

## Tests

- `LexerTest`, `ParserTest`, `SqlTranslatorTest`, `SearchServiceImplTest`, `SavedFilterServiceTest`,
  `ScreenMediatorTest`, `AppContextTest`, `LoginModelTest`, `DashboardModelTest`, `ProjectFormModelTest`...
- Acceptance scenario `AppStartupIT`: first start, login, demo project, search, a shared filter, logout.
