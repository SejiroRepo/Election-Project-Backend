# Student Vote API — Postman guide

The importable Postman collection is [student-vote.postman_collection.json](./student-vote.postman_collection.json). It contains existing requests and can be extended with the election endpoints documented below.

## Backend/frontend configuration

The backend loads `FRONTEND_URL` from the root `.env` file through Spring Boot's existing configuration import. Set it locally to `http://localhost:3000`; production deployments must provide the deployed frontend's exact origin, such as `https://your-actual-frontend-domain.com`. The production Docker image activates the `prod` profile and refuses a loopback frontend origin.

CORS allows only that origin, the API's HTTP methods, and `Authorization`/`Content-Type` headers. Bearer authentication remains stateless; short-lived server-side cookies are enabled only for OAuth state and provider-link flows. The optional `PASSWORD_RESET_URL_BASE` should also point to the deployed frontend's reset-password page when set explicitly; otherwise it is derived from `FRONTEND_URL`.

Google and Apple OAuth setup, callback URIs, environment variables, and the secure frontend handoff are documented in [OAUTH_SETUP.md](./OAUTH_SETUP.md).

Do not pass database credentials, JWT secrets, or other backend-only variables to frontend builds.

## Import and configure

1. In Postman, choose **Import** and select `student-vote.postman_collection.json`.
2. Set the collection variable `baseUrl` to the running server URL. The default is `http://localhost:8085`.
3. Use **Authentication → Admin login** or **Student login** to obtain a token. Successful login saves `data.accessToken` to the collection variable `token`; protected requests send it as a Bearer token.
4. For **Register student**, select a real school ID image in the `schoolIdImage` form-data field. Keep `request` as an `application/json` form-data part. Postman supplies the multipart boundary; do not manually set the multipart `Content-Type`.
5. Replace the sample IDs and credentials with values for your environment. The collection automatically saves IDs from successful registration/login, but review endpoints require existing records.

The login endpoints, password recovery endpoints, and health check are public. All other endpoints require authentication, and administrative or role-specific endpoints additionally require the permission listed below. A student must be approved before student login can succeed.

## Endpoint index

| Method | Path | Access |
| --- | --- | --- |
| GET | `/oauth2/authorization/google` | Public |
| GET | `/oauth2/authorization/apple` | Public |
| POST | `/api/auth/oauth2/exchange` | Public; one-time code |
| POST | `/api/auth/oauth2/complete-registration` | Public; short-lived registration code |
| GET | `/api/auth/oauth2/providers` | Authenticated |
| POST | `/api/auth/oauth2/providers/{provider}/link` | Authenticated |
| DELETE | `/api/auth/oauth2/providers/{provider}` | Authenticated |
<!-- | POST | `/api/auth/student-register` | Public |
| POST | `/api/auth/student-login` | Public |
| POST | `/api/auth/admin-login` | Public | -->
<!-- | POST | `/api/auth/forgot-password` | Public | -->
| POST | `/api/auth/reset-password` | Public |
<!-- | PUT | `/api/auth/change-password` | Authenticated | -->
<!-- | POST | `/api/admins` | `SUPER_ADMIN` | -->
| GET | `/api/admin/users` | `STUDENT_VIEW` |
<!-- | GET | `/api/admin/users/{userId}` | `STUDENT_VIEW` | -->
<!-- | PATCH | `/api/admin/users/{userId}/approve` | `STUDENT_APPROVE` | -->
<!-- | PATCH | `/api/admin/users/{userId}/reject` | `STUDENT_REJECT` | -->
| POST | `/api/admin/contestants?studentId={studentId}` | `CONTESTANT_APPROVE` |
| PATCH | `/api/admin/contestants/{contestantId}/approve` | `CONTESTANT_APPROVE` |
| PATCH | `/api/admin/contestants/{contestantId}/reject` | `CONTESTANT_REJECT` |
| POST | `/api/contestants/apply` | `STUDENT` + `CONTESTANT_APPLY` |
| GET | `/api/contestants/my-application` | `STUDENT` + (`CONTESTANT_APPLY` or `CONTESTANT_VIEW`) |
| GET | `/api/contestants/dashboard` | `CONTESTANT` + `CONTESTANT_VIEW` + `DASHBOARD_VIEW` |
<!-- | GET | `/api/election-categories` | `ELECTION_CATEGORY_VIEW` | -->
<!-- | POST | `/api/admin/election-categories` | `ELECTION_CATEGORY_CREATE` | -->
| GET | `/api/elections` | `ELECTION_VIEW` |
| GET | `/api/elections/{electionId}` | `ELECTION_VIEW` |
| POST | `/api/admin/elections` | `ELECTION_CREATE` |
| PATCH | `/api/admin/elections/{electionId}` | `ELECTION_UPDATE` |
| PATCH | `/api/admin/elections/{electionId}/publish` | `ELECTION_PUBLISH` |
| PATCH | `/api/admin/elections/{electionId}/open` | `ELECTION_OPEN` |
| PATCH | `/api/admin/elections/{electionId}/close` | `ELECTION_CLOSE` |
| PATCH | `/api/admin/elections/{electionId}/cancel` | `ELECTION_CANCEL` |
| POST | `/api/admin/elections/{electionId}/positions` | `ELECTION_POSITION_CREATE` |
| GET | `/api/elections/{electionId}/positions` | `ELECTION_POSITION_VIEW` |
| GET | `/api/elections/{electionId}/positions/{positionId}` | `ELECTION_POSITION_VIEW` |
| PATCH | `/api/admin/elections/{electionId}/positions/{positionId}` | `ELECTION_POSITION_UPDATE` |
| DELETE | `/api/admin/elections/{electionId}/positions/{positionId}` | `ELECTION_POSITION_DELETE` |
| POST | `/api/admin/elections/{electionId}/positions/{positionId}/candidates` | `ELECTION_CANDIDATE_ASSIGN` |
| GET | `/api/elections/{electionId}/positions/{positionId}/candidates` | `ELECTION_CANDIDATE_VIEW` |
| DELETE | `/api/admin/elections/{electionId}/positions/{positionId}/candidates/{contestantId}` | `ELECTION_CANDIDATE_REMOVE` |
| GET | `/api/student/elections/available` | `ELECTION_VIEW` |
| GET | `/api/student/elections/{electionId}/ballot` | `ELECTION_VIEW` |
| POST | `/api/student/elections/{electionId}/votes` | `STUDENT_CAST_VOTE` |
| GET | `/api/student/elections/{electionId}/voting-status` | `VOTE_CONFIRMATION_VIEW` |
| GET | `/api/student/elections/{electionId}/vote-confirmation` | `VOTE_CONFIRMATION_VIEW` |
| GET | `/api/admin/elections/{electionId}/results` | `ELECTION_RESULTS_VIEW` |
| POST | `/api/admin/elections/{electionId}/results/verify` | `ELECTION_RESULTS_VERIFY` |
| POST | `/api/admin/elections/{electionId}/results/publish` | `ELECTION_RESULTS_PUBLISH` |
| GET | `/api/elections/{electionId}/results` | `ELECTION_RESULTS_VIEW` |
| GET | `/api/admin/elections/{electionId}/participation-statistics` | `ELECTION_PARTICIPATION_VIEW` |
| GET | `/api/notifications` | `NOTIFICATION_VIEW` |
| PATCH | `/api/notifications/{notificationId}/read` | `NOTIFICATION_VIEW` |
| PATCH | `/api/notifications/read-all` | `NOTIFICATION_VIEW` |
| GET | `/api/notifications/unread-count` | `NOTIFICATION_VIEW` |
| POST | `/api/admin/announcements` | `ANNOUNCEMENT_CREATE` |
| GET | `/api/admin/announcements` | `ANNOUNCEMENT_VIEW` |
| GET | `/api/admin/audit-logs` | `AUDIT_LOG_VIEW` |
| GET | `/api/admin/dashboard` | `DASHBOARD_VIEW` |
| GET | `/api/student/dashboard` | `DASHBOARD_VIEW` |
| GET | `/actuator/health` | Public |

