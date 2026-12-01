# cost-splitting-backend

Spring Boot backend for the cost-splitting app. It currently provides authentication: registration, login with JWT access tokens and rotating refresh tokens, and Google/Apple sign-in.

The frontend is in [cost-splitting-frontend](https://github.com/bjankov/cost-splitting-frontend).

## Requirements

- Java 25 or newer (the Gradle wrapper is included, no separate Gradle install needed)
- Docker (Docker Desktop on macOS), running before you start the app

## Running locally

```bash
export JWT_SECRET=$(openssl rand -base64 48)
./gradlew bootRun
```

The API is then available on `http://localhost:8080`.

On startup, Spring Boot uses `compose.yaml` to start a PostgreSQL container automatically, and Flyway creates the tables. You don't need to set up a database yourself.

### Environment variables

| Variable | Required | Description |
| --- | --- | --- |
| `JWT_SECRET` | yes | Key used to sign JWTs, at least 32 bytes. If it changes, existing tokens stop working. |
| `GOOGLE_CLIENT_IDS` | no | Google OAuth client IDs, needed only for Google sign-in. |
| `APPLE_CLIENT_ID` | no | Apple client ID, needed only for Apple sign-in. |

## Tests

```bash
./gradlew test
```

Tests use Testcontainers, so Docker must be running.

## API

All endpoints are under `/api/auth`.

| Method | Path | Body | Description |
| --- | --- | --- | --- |
| POST | `/register` | `{ fullName, email, phone, password }` | Create an account. Email or phone is required. |
| POST | `/login` | `{ identifier, password }` | Log in with email or phone. Returns `{ accessToken, refreshToken, tokenType, expiresIn, user }`. |
| POST | `/refresh` | `{ refreshToken }` | Get a new access token and refresh token. |
| POST | `/logout` | `{ refreshToken }` | Revoke the refresh token. |
| POST | `/oauth/google` | `{ idToken, fullName? }` | Sign in with a Google ID token. |
| POST | `/oauth/apple` | `{ idToken, fullName? }` | Sign in with an Apple ID token. |
| GET | `/me` | none, needs `Authorization: Bearer <accessToken>` | Get the logged-in user. |

Errors are returned as `{ code, message, fieldErrors? }`.
