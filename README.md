# Sandbox

Sandbox gives developers a short-lived environment for trying out a change. A client
requests an environment, follows its status, and releases it when finished. A lease
bounds the lifetime of forgotten environments.

The service targets a single machine. A local infrastructure simulator makes the
full lifecycle reproducible without a cloud account.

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
