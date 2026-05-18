# broken-idps

This sample application and its setup demonstrate an issue observed on some sites where, for an unknown reason, some users from the LDAP realm change — specifically, a user is removed and a new user with the same properties is created, so everything remains the same except the user ID. Because those users are already linked to users in the main realm, Keycloak throws an exception during login.

This is a simple web application that simulates the situation. It uses the latest version of the open-source Keycloak (keycloak-26.6.1 at the time of writing).

## Setup

### 1. Keycloak

Download a fresh Keycloak distribution and update `keycloak.conf` with the following values:

```
db=postgres
db-username=keycloak
db-password=keycloak
db-url=jdbc:postgresql://localhost:5432/keycloak
http-port=8081
```

A Docker Compose file is provided to run the PostgreSQL database:

```
docker-compose up
```

Then start Keycloak in development mode:

```
./kc.sh start-dev
```

Navigate to `http://localhost:8081` and create an admin user.

### 2. Realms

Import the three realms from the `keycloak/realms` directory. Each realm contains a user named `user1` with `password` as the credential.

### 3. Web Application

Start the application with Maven:

```
mvn clean package wildfly:run
```

WildFly will start up and the application will be accessible at `http://localhost:8080/my-webapp`.

## Reproducing the Issue

The `http://localhost:8080/my-webapp/secured` endpoint is protected. Accessing it will redirect you to Keycloak for authentication.

Please clear your browser's cookies to logout.

1. On Keycloak's login page, select the **"internal"** identity provider and log in. Keycloak will show a user collision page — link the users and the secured page will become accessible.
2. Repeat the same steps with the **"ldap1"** identity provider.

At this point, you have a user named `user1` in `mainrealm` linked to two users, each in a different realm. The `federated_identity` table should look similar to this:

```
"internal"	"4056d7fb-4ebf-4c84-853f-b684b5eb82f4"	"00bd0f6e-f6c4-462f-b8a9-a588f605bcca"	"user1"		"2deb9154-ca43-4c9c-9af5-b576ad6f428f"
"ldap1"	"4056d7fb-4ebf-4c84-853f-b684b5eb82f4"	"92fb99ec-fd20-43a3-b712-9ef52af7a7c7"	"user1"		"2deb9154-ca43-4c9c-9af5-b576ad6f428f"
```