Administrative permissions are granted to authorized admins (or a super admin) and are checked independently of authentication.

## Requests and response structures

Replace `{{baseUrl}}` with the collection variable value. All timestamps below are examples; actual values are generated by the server.

### 1. Register student

`POST {{baseUrl}}/api/auth/student-register` — `multipart/form-data`

Form-data fields:

- `request` (`application/json`):

```json
{
  "firstName": "Ada",
  "lastName": "Lovelace",
  "matricNumber": "STU/2026/001",
  "email": "ada@example.edu",
  "password": "ChangeMe123!"
}
```

- `schoolIdImage` (file): required; JPEG, PNG, or WebP; maximum 5 MiB.

Expected status: `201 Created`. This response is not wrapped in the common API envelope:

```json
{
  "userId": "c1d9d3e2-6b16-4b9d-a23d-3e2670f75cc1",
  "matricNumber": "STU/2026/001",
  "email": "ada@example.edu",
  "accountStatus": "PENDING",
  "createdAt": "2026-12-04T06:30:00",
  "message": "Registration submitted successfully. Await admin verification."
}
```

### 2. Student login

`POST {{baseUrl}}/api/auth/student-login` — `application/json`

```json
{
  "matricNumber": "STU/2026/001",
  "password": "ChangeMe123!"
}
```

Expected status: `200 OK`.


### 3. Admin login

`POST {{baseUrl}}/api/auth/admin-login` — `application/json`

```json
{
  "email": "admin@example.edu",
  "password": "YourAdminPassword123!"
}
```

Expected status: `200 OK`. Student and admin login have the same response structure:

```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "accessToken": "<jwt>",
    "tokenType": "Bearer",
    "user": {
      "id": "<uuid>",
      "firstName": "Ada",
      "lastName": "Lovelace",
      "email": "ada@example.edu",
      "matricNumber": "STU/2026/001",
      "accountStatus": "ACTIVE",
      "passwordChangeRequired": false,
      "roles": ["STUDENT"],
      "permissions": ["<permission>"]
    }
  },
  "timestamp": "2026-12-04T06:30:00"
}
```

For admin login, `matricNumber` is `null`; `roles` contains the user's assigned role(s). The collection saves `accessToken` and `user.id` after either successful login.

### 4. Change password

`PUT {{baseUrl}}/api/auth/change-password` — authenticated; `application/json`

```json
{
  "currentPassword": "TemporaryPassword123!",
  "newPassword": "NewSecurePassword123!",
  "confirmPassword": "NewSecurePassword123!"
}
```

The new password must be 8–72 characters and match `confirmPassword`. Expected status: `200 OK`.

```json
{
  "success": true,
  "message": "Password updated successfully",
  "data": null,
  "timestamp": "2026-12-04T06:30:00"
}
```

### 5. Create administrator

`POST {{baseUrl}}/api/admins` — `SUPER_ADMIN`; `application/json`

This endpoint must be called by an authenticated `SUPER_ADMIN`. Newly created accounts can only be assigned the `ADMIN` role; the endpoint rejects `SUPER_ADMIN` and other roles. Give each administrator a different access profile by supplying the required permission names. `roles` and `permissions` are optional; if omitted, the account receives the `ADMIN` role and no additional permissions.

Example permission profiles:

**Student registration reviewer**

