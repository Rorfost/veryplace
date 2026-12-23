# Setup Guide

This guide shows how to run VeryPlace on your computer.

## What You Need

| Tool | Version | Used for |
|---|---|---|
| Git | any recent version | getting the code |
| Docker Desktop | any recent version | the database and backend tests |
| JDK | 25 or newer | the backend |
| Node.js | 24 | the frontend |

You do not need to install Maven. The project includes it as `mvnw`.

To get pnpm, run this once. On Windows, you may need to open the terminal as administrator.

```bash
corepack enable pnpm
```

## First Setup

1. Get the code:

    ```bash
    git clone https://github.com/Rorfost/veryplace.git
    cd veryplace
    ```

2. Create your settings file, then change the password inside it:

    ```bash
    cp .env.example .env
    ```

3. Install the frontend packages:

    ```bash
    cd frontend
    pnpm install
    ```

## Daily Work

Start Docker Desktop first. Then use one terminal for each part.

| Part | Run in | Command | Address |
|---|---|---|---|
| Database | repo root | `docker compose up -d` | `localhost:5432` |
| Backend | `backend/` | `./mvnw spring-boot:run` | `http://localhost:8080` |
| Frontend | `frontend/` | `pnpm dev` | `http://localhost:3000` |

To check that the backend is running, open `http://localhost:8080/actuator/health`. It should show `"status":"UP"`.

Other backend addresses ask for a login. This is normal, because login is not built yet.

## Run Everything in Docker

Use this to test the app in a way that is close to production:

```bash
docker compose --profile app up -d --build
```

Stop the backend and frontend in your terminals first, because they use the same ports.

## Checks Before You Commit

| Part | Run in | Command |
|---|---|---|
| Backend build and tests | `backend/` | `./mvnw verify` |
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
docker compose --profile app down
```

Delete the local database and start again. **This removes all your local data:**

```bash
docker compose --profile app down -v
```

## Common Problems

| Problem | What to do |
|---|---|
| `Copy .env.example to .env first` | Create the `.env` file (step 2 of First Setup) |
| `failed to connect to the docker API` | Start Docker Desktop and wait until it is ready |
| Port 5432 is already used | Change `POSTGRES_PORT` in `.env`, then run `docker compose up -d` again |
| Port 8080 or 3000 is already used | Stop the other app that uses it |
| Password error after you change `.env` | The old database keeps its old password. Change it back, or reset the database as shown above |
| `pnpm: command not found` | Run `corepack enable pnpm` |
| `ERR_PNPM_MINIMUM_RELEASE_AGE_VIOLATION` | A package is less than one day old. Use a slightly older version |
