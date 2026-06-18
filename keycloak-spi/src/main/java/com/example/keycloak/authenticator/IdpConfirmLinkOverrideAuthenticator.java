package com.example.keycloak.authenticator;

import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.AuthenticationFlowError;
import org.keycloak.authentication.Authenticator;
import org.keycloak.broker.provider.BrokeredIdentityContext;
import org.keycloak.models.FederatedIdentityModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.sessions.AuthenticationSessionModel;

import java.util.stream.Stream;

/**
 * Custom authenticator that links an IDP identity to an existing account.
 * If a federated identity link from the same IDP already exists for the user,
 * it removes the stale link first to avoid a ModelDuplicateException,
 * then proceeds with the normal confirm-link flow.
 */
public class IdpConfirmLinkOverrideAuthenticator implements Authenticator {

    private static final String BROKERED_CONTEXT_NOTE = "BROKERED_CONTEXT";
    private static final String EXISTING_USER_INFO = "EXISTING_USER_INFO";

    @Override
    public void authenticate(AuthenticationFlowContext context) {
        AuthenticationSessionModel authSession = context.getAuthenticationSession();
        KeycloakSession session = context.getSession();
        RealmModel realm = context.getRealm();

        // Get the serialized brokered identity context from the auth session
        String brokerIdpAlias = authSession.getAuthNote("BROKERED_CONTEXT.identityProviderAlias");

        // Get the existing user that we're trying to link to
        String existingUserId = authSession.getAuthNote("EXISTING_USER_INFO");
        if (existingUserId == null) {
            // Fall through to the default behavior
            context.success();
            return;
        }

        UserModel existingUser = session.users().getUserById(realm, existingUserId);
        if (existingUser == null) {
            context.success();
            return;
        }

        if (brokerIdpAlias == null) {
            // Try alternate note key used in some KC versions
            brokerIdpAlias = authSession.getAuthNote("identity_provider");
        }

        if (brokerIdpAlias != null) {
            // Check if user already has a federated identity from this IDP
            FederatedIdentityModel existingLink = session.users()
                    .getFederatedIdentity(realm, existingUser, brokerIdpAlias);

            if (existingLink != null) {
                // Remove the stale link to prevent duplicate key violation
                session.users().removeFederatedIdentity(realm, existingUser, brokerIdpAlias);
            }
        }

        // Proceed with normal flow - the link will be added after authentication
        context.success();
    }

    @Override
    public void action(AuthenticationFlowContext context) {
        // No user action needed
        context.success();
    }

    @Override
    public boolean requiresUser() {
        return false;
    }

    @Override
    public boolean configuredFor(KeycloakSession session, RealmModel realm, UserModel user) {
        return true;
    }

    @Override
    public void setRequiredActions(KeycloakSession session, RealmModel realm, UserModel user) {
        // No required actions
    }

    @Override
    public void close() {
        // No resources to close
    }
}