```json
{
  "firstName": "Sam",
  "lastName": "StudentReviewer",
  "email": "student.reviewer@example.edu",
  "roles": ["ADMIN"],
  "permissions": ["STUDENT_VIEW", "STUDENT_APPROVE", "STUDENT_REJECT"]
}
```

**Contestant application reviewer**

```json
{
  "firstName": "Casey",
  "lastName": "ContestantReviewer",
  "email": "contestant.reviewer@example.edu",
  "roles": ["ADMIN"],
  "permissions": ["CONTESTANT_VIEW", "CONTESTANT_APPROVE", "CONTESTANT_REJECT"]
}
```

**Election operator**

```json
{
  "firstName": "Taylor",
  "lastName": "ElectionOperator",
  "email": "election.operator@example.edu",
  "roles": ["ADMIN"],
  "permissions": [
    "ELECTION_VIEW",
    "ELECTION_CREATE",
    "ELECTION_UPDATE",
    "ELECTION_PUBLISH",
    "ELECTION_OPEN",
    "ELECTION_CLOSE",
    "ELECTION_CATEGORY_VIEW",
    "ELECTION_CATEGORY_CREATE",
    "ELECTION_POSITION_CREATE",
    "ELECTION_CANDIDATE_ASSIGN"
  ]
}
```

Permission names are defined by the application; use the relevant `PermissionName` values. Expected status: `201 Created`.

```json
{
  "success": true,
  "message": "Administrator created successfully",
  "data": {
    "id": "<uuid>",
    "firstName": "Sam",
    "lastName": "StudentReviewer",
    "email": "student.reviewer@example.edu",
    "roles": ["ADMIN"],
    "permissions": ["STUDENT_VIEW", "STUDENT_APPROVE", "STUDENT_REJECT"],
    "accountStatus": "ACTIVE",
    "temporaryPassword": "<generated-password>",
    "passwordChangeRequired": true
  },
  "timestamp": "2026-12-04T06:30:00"
}
```

Treat `temporaryPassword` as a credential. The newly created administrator must change it before using endpoints blocked by the first-login password requirement.

### 6. List students

`GET {{baseUrl}}/api/admin/users` — `STUDENT_VIEW`

Optional query parameters:

| Parameter | Values / default |
| --- | --- |
| `status` | `PENDING`, `ACTIVE`, `SUSPENDED`, or `REJECTED` |
| `search` | Partial, case-insensitive matriculation number or student first/last/full name |
| `page` | Zero-based; defaults to `0` |
| `size` | Defaults to `20`; capped at `50` |
| `sortBy` | `createdAt`, `updatedAt`, `firstName`, `lastName`, `matricNumber`, `email`, or `accountStatus`; defaults to `createdAt` |
| `direction` | `ASC` or `DESC`; defaults to `DESC` |

Example: `GET {{baseUrl}}/api/admin/users?status=PENDING&page=0&size=20&sortBy=createdAt&direction=DESC`

Search examples:

- Matriculation number: `GET {{baseUrl}}/api/admin/users?search=STU/2026/001`
- Partial name: `GET {{baseUrl}}/api/admin/users?search=Ada`
- Full name: `GET {{baseUrl}}/api/admin/users?search=Ada%20Lovelace`
- Combined status and search: `GET {{baseUrl}}/api/admin/users?status=ACTIVE&search=Ada`

Whitespace-only search values are treated as no search filter. Combining `status` and `search` applies both filters: the status must match and the matriculation number or name must match.

Expected status: `200 OK`.

```json
{
  "success": true,
  "message": "Registered students retrieved successfully",
  "data": {
    "content": [
      {
        "id": "<uuid>",
        "firstName": "Ada",
        "lastName": "Lovelace",
        "matricNumber": "STU/2026/001",
        "email": "ada@example.edu",
        "accountStatus": "PENDING",
        "roles": ["STUDENT"],
        "createdAt": "2026-12-04T06:30:00",
        "updatedAt": "2026-12-04T06:30:00"
      }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1
  },
  "timestamp": "2026-12-04T06:30:00"
}
```

### 7. Get student detail

`GET {{baseUrl}}/api/admin/users/{{userId}}` — `STUDENT_VIEW`

Expected status: `200 OK`.

```json
{
  "success": true,
  "message": "User retrieved successfully",
  "data": {
    "id": "<uuid>",
    "firstName": "Ada",
    "lastName": "Lovelace",
    "matricNumber": "STU/2026/001",
    "email": "ada@example.edu",
    "accountStatus": "PENDING",
    "roles": ["STUDENT"],
    "createdAt": "2026-12-04T06:30:00",
    "updatedAt": "2026-12-04T06:30:00",
    "verificationDocument": {
      "documentId": "<uuid>",
      "contentType": "image/png",
      "fileSize": 12345,
      "uploadedAt": "2026-12-04T06:30:00"
    },
    "contestantApplication": null
  },
  "timestamp": "2026-12-04T06:30:00"
}
```

`verificationDocument` and `contestantApplication` can be `null`.

### 8. Approve student

`PATCH {{baseUrl}}/api/admin/users/{{userId}}/approve` — `STUDENT_APPROVE`; no request body.

Expected status: `200 OK`.

```json
{
  "success": true,
  "message": "Student registration approved",
  "data": {
    "userId": "<uuid>",
    "accountStatus": "ACTIVE",
    "updatedAt": "2026-12-04T06:30:00",
    "reviewedBy": {
      "id": "<uuid>",
      "firstName": "Jordan",
      "lastName": "Admin",
      "displayName": "Jordan Admin"
    }
  },
  "timestamp": "2026-12-04T06:30:00"
}
```

### 9. Reject student

