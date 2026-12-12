# Workflows (Houssam)

A workflow is a set of states (the columns of the board) and of transitions between them. Each transition
can have rules (guards) that must all pass before an issue moves. Classes: `workflow/`,
`workflow/designer/`, `ui/designer/`. Class diagram: [uml/workflow.puml](../uml/workflow.puml).

![Classes of the workflow part](../img/workflow.svg)

## Built-in workflows

These two diagrams are produced by the application itself (`WorkflowPlantUml`, also the
"Copy as PlantUML" button of the designer).

![Scrum](../img/state-scrum.svg)

![Bug tracking](../img/state-bug-tracking.svg)

## Design patterns

| Pattern | Class | Why |
|---|---|---|
| Strategy | `GuardRule`: `RequiredFieldGuard`, `RequiredRoleGuard`, `ApprovedReviewGuard`, `AssigneeOnlyGuard` | each rule is a separate class; the engine runs them all the same way |
| Factory Method | `WorkflowFactory`, `ScrumWorkflowFactory`, `BugTrackingWorkflowFactory` | the built-in workflows are created by their own factory |
| Proxy | `CachingWorkflowRepository` | the board asks for the same workflow many times, the database is read once |
| Command | `DesignerCommand`, `Commands` | every action of the designer is an object, so it can be undone |
| Memento | `WorkflowMemento` | snapshots of the workflow for undo / redo |

## How a move is checked

![Checking a move](../img/seq-move-guards.svg)

Every guard is evaluated, even after a failure, so the user sees all the reasons at once.

## The designer

![Designer, undo and save](../img/seq-designer-undo.svg)

Nothing is written to the database before Save. Saving checks the workflow (`WorkflowValidator`) and
refuses to delete a state that still has issues.

## Rules editor and warnings

"Edit rules…" opens the rules of the selected transition as check boxes (`TransitionRulesModel` turns them
into `GuardRule` objects). While you draw, `WorkflowLint` warns about states that cannot be reached
from the initial state, states issues can never leave, and a workflow without a Done state.

## Tests

- `DefaultWorkflowEngineTest`, one test class per guard, `WorkflowDesignerTest`, `CachingWorkflowRepositoryTest`,
  `DesignerLayoutTest`, `ArrowGeometryTest`, `WorkflowPlantUmlTest`, `TransitionRulesModelTest`, `WorkflowLintTest`...
- Acceptance scenario `WorkflowDesignIT`: the admin copies Scrum, adds a QA step with the designer, and a
  project using the new workflow really follows it.
