# Testing Library wrapper improvements

[Issue #1403](https://github.com/robertfmurdock/jsmints/issues/1403) reports missing interactions,
missing accessible-description queries, and a broken screen binding in Karma/webpack.

## Expected changes

- [x] Resolve `TestingLibraryReact.screen` in a Kotlin/JS Karma/webpack
  consumer. Reproduce with a public screen query after rendering in Chrome.
  Keep the Kotlin entry point and verify the module binding in Chrome and
  Node/jsdom.
- [x] Add suspending keyboard and pointer conveniences to the existing
  `UserEvent.setup()` session. Preserve upstream tab behavior when Shift is
  held and cover focus movement, Escape, and hover transitions in the
  user-event library.
- [x] Add accessible descriptions to the existing role options. Verify that
  screen and scoped queries distinguish controls with the same role and name
  using their computed description.
- [x] Include adjacent operations that use the same small bindings. Add
  `clear`, `dblClick`, `tripleClick`, `copy`, `cut`, and `paste`. Add `hidden`,
  `level`, `checked`, `pressed`, `expanded`, and `busy` to role options.
  Preserve upstream defaults and leave richer pointer actions and matcher
  shapes for concrete use cases.

## Verification

Keep browser-specific coverage in the consumer fixture and behavior coverage in
the owning Node/jsdom suites, as described in [TESTING.md](TESTING.md).

The original bundle passed in UMD mode. With ES modules, webpack selected
Testing Library's ES entry point and reported that the default export requested
by the old binding did not exist. The browser regression test failed before the
binding change. The wrapper now imports the named exports it calls, and the
same test passes in headless Chrome. The consumer fixture runs this test during
`check`, and CI resolves its Chromium executable from the existing Playwright
installation.

The owning Node/jsdom suites passed with focus movement, held Shift, Escape,
hover, input editing, clipboard operations, and accessible-description coverage.

The full Java 21 `./gradlew check` passed with an unsandboxed Gradle daemon.
The WDIO fixture used ports 28080 and 28443 because the Coupling stack occupied
80 and 443.
A separate Karma rerun also passed using the Playwright-installed Chromium
executable selected by the CI workflow.

Test review strengthened the scoped query with a matching button outside its
container, split the held-Shift cases, and checked the event sequence for each
multi-click gesture. Temporary faults confirmed that querying the whole document,
changing the Shift handling, or replacing gestures with repeated single clicks
caused the corresponding tests to fail.

## Wait options

[Issue #1401](https://github.com/robertfmurdock/jsmints/issues/1401) requests
testing-library's wait options on asynchronous queries and `waitFor`.

- [x] Add `WaitForOptions` with `timeout`, `interval`, `onTimeout`, and
  `mutationObserverOptions`. Testing Library interprets the fields, so the
  wrapper only passes the object through.
- [x] Add a defaulted `waitForOptions` parameter to every `findBy*` and
  `findAllBy*` query, including scoped `within` queries. The bindings leave the
  matcher-options argument undefined. Matcher options wait for a concrete use
  case, as above.
- [x] Accept options on `TestingLibraryReact.waitFor`. Options come before the
  callback so the callback can stay a trailing lambda; existing
  `waitFor { }` calls are unchanged.
- [x] Keep source compatibility through default arguments. Libraries compiled
  against earlier signatures must be rebuilt.

### Verification

Each query family forwards options separately, so each `find` and `findAll`
query, and `waitFor`, has a scenario. The scenario waits for a missing element
with a 10 ms timeout and an `onTimeout` that replaces the error, then asserts
that the query fails with that same error. The short timeout only keeps the
suite fast; the options travel as one object, so `onTimeout` arriving shows
the rest arrived too. Before forwarding was added, all 11 scenarios failed
with Testing Library's default message and the existing scenarios passed. Scoped
queries share the screen forwarding code, so they have no separate scenario.
