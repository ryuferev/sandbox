# Allocation ownership

**Decision** · Accepted

Provider calls can outlast the HTTP request and even the lifetime of an
environment. Holding the store lock during a provider call would block every
status read and deletion behind one slow reservation.

The worker owns the allocation until the store accepts a READY transition.
The store atomically checks the current status and publishes the token.
The service takes ownership on deletion or expiry by detaching that token
while it updates the record. Each owner releases resources outside the lock.

This design relies on a single initial task per environment, immutable status
snapshots and a provider that can release by token after a lost response.
We retain terminal records so a late worker can still examine the outcome.
For this local service the process lifetime bounds that history.