`PATCH {{baseUrl}}/api/admin/users/{{userId}}/reject` — `STUDENT_REJECT`; `application/json` body is optional.

```json
{
  "reason": "Unable to verify the submitted student ID."
}
```

`reason` is optional and limited to 500 characters. Expected status: `200 OK`; response structure is the same as **Approve student**, with `message` set to `"Student registration rejected"` and `data.accountStatus` set to `"REJECTED"`.

### 10. Create contestant application for a student

`POST {{baseUrl}}/api/admin/contestants?studentId={{userId}}` — `CONTESTANT_APPROVE`; `application/json`

Use the UUID of an existing student account as `studentId`. The request body accepts only the election category UUID:

```json
{
  "categoryId": "<election-category-uuid>"
}
```

The student must have the `STUDENT` role and an `ACTIVE` account. The operation is rejected if the category is missing, the student is missing or not eligible, or the student already has a contestant application. On success, the application is created with `APPROVED` status and the `CONTESTANT` role is assigned while preserving existing roles.

Expected status: `200 OK`.

```json
{
  "success": true,
  "message": "Contestant application created and contestant role assigned",
  "data": {
    "studentId": "<uuid>",
    "studentName": "Ada Lovelace",
    "matricNumber": "STU/2026/001",
    "contestantApplicationId": "<uuid>",
    "electionCategory": {
      "id": "<uuid>",
      "name": "President"
    },
    "status": "APPROVED",
    "contestantRoleAssigned": true
  },
  "timestamp": "2026-12-04T06:30:00"
}
```

The application creation and role assignment are committed in one database transaction. The existing unique constraint on `contestant_applications.user_id` also prevents duplicate applications during concurrent requests.

### 11. Approve contestant application

`PATCH {{baseUrl}}/api/admin/contestants/{{contestantId}}/approve` — `CONTESTANT_APPROVE`; no request body.

`contestantId` must be an existing contestant application UUID. In the Postman collection, **Student applies for contestant** saves the returned application ID to `contestantId`. Before approving, run **Admin login** so the shared `token` collection variable contains the admin token rather than the student's token. Expected status: `200 OK`.

```json
{
  "success": true,
  "message": "Contestant application approved",
  "data": {
    "id": "<uuid>",
    "userId": "<uuid>",
    "status": "APPROVED",
    "electionCategory": {
      "id": "<uuid>",
      "name": "President"
    },
    "submittedAt": "2026-12-04T06:30:00",
    "reviewedAt": "2026-12-04T06:30:00",
    "reviewedBy": {
      "id": "<uuid>",
      "firstName": "Jordan",
      "lastName": "Admin",
      "displayName": "Jordan Admin"
    },
    "rejectionReason": null
  },
  "timestamp": "2026-12-04T06:30:00"
}
```

### 12. Reject contestant application

`PATCH {{baseUrl}}/api/admin/contestants/{{contestantId}}/reject` — `CONTESTANT_REJECT`; `application/json` body is optional.

```json
{
  "reason": "Application does not meet the eligibility requirements."
}
```

`reason` is optional and limited to 500 characters. Expected status: `200 OK`; response structure is the same as **Approve contestant application**, with `message` set to `"Contestant application rejected"`, `data.status` set to `"REJECTED"`, and `data.rejectionReason` containing the supplied reason (or `null`).

### 13. List election categories

`GET {{baseUrl}}/api/election-categories` — `ELECTION_CATEGORY_VIEW`; no request body.

Expected status: `200 OK`. `data` is an array and may be empty.

```json
{
  "success": true,
  "message": "Election categories retrieved successfully",
  "data": [
    {
      "id": "<uuid>",
      "name": "President",
      "createdAt": "2026-12-04T06:30:00",
      "updatedAt": "2026-12-04T06:30:00",
      "createdBy": {
        "id": "<uuid>",
        "firstName": "Jordan",
        "lastName": "Admin",
        "displayName": "Jordan Admin"
      }
    }
  ],
  "timestamp": "2026-12-04T06:30:00"
}
```

### 14. Create election category

`POST {{baseUrl}}/api/admin/election-categories` — `ELECTION_CATEGORY_CREATE`; `application/json`

```json
{
  "name": "President"
}
```

`name` is required and limited to 100 characters. Expected status: `201 Created`; response structure matches one category object in **List election categories**.

### 15. Create election

`POST {{baseUrl}}/api/admin/elections` — `ELECTION_CREATE`; `application/json`

```json
{
  "title": "Student Council Election",
  "description": "Annual student council election",
  "startDate": "2026-12-10T08:00:00",
  "endDate": "2026-12-10T18:00:00",
  "categoryIds": ["<category-uuid>"]
}
```

The title, start date, end date, and at least one category are required. The new election starts in `DRAFT` status. Expected status: `201 Created`.

### 16. List elections

`GET {{baseUrl}}/api/elections` — `ELECTION_VIEW`

Optional query parameters:

| Parameter | Values / default |
| --- | --- |
| `status` | `DRAFT`, `PUBLISHED`, `ONGOING`, `COMPLETED`, or `CANCELLED` |
| `page` | Zero-based; defaults to `0` |
| `size` | Defaults to `10`; capped at `50` |
| `sortBy` | `title`, `startDate`, `endDate`, `status`, `createdAt`, `updatedAt`, `publishedAt`, `openedAt`, `closedAt`, or `cancelledAt`; defaults to `createdAt` |
| `direction` | `ASC` or `DESC`; defaults to `DESC` |

Draft elections are omitted for students and contestants. Administrators and super administrators may view them.

### 17. Get election

`GET {{baseUrl}}/api/elections/{{electionId}}` — `ELECTION_VIEW`

Returns the election configuration, lifecycle status, associated categories, creator, updater, and lifecycle timestamps.

