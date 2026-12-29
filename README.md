# Sandbox

Sandbox gives developers a short-lived environment for trying out a change. A client
requests an environment, follows its status, and releases it when finished. A lease
bounds the lifetime of forgotten environments.

The service targets a single machine. A local infrastructure simulator makes the
full lifecycle reproducible without a cloud account.

For development or code review with an AI assistant, see the [AI guide](AI_GUIDE.md).

## Run locally

Use JDK 21. The wrapper downloads Maven on first use.

```sh
./mvnw verify
java -jar target/sandbox.jar
```

Check the process with `curl http://127.0.0.1:8080/health`. Pass a port as the first
argument to the jar to change the default. The server listens on loopback.

## Request an environment

```sh
curl -i -H 'Content-Type: application/json' -d '{"name":"preview"}' http://127.0.0.1:8080/environments
```

The server accepts the request with HTTP 202. Use the path in the `Location`
header to fetch the current status with GET. Each POST requests a new environment.
Restarting the process clears all data.

## Find your way around

Read the [API examples](docs/api.md) and [lifecycle diagram](docs/architecture.md).
The [ownership decision](docs/decisions/001-allocation-ownership.md) explains
how the service coordinates a provider call with a concurrent release.

| Area | Entry point |
| --- | --- |
| Server and executors | [Sandbox](src/main/java/dev/sandbox/Sandbox.java) |
| Request handling | [EnvironmentApi](src/main/java/dev/sandbox/api/EnvironmentApi.java) |
| Leases and deletion | [EnvironmentService](src/main/java/dev/sandbox/service/EnvironmentService.java) |
| Atomic transitions | [EnvironmentStore](src/main/java/dev/sandbox/repository/EnvironmentStore.java) |
| Allocation lifecycle | [ProvisioningWorker](src/main/java/dev/sandbox/worker/ProvisioningWorker.java) |
| Provider guarantees | [Provider](src/main/java/dev/sandbox/provider/Provider.java) |

The simulator and the API share a process. This keeps local development simple.
There is no durable storage, authentication or multi-process coordination.
See [Contributing](CONTRIBUTING.md) for development and test conventions.
