# Fix: Duplicate IDP Link on First Broker Login

## Problem

When the "Handle Existing Account" flow runs during first broker login, Keycloak's
`idp-confirm-link` step tries to add a federated identity link. If a stale link from
the same IDP already exists for that user, it throws:

```
ModelDuplicateException: Duplicate resource error
  → duplicate key value violates unique constraint "constraint_40"
```

## Solution: Custom Authenticator SPI (`keycloak-spi/`)

A custom authenticator (`idp-confirm-link-override`) runs **before** `idp-confirm-link`.
It checks whether the user already has a federated identity from the incoming IDP and
removes the stale link before the default flow tries to re-add it.

**Flow structure:**

```
Handle Existing Account
  ├── [REQUIRED] idp-confirm-link-override   ← removes stale link if present
  ├── [REQUIRED] idp-confirm-link            ← proceeds normally (no duplicate)
  └── [REQUIRED] Account verification options
```

## Build & Run

```bash
# Build the SPI JAR
cd keycloak-spi
mvn clean package

# Start everything (Postgres + Keycloak with the SPI and realm import)
cd ..
docker compose up -d
```

The `docker-compose.yml` mounts the built JAR into Keycloak's providers directory and
imports the realm configs from `keycloak/realms/` automatically.

## Manual Deployment (without Docker Compose)

```bash
cd keycloak-spi
mvn clean package
cp target/idp-link-override-authenticator.jar /opt/keycloak/providers/
/opt/keycloak/bin/kc.sh build
```

Then add the `idp-confirm-link-override` execution as the first step in the
"Handle Existing Account" subflow via the Admin Console.
