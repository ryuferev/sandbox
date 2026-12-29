# HTTP API

The default base URL is `http://127.0.0.1:8080`. Times are UTC. Each process
owns one in-memory collection of environments.

## Create

Send `POST /environments` with `Content-Type: application/json`.

```json
{"name":"preview-42","ttlMinutes":30}
```

- `name` is required. Use 1–40 lowercase letters, digits and hyphens, starting
  with a letter. Names are labels and can be reused.
- `ttlMinutes` is optional. Use a whole number from 1 to 1440. The default is 60.
- The server rejects unknown or duplicate fields and limits the body to 4096 bytes.

A 202 response includes the initial record and a `Location` header with the
status path. The provider may still decline an accepted request.

```json
{
  "id": "a2548f86-7401-43e0-8f09-a8a5abfde607",
  "name": "preview-42",
  "createdAt": "2026-04-02T09:00:00Z",
  "expiresAt": "2026-04-02T09:30:00Z",
  "status": "PROVISIONING",
  "failure": null
}
```

## Read and release

| Operation | Response |
| --- | --- |
| GET /environments/{id} | 200 with the current record. Use the UUID from the Location header. |
| DELETE /environments/{id} | 204 with an empty body. Repeating deletion is safe. |
| GET /health | 200 while the HTTP process is serving requests. |
| GET /metrics | 200 with `environments` counts by status and `activeAllocations` at the provider. |

PROVISIONING can become READY or FAILED. FAILED includes a provider reason
in `failure`. Names beginning with `system-` demonstrate rejection. DELETE
leaves a DELETED record. The lease sweep leaves an EXPIRED record, even if
the client subsequently calls DELETE.

Environment and provider counts are sampled separately. During provisioning or
cleanup they can briefly disagree. After work settles, each READY environment
should own exactly one active allocation. Use the environment ID from the
response to find provider failures in the server log.

## Errors

Application errors carry an `error` string. Typical codes are 400 for invalid
input, 404 for an unknown environment, 405 for an unsupported method, 413 for
oversized requests and 415 for an unsupported content type.
