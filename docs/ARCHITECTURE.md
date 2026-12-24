# Architecture

This document explains how VeryPlace is built and where new code should go.

**What exists today:** the backend app, the frontend app with the home page, the shared parts, the two themes and the API client, the `account` module with sign-up, email confirmation, login, logout and password reset, the `email` module, the `common` module with the error format, the security rules and the rate limits, the database setup, the tables for accounts, links in emails, sessions, rate limits and events between modules, Docker and the automatic checks. Parts marked **Planned** are not built yet.

## Big Picture

```mermaid
flowchart LR
    User([User]) --> FE[Frontend<br>Next.js]
    FE -->|passes /api on| BE[Backend<br>Spring Boot]
    BE --> DB[(PostgreSQL)]
    BE --> PW[Leaked passwords<br>Have I Been Pwned]
    BE -.->|Planned| ST[File storage<br>ImageKit]
    BE --> EM[Email<br>Gmail API]
```

- The **frontend** shows the screens. It gets all data from the backend API. The browser talks only to the frontend, and the frontend passes every address that starts with `/api/` on to the backend.
- The **backend** holds all business rules and security checks.
- **PostgreSQL** stores the data. Later it will also handle search and background jobs.
- **Outside services** store files, send emails and tell us when a password was leaked.

## Main Ideas

1. **Organize by feature.** All code for notes is in one place, so it is easy to find and change.
2. **One backend app, split into modules.** This is called a modular monolith. It is simpler to run than many small services. If one module gets too big, we can move it out later.
3. **Hide outside services.** The rest of the code does not know which storage or email service we use, so we can change it easily.
4. **Add things when we need them.** We do not create empty folders or add tools early.

## Backend

```
backend/src/main/java/com/veryplace/
├── account/         sign up, login, settings
├── sharing/         short links, text, secrets, access rules
├── files/           uploads and file storage
├── notes/
├── tasks/
├── bookmarks/
├── search/          search in all modules
├── feedback/        feedback, bugs, content reports
├── notification/    reminders and other messages to users
├── email/           sends emails for every module
└── common/          errors, security setup, shared settings
```

Only `account`, `email` and `common` exist today. `account` has only sign-up, email confirmation, login (with a password or Google) and password reset, and `common` has the errors, the security rules and the rate limits. The other modules are **Planned**. We create each one when we start its feature.

Every module has the same shape:

```
notes/
├── NoteService.java      other modules may use this
└── internal/             private, other modules must not use it
    ├── web/              controllers, request and response records
    ├── service/          business rules
    └── persistence/      entities and repositories
```

A module that uses an outside service, such as `email`, also has `internal/provider/`. All code for that service stays there.

Create each folder when it gets its first file. Tests use the same folders as the code they test. `web` calls `service`, and `service` calls `persistence`, never the other way around.

If nearly every module uses a module, make its public service an interface and keep the code behind it in `internal/`. `AccountService` works this way.

Spring Modulith is a tool that checks these borders. `ModuleBorderTests` fails the build when a module breaks them.

### Module Rules

- A module may use another module only through its public service.
- Each module owns its tables. No other module may read them directly.
- Two modules must not depend on each other in a circle.
- Almost every module uses `account`, so `account` must not use them back. It may use only shared basics, such as errors and sending email. The code that sends email must not know about accounts: it gets an address and a message.
- When other modules only need to react to a change, publish an event. For example: a user deletes their account, and each module removes its own data.
- Put only IDs in an event, never emails or private content. Events are saved in the `event_publication` table until they are handled. A failed event stays there. Automatic retry is **Planned**.
- Send emails from an event too, so the user does not wait for them. If the email needs a secret code, create the code when the event is handled, so it is never saved in the event.
- Expiry dates, passwords and open limits are written once, in `sharing`. Links, text and files all use the same rules.

## Frontend

```
frontend/src/
├── app/              pages and addresses only
│   ├── (public)/     home page, shared links
│   ├── (auth)/       login, sign up
│   ├── (app)/        dashboard, notes, tasks, files
│   └── (admin)/      reports page
├── features/         screens and data code for each feature
├── components/       shared parts, such as the logo and the theme picker
│   └── ui/           buttons, inputs, dialogs, messages and progress
├── lib/              theme, API client and helpers
├── styles/           global styles with the brand colors
└── proxy.ts          runs before every page and sets the rule for scripts
```

