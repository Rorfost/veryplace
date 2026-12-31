# Running the Real Site

This guide is for the person who runs VeryPlace for real users. To run it on your own computer, read [SETUP.md](SETUP.md). Why we chose these services is in No. 91 of [DECISIONS](DECISIONS/README.md).

## The Parts

| Part | Service | Where to look when it has a problem |
|---|---|---|
| Website | Vercel | the project, "Deployments" and "Logs" |
| Backend | Render | the web service, "Events" and "Logs" |
| Database | Aiven | the service, "Overview" |
| Files | ImageKit | "Media Library" and "Usage" |
| Emails | Gmail | the "Sent" folder of the app's account |
| Alerts | UptimeRobot | the monitor of the website |
| Backups | a private repo at GitHub | "Actions" |

Our own admin area (`/admin`) shows the jobs, the failed emails, the space and the numbers.

## Go Online the First Time

Do the steps in this order. Each one needs values from the one before. Keep all passwords and keys in a password manager, and never in this repo.

### 1. Make the Secrets

| Setting | How |
|---|---|
| `FRONTEND_SECRET` | `openssl rand -hex 32` |
| `ADMIN_CODE_KEY` | `make admin-key` |

### 2. Database (Aiven)

1. Create a PostgreSQL service on the free plan. It must be **version 18**, because we use its `uuidv7()`. The free plan lets you choose at most the part of the world, not the city: take Asia Pacific, because the other servers are in Singapore.
2. Copy the host, the port, the name of the database, the user and the password.
3. Download the file `ca.pem`. The backend uses it to check that it talks to our database.

### 3. Files, Emails and Google