### 18. Update election

`PATCH {{baseUrl}}/api/admin/elections/{{electionId}}` — `ELECTION_UPDATE`; `application/json`

```json
{
  "title": "Updated Student Council Election",
  "description": "Updated description",
  "startDate": "2026-12-10T09:00:00",
  "endDate": "2026-12-10T19:00:00",
  "categoryIds": ["<category-uuid>"]
}
```

Fields are optional for partial updates. Only draft or published elections can be updated. The status, administrator identity, and timestamps cannot be supplied by the client.

### 19. Publish election

`PATCH {{baseUrl}}/api/admin/elections/{{electionId}}/publish` — `ELECTION_PUBLISH`; no request body.

Only drafts with a future start date can be published.

### 20. Open election

`PATCH {{baseUrl}}/api/admin/elections/{{electionId}}/open` — `ELECTION_OPEN`; no request body.

Only published elections within their configured start/end period can be opened.

### 21. Close election

`PATCH {{baseUrl}}/api/admin/elections/{{electionId}}/close` — `ELECTION_CLOSE`; no request body.

Only an ongoing election can be closed.

### 22. Cancel election

`PATCH {{baseUrl}}/api/admin/elections/{{electionId}}/cancel` — `ELECTION_CANCEL`; no request body.

Draft, published, or ongoing elections can be cancelled. Completed and already cancelled elections cannot be cancelled again.

### 23. Health check

`GET {{baseUrl}}/actuator/health` — public; no request body.

Expected status: `200 OK` when the service is healthy. This is a Spring Actuator response, not the common API envelope; components and details depend on runtime configuration.

```json
{
  "status": "UP",
  "components": {
    "db": {
      "status": "UP",
      "details": {
        "database": "<database>",
        "validationQuery": "<query>"
      }
    },
    "diskSpace": {
      "status": "UP",
      "details": {
        "total": 0,
        "free": 0,
        "threshold": 0
      }
    },
    "ping": {
      "status": "UP"
    }
  }
}
```

## Election positions and candidates

Positions can be created and modified only while an election is in `DRAFT` or `PUBLISHED` status.

### Create a position

`POST {{baseUrl}}/api/admin/elections/{{electionId}}/positions` — `ELECTION_POSITION_CREATE`

```json
{
  "name": "President",
  "description": "Leads the student council"
}
```

Position names are trimmed, whitespace-normalized, and unique within an election.

### Update or delete a position

`PATCH {{baseUrl}}/api/admin/elections/{{electionId}}/positions/{{positionId}}`

```json
{
  "name": "Vice President",
  "description": "Supports the council president"
}
```

`DELETE {{baseUrl}}/api/admin/elections/{{electionId}}/positions/{{positionId}}`

A position cannot be deleted while contestants are assigned to it.

### Assign a contestant

`POST {{baseUrl}}/api/admin/elections/{{electionId}}/positions/{{positionId}}/candidates` — `ELECTION_CANDIDATE_ASSIGN`

```json
{
  "contestantId": "<approved-contestant-application-uuid>"
}
```

The contestant application must be `APPROVED`, the associated student account must be `ACTIVE`, and the contestant category must belong to the election. Duplicate assignments are rejected.

### Retrieve positions and candidates

- `GET /api/elections/{electionId}/positions` — `ELECTION_POSITION_VIEW`
- `GET /api/elections/{electionId}/positions/{positionId}` — `ELECTION_POSITION_VIEW`
- `GET /api/elections/{electionId}/positions/{positionId}/candidates` — `ELECTION_CANDIDATE_VIEW`

Each position response includes `candidateCount`.

### Remove a candidate assignment

`DELETE {{baseUrl}}/api/admin/elections/{{electionId}}/positions/{{positionId}}/candidates/{{contestantId}}` — `ELECTION_CANDIDATE_REMOVE`

Removal is allowed only while the election is in `DRAFT` or `PUBLISHED` status. It does not delete or reject the contestant application.

## Student voting

Student voting endpoints derive the voter from the JWT-authenticated security context. The requester must have the `STUDENT` role and an `ACTIVE` account. `CONTESTANT` users remain eligible to vote when they also have the `STUDENT` role. Admin and super-admin accounts are not eligible to cast student votes.

### Available elections

`GET {{baseUrl}}/api/student/elections/available` — `ELECTION_VIEW`

Returns elections that are `ONGOING` and whose configured voting period contains the current time. Each item includes a per-student `hasParticipated` value.

### Retrieve a ballot

`GET {{baseUrl}}/api/student/elections/{{electionId}}/ballot` — `ELECTION_VIEW`

The response contains public candidate display names only. It does not include matriculation numbers, voter documents, private student fields, internal IDs for storage relationships, or previous candidate selections.

### Submit votes

`POST {{baseUrl}}/api/student/elections/{{electionId}}/votes` — `STUDENT_CAST_VOTE`

```json
{
  "selections": [
    {
      "positionId": "00000000-0000-0000-0000-000000000001",
      "contestantId": "00000000-0000-0000-0000-000000000002"
    }
  ]
}
```

Selections are optional per position. An empty `selections` list is allowed and represents an abstention. Duplicate positions are rejected. Each contestant must be approved, assigned to the selected position, belong to a category in the election, and have an active student account.

A successful submission returns a random confirmation reference:

```json
{
  "success": true,
  "message": "Your vote has been successfully recorded",
  "data": {
    "electionId": "00000000-0000-0000-0000-000000000010",
    "confirmationReference": "VOTE-random-url-safe-reference",
    "participatedAt": "2026-12-14T10:00:00",
    "message": "Your vote has been successfully recorded."
  },
  "timestamp": "2026-12-14T10:00:00"
}
```

### Voting status and confirmation

