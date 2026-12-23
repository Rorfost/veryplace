# Working in This Repo

VeryPlace is one repo with a Spring Boot backend (`backend/`) and a Next.js frontend (`frontend/`).

## Read Before You Work

- Before writing or changing any code: [docs/CODE_RULES.md](docs/CODE_RULES.md)
- Before adding a module, folder, dependency or service: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) and [docs/DECISIONS.md](docs/DECISIONS.md)
- Before building a feature: its section in [docs/PRD.md](docs/PRD.md)
- Before building or changing UI: [branding/README.md](branding/README.md). Use the colors and fonts in `branding/tokens.css` and the logo files in `branding/`.
- When a command or the local setup fails: [docs/SETUP.md](docs/SETUP.md)

## Check Your Work

Run the checks for each part you changed. The work is done when they all pass.

| Changed | Run in | Commands |
|---|---|---|
| Backend | `backend/` | `./mvnw verify` |
| Frontend | `frontend/` | `pnpm lint` and `pnpm build` |
| Docker files | repo root | `docker compose --profile app up -d --build` |

If a check cannot run, say which one and why.

## Things That Surprise People

- Backend tests start a real PostgreSQL, so Docker must be running.
- pnpm refuses packages published less than one day ago. Keep this protection on and use a slightly older version.
- Code generators write tabs or 2 spaces. Change their output to 4 spaces, but leave `pnpm-lock.yaml`, `mvnw` and `mvnw.cmd` as they are.
- `cacheComponents` is on in `next.config.ts`. A page that reads data for each request needs that part inside `<Suspense>`.
- An item marked **Proposed** or **Planned** in the docs may not exist in the code yet. Check the code first.

## Git

- Work on the `development` branch. Ask before using another branch.
- Commit only when asked. Include only the files that belong to the task.
- Ask first before any push, pull, merge, rebase, reset, stash or amend.
- Write commit messages about the change only, with no tool names, credits or co-author lines.
- `local/` is private. Keep it, and anything written in it, out of commits and public docs.

## Ask First

Stop and ask before you delete data, choose a new technology, or change a decision in `docs/DECISIONS.md`.

When a decision changes, update `docs/DECISIONS.md` in the same piece of work.
