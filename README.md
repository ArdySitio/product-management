# Product Management

Web application for managing products: REST API with authentication, product CRUD and search,
plus a simple web UI.

## Tech stack

- Java 17, Spring Boot 3.5, Gradle
- Spring Security with JWT
- Spring Data JPA with H2 (file database, nothing to install)
- Thymeleaf, Bootstrap 5 and plain JavaScript (`fetch`)
- Log4j2
- JUnit 5, Mockito, MockMvc, JaCoCo

## Run locally

1. Install JDK 17 or newer.
2. Clone this repository and open its folder.
3. Start the application:
   - Linux/macOS: `./gradlew bootRun`
   - Windows: `.\gradlew.bat bootRun`
4. Open <http://localhost:8080>.
5. Register a user, then manage products.

The first run needs internet access to download Gradle and the dependencies.

### Configuration (optional environment variables)

| Variable      | Default                      | Description                                    |
|---------------|------------------------------|------------------------------------------------|
| `PORT`        | `8080`                       | HTTP port                                      |
| `JWT_SECRET`  | random on each start         | Token signing key, at least 32 characters      |
| `DB_URL`      | `jdbc:h2:file:./data/productdb` | JDBC URL                                    |
| `DB_USERNAME` | `sa`                         | Database user                                  |
| `DB_PASSWORD` | empty                        | Database password                              |

Set `JWT_SECRET` in any shared or production environment, otherwise users are logged out on every restart.

## Tests

```
./gradlew clean build
```

This runs the tests and fails the build when line coverage is below 60%.
The coverage report is written to `build/reports/jacoco/test/html/index.html`.

| Test                     | Scope                                                       |
|--------------------------|-------------------------------------------------------------|
| `ProductControllerTest`  | Product controller, validation and error responses          |
| `AuthControllerTest`     | Register and login controller                               |
| `ProductServiceImplTest` | Business logic with a mocked repository                     |
| `ApiIntegrationTest`     | Functional API test with real security and in-memory database |

## API

All `/api/products` endpoints require the header `Authorization: Bearer <token>`.

| Method | Path                   | Description                  | Success |
|--------|------------------------|------------------------------|---------|
| POST   | `/api/auth/register`   | Register a user              | 201     |
| POST   | `/api/auth/login`      | Log in and get a token       | 200     |
| GET    | `/api/products`        | List products (`page`, `size`) | 200   |
| GET    | `/api/products/search` | Filter by `name`, `minPrice`, `maxPrice` (`page`, `size`) | 200 |
| GET    | `/api/products/{id}`   | Get one product              | 200     |
| POST   | `/api/products`        | Create a product             | 201     |
| PUT    | `/api/products/{id}`   | Update a product             | 200     |
| DELETE | `/api/products/{id}`   | Delete a product             | 204     |

Register or login body:

```json
{ "username": "john", "password": "your-password" }
```

Product body:

```json
{ "name": "Laptop", "description": "14 inch", "price": 1500.50 }
```

Errors use the `application/problem+json` format:

```json
{
  "title": "Bad Request",
  "status": 400,
  "detail": "Validation failed",
  "instance": "/api/products",
  "errors": { "name": "Name is required" }
}
```

## Project structure

```
src/main/java/com/example/productmanagement
├── config        Security configuration
├── controller    REST controllers and page controller
├── dto           Request and response models (with validation)
├── exception     Custom exceptions and global handler
├── model         JPA entities
├── repository    Spring Data repositories
├── security      JWT creation and request filter
└── service       Business logic (interface + implementation)
```

## Assumptions

- There is a single user type: every logged-in user may manage all products. No roles.
- Usernames are case-insensitive. Passwords are stored as BCrypt hashes and need at least 8 characters.
- Tokens expire after 1 hour. The UI keeps the token in `sessionStorage`; logout removes it from the browser.
- `id` and `createdAt` are set by the server and cannot be changed by the client.
- `price` must be greater than 0 with at most 2 decimals.
- Search matches part of the name, ignoring case. The price range is inclusive and all filters can be combined.
- H2 and `ddl-auto: update` keep local setup simple. A production deployment would use a database server
  such as PostgreSQL (its JDBC driver must be added) and versioned migrations such as Flyway.
- Logs go to the console and to `logs/application.log` (rotated daily or at 10 MB).