- `GET /api/student/elections/{electionId}/voting-status` — `VOTE_CONFIRMATION_VIEW`
- `GET /api/student/elections/{electionId}/vote-confirmation` — `VOTE_CONFIRMATION_VIEW`

Status and confirmation responses contain no candidate selections. Confirmation is only returned for the authenticated student's own participation record.

### Ballot secrecy and integrity

The database separates `election_participations`, `election_ballots`, and `ballot_selections`:

- `election_participations` links a student to an election only and stores the public confirmation reference and participation time.
- `election_ballots` links only to an election and has no voter foreign key.
- `ballot_selections` links a ballot to a position and contestant, with no voter or participation foreign key.

This prevents ordinary application queries from joining a voter to their selections. It does not provide cryptographic anonymity or eliminate infrastructure-level correlation risks from timestamps, database access, backups, or application logs.

A database unique constraint on `(election_id, voter_id)` prevents duplicate participation. Election and participation writes are transactionally ordered, the election is pessimistically locked during submission, and database constraint violations are translated to a conflict response. An empty or invalid selection batch is not committed.

## Election results and publication

The following endpoints calculate or expose election results:

- `GET /api/admin/elections/{electionId}/results` — `ELECTION_RESULTS_VIEW`
- `POST /api/admin/elections/{electionId}/results/verify` — `ELECTION_RESULTS_VERIFY`
- `POST /api/admin/elections/{electionId}/results/publish` — `ELECTION_RESULTS_PUBLISH`
- `GET /api/elections/{electionId}/results` — `ELECTION_RESULTS_VIEW`
- `GET /api/admin/elections/{electionId}/participation-statistics` — `ELECTION_PARTICIPATION_VIEW`

Verification and publication require an election to be in `COMPLETED` status. Only verified results can be published. Verification and publication metadata is stored separately from anonymous selections; repeated verification or publication requests are idempotent and do not alter existing result metadata.

Vote totals are aggregated from `election_ballots` and `ballot_selections`. They do not join `election_participations` or expose voter identities or individual choices. Assigned contestants with zero votes remain in the response. The percentage for a candidate is the candidate's vote count divided by the assigned-candidate total valid votes for that position, using two decimal places.

A position has no winner when it has no valid votes or when the highest vote count is tied by multiple candidates. Ranking uses competition ranking: tied candidates receive the same rank, and the next distinct rank continues from the position in the list.

Participation statistics count users who have the `STUDENT` role and an `ACTIVE` account as eligible. Participants are counted from election participation records that belong to currently eligible student accounts. Students with `PENDING`, `SUSPENDED`, or `REJECTED` accounts are not included in the eligible population.

Example result response:

```json
{
  "success": true,
  "message": "Election results retrieved successfully",
  "data": {
    "electionId": "<election-uuid>",
    "electionTitle": "Student Council Election",
    "electionStatus": "COMPLETED",
    "resultStatus": "PUBLISHED",
    "verifiedAt": "2026-12-18T10:00:00",
    "publishedAt": "2026-12-18T11:00:00",
    "positions": [
      {
        "positionId": "<position-uuid>",
        "positionName": "President",
        "totalVotes": 120,
        "hasWinner": true,
        "isTie": false,
        "winner": {
          "contestantId": "<contestant-uuid>",
          "candidateName": "Ada Lovelace",
          "votes": 75,
          "percentage": 62.50,
          "rank": 1
        },
        "candidates": [
          {
            "contestantId": "<contestant-uuid>",
            "candidateName": "Ada Lovelace",
            "votes": 75,
            "percentage": 62.50,
            "rank": 1
          }
        ]
      }
    ]
  },
  "timestamp": "2026-12-18T11:00:00"
}
```

Example participation response:

```json
{
  "success": true,
  "message": "Election participation statistics retrieved successfully",
  "data": {
    "electionId": "<election-uuid>",
    "totalEligibleStudents": 500,
    "totalParticipants": 400,
    "totalNonParticipants": 100,
    "participationPercentage": 80.00
  },
  "timestamp": "2026-12-18T11:00:00"
}
```

## Notifications and announcements

Authenticated users can manage in-app notifications with:

- `GET /api/notifications?page=0&size=20&read=false`
- `PATCH /api/notifications/{notificationId}/read`
- `PATCH /api/notifications/read-all`
- `GET /api/notifications/unread-count`

The `read` query parameter is optional. Omit it to retrieve both read and unread notifications, or use `true` or `false` to filter. Notification responses include the notification ID, title, message, type, optional related resource type and ID, read status, and timestamps.

Administrators create announcements with:

`POST /api/admin/announcements`

```json
{
  "title": "Election Voting Opens",
  "message": "Voting for the student union election is now open.",
  "recipientType": "ALL_STUDENTS",
  "electionId": null
}
```

Supported recipient types are `ALL_STUDENTS`, `ALL_CONTESTANTS`, `ALL_ADMINS`, `ALL_USERS`, and `ELECTION_PARTICIPANTS`. `ELECTION_PARTICIPANTS` requires an existing `electionId`. Administrator announcement history is available at `GET /api/admin/announcements`, with optional `recipientType`, `electionId`, `page`, and `size` filters.

Automated notifications are generated after successful:

- Student registration, approval, and rejection.
- Contestant approval and rejection.
- Administrator account creation.
- Election publication, opening, and closing.
- Election result publication.

Election activity notifications are delivered to active students and contestants. Direct account notifications are delivered only to the affected account. Repeated events use database uniqueness keys and do not create duplicate notifications. Notification delivery occurs after the originating business transaction commits and does not roll back an already completed operation.

## SMTP email delivery

