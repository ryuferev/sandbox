# Contributing

Use JDK 21. Run `./mvnw test` for fast feedback and `./mvnw clean verify`
before opening a pull request. On Windows use `mvnw.cmd`. The HTTP tests
bind to an ephemeral loopback port and use a fresh service for each test.

Keep changes focused. Describe the user-visible outcome, link the relevant
issue and explain what you tested. Include a regression test for bug fixes.
Cover time-dependent behavior with an injected clock or a manually drained
work queue. This keeps the suite repeatable without timing assumptions.

When changing a lifecycle transition, check the service, the store and the
provider together. Update the API examples if callers see a new field or status.