To simulate the on-site issue, alter the `federated_user_id` of the `ldap1` database record by appending a character to the end of the current value and commit the change. Now, if you log in again by selecting the `ldap1` identity provider, the user collision page is shown but Keycloak throws an exception at the end of the process:
```
 org.keycloak.models.ModelDuplicateException: Duplicate resource error
        at org.keycloak.connections.jpa.support.EntityManagerProxy.convert(EntityManagerProxy.java:145)
        at org.keycloak.connections.jpa.support.EntityManagerProxy.invoke(EntityManagerProxy.java:113)
        at jdk.proxy2/jdk.proxy2.$Proxy57.flush(Unknown Source)
        at org.keycloak.models.jpa.JpaUserProvider.addFederatedIdentity(JpaUserProvider.java:180)
        at org.keycloak.storage.UserStorageManager.addFederatedIdentity(UserStorageManager.java:800)
        at org.keycloak.models.cache.infinispan.UserCacheSession.addFederatedIdentity(UserCacheSession.java:932)
        at org.keycloak.services.resources.IdentityBrokerService.afterFirstBrokerLogin(IdentityBrokerService.java:902)
        at org.keycloak.services.resources.IdentityBrokerService.afterFirstBrokerLogin(IdentityBrokerService.java:851)
        at org.keycloak.services.resources.IdentityBrokerService$quarkusrestinvoker$afterFirstBrokerLogin_c7d77ce1b50684afa591bc543ecb601ed7453bf4.invoke(Unknown Source)
        at org.jboss.resteasy.reactive.server.handlers.InvocationHandler.handle(InvocationHandler.java:29)
        at io.quarkus.resteasy.reactive.server.runtime.QuarkusResteasyReactiveRequestContext.invokeHandler(QuarkusResteasyReactiveRequestContext.java:190)
        at org.jboss.resteasy.reactive.common.core.AbstractResteasyReactiveContext.run(AbstractResteasyReactiveContext.java:147)
        at io.quarkus.vertx.core.runtime.VertxCoreRecorder$15.runWith(VertxCoreRecorder.java:677)
        at org.jboss.threads.EnhancedQueueExecutor$Task.doRunWith(EnhancedQueueExecutor.java:2651)
        at org.jboss.threads.EnhancedQueueExecutor$Task.run(EnhancedQueueExecutor.java:2630)
        at org.jboss.threads.EnhancedQueueExecutor.runThreadBody(EnhancedQueueExecutor.java:1622)
        at org.jboss.threads.EnhancedQueueExecutor$ThreadBody.run(EnhancedQueueExecutor.java:1589)
        at org.jboss.threads.DelegatingRunnable.run(DelegatingRunnable.java:11)
        at org.jboss.threads.ThreadLocalResettingRunnable.run(ThreadLocalResettingRunnable.java:11)
        at io.netty.util.concurrent.FastThreadLocalRunnable.run(FastThreadLocalRunnable.java:30)
        at java.base/java.lang.Thread.run(Thread.java:840)
Caused by: java.sql.BatchUpdateException: Batch entry 0 insert into FEDERATED_IDENTITY (REALM_ID,TOKEN,FEDERATED_USER_ID,FEDERATED_USERNAME,IDENTITY_PROVIDER,USER_ID) values (('4056d7fb-4ebf-4c84-853f-b684b5eb82f4'),(NULL),('92fb99ec-fd20-43a3-b712-9ef52af7a7c7'),('user1'),('ldap1'),('2deb9154-ca43-4c9c-9af5-b576ad6f428f')) was aborted: ERROR: duplicate key value violates unique constraint "constraint_40"
  Detail: Key (identity_provider, user_id)=(ldap1, 2deb9154-ca43-4c9c-9af5-b576ad6f428f) already exists.  Call getNextException to see other errors in the batch.
        at org.postgresql.jdbc.BatchResultHandler.handleError(BatchResultHandler.java:165)
        at org.postgresql.core.ResultHandlerDelegate.handleError(ResultHandlerDelegate.java:52)
        at org.postgresql.core.v3.QueryExecutorImpl.processResults(QueryExecutorImpl.java:2561)
        at org.postgresql.core.v3.QueryExecutorImpl.execute(QueryExecutorImpl.java:672)
        at org.postgresql.jdbc.PgStatement.internalExecuteBatch(PgStatement.java:892)
        at org.postgresql.jdbc.PgStatement.executeBatch(PgStatement.java:916)
        at org.postgresql.jdbc.PgPreparedStatement.executeBatch(PgPreparedStatement.java:1778)
        at io.agroal.pool.wrapper.StatementWrapper.executeBatch(StatementWrapper.java:342)
        at org.hibernate.engine.jdbc.batch.internal.BatchImpl.lambda$performExecution$0(BatchImpl.java:256)
        at org.hibernate.engine.jdbc.mutation.internal.PreparedStatementGroupSingleTable.forEachStatement(PreparedStatementGroupSingleTable.java:63)
        at org.hibernate.engine.jdbc.batch.internal.BatchImpl.performExecution(BatchImpl.java:245)
        at org.hibernate.engine.jdbc.batch.internal.BatchImpl.execute(BatchImpl.java:224)
        at org.hibernate.engine.jdbc.internal.JdbcCoordinatorImpl.executeBatch(JdbcCoordinatorImpl.java:194)
        at org.hibernate.engine.spi.ActionQueue.executeActions(ActionQueue.java:658)
        at org.hibernate.engine.spi.ActionQueue.executeActions(ActionQueue.java:505)
        at org.hibernate.event.internal.AbstractFlushingEventListener.performExecutions(AbstractFlus
```