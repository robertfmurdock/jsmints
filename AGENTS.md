# Agent Guidance

When writing or reviewing Testmints tests, use `$testmints` if installed. The
[upstream Testmints skill](https://github.com/robertfmurdock/testmints/tree/master/skills/testmints)
can be installed with `$skill-installer`.
For repository-specific test boundaries and conventions, read [TESTING.md](TESTING.md).

Before changing Gradle build logic, check the [Gradle maintenance backlog](GRADLE-MAINTENANCE.md)
for related work. When addressing an item, update the checklist in the same
change with what you verified and any work that remains.

For the follow-up Gradle refactors, see the [refactoring initiative](GRADLE-REFACTORING.md)
and log decisions, verification, and changes of direction alongside the work.

Run `git add` and `git commit` as separate, standalone commands so Codex
can match their saved approvals. Run file edits and verification separately.

## Keep solutions simple

Build the simplest solution that addresses the observed problem. Added
complexity has a cost: do not add classification, filtering, or special-case
handling to optimize rare cases unless that cost is justified. Accept small,
bounded inefficiencies, such as an extra retry or a redundant run, over
machinery that brings its own failure modes. Ask about narrowing or elaborating
the simple version only when its costs feel substantially impactful; most are
not worth a question. Frame such questions neutrally ("Is the general version
OK, or should this cover only X?"), not as a downside of the simple version.

## Running Gradle on the agent host

Run `./gradlew` directly from the repository working directory using the
execution tool's outside-sandbox mode and existing command approval. In
`exec_command`, use `sandbox_permissions = "require_escalated"`. This also
applies to focused Node and JVM tasks because they can start a daemon that a
later browser task reuses. Browser processes inherit the daemon's restrictions.

Reuse daemons started outside the sandbox. If a sandboxed daemon was started,
run `./gradlew --stop` outside the sandbox before retrying a browser task, when
no other build is using it. Use `--no-daemon` for an isolated run if an existing
daemon's provenance is uncertain and it cannot safely be stopped.

Pass `--console=plain` for long runs and poll the execution session for output.
Pipes, redirects, and shell wrappers can prevent the saved `./gradlew` approval
from matching. Treat a browser launch failure separately from an assertion
failure after a browser connects.
