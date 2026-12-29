# Working on Sandbox

Sandbox is a Java 21 HTTP service that runs in one process. A local simulator
keeps development and tests independent of cloud accounts.

## Find the right code

- Start with the [README](README.md) for setup and the package map. Application
  code lives under `src/main/java/dev/sandbox`. JUnit tests mirror that path
  under `src/test/java/dev/sandbox`.
- Read [the API guide](docs/api.md) for client-visible behavior and
  [the architecture notes](docs/architecture.md) for component boundaries.
  Use the revision under review when citing code or documentation.
- For a task that touches HTTP, start at the route registration in
  `Sandbox.java`. Keep HTTP parsing and response formatting in `api`,
  application behavior in `service`, and data access in `repository`.

## Make a change

- Follow the surrounding Java style and reuse existing helpers. Keep a patch
  focused on the requested behavior. Explain any new dependency.
- Preserve the documented API unless the task changes it. Update examples
  alongside any intentional change to the client contract.
- Put tests beside the closest existing suite. Name the behavior being tested
  and assert a result a caller can observe. Keep generated files in `target/`.

## Verify and report

Run commands from the repository root with JDK 21. Use `mvnw.cmd` on Windows.

| Goal | Command |
| --- | --- |
| Check the health endpoint | `./mvnw -Dtest=SandboxTest test` |
| Run all tests | `./mvnw test` |
| Build and verify the executable jar | `./mvnw clean verify` |

For a review, leave the working tree alone unless asked to edit. Connect each
finding to a changed line, explain the impact and describe how to check it.
Label assumptions and report which checks you actually ran. If you only have
a diff, ask for missing context before making claims about unseen code.

See [Contributing](CONTRIBUTING.md) for project conventions and the
[AI guide](AI_GUIDE.md) for examples of development and review requests.
