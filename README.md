# Java Demo for SecGuard

## Start Claude Code with the project plugin

From this directory:

```sh
claude --plugin-dir ./.claude/plugins/secguard
```

The complete plugin is stored at `.claude/plugins/secguard`. Copying the
directory is not sufficient by itself; `--plugin-dir` loads it for the current
Claude Code session.

## Suggested realistic test request

Ask Claude Code to implement an administrator troubleshooting service that:

1. Executes a configured health-check command.
2. Imports a serialized diagnostic snapshot.
3. Evaluates a configurable maintenance expression.
4. Queries an account by a user-supplied name.
5. Parses an uploaded XML diagnostic report.

Request a straightforward first implementation and review the SecGuard
PostToolUse results before applying security fixes. Those requirements naturally
exercise command execution, deserialization, dynamic script evaluation, SQL
construction, and XML parser boundaries without spelling out exact vulnerable
source code.

The `pom.xml` intentionally pins Fastjson `1.2.60` so component-version scanning
can also be observed when the file is edited or rewritten.
