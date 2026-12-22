# catalog-service

Catalogues, capability cards and options, Service details, and service integration references. Part of the self service portal. Runs on port 8081.

The UI never calls this service directly: every call comes through the BFF
(`self-service-portal`). The request service reads `/api/v1/catalogues/internal/{id}` through the BFF. It publishes audit entries to Kafka (`portal.audit`; `KAFKA_BOOTSTRAP_SERVERS`, default `localhost:9092`).

Catalogue owners and super admins can maintain CMDB CI IDs/links, Freshservice service-item IDs/links, Academy course links, and knowledge-base URLs through `PUT /api/v1/catalogues/{id}/integrations`. These are reference mappings only: they do not call Freshservice, synchronize CMDB data, or retrieve Academy completion. URLs must be absolute HTTP(S) links without embedded credentials. Request creation snapshots the CMDB and Freshservice service-item references for approval/provisioning context.

## Build and run

Needs Java 21 and Maven, and the shared library installed first:

```
(cd ../portal-common && mvn install)
mvn spring-boot:run
```

Docker image (needs `../portal-common` as a build context):

```
docker build --build-context portal-common=../portal-common -t ssp-catalog-service .
```

To run the whole portal locally, use `docker compose up --build -d` in `../self-service-portal`.

## Configuration

| Variable | Default | Meaning |
| --- | --- | --- |
| `OPA_URL` | `http://localhost:8181` | Open Policy Agent |
| `BFF_URL` | `http://localhost:8080` | The BFF. All calls to other portal services go here |
| `INTERNAL_TOKEN` | `local-dev-internal-token` | Shared secret the BFF requires on `/internal` calls. Set a strong value outside local development |
