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

2. Create your settings file and install the frontend packages:

    ```bash
    make setup
    ```

3. Open the new `.env` file and change the password. Do this before you start the database for the first time.

Without Make, copy `.env.example` to `.env`, then run `pnpm install` in `frontend/`.

## Daily Work

Start Docker Desktop first. Then start everything with one command from the repo root:

```bash
make dev
```

You can also start each part alone, in its own terminal:

| Part | With Make | Without Make | Address |
|---|---|---|---|
| Database | `make db` | `docker compose up -d` | `localhost:5432` |
| Backend | `make backend` | `./mvnw spring-boot:run` in `backend/` | `http://localhost:8080` |
| Frontend | `make frontend` | `pnpm dev` in `frontend/` | `http://localhost:3000` |

Run `make` alone to see every command.

To check that the backend is running, open `http://localhost:8080/actuator/health`. It should show `"status":"UP"`.

Other backend addresses answer with 401, which means "log in first". This is normal, because login is not built yet.

Use Chrome, Edge or Firefox for local work. Safari may refuse our secure cookies on `http://localhost`.

## Run Everything in Docker

Use this to test the app in a way that is close to production:

```bash
make up
```

Without Make, run `docker compose --profile app up -d --build`.

Stop the backend and frontend in your terminals first, because they use the same ports.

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
| Frontend types and build | `frontend/` | `pnpm build` |

GitHub runs the same checks after you push to `main` or `development`, and on pull requests.

## Settings

Docker and the backend both read the `.env` file in the repo root.

| Name | Meaning | Default |
|---|---|---|
| `POSTGRES_DB` | database name | `veryplace` |
| `POSTGRES_USER` | database user | `veryplace` |
| `POSTGRES_PASSWORD` | database password | none, you must set it |
| `POSTGRES_PORT` | database port on your computer | `5432` |

Never commit `.env`. When you add a new setting, also add it to `.env.example` with a safe example value.

## Stop or Reset

Stop everything and keep your data:

```bash
make down
```

Delete the local database and start again. **This removes all your local data:**

```bash
make db-reset CONFIRM=yes
```

Without Make, use `docker compose --profile app down`, and add `-v` to delete the data.

## Common Problems

| Problem | What to do |
|---|---|
| `Copy .env.example to .env first` | Create the `.env` file (step 2 of First Setup) |
| `failed to connect to the docker API` | Start Docker Desktop and wait until it is ready |
| Port 5432 is already used | Change `POSTGRES_PORT` in `.env`, then run `docker compose up -d` again |
| Port 8080 or 3000 is already used | Stop the other app that uses it |
| Password error after you change `.env` | The old database keeps its old password. Change it back, or reset the database as shown above |
| `Run 'mvn spotless:apply' to fix` or a Prettier warning | Run `make format` |
| `pnpm: command not found` | Run `corepack enable pnpm` |
| `ERR_PNPM_MINIMUM_RELEASE_AGE_VIOLATION` | A package is less than one day old. Use a slightly older version |
