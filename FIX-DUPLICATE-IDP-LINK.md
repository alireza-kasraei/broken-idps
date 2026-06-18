# Fix: Duplicate IDP Link Error on First Broker Login

## Problem

In the `first broker login` authentication flow for `mainrealm`, the `idp-confirm-link` authenticator in the "Handle Existing Account" subflow throws a `ModelDuplicateException` when a federated identity link from the same Identity Provider already exists for the user.

## Solution

Replace the `idp-confirm-link` authenticator with Keycloak's built-in `idp-confirm-override-link` authenticator (available since Keycloak 20+).

The `idp-confirm-override-link` authenticator handles existing IDP links gracefully by prompting the user to confirm overriding the existing link, rather than failing with a duplicate exception.

## Changes

- **`keycloak/realms/mainrealm-realm.json`** — Swapped `idp-confirm-link` → `idp-confirm-override-link` in the "Handle Existing Account" subflow (REQUIRED, priority 10).
- **`docker-compose.yml`** — Added a Keycloak service (`quay.io/keycloak/keycloak:26.0`) with `start-dev --import-realm`, connected to the existing Postgres service, mounting realm config for auto-import.

## No Custom SPI Required

This approach uses a built-in Keycloak authenticator — no custom Java SPI or JAR deployment is needed.