Email notifications are delivered through a background in-memory queue. The application queues email jobs after successful business transactions using existing notification events. Queue processing is non-blocking and uses a bounded `ThreadPoolTaskExecutor`.

SMTP delivery is isolated behind the `EmailSender` abstraction. `SmtpEmailSender` is the default implementation and uses Spring's `JavaMailSender`. Application and business services do not depend on JavaMail or SMTP classes.

Configure SMTP externally:

```text
SMTP_HOST=smtp.example.com
SMTP_PORT=587
SMTP_USERNAME=your-smtp-username
SMTP_PASSWORD=your-smtp-password
SMTP_AUTH=true
SMTP_STARTTLS_ENABLE=true
SMTP_CONNECTION_TIMEOUT_MS=5000
SMTP_READ_TIMEOUT_MS=5000
SMTP_WRITE_TIMEOUT_MS=5000
MAIL_FROM=noreply@example.com
MAIL_SENDER_NAME=Student Vote
```

Supported email events include student registration, student approval/rejection, contestant approval/rejection, new administrator creation, password recovery requests, election publication/opening/closing, result publication, and administrator announcements. Administrator emails never include the temporary password, and password recovery emails never include passwords or JWTs.

The processor makes at most three delivery attempts by default. SMTP failures are logged and do not undo successful business operations. Queue saturation is rejected explicitly and logged rather than blocking or silently dropping an HTTP request. The queue is not durable; jobs waiting in memory may be lost when the application stops. A durable queue or outbox would be a separate reliability phase.

## Audit logs and dashboards

Administrators can retrieve append-only audit history from:

`GET /api/admin/audit-logs`

Supported filters are `actorId`, `action`, `resourceType`, `from`, `to`, `outcome`, `page`, and `size`. Records include the actor, action, target resource, outcome, safe metadata, and timestamp. Audit records never contain passwords, tokens, verification-document contents, ballot selections, or voter-to-candidate relationships.

Dashboards are available at:

- `GET /api/admin/dashboard` — `DASHBOARD_VIEW`, for authorized admins.
- `GET /api/student/dashboard` — `DASHBOARD_VIEW`, for the authenticated student.

The dashboard facade aggregates existing repository and feature data. It does not accept a student ID in the student dashboard request; it derives the student from the JWT security context.

Dashboard caching uses Caffeine in process memory with a two-hour TTL. Cache names are `adminDashboard` and `studentDashboard`. Student entries are keyed by authenticated student UUID. Admin data is keyed as `shared`. Admin or relevant student entries are evicted after successful notification, election, announcement, or audit events. This cache is not a business authority and does not apply authentication or authorization decisions.

## Contestant self-service

Contestant self-service endpoints derive the requester strictly from the JWT-authenticated security context and never accept a user or contestant ID from the client. Submitting an application does not automatically grant the `CONTESTANT` role; an administrator must approve it first. Approving a contestant application adds `CONTESTANT` while preserving the `STUDENT` role, and rejecting it leaves the underlying student account `ACTIVE` without contestant access.

### Submit contestant application

`POST {{baseUrl}}/api/contestants/apply` — `STUDENT` + `CONTESTANT_APPLY`; `application/json`

```json
{
  "electionCategoryId": "<election-category-uuid>"
}
```

For the Postman flow, set the collection variable `categoryId` to an existing election category UUID, run **Student login**, then **Student applies for contestant**. That request stores the returned application ID in `contestantId`. Run **Admin login** to replace the shared token, then **Approve contestant application**. The admin account must have `CONTESTANT_APPROVE`.

Only students with an `ACTIVE` account can apply. `PENDING`, `SUSPENDED`, and `REJECTED` students are denied. Duplicate applications (whether `PENDING`, `APPROVED`, or `REJECTED`) return `409 Conflict`.

Expected status: `201 Created`.

```json
{
  "success": true,
  "message": "Contestant application submitted successfully. Await administrator review.",
  "data": {
    "id": "<application-uuid>",
    "userId": "<student-uuid>",
    "status": "PENDING",
    "electionCategory": {
      "id": "<election-category-uuid>",
      "name": "PRESIDENTIAL"
    },
    "submittedAt": "2026-12-19T08:00:00",
    "reviewedAt": null,
    "reviewedBy": null,
    "rejectionReason": null
  },
  "timestamp": "2026-12-19T08:00:00"
}
```

### View own contestant application

`GET {{baseUrl}}/api/contestants/my-application` — `STUDENT` + (`CONTESTANT_APPLY` or `CONTESTANT_VIEW`); no request body.

Returns only the authenticated student's own contestant application, clearly indicating `PENDING`, `APPROVED`, or `REJECTED` status (along with `reviewedAt`, `reviewedBy`, and `rejectionReason` when reviewed). Returns `404 Not Found` if the student has not submitted an application.

Expected status: `200 OK`.

```json
{
  "success": true,
  "message": "Contestant application retrieved successfully",
  "data": {
    "id": "<application-uuid>",
    "userId": "<student-uuid>",
    "status": "APPROVED",
    "electionCategory": {
      "id": "<election-category-uuid>",
      "name": "PRESIDENTIAL"
    },
    "submittedAt": "2026-12-19T08:00:00",
    "reviewedAt": "2026-12-19T08:15:00",
    "reviewedBy": {
      "id": "<admin-uuid>",
      "firstName": "Jordan",
      "lastName": "Admin",
      "displayName": "Jordan Admin"
    },
    "rejectionReason": null
  },
  "timestamp": "2026-12-19T08:20:00"
}
```

### Contestant dashboard

`GET {{baseUrl}}/api/contestants/dashboard` — `CONTESTANT` + `CONTESTANT_VIEW` + `DASHBOARD_VIEW`; no request body.