The groups in `app/` are **Planned**. Today `app/` has the home page and `/design`, a page with all shared parts in every state. `/design` exists only while you develop. A production build does not contain it.

### Data from the API

- `lib/api-client.ts` sends every request. It adds the CSRF token and turns every error into one `ApiError` with a message for the user.
- Use it inside `useQuery` and `useMutation` from TanStack Query. They keep the loading, error and saved data for the screen.
- It works only in the browser. Pages on the server do not load private data.

## File Storage (Planned)

We start with ImageKit and plan to move to Cloudflare R2. To make this easy:

- All file code uses one storage interface with three actions: upload, get a temporary download link, and delete.
- ImageKit code stays in one place. R2 will be a second version of the same interface.
- The database stores our own file key and the storage name, never an ImageKit link.
- Users see only VeryPlace links.
- Every file is private. People can open it only with a link that works for a short time.
- The size limit is 20 MB for each file.

## Security

| Topic | Plan |
|---|---|
| Login | Email and password, or Google |
| Private data | The backend checks the owner on every request |
| Shared items | The backend checks expiry, password and open limit before it shows anything |
| Bad content | Anyone can report a shared link. An admin can turn it off |
| Too many requests | Rate limits on login, sharing and public pages |
| Secrets | Stored in settings outside the code, never in Git |

Login works with email and password, and with Google. The button for Google is **Planned**. The rest is **Planned** too, or works only in part. What works today, mostly in `common/internal/security` and `application.yaml`:

| Topic | Rule |
|---|---|
| Access | Every address needs a login, unless it is in the list of public addresses |
| Session | Saved in PostgreSQL. The browser holds only its ID, in a cookie that JavaScript cannot read. It ends when the browser closes, or after 1 day without use. A user can choose to stay logged in for 30 days |
| Login with Google | Two addresses with their own rules, in `account/internal/provider`. It is off without the keys from Google |
| Requests from other websites (CSRF) | Every change needs the token from the `XSRF-TOKEN` cookie in the `X-XSRF-TOKEN` header |
| Other websites that read our API (CORS) | Not allowed |
| Headers | No caching, no showing in frames, no guessing of file types |
| Too many requests | Each module sets its own limits with `RateLimiter`. The numbers are in PostgreSQL, so all copies of the backend share them |
| Large requests | JSON can have up to 1 MB |
| Scripts on our pages | Only our own scripts run, and pages load nothing from other websites (`frontend/src/proxy.ts`) |
| Address of the user | The address of the connection. Behind a host, `FORWARD_HEADERS_STRATEGY=native` reads it from the proxy |

## Ready for Growth

| What may happen | What we do |
|---|---|
| New feature | Add one backend module and one frontend feature folder |
| Many more users | Run more copies of the backend. It keeps no user data on the server itself |
| Heavy background jobs | Run the jobs on their own server, with the same code |
| Mobile app or browser extension | Use the same API. `/api/v1` keeps old versions working |
| New storage service | Write one new version of the storage interface |
| One module is too heavy | Move that module to its own service |

## Docker and Automatic Checks

- Each app has its own `Dockerfile`, so each one can be deployed alone.
- The apps do not run as the root user inside Docker.
- `docker-compose.yml` starts only the database by default. The `app` profile starts everything.

| File | Runs when | What it does |
|---|---|---|
| `backend.yml` | backend files change | builds and tests with a real PostgreSQL |
| `frontend.yml` | frontend files change | checks code, types and tests, then builds |
| `docker.yml` | Docker files or backend app files change | builds and starts the whole app |
| `e2e.yml` (planned) | pull request to `main` | tests full user flows |
| `deploy.yml` (planned) | not decided | puts the app online |

## Not Decided Yet

- The detailed database design
- Where we host the app

The reasons for our choices are in [DECISIONS.md](DECISIONS.md).
