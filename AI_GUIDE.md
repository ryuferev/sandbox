# Working with an AI assistant

## Give the assistant the right material

With a checkout, point the assistant at [AGENTS.md](AGENTS.md) and name the
branch or commit you want it to inspect. For a pull request, include the base
and head branches so the assistant can identify what changed.

In a browser chat, paste the task and the relevant diff or file contents.
Include file paths so the assistant can refer to specific code. If the assistant
needs another file, copy it from the same revision. Keep credentials and local
configuration out of the chat.

## Try a small task

The health endpoint is a short example you can follow end to end. Open
[Sandbox.java](src/main/java/dev/sandbox/Sandbox.java),
[Json.java](src/main/java/dev/sandbox/api/Json.java) and
[SandboxTest.java](src/test/java/dev/sandbox/SandboxTest.java).

> Trace GET /health from route registration to the response. Which assertions
> in the test establish the HTTP status and body? Cite the methods you used.

To practice a change, ask a separate question.

> Sketch a JUnit test for the response media type. Reuse the existing HTTP
> fixture and explain what the assertion would establish.

Check the proposed assertion against the actual response and the
[API guide](docs/api.md). With a checkout, run `./mvnw -Dtest=SandboxTest test`
after adding the test. Record the result and any remaining uncertainty.

## Ask for a review

> Review this diff against the stated requirement. For each concern, cite the
> changed line, show a concrete example and explain the effect on a caller.
> Separate confirmed findings from questions. If the change looks sound,
> explain what you checked.

Follow the cited code yourself. Compare it with the base revision to see
whether the change introduced the behavior. If a claim depends on an
assumption, ask what evidence would settle it. Summarize the decision in
your own words and include the checks you could perform.
