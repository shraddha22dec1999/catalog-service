# catalog-service

Catalogues, capability cards and options, and Service details (services provided, tools and resources). Part of the self service portal. Runs on port 8081.

The UI never calls this service directly: every call comes through the BFF
(`self-service-portal`). The request service reads `/api/v1/catalogues/internal/{id}` through the BFF. It publishes audit entries to Kafka (`portal.audit`; `KAFKA_BOOTSTRAP_SERVERS`, default `localhost:9092`).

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
