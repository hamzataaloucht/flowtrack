# Issues and the Kanban board (Amine)

Projects, issues, their history, the board, the issue form and the CSV export.
Classes: `issue/`, `issue/card/`, `ui/board/`, `ui/issue/`. Class diagram: [uml/issue.puml](../uml/issue.puml).

![Classes of the issue part](../img/issue.svg)

## Design patterns

| Pattern | Class | Why |
|---|---|---|
| Builder | `Issue.builder()` | an issue has many optional fields; no constructor with 15 parameters |
| Prototype | `Issue.copy()` | we change a copy, never the original; comparing both gives the history lines |
| Observer | `IssueChangeListener`, `BoardModel` | the board refreshes itself when any issue changes |
| Chain of Responsibility | `IssueCheck`: `TitleCheck` → `DescriptionCheck` → `StoryPointsCheck` → `LabelsCheck` | each rule checks one thing; a new rule is a new link |
| Decorator | `CardDecorator`, `Badges` | priority, points, assignee and labels are stacked on a basic card |
| MVC | `BoardModel`, `BoardView`, `BoardController` | the view only draws, so the logic is unit tested |

## Creating an issue

![Creating an issue](../img/activity-create-issue.svg)

## Moving a card

![Drag and drop](../img/seq-drag-drop.svg)

The board never decides if a move is allowed: it asks the workflow engine (Houssam's part) and shows
every reason it gets back. When the move is saved, the issue service notifies its listeners and the
board model is one of them, so the view is redrawn.

## Comments

`CommentService` uses the `comments` table that was in the schema from the start. Everybody with the
COMMENT permission can write; only the author edits (the comment is then marked "edited"), and only
the author or an admin deletes. The comments appear in the details panel, under the "Move to" buttons.

## Tests

- Unit tests for every model class: `BoardModelTest`, `BoardControllerTest`, `IssueFormModelTest`,
  `IssueValidatorTest`, `CardDecoratorTest`, `ColumnHeaderTest`, `IssueCsvExporterTest`, `CommentServiceTest`...
- Acceptance scenario `BoardFlowIT`: a bug goes from To Do to Done, refused while it has no assignee,
  refused again without an approved review, then accepted for the reviewer.
