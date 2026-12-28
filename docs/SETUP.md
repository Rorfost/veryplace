# Setup Guide

This guide shows how to run VeryPlace on your computer.

## What You Need

| Tool | Version | Used for |
|---|---|---|
| Git | any recent version | getting the code |
| Docker Desktop | any recent version | the database and backend tests |
| JDK | 25 or newer | the backend |
| Node.js | 24 | the frontend |
| Make | any version | short commands, such as `make dev` |

You do not need to install Maven. The project includes it as `mvnw`.

macOS and Linux usually have Make already. On Windows, you can install it with `winget install GnuWin32.Make`, then add its `bin` folder to your `PATH`. Make is optional: this guide also shows the full commands.

The `make` commands do not need pnpm to be installed. To use the `pnpm` command yourself, run this once. On Windows, you may need to open the terminal as administrator.

```bash
corepack enable pnpm
```

## First Setup

1. Get the code:

    ```bash
    git clone https://github.com/Rorfost/veryplace.git
    cd veryplace
    ```

2. Create your settings files and install the frontend packages:

    ```bash
    make setup
    ```

3. Open the new `backend/.env` file and change the password. Do this before you start the database for the first time.

Without Make, copy `.env.example` to `.env` in `backend/` and in `frontend/`, then run `pnpm install` in `frontend/`.

## Daily Work

Start Docker Desktop first. Then start everything with one command from the repo root:

```bash
make dev
```

You can also start each part alone, in its own terminal:

| Part | With Make | Without Make | Address |
|---|---|---|---|
| Database and test inbox | `make db` | `docker compose --env-file backend/.env up -d` | `localhost:5432` and `http://localhost:8025` |
| Backend (with Make also the database) | `make backend` | `./mvnw spring-boot:run` in `backend/` | `http://localhost:8080` |
| Frontend | `make frontend` | `pnpm dev` in `frontend/` | `http://localhost:3000` |

Run `make` alone to see every command.

To check that the backend is running, open `http://localhost:8080/actuator/health`. It should show `"status":"UP"`.

The website sends its requests to `http://localhost:3000/api/...`, and the frontend passes them on to the backend. If the backend is not running, these requests fail with 500.

To read about every address of the API, run `make api-docs` and open `http://localhost:8081`. The page is only for reading, so "Try it out" does not work there.

Other backend addresses answer with 401, which means "log in first". This is normal.

Use Chrome, Edge or Firefox for local work. Safari may refuse our secure cookies on `http://localhost`.

## Emails

On your computer, no real email is sent. A test inbox called **Mailpit** catches every email. Read them at `http://localhost:8025`. The inbox is empty again after a restart.

Links in emails start with `FRONTEND_ADDRESS` from `backend/.env`. On the real site, set it to the address of the website. The link to confirm an email opens the page `/confirm-email`.

### Send Real Emails with Gmail

The real site sends emails through the Gmail API. It uses HTTPS, because many hosts block SMTP, the older way to send emails.

Use a separate Gmail account for the app, with 2-step verification. Gmail keeps a copy of every email in the "Sent" folder, and some of them hold secret links.

