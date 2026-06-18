# Fix: Duplicate IDP Link on First Broker Login

## Problem

When the "Handle Existing Account" flow runs during first broker login, Keycloak's
`idp-confirm-link` step tries to add a federated identity link. If a stale link from
the same IDP already exists for that user, it throws:

```
ModelDuplicateException: Duplicate resource error
  → duplicate key value violates unique constraint "constraint_40"
```

## Solution Options

### Option 1: Custom Authenticator SPI (keycloak-spi/)

A custom authenticator (`idp-confirm-link-override`) runs **before** `idp-confirm-link`.
It checks whether the user already has a federated identity from the incoming IDP and
removes the stale link before the default flow tries to re-add it.

**Flow structure (mainrealm-realm-option1.json):**

```
Handle Existing Account
  ├── [REQUIRED] idp-confirm-link-override   ← removes stale link if present
  ├── [REQUIRED] idp-confirm-link            ← proceeds normally (no duplicate)
  └── [REQUIRED] Account verification options
```

**Deployment:**

```bash
cd keycloak-spi
mvn clean package
# Copy the JAR into Keycloak's providers directory:
cp target/idp-link-override-authenticator.jar /opt/keycloak/providers/
# Rebuild Keycloak (if using Quarkus distribution):
/opt/keycloak/bin/kc.sh build
```

Then import `mainrealm-realm-option1.json` or manually add the step in the Admin Console.

---

### Option 2: Built-in `idp-confirm-override-link` (no custom code)

Keycloak (20+) ships with `idp-confirm-override-link` which is designed to handle the
scenario where a link already exists. It prompts the user to confirm overriding the
existing link.

**Flow structure (mainrealm-realm-option2.json):**

```
Handle Existing Account
  ├── [REQUIRED] idp-confirm-override-link   ← replaces idp-confirm-link
  └── [REQUIRED] Account verification options
```

**Deployment:**

Simply import `mainrealm-realm-option2.json` or change the step in the Keycloak Admin
Console:

1. Go to **Authentication → first broker login → User creation or linking → Handle Existing Account**
2. Delete the `idp-confirm-link` execution
3. Add execution → select `idp-confirm-override-link` → set to REQUIRED
4. Ensure it's the first step (priority 10)

---

## Trade-offs

| Aspect | Option 1 (Custom SPI) | Option 2 (Built-in) |
|--------|----------------------|---------------------|
| Custom code | Yes (JAR to maintain) | No |
| User interaction | Transparent (no prompt) | Shows override confirmation page |
| Keycloak version | Any (SPI is portable) | 20+ required |
| Risk | Must keep SPI in sync with KC upgrades | Relies on built-in behavior |
