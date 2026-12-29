# Sandbox

Sandbox gives developers a short-lived environment for trying out a change. A client
requests an environment, follows its status, and releases it when finished. A lease
bounds the lifetime of forgotten environments.

The service targets a single machine. A local infrastructure simulator makes the
full lifecycle reproducible without a cloud account.
