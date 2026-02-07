# Banking App (EJB 3.2 / JAX-RS / JMS)

Multi-module Java 8 application using EJB 3.2, JAX-RS, JPA (Hibernate), and JMS on WildFly 8.2 with MySQL.

## Modules
- `banking-ejb`: Entities, EJB services, JMS consumer
- `banking-web`: JAX-RS API resources and DTOs
- `banking-ear`: EAR packaging
- `banking-scripts`: WildFly CLI setup

## Build
```bash
mvn clean package
```

EAR output:
- `banking-ear/target/banking-ear-1.0.0-SNAPSHOT.ear`

## Deploy
1) Configure MySQL driver + datasource + JMS queue using `banking-scripts/wildfly-setup.cli`.
2) Deploy the EAR to WildFly 8.2 (`standalone/deployments`).

App context root: `/banking`
API base path: `/banking/api`

## API examples
```bash
# Login (JWT)
curl -X POST http://localhost:8080/banking/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"alice@example.com","password":"Secret123!"}'

# Create user
curl -X POST http://localhost:8080/banking/api/users \
  -H "Content-Type: application/json" \
  -d '{"name":"Alice","email":"alice@example.com","password":"Secret123!"}'

# Create account
curl -X POST http://localhost:8080/banking/api/accounts \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"userId":1,"initialBalance":1000.00,"currency":"USD"}'

# Transfer
curl -X POST http://localhost:8080/banking/api/transfers \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"fromAccountId":1,"toAccountId":2,"amount":50.00}'

# List transfers by account
curl -H "Authorization: Bearer <token>" http://localhost:8080/banking/api/transfers?accountId=1
```

## Notes
- MySQL driver (`mysql-connector-j-8.x.jar`) is required; update the CLI script path.
- JPA is configured to `hibernate.hbm2ddl.auto=update` for local development.
- JMS audit records are persisted by `TransferAuditConsumer`.
- JWT requires a secret configured via `-Dbanking.jwt.secret=<32+ char secret>` or env var `BANKING_JWT_SECRET`.
