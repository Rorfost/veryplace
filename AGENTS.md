# Working in This Repo

VeryPlace is one repo with a Spring Boot backend (`backend/`) and a Next.js frontend (`frontend/`).

## Read Before You Work

- Before writing or changing any code: [docs/CODE_RULES.md](docs/CODE_RULES.md)
- Before adding a module, folder, dependency or service: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) and [docs/DECISIONS](docs/DECISIONS/README.md)
- Before changing a table: [docs/DATABASE.md](docs/DATABASE.md). To find an address of the API: [docs/API.md](docs/API.md)
- Before building a feature: its section in [docs/PRD.md](docs/PRD.md)
- Before building or changing UI: [branding/README.md](branding/README.md). Use the colors and fonts in `branding/tokens.css` and the logo files in `branding/`.
- When a command or the local setup fails: [docs/SETUP.md](docs/SETUP.md)

## Check Your Work

Run the checks for each part you changed, and only the tests that belong to the changed code. The work is done when they pass. GitHub runs all tests after every push.

| Changed | Run in | Commands |
|---|---|---|
| Backend | `backend/` | `./mvnw spotless:check`, and `./mvnw test "-Dtest=NoteControllerTests,NoteShareTests"` with the test classes of the changed code |
| An address of the API | `backend/` | also `ApiContractTests` and `OwnershipTests` |
| Links between modules | `backend/` | also `ModuleBorderTests` |
| Frontend | `frontend/` | `pnpm format:check`, `pnpm lint`, `pnpm api:check`, `pnpm exec tsc --noEmit` and `pnpm test --changed` |
| Docker files | repo root | `docker compose --profile app up -d --build` |

`make format` fixes the format. `make check` runs everything, for example after a change that touches all modules. Run `make` to see every command.

If a check cannot run, say which one and why.

## Things That Surprise People

- Backend tests start a real PostgreSQL, so Docker must be running.
- pnpm refuses packages published less than one day ago. Keep this protection on and use a slightly older version.
- Code generators write tabs or 2 spaces. Run `make format` after using one. Leave `pnpm-lock.yaml`, `mvnw` and `mvnw.cmd` as they are.
- After you change an address, a field or an error of the API, run `make api`. It updates `backend/openapi.json`, `frontend/src/lib/api-types.ts` and `contract.json` in `frontend/src/features/developers/api/`. Never edit these three by hand.
- Next.js 16 has changed a lot. The guides for our exact version are in `frontend/node_modules/next/dist/docs/`.
- `cacheComponents` is on in `next.config.ts`. A page that reads data for each request needs that part inside `<Suspense>`.
- An item marked **Proposed** or **Planned** in the docs may not exist in the code yet. Check the code first.

## Git

- Work on the `development` branch. Ask before using another branch.
- Commit only when asked. Include only the files that belong to the task.
- Ask first before any push, pull, merge, rebase, reset, stash or amend.
- Write commit messages about the change only, with no tool names, credits or co-author lines.
- `local/` is private. Keep it, and anything written in it, out of commits and public docs.

## Ask First

Stop and ask before you delete data, choose a new technology, or change a decision in `docs/DECISIONS`.

When a decision changes, update `docs/DECISIONS` in the same piece of work.
