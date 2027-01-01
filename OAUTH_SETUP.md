# Google and Apple OAuth setup

## Overview

The backend uses Spring Security OAuth 2.0 Login with OpenID Connect. Provider discovery metadata and JWKS are used to validate issuer, audience, signature, expiration, and nonce. Spring Security validates the authorization state and exchanges the authorization code server-side. PKCE is enabled for the authorization request.

OAuth identities are stored separately from users and are identified by provider plus the provider's immutable `sub`. A matching email never links or merges accounts automatically. Newly created accounts receive only `STUDENT`, remain `PENDING`, and cannot receive an application JWT until approved. OAuth registration also requires a matric number and school-ID document through the limited registration completion step.

## Callback URIs

Configure these backend callback paths in the provider consoles and in the matching environment variables:

| Provider | Callback method | Callback |
| --- | --- | --- |
| Google | GET | `https://<backend-host>/login/oauth2/code/google` |
| Apple | POST (`response_mode=form_post`) | `https://<backend-host>/login/oauth2/code/apple` |

Use the corresponding local or staging backend host for each environment. Set the URI exactly, including scheme, host, port, and path. When a redirect variable is empty, the backend derives the callback from the incoming request; explicit canonical HTTPS URLs are recommended behind a reverse proxy.

## Google Cloud Console

1. Select or create a Google Cloud project and configure the OAuth consent screen.
2. Create an OAuth client ID with application type **Web application**.
3. Add the exact backend callback URI above under **Authorized redirect URIs**.
4. Store the generated client ID and secret in the backend environment as `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET`.
5. Set `GOOGLE_REDIRECT_URI` to the same callback URI registered in the console.

Only the `openid`, `email`, and `profile` scopes are requested.

## Apple Developer

1. Enable **Sign in with Apple** for the relevant primary App ID.
2. Create and configure a **Services ID** for the web client, associate it with the primary App ID, and register the backend domain and return URL.
3. Create a Sign in with Apple key and securely retain the `.p8` private key, Key ID, and Team ID.
4. Set `APPLE_CLIENT_ID` to the Services ID, not the primary App ID.
5. Set `APPLE_REDIRECT_URI` to the exact HTTPS callback registered with Apple.
6. Supply the Team ID, Key ID, and private key through the backend environment or secret manager. The private key must be PKCS#8 PEM data; newline-escaped environment values are supported.

The backend generates an ES256 client-secret JWT at startup with a 150-day expiration, below Apple's six-month maximum. Restart/redeploy the service before it expires and after rotating the Apple key. The key and generated client secret are never intentionally logged.

Apple's web authorization uses `response_mode=form_post`; secure `SameSite=None` session cookies are used only to preserve authorization state and linking state. Apple may provide the user's name only on the first consent. The email claim can be a private relay address and is treated as an ordinary verified provider email.

Apple generally requires HTTPS and may not accept a localhost return URL. For local Apple testing, use a controlled HTTPS tunnel and register its exact callback URL. Do not use a shared public tunnel for sensitive credentials.

## Environment variables

Copy `.env.example` to `.env` for local work, then fill only values applicable to that environment. Keep `.env` out of source control. In Render, configure these in the service's **Environment** settings or use a managed secret store.

| Variable | Purpose |
| --- | --- |
| `FRONTEND_URL` | Exact frontend origin; used for CORS and OAuth completion redirects. |
| `OAUTH_FRONTEND_CALLBACK_PATH` | Frontend route handling OAuth completion; defaults to `/auth/oauth/callback`. |
| `GOOGLE_CLIENT_ID` | Google web client ID. |
| `GOOGLE_CLIENT_SECRET` | Google web client secret. |
| `GOOGLE_REDIRECT_URI` | Google backend callback URL. |
| `APPLE_CLIENT_ID` | Apple Services ID. |
| `APPLE_TEAM_ID` | Apple Developer Team ID. |
| `APPLE_KEY_ID` | Apple Sign in with Apple key ID. |
| `APPLE_PRIVATE_KEY` | Apple `.p8` private key content; secret. |
| `APPLE_REDIRECT_URI` | Apple backend callback URL. |
| `OAUTH_RATE_LIMIT_MAX_ATTEMPTS` | Per-instance per-IP limit for OAuth initiation and code/registration exchange; default `20`. |
| `OAUTH_RATE_LIMIT_WINDOW_SECONDS` | Rate-limit window; default `60`. |

Leave a provider's client ID empty to disable that provider. If its client ID is configured, all required credentials for that provider must be present. The OAuth limiter is per application instance; enforce an additional shared limit at the edge if the Render service is scaled to multiple instances.