1. Log in to that account and create a project in the [Google Cloud Console](https://console.cloud.google.com/).
2. Turn on the **Gmail API** for the project.
3. Set up the OAuth consent screen for external users, then **publish the app**. In "Testing" mode, Google ends the access after 7 days.
4. Create an OAuth client of the type "Web application". Add this redirect address: `https://developers.google.com/oauthplayground`
5. Open the [OAuth Playground](https://developers.google.com/oauthplayground). In its settings, choose "Use your own OAuth credentials" and enter the client ID and secret.
6. Ask for the scope `https://www.googleapis.com/auth/gmail.send` and log in with the app's Gmail account. Google warns that the app is not verified. This is normal here, because it is your own app and your own account.
7. Exchange the code for tokens and copy the **refresh token**.
8. Fill in the settings, in `backend/.env` or at your host:

    ```
    EMAIL_PROVIDER=gmail
    EMAIL_FROM=your-app-account@gmail.com
    GMAIL_CLIENT_ID=...
    GMAIL_CLIENT_SECRET=...
    GMAIL_REFRESH_TOKEN=...
    ```

Never commit these values. Anyone who has them can send emails from that account. If they leak, remove the access in the Google account and create new ones.

**Delete old sent emails.** Our emails have private things in them, such as the name of a task, and our privacy policy says that they do not stay. The app may only send, so a small script in the Gmail account does it:

1. Open [Google Apps Script](https://script.google.com/) with the app's Gmail account and create a project.
2. Put this in, and save it:

    ```js
    function deleteOldEmails() {
        GmailApp.search("in:sent older_than:7d", 0, 100)
            // Somebody answered this one, so a person should read it first.
            .filter((thread) => !thread.isInInbox())
            .forEach((thread) => thread.moveToTrash());
    }
    ```

3. Click "Run" one time and allow the access.
4. Under "Triggers", add one for `deleteOldEmails`, "Time-driven", every hour.

Gmail empties its trash after 30 days, so an email is gone after about 5 weeks.

### When We Have Our Own Domain

Then we can send from an address such as `hello@our-domain` with an email service. Before that, we need:

- a domain that we own
- its DNS records for email: SPF, DKIM and DMARC. They prove that an email really comes from us
- a sender address and an inbox that people can reply to

## Log In with Google

This is optional on your computer. Without the keys, everything else works and only this login is off.

These keys are not the Gmail keys from above. Use a separate project, because users see its name when they log in.

1. Create a project in the [Google Cloud Console](https://console.cloud.google.com/).
2. Set up the OAuth consent screen for external users, with the name of the app. Add only the scopes `openid`, `email` and `profile`.
3. While the app is in "Testing" mode, only the test users that you add can log in. Publish it before the real site opens.
4. Create an OAuth client of the type "Web application". Add the redirect address. It must be exactly `FRONTEND_ADDRESS` with this path:

    ```
    http://localhost:3000/api/v1/auth/google/callback
    ```

    Use a second client for the real site, with its own address, such as `https://your-domain.com/api/v1/auth/google/callback`.

5. Fill in the settings, in `backend/.env` or at your host, and restart the backend:

    ```
    GOOGLE_CLIENT_ID=...
    GOOGLE_CLIENT_SECRET=...
    ```

To try the login, open `http://localhost:3000/login` and choose "Continue with Google".

If Google shows `redirect_uri_mismatch`, the address in step 4 is not exactly the same.

## Check Links with Google Web Risk

This is optional on your computer. Without the key, short links work, but nobody checks if a website is dangerous. The real site needs it before strangers can use it.

1. Open the project in the [Google Cloud Console](https://console.cloud.google.com/) and turn on billing. Google asks for a card, also when you use only the free part.
2. Turn on the **Web Risk API**.
3. Create an API key. Restrict it to the Web Risk API, and to the address of the server if it has a fixed one.
4. Fill in the setting, in `backend/.env` or at your host, and restart the backend:

    ```
    WEB_RISK_API_KEY=...
    ```

Then add "Google (Web Risk)" to the companies in the privacy policy (`frontend/src/features/legal/privacy-policy.tsx`): it gets the address of a shared website, without the parts after `?` and `#`.

To try it, create a short link to `http://testsafebrowsing.appspot.com/s/malware.html`. This is a harmless test page of Google, and VeryPlace must refuse it.

The backend asks at most 3,000 times in one day. So it stays below the 100,000 questions in one month that were free in December 2026. Look at the [prices](https://cloud.google.com/web-risk/pricing) before you turn it on, and set a budget alert.

## Store Files with ImageKit

This is optional on your computer. Without the keys, everything else works and only files are off.

1. Create a free account at [ImageKit](https://imagekit.io/). Use a separate account for the real site, so a mistake on your computer can never touch the files of real users.
2. Open "Developer options" in the ImageKit dashboard. Copy the **private key** and the **URL endpoint**. The public key is not needed.
3. Fill in the settings, in `backend/.env` or at your host, and restart the backend:

    ```
    IMAGEKIT_PRIVATE_KEY=...
    IMAGEKIT_URL_ENDPOINT=https://ik.imagekit.io/your-id
    IMAGEKIT_FOLDER=veryplace-development
    ```

Anyone who has the private key can read and delete every file. If it leaks, create a new one in the dashboard and delete the old one.

Choose the folder once. After a change, the app looks for all files in the new folder and does not find the older ones.

The tests never use these keys. They have their own small copy of ImageKit.

## Check Files for Viruses

The backend can ask [ClamAV](https://www.clamav.net/) about every new file. It is off without a host, and everything else works the same.

ClamAV needs about 1 GB of memory, or 2 GB while it loads new virus definitions. Start it with:

```
docker run -d --name clamav -p 127.0.0.1:3310:3310 clamav/clamav:stable
```

It is ready after about one minute. Then fill in `backend/.env` and start the backend again:

```
CLAMAV_HOST=localhost
CLAMAV_PORT=3310
```

ClamAV has no password, so keep its port inside your own network. When it is on but does not answer, nobody can upload files.

## Watch the Free Plans

The free plans of our services have limits for the whole app. The backend counts what we use, stops before a limit, and warns the team:

| What | Free plan | Our limit | At our limit |
|---|---|---|---|
| Space for files | 3 GB at ImageKit | `MAX_FILE_STORAGE=2800MB` | Nobody can upload a new file. All other files still work |
| Uploads and downloads in 30 days | 5 GB at Render, for everything that the backend sends (20 GB at ImageKit) | `MAX_FILE_TRAFFIC=4000MB` | From 90%, visitors cannot download shared files. Owners still get their own files |
| Database | 1 GB | `MAX_DATABASE_SIZE=950MB` | We only warn, because the service itself refuses more |

With `TEAM_EMAIL`, the team gets an email at 80% and at 95%, at most one a day for each. The same address gets the emails about new reports and feedback. Without it, the warning is only in the logs of the backend. The backend looks once an hour.

After a warning:

1. Look at the numbers at the service itself. They can be a little higher, for example because of files that we did not put there.
2. Make space or choose a larger plan. Files in the trash still use space.
3. After a change of the plan, change the setting, and restart the backend.

To give each user a limit, set `MAX_FILE_STORAGE_PER_USER`, such as `1GB`. Nobody loses a file. People who have more already can only not upload more.

## Tell Users Where to Write

When the admin blocks an account, the user cannot log in and cannot send feedback. Set `SUPPORT_EMAIL` to a public email address of the team before real users come. Then the message about the block says where to write. Without it, the app works, but the user does not know whom to ask.

The website shows the same address in the privacy policy and the terms, together with who runs VeryPlace. Set `CONTACT_EMAIL`, `OPERATOR_NAME` and `OPERATOR_COUNTRY` in the settings of the website.

## Become the Admin

The admin area at `/admin` is only for one account, and it is off without these two settings.

1. Sign up on VeryPlace with your email and confirm it, like every other user. The account needs a password, also when you usually log in with Google.
2. Make a key:

    ```bash
    make admin-key
    ```

    Without Make, copy the command below `admin-key:` from the `Makefile`.

3. Fill in the settings, in `backend/.env` or at your host, and restart the backend:

    ```
    ADMIN_EMAIL=the email of your account
    ADMIN_CODE_KEY=the key
    ```

4. Open an authenticator app on your phone, such as Google Authenticator, Microsoft Authenticator or Aegis. Choose "Enter a setup key", write `VeryPlace admin` as the name, enter the same key, and choose "time based".
5. Log in on VeryPlace and choose "Admin" in the menu with your name. Enter your password and the 6 digits from the app.

For everybody else, `/admin` shows the same page as an address that does not exist.

The area is open only in this browser. It locks after 30 minutes without use, after 8 hours at the latest, or when you choose "Lock". Every opening is in your security activity.

- **A code is always wrong:** The clock of the phone or of the server is wrong. Let both set their time by themselves. Each code works only once, so wait for the next one after you locked the area.
- **You lost the phone, or somebody saw the key:** Make a new key, change the setting, and restart the backend. The old key stops at once.
- **You change the email of your account:** Change `ADMIN_EMAIL` too. Until then, nobody is the admin.

The start page can also link to the page where your host shows the logs. Write its address in `ADMIN_LOGS_ADDRESS`. Without it, the link is not there.

Use another key for the real site than on your computer, and never commit it.

## Run Everything in Docker

Use this to test the app in a way that is close to production:

```bash
make up
```

Without Make, run `docker compose --env-file backend/.env --profile app up -d --build`.

Stop the backend and frontend in your terminals first, because they use the same ports.

### Journeys in a Real Browser

A few tests walk through the running app like a user: sign up, write a note, share a link, and more. They are in `frontend/e2e`. You need an installed Chrome.

```bash
make up
make e2e
```

Without Make, run `pnpm e2e` in `frontend/`. To watch the browser, add `--headed`. To run only one, add a part of its name: `pnpm e2e -g "secret"`.

The tests also work with `make dev`. They make new users in your local database, and they read the emails in the test inbox. Never run them on the real site.

The app allows 30 new users in one hour from the same network, and all journeys together need about 11. After two complete runs, wait an hour, or empty the counters: run `make db-shell`, then `DELETE FROM rate_limits;`.

When a journey fails, it shows the path of a `trace.zip`. Open it with `pnpm exec playwright show-trace <path>` and see every step.

## Checks Before You Commit

Fix the format of all code, then run every check:

```bash
make format
make check
```

`make check` runs these commands:

| Part | Run in | Command |
|---|---|---|
| Backend build, tests and format | `backend/` | `./mvnw verify` |
| Frontend format | `frontend/` | `pnpm format:check` |
| Frontend code check | `frontend/` | `pnpm lint` |
| Frontend types are the same as the API contract | `frontend/` | `pnpm api:check` |
| Frontend tests | `frontend/` | `pnpm test` |
| Frontend types and build | `frontend/` | `pnpm build` |

GitHub also starts the whole app and runs the [journeys in a real browser](#journeys-in-a-real-browser).

While you write frontend code, `pnpm test:watch` runs the tests again after every change.

After you change the API, run `make api`. Without Make, run `./mvnw test "-Dtest=ApiContractTests" "-Dapi.update=true"` in `backend/`, then `pnpm api:types` in `frontend/`. Keep the quotes, because PowerShell needs them.

GitHub runs the same checks after you push to `main` or `development`, and on pull requests.

## Settings

Each app has its own settings file. The example next to it explains every setting and shows the value for your computer and for production.

| File | Example | Who reads it |
|---|---|---|
| `backend/.env` | [backend/.env.example](../backend/.env.example) | the backend, and Docker for the database and the test inbox |
| `frontend/.env` | [frontend/.env.example](../frontend/.env.example) | the frontend, when you run it without Docker |

Docker Compose does not find `backend/.env` by itself. The `make` commands add `--env-file backend/.env` for you.

When you add a setting, add it to the example of the app that reads it, with a comment, the value for development and the value for production. Never put a real password or key in an example.

Never commit a `.env` file. On the real site, set the values at your host.

### The Secret Between Website and Backend

At Render, everybody can reach the address of the backend. So the website sends a secret with every request, and the backend answers nobody else. Then it also believes the address of the user that the website sends, and the rate limits need this.

1. Make a secret: `openssl rand -hex 32`
2. Set it as `FRONTEND_SECRET` for the backend and for the website, and start both again. When they are different, every request ends with 403.

Leave it empty on your computer. Only Vercel can add it to the requests of the browser, with the rule in [frontend/vercel.json](../frontend/vercel.json). `/actuator/health` works without it, so the host can see that the server is up.

### Settings for a Small Server

The free server at Render has 512 MB of memory and very little CPU. Set these for the backend:

| Setting | Value | Why |
|---|---|---|
| `JAVA_TOOL_OPTIONS` | `-XX:MaxRAMPercentage=45 -XX:TieredStopAtLevel=1` | Java uses the memory better and starts faster |
| `PORT` | `8080` | Render looks for the app at this port |
| `POSTGRES_MAX_CONNECTIONS` | `4` | The free database allows only 20 connections for everything |
| `POSTGRES_SSL_MODE` | `verify-full` | Checks that it is really our database |
| `POSTGRES_SSL_CERTIFICATE` | the path of the certificate file | Download the file from the page of the database at Aiven, and add it at Render as a secret file |

A larger server does not need `-XX:TieredStopAtLevel=1`. Without it, Java starts slower but works faster after some minutes.

### Before the Real Site Opens

Check these on the real site:

1. `/api/v1/csrf-token` at the address of the backend ends with 403. At the address of the website, it works.
2. The limits count your real address. Send requests with a false `X-Forwarded-For` header to the website until a limit stops you. Then nobody else is stopped, and another false address does not help you. Do this for the API and for a shared link (`/s/...`), because they reach the backend in two different ways.
3. You can upload and download a file with 20 MB, also with a slow connection. Vercel waits at most 2 minutes for an answer.

## Stop or Reset

Stop everything and keep your data:

```bash
make down
```

Delete the local database and start again. **This removes all your local data:**

```bash
make db-reset CONFIRM=yes
```

Without Make, use `docker compose --env-file backend/.env --profile app down`, and add `-v` to delete the data.

## Common Problems

| Problem | What to do |
|---|---|
| `Copy backend/.env.example to backend/.env` or `couldn't find env file` | Create the `.env` files (step 2 of First Setup). Without Make, also add `--env-file backend/.env` to the command |
| `failed to connect to the docker API` | Start Docker Desktop and wait until it is ready |
| `Connection to localhost:5432 refused` | The database is not running. Run `make db` |
| Port 5432 is already used | Change `POSTGRES_PORT` in `backend/.env`, then start the database again |
| Port 8080 or 3000 is already used | Stop the other app that uses it |
| Password error after you change `backend/.env` | The old database keeps its old password. Change it back, or reset the database as shown above |
| `The API has changed. Run "make api"` or `pnpm api:check` fails | Run `make api`, then check the difference |
| `Run 'mvn spotless:apply' to fix` or a Prettier warning | Run `make format` |
| `pnpm: command not found` | Run `corepack enable pnpm` |
| `ERR_PNPM_MINIMUM_RELEASE_AGE_VIOLATION` | A package is less than one day old. Use a slightly older version |