1. Make an own ImageKit account for the real site, as in [Store Files with ImageKit](SETUP.md#store-files-with-imagekit). Set `IMAGEKIT_FOLDER=veryplace-production`.
2. Follow [Send Real Emails with Gmail](SETUP.md#send-real-emails-with-gmail), also the script that deletes old sent emails.
3. Follow [Log In with Google](SETUP.md#log-in-with-google), with the redirect address `https://veryplace.vercel.app/api/v1/auth/google/callback`.

### 4. Backend (Render)

1. Create a web service from the GitHub repo: language "Docker", root directory `backend`, branch `main`, region Singapore, the free plan.
2. Under "Auto-Deploy", choose "After CI Checks Pass". Then a version with a failed check never goes online.
3. Leave the health check path empty. The free server is sometimes slow, and a check could restart it for no reason.
4. Under "Environment" → "Secret Files", add a file with the name `database-ca.pem`, and paste the whole text of `ca.pem` into it. The setting `POSTGRES_SSL_CERTIFICATE` gets only the path `/etc/secrets/database-ca.pem`, never the text.
5. Go through [backend/.env.example](../backend/.env.example) and set every value that has a "Production" line. With "Add variable" → "Import from .env", you can paste many at once. The last part of the file has the [settings for a small server](#settings-for-a-small-server).

The first start creates all tables. It can take 3 to 5 minutes. In the logs, wait for `Started VeryplaceApplication`.

### 5. Website (Vercel)

1. Create a project from the GitHub repo, with the root directory `frontend`. The name of the project `veryplace` gives the address `veryplace.vercel.app`.
2. Set `BACKEND_ADDRESS`, `FRONTEND_SECRET`, `OPERATOR_NAME`, `OPERATOR_COUNTRY` and `CONTACT_EMAIL`, as in [frontend/.env.example](../frontend/.env.example). Without them, the build stops and says what is missing.
3. Also set `ENABLE_EXPERIMENTAL_COREPACK=1`. Then Vercel uses the pnpm version from our `package.json`. It looks for `packageManager` in the `package.json` of the repo root, so that small file must stay. Without it, Vercel takes a very old pnpm, and the build fails with "broken lockfile" and `ERR_INVALID_THIS`.
4. Under "Settings", set "Node.js Version" to **24.x**, the version of our tests. `frontend/package.json` has it too, but Vercel starts Corepack before it reads that line, and Node.js 26 has no Corepack.

If a name is taken, use `getveryplace.vercel.app` or `veryplace-api.onrender.com`. Then also change `FRONTEND_ADDRESS` at Render, the redirect address at Google, and `BACKEND_ADDRESS` at Vercel.

### 6. Alerts and Backups

1. Do the steps in [Watch the Site](#watch-the-site) and in [Backups](#backups).
2. Bring one backup back into a database on your computer. A backup that nobody tested is not a backup.

### 7. Check the Real Site

1. `/api/v1/csrf-token` at the address of the backend ends with 403. At the address of the website, it works.
2. The limits count your real address. Send requests with a false `X-Forwarded-For` header to the website until a limit stops you. Then nobody else is stopped, and another false address does not help you. Do this for the API and for a shared link (`/s/...`), because they reach the backend in two different ways.
3. You can upload and download a file with 20 MB, also with a slow connection. Vercel waits at most 2 minutes for an answer.
4. Sign up with a real email address, also one that is not from Gmail. The email arrives, is not in the spam folder, and looks right on a phone.
5. "Continue with Google" works.
6. Share a link, a text, a secret and a file. Open each one on a phone that is not logged in.
7. "Download my data" gives a ZIP file with a file from ImageKit in it.
8. You can open `/admin`, and "System" shows no failed job.
9. `/privacy` and `/terms` show the right name, country and email.
10. A visitor without an account can share a link on the home page. Opened on another device, it first shows where it goes.

### The Secret Between Website and Backend

At Render, everybody can reach the address of the backend. So the website sends a secret with every request, and the backend answers nobody else. Then it also believes the address of the user that the website sends, and the rate limits need this.

Set the same `FRONTEND_SECRET` for the backend and for the website, and start both again. When they are different, every request ends with 403.

Leave it empty on your computer. Only Vercel can add it to the requests of the browser, with the rule in [frontend/vercel.json](../frontend/vercel.json). `/actuator/health` works without it, so the host can see that the server is up.

### Settings for a Small Server

The free server at Render has 512 MB of memory and very little CPU. Set these for the backend:

| Setting | Value | Why |
|---|---|---|
| `JAVA_TOOL_OPTIONS` | `-XX:MaxRAMPercentage=45 -XX:TieredStopAtLevel=1` | Java uses the memory better and starts faster |
| `PORT` | `8080` | Render looks for the app at this port |
| `POSTGRES_MAX_CONNECTIONS` | `4` | The free database allows only 20 connections for everything |
| `POSTGRES_SSL_MODE` | `verify-full` | Checks that it is really our database |
| `POSTGRES_SSL_CERTIFICATE` | `/etc/secrets/database-ca.pem` | The secret file from step 4 |

A larger server does not need `-XX:TieredStopAtLevel=1`. Without it, Java starts slower but works faster after some minutes.

## Bring an Update Online

1. All checks on `development` are green at GitHub.
2. Does the update change the database? Then [make a copy by hand](#make-a-copy-by-hand) first.
3. Merge `development` into `main`. Render and Vercel build the new version by themselves.
4. The backend needs some minutes longer than the website. Until then, a new page can show an error. So choose a time with few users.
5. Open the website, log in, and look at "System" in the admin area.

**Go back to the version before:**

- **Website:** Vercel → "Deployments" → the version before → "Instant Rollback".
- **Backend:** Render → "Events" → the version before → "Rollback". The free plan keeps a version for 7 days.
- **Database:** It never goes back by itself. The older backend works with the newer tables as long as an update only adds things. So an update that removes a column or a table comes one version later than the code that stops using it.

After a rollback, the next push to `main` goes online again. Repair the problem first.

## Watch the Site

A service opens one address every 5 minutes, and writes an email when something is wrong. This also keeps the free server awake. Without it, Render stops the server after 15 minutes without visitors, and no reminder is sent.

1. Create a free account at [UptimeRobot](https://uptimerobot.com/). Use an email address that is not the Gmail account of the app, because that account can be the problem.
2. Add a monitor of the type "HTTP(s)" with the address `https://veryplace.vercel.app/api/v1/status`, every 5 minutes.

This one address checks everything on the way: the website, the backend, the database, and the work in the background.

| Answer | What it means |
|---|---|
| 200 with `OK` | Everything works |
| 503 with `PROBLEM` | A job, an email or another work in the background fails again and again. Open `/admin/system` |
| Something else, or nothing | The website, the backend or the database is away. See [When Something Breaks](#when-something-breaks) |

The answer never says what is wrong, because everybody can open the address.

**Logs:** Render keeps the logs of the backend for 7 days. Write the address of that page in `ADMIN_LOGS_ADDRESS`, so the admin area links to it. Our logs have only IDs, and no emails, names or texts of users.

**One time in each month,** take 10 minutes:

- Is the newest backup from last night? Bring one back on your computer, at least every 3 months.
- How much space and traffic is used? See [Watch the Free Plans](SETUP.md#watch-the-free-plans).
- Are there pull requests from Dependabot? Merge them when all checks are green.

## Backups

Every night, a job at GitHub copies the database, locks the copy, and deletes it after 30 days. The job is in a **second, private repo**, because everybody can read this one.

**What is in a copy:** everything in the database except logins, rate limits, and the content of secrets. Somebody who opened a secret can be sure that it never comes back.

**What is not in a copy:** the files of the users. They are only at ImageKit, and there is no second copy of them.

### Set It Up

1. Make a pair of keys. The first one locks a copy, and the second one opens it:

    ```bash
    docker run --rm alpine:3.23 sh -c 'apk add --quiet age && age-keygen'
    ```

2. Save the whole answer in your password manager **and** on paper or on a USB stick at home. Without the key that starts with `AGE-SECRET-KEY`, nobody can open a copy, also not we.
3. Create a private repo, such as `veryplace-backup`. Copy [backup/nightly-backup.yml](../backup/nightly-backup.yml) into it as `.github/workflows/nightly-backup.yml`.
4. In that repo, under "Settings" → "Secrets and variables" → "Actions", add:

    | Secret | Value |
    |---|---|
    | `DATABASE_ADDRESS` | `postgresql://user:password@host:port/database`. Remove `?sslmode=require` at the end, because the job checks more than that |
    | `DATABASE_CERTIFICATE` | everything in the file `ca.pem` |
    | `BACKUP_PUBLIC_KEY` | the key that starts with `age1` |

5. Under "Actions", start "Nightly backup" one time by hand. The run must be green and have a file.

GitHub writes you an email when a night fails. Free private repos have 500 MB for all copies together. When a copy has more than 15 MB, choose another place for them.

### Make a Copy by Hand

For example before an update. It leaves out the same things as the nightly copy, and it only reads the database.

1. Start Docker.
2. Open the PostgreSQL service in Aiven, copy the "Service URI", and save it as `BACKUP_DATABASE_ADDRESS` in `backend/.env` on your computer. Never add it at Render.
3. Run:

    ```bash
    make backup
    ```

The copy is in `local/db-backup`, and Git ignores this folder. The command reads the whole copy one time and shows how many accounts are in it. When something is wrong, it saves nothing and says why.

**This copy is not locked.** Everybody who has the file can read the data of our users. Keep it only on your computer, and delete it after 30 days at the latest, as our privacy policy says. The command shows the names of the old ones.

To bring it back, use a new and empty database, in Git Bash. The second command removes the links of secrets, because the copy has no content of them:

```bash
docker run --rm -i --network host postgres:18-alpine pg_restore --dbname "<address>" --no-owner --no-privileges --exit-on-error --single-transaction < local/db-backup/<name>.dump
docker run --rm --network host postgres:18-alpine psql "<address>" -c "DELETE FROM shared_items WHERE kind = 'SECRET'"
```

### Bring the Data Back

The script only writes into an **empty** database, so it can never destroy data. Try it on your computer first:

```bash
docker run -d --rm --name restored -p 5499:5432 -e POSTGRES_PASSWORD=test postgres:18-alpine
bash backup/restore.sh veryplace.dump.age key.txt "postgresql://postgres:test@localhost:5499/postgres"
docker stop restored
```

`veryplace.dump.age` is in the ZIP file of the run at GitHub, and `key.txt` has the key that starts with `AGE-SECRET-KEY`. On Windows, use Git Bash. Delete both files after the test.

For the real site:

1. Stop the backend: Render → "Settings" → "Suspend". Now nothing changes any more.
2. If the old database still answers, make one more copy. Start the job at GitHub by hand.
3. Create a new, empty database, and run the script with its address.
4. Change the `POSTGRES_` settings and the certificate at Render, and the two secrets in the backup repo. Start the backend again.
5. Look at "System" in the admin area. In the first minutes, the jobs delete everything that is too old by now. This keeps our promise to users who deleted something.

What users notice:

- Everything since the copy is lost, at most one day. Tell them.
- Everybody must log in again.
- Something that was deleted after the copy is back. The user must delete it again.
- Links to secrets do not work any more.
- A file that was uploaded after the copy is not in the list. A file that was deleted after the copy is in the list, but it cannot be opened.

## When Something Breaks

These two pages show where the problem is:

- `https://veryplace.vercel.app/api/v1/health` is the server: since when it runs, and its memory. No answer means that the backend is away.
- `https://veryplace.vercel.app/api/v1/health/services` asks the database and ImageKit. `DOWN` shows which one has the problem. The logs at Render say why.

Look at the page for the state of each service first: [Vercel](https://www.vercel-status.com/), [Render](https://status.render.com/), [Aiven](https://status.aiven.io/), [ImageKit](https://statuspage.imagekit.io/). When a service has a problem, we can only wait.

| What you see | What it usually is | What to do |
|---|---|---|
| The website is there, but every page says that something went wrong | The backend is away or still starting | Render → "Logs". A start takes 3 to 5 minutes. After that, restart it |
| Every request ends with 403 | `FRONTEND_SECRET` is not the same at Render and at Vercel | Set the same value, and start both again |
| The backend stops during the start | A wrong setting, or the database does not answer | The last lines of the log say which one |
| The backend starts again and again | Not enough memory | Check `JAVA_TOOL_OPTIONS`. If it is right, the site needs a larger server |
| It broke after an update | The new version | [Go back to the version before](#bring-an-update-online) |
| No emails arrive | Gmail refuses them, or the access ended | `/admin/system` shows the failed emails. Make a new `GMAIL_REFRESH_TOKEN`, then choose "Try again now". The app tries for one day |
| Nobody can upload | The space or the traffic is used up | See [Watch the Free Plans](SETUP.md#watch-the-free-plans) |
| Render stopped the server until next month | The 750 hours or the 5 GB of traffic are used up | Choose the next plan at Render |
| Data is lost or wrong | Never try to repair it in a hurry | Stop the backend. Then [bring the data back](#bring-the-data-back) into a second database, and compare |

### Somebody Shares Something Bad

People can report a shared item. You get an email, and `/admin/reports` shows the case. "Turn off" stops the link at once. You can also block the account.

Do many bad links come from people without an account? Open `/admin/system/controls` and turn off "Sharing without an account". Nobody can share something new this way, and the old links stay as they are. New accounts and new files have a switch there too, for example during an attack.

### Tell Everybody Something

Will the site be away for some time? Open `/admin/system/controls` and write a message. It is at the top of every page until the time that you choose. The website can show it only while the backend works.

### Somebody Writes a Complaint

`/terms` promises an answer to the contact email within 24 hours, and a solution within 7 days.

Gmail can send the first answer by itself: "Settings" → "General" → "Vacation responder". Write that you got the message and will solve it within 7 days. Gmail sends it to the same person only once every 4 days, so still look into the inbox every day.

### A Key Is Not Secret Any More

Make a new one at once. It does not matter if you are not sure.

| Key | What to do | What users notice |
|---|---|---|
| Password of the database | Change it at Aiven, at Render, and in the backup repo | Some minutes without the site |
| `FRONTEND_SECRET` | New value at Render and at Vercel | Some minutes without the site |
| `GMAIL_…` | Remove the access in the Google account, and make a new token | Nothing |
| `GOOGLE_CLIENT_SECRET` | New secret in the Google Cloud Console | Nothing |
| `IMAGEKIT_PRIVATE_KEY` | New key at ImageKit. Delete the old one | Nothing |
| `ADMIN_CODE_KEY` | `make admin-key`, and add it to your phone | Nothing |
| The key of the backups | New pair of keys. Delete all old copies at GitHub | Nothing |

If a stranger could read data of users, the law in many countries says that you must tell the users and an office within a short time, often 72 hours. Write down what happened and when, and ask a person who knows the law.