The application currently uses Hibernate `ddl-auto=update`; it has no Flyway/Liquibase migration history. OAuth tables and the nullable `password_login_enabled` compatibility column are therefore added by the existing schema-update mechanism without dropping existing data. For deployments that require versioned migrations, establish a baseline migration strategy before changing `ddl-auto`.

## Local, staging, and production

- **Local:** Use a local HTTPS-capable Google callback or `http://localhost:8085/login/oauth2/code/google` registered in a development OAuth client. Set `FRONTEND_URL` to the local UI origin. Keep Apple disabled unless testing through an HTTPS tunnel.
- **Staging:** Use separate provider clients/Services IDs and staging callback URLs. Set the exact staging frontend origin and backend callback variables.
- **Production:** Use HTTPS for frontend and backend, production provider credentials, the exact production callbacks, and the exact production `FRONTEND_URL`. The `prod` profile rejects loopback frontend origins. Store Apple private key and client secrets in Render's secret environment settings, not in the repository or image.
- OAuth authorization state is kept in the backend HTTP session. Keep a single Render instance or configure sticky sessions/shared HTTP-session storage before horizontal scaling; every callback must reach the instance holding the authorization request.

## Authentication flows

### Sign in and sign up

1. Navigate the browser to `/oauth2/authorization/google` or `/oauth2/authorization/apple`.
2. After provider authentication, active existing linked accounts are redirected to the configured frontend callback with a short-lived `code`.
3. Exchange it immediately with `POST /api/auth/oauth2/exchange`, JSON body `{"code":"..."}`. A successful response contains the same `LoginResponse` used by password login. The 256-bit random code is stored only as a SHA-256 hash, expires after two minutes, and is consumed once.
4. A new account instead receives a short-lived `registration_code` at the frontend callback. Submit it to `POST /api/auth/oauth2/complete-registration` as multipart form-data: `registrationCode` (text), `request` (JSON containing `matricNumber`), and `schoolIdImage` (the same validated JPEG/PNG/WebP image required by password registration). The registration ticket is single-use and expires after 20 minutes.
5. The completed account stays `PENDING` until administrator approval. Verified provider email does not grant voting privileges. After approval, the student can sign in through the same provider.

The frontend must remove `code` or `registration_code` from browser history immediately and must not log either value. Never put application JWTs or provider access/refresh tokens in a URL. OAuth completion redirects use `Cache-Control: no-store` and `Referrer-Policy: no-referrer`.

If OAuth signup returns `error=account_action_required`, an account may already exist under that email. Sign in with the existing method and explicitly link the provider from the authenticated account. Linking requires a fresh provider authentication. Provider identities linked to another account and email collisions with another user are rejected, not merged.

### Link and unlink providers

- `GET /api/auth/oauth2/providers` returns the authenticated user's linked provider names.
- `POST /api/auth/oauth2/providers/{google|apple}/link` requires the existing Bearer JWT. It returns an `authorizationUrl`. The frontend must call the endpoint with browser credentials enabled, then navigate to that URL; the server-side state cookie binds the callback to the authenticated user.
- `DELETE /api/auth/oauth2/providers/{google|apple}` requires authentication. The last usable authentication method cannot be removed. An OAuth-only account can enable password sign-in through the existing password recovery flow first.

## Troubleshooting

- **`redirect_uri_mismatch`:** Compare the configured redirect URI and the provider console character-for-character. Ensure the reverse proxy's forwarded host/scheme are correct if using the derived callback.
- **Provider callback fails state validation:** Keep cookies enabled for the configured frontend origin; Apple needs secure `SameSite=None` cookies for `form_post`. Do not start OAuth in one browser profile and finish in another.
- **Apple invalid client or invalid client secret:** Verify Services ID, Team ID, Key ID, and PKCS#8 key. Restart after changing secret variables; generated client secrets are refreshed at process start.
- **Email collision/account action required:** Do not create another account or merge by email. Authenticate with the existing account and use the explicit provider-link endpoint.
- **OAuth user cannot vote:** Expected until school-ID verification and administrator approval set the account to `ACTIVE`.
- **OAuth flow unavailable:** Confirm the provider's client ID and full required credential set are configured on the backend, then inspect application startup errors without printing secret values.

## Render deployment

1. Set the service's `FRONTEND_URL` to the exact HTTPS frontend origin and `OAUTH_FRONTEND_CALLBACK_PATH` to the frontend route.
2. Add the database, JWT, and provider variables in Render's environment settings. Add provider callback URLs using the public Render backend hostname and the paths listed above.
3. Keep the Render production profile enabled. Do not copy `.env` into the Docker image or commit any `.p8` or client secret.
4. Deploy and verify `/actuator/health`, then complete a provider login and code exchange against staging before enabling the same credentials for production.
5. Track Apple's client-secret rotation/redeployment date and rotate provider keys according to the provider's policy.
