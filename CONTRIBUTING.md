# How we work

## Every task

```bash
git checkout main
git pull
git checkout -b <your-name>/<short-topic>     # e.g. amine/issue-validator
# ... write the test first, then the code ...
./mvnw verify                                 # must end with BUILD SUCCESS
git push -u origin <your-name>/<short-topic>
gh pr create --fill                           # then ask your partner to review
```

## Rules

1. Never commit on `main`.
2. One task = one branch = one pull request. Merge it within a day or two, then delete the branch.
3. `git pull` on `main` every morning.
4. Commit messages finish the sentence "If applied, this commit will ..." (e.g. `Add issue validator`).
5. Small commits, from your own account.
6. Never reuse a merged branch.
7. One approval to merge. Review partners: Hamza and Yahya, Houssam and Amine.
8. Changes to the `api` package need all four approvals. Tell the group first.
9. The author merges, not the reviewer.
10. Answer a review within a day.
11. Only edit your own package. For someone else's code, comment on their PR.
12. Never commit secrets (tokens, passwords) or IDE files (`.idea/`).
13. Write the test before the code.
14. Use the terminal for Git (WSL on Windows, Terminal on Mac).
15. Line endings: LF (IntelliJ: Settings > Editor > Code Style > Line separator: Unix and macOS).
16. One message a day in the group chat: done / doing / blocked.
17. Stuck for more than 30 minutes? Ask the person concerned.

## Tests

- `SomethingTest` = unit test of one class, other parts replaced by fakes or Mockito.
- `SomethingIT` = integration test with a real SQLite database.
- Pick test values at the edges: for a title of 1 to 200 characters, test 0, 1, 200 and 201.