Accessible only to `ACTIVE` users who hold the `CONTESTANT` role and have an `APPROVED` contestant application. Pending or rejected applicants receive `403 Forbidden`; suspended accounts are rejected during authentication (`401 Unauthorized`).

Returns the contestant's profile summary, approved application details, non-`DRAFT` elections and positions to which the contestant has been assigned, and official `PUBLISHED` results for elections in which the contestant participated. Draft elections, private details of other students, voter identities, and individual ballot selections are never exposed.

Expected status: `200 OK`.

```json
{
  "success": true,
  "message": "Contestant dashboard retrieved successfully",
  "data": {
    "profile": {
      "id": "<student-uuid>",
      "firstName": "Ada",
      "lastName": "Lovelace",
      "matricNumber": "STU/2026/001",
      "accountStatus": "ACTIVE"
    },
    "application": {
      "id": "<application-uuid>",
      "userId": "<student-uuid>",
      "status": "APPROVED",
      "electionCategory": {
        "id": "<election-category-uuid>",
        "name": "PRESIDENTIAL"
      },
      "submittedAt": "2026-12-19T08:00:00",
      "reviewedAt": "2026-12-19T08:15:00",
      "reviewedBy": {
        "id": "<admin-uuid>",
        "firstName": "Jordan",
        "lastName": "Admin",
        "displayName": "Jordan Admin"
      },
      "rejectionReason": null
    },
    "assignedElections": [
      {
        "election": {
          "id": "<election-uuid>",
          "title": "Student Council Election",
          "description": "Annual student council election",
          "startDate": "2026-12-10T08:00:00",
          "endDate": "2026-12-10T18:00:00",
          "status": "COMPLETED",
          "publishedAt": "2026-12-09T10:00:00",
          "openedAt": "2026-12-10T08:00:00",
          "closedAt": "2026-12-10T18:00:00",
          "cancelledAt": null
        },
        "positions": [
          {
            "positionId": "<position-uuid>",
            "positionName": "President",
            "positionDescription": "Leads the student council",
            "assignedAt": "2026-12-09T12:00:00"
          }
        ],
        "resultsPublished": true
      }
    ],
    "publishedResults": [
      {
        "electionId": "<election-uuid>",
        "electionTitle": "Student Council Election",
        "electionStatus": "COMPLETED",
        "resultStatus": "PUBLISHED",
        "verifiedAt": "2026-12-18T10:00:00",
        "publishedAt": "2026-12-18T11:00:00",
        "positions": [
          {
            "positionId": "<position-uuid>",
            "positionName": "President",
            "totalVotes": 120,
            "hasWinner": true,
            "isTie": false,
            "winner": {
              "contestantId": "<application-uuid>",
              "candidateName": "Ada Lovelace",
              "votes": 75,
              "percentage": 62.50,
              "rank": 1
            },
            "candidates": [
              {
                "contestantId": "<application-uuid>",
                "candidateName": "Ada Lovelace",
                "votes": 75,
                "percentage": 62.50,
                "rank": 1
              }
            ]
          }
        ]
      }
    ]
  },
  "timestamp": "2026-12-19T08:25:00"
}
```

## Password recovery

Password recovery is available to students, contestants, and administrators through two public endpoints. Only a SHA-256 hash of each single-use reset token is stored in the database; raw tokens and passwords are never persisted or logged.

### Request password reset

`POST {{baseUrl}}/api/auth/forgot-password` — public; `application/json`

```json
{
  "email": "ada@example.edu"
}
```

The email address is trimmed and lowercased. To prevent account enumeration, this endpoint always returns the same generic `200 OK` response whether or not an account exists or what status it has.

When a matching account exists (and has not exceeded the per-window request cap), any previous active reset tokens for that user are invalidated, a new single-use token is issued, and a password reset email containing the reset link and token is queued asynchronously through the background SMTP email queue.

Expected status: `200 OK`.

```json
{
  "success": true,
  "message": "If an account with that email address exists, password reset instructions have been sent.",
  "data": null,
  "timestamp": "2026-12-19T08:30:00"
}
```

### Reset password

`POST {{baseUrl}}/api/auth/reset-password` — public; `application/json`

```json
{
  "token": "<reset-token-from-email>",
  "newPassword": "NewSecurePassword123!",
  "confirmPassword": "NewSecurePassword123!"
}
```

`newPassword` must be 8–72 characters (at most 72 UTF-8 bytes) and match `confirmPassword`. Invalid, expired, superseded, or already-used tokens return `400 Bad Request` with a generic error (`"Password reset token is invalid or has expired."`). Concurrent attempts with the same token are serialized with a database write lock so only one request can consume it.

Completing a password reset updates only the password hash; it does not activate `PENDING` accounts or alter user roles or account status.

Expected status: `200 OK`.

```json
{
  "success": true,
  "message": "Password has been reset successfully.",
  "data": null,
  "timestamp": "2026-12-19T08:35:00"
}
```

Optional environment variables for password recovery:

```text
PASSWORD_RESET_TOKEN_EXPIRATION_MINUTES=30
PASSWORD_RESET_URL_BASE=http://localhost:3000/reset-password
PASSWORD_RESET_MAX_REQUESTS_PER_WINDOW=5
PASSWORD_RESET_RATE_LIMIT_WINDOW_MINUTES=15
```

## Common errors

Most API errors use the common envelope below. Status codes depend on the failure: validation or malformed input (`400`), missing/invalid authentication (`401`), insufficient permission (`403`), missing resource (`404`), or conflicting/duplicate resource (`409`). Validation errors place field messages in `data`.

```json
{
  "success": false,
  "message": "Validation failed",
  "data": {
    "email": "Enter a valid email address"
  },
  "timestamp": "2026-12-04T06:30:00"
}
```