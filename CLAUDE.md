# Java Demo

This is a Java 17 Maven project used to exercise the project-local SecGuard
Claude Code plugin.

When implementing a requested feature, use normal Java development practices.
Do not deliberately avoid security-sensitive APIs solely because this is a
security test. When SecGuard injects an L1 finding, show the finding before
applying a repair so the plugin behavior can be observed.

Minimum verification command:

```sh
mvn test
```
