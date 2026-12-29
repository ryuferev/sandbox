# How a request becomes an environment

```mermaid
flowchart LR
    Client --> API[HTTP API]
    API --> Service[Environment service]
    Service --> Store[(Environment store)]
    Service --> Pool[Worker pool]
    Pool --> Worker[Provisioning worker]
    Worker --> Store
    Worker --> Provider[Infrastructure provider]
```

The service records a PROVISIONING snapshot, submits one task per environment
and returns that snapshot. Four workers share a process with the HTTP API.
The store serializes transitions and returns immutable snapshots. Calls to the
provider happen outside the store lock. A worker can publish READY or FAILED
only while its environment is still PROVISIONING.

## Provider contract

The environment ID identifies a client request. An allocation token identifies
one reservation in the provider. Two developers may use the same environment
name. The simulator holds up to 100 active reservations.

| Outcome | Meaning |
| --- | --- |
| Success | The provider holds the allocation under its token. Replaying it returns success. |
| REJECTED | The request is invalid. The provider reserves names starting with `system-`. |
| UNAVAILABLE | The provider is at capacity and has declined this call. Capacity may become available later. |
| TIMEOUT | The response was lost. The allocation may already exist. |

The local simulator responds synchronously. Tests can substitute a provider to
model response loss. A release is synchronous and idempotent, even when the
reservation never existed. The worker releases an allocation it cannot publish.

## Deletion

DELETE marks the environment DELETED and detaches any published allocation in
one store operation. The service then releases that token. A provider call
already underway may finish later. Its worker owns the unpublished allocation
until the store accepts it or the worker releases it. Once deleted, an environment
must never become READY again or start new provisioning work.

## Leases

Leases start at acceptance and default to one hour. Every ten seconds the
cleanup thread expires pending and ready environments at or past their deadline.
The sweep marks them EXPIRED and collects the attached tokens under the same
lock. Release happens after the sweep. As with deletion, an in-flight call
can finish but its result cannot reactivate the environment.
Status records remain available for the life of this process.
