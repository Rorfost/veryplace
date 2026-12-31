# Run "make" to see every command.
# Works on Windows, macOS and Linux. Needs Docker, JDK 25 or newer, and Node.js 24.

.DEFAULT_GOAL := help

ifeq ($(OS),Windows_NT)
MVNW := "$(CURDIR)/backend/mvnw.cmd" -B -ntp
else
MVNW := ./mvnw -B -ntp
endif

# Corepack comes with Node.js and uses the pnpm version set in package.json.
export COREPACK_ENABLE_DOWNLOAD_PROMPT := 0
PNPM := corepack pnpm

BACKEND := cd backend && $(MVNW)
FRONTEND := cd frontend && $(PNPM)
COMPOSE := docker compose --env-file backend/.env
APP := $(COMPOSE) --profile app

define HELP

VeryPlace commands

First time
    make setup             create the .env files and install the frontend packages
    make admin-key         show a new key for ADMIN_CODE_KEY

Run for daily work
    make dev               start the database, backend and frontend together
    make backend           start the database and backend  (http://localhost:8080)
    make frontend          start the frontend only         (http://localhost:3000)

Database
    make db                start PostgreSQL and the test inbox for emails
    make db-stop           stop both and keep the data
    make db-shell          open a SQL shell
    make db-logs           show the database logs
    make db-reset          delete all local data (needs CONFIRM=yes)
    make backup            save a copy of the real database in local/db-backup

Whole app in Docker
    make up                build and start everything
    make down              stop everything and keep the data
    make restart           stop and start everything again
    make images            build the Docker images only
    make ps                show what is running
    make logs              show the logs of all parts

Format
    make format            format the backend and frontend code
    make format-backend    format Java code with Spotless
    make format-frontend   format frontend code with Prettier
    make format-check      check the format and change nothing

API contract
    make api               update openapi.json and the frontend types after an API change
    make api-docs          show the API as a web page  (http://localhost:8081)

Check and test
    make check             run every check that GitHub runs
    make verify            backend: build, test and check the format
    make test              run the backend tests
    make test TEST=Name    run one backend test class
    make test-frontend     run the frontend tests with Vitest
    make e2e               walk through the running app in Chrome (first: make up)
    make lint              frontend: find code problems with ESLint
    make typecheck         frontend: check TypeScript types

Build and clean
    make build             build the backend and frontend
    make build-backend     build the backend jar without tests
    make build-frontend    build the frontend for production
    make outdated          show packages that have newer versions
    make clean             delete build output

endef

.PHONY: help setup install admin-key dev backend frontend \
    db db-stop db-shell db-logs db-reset backup \
    up down restart images ps logs \
    format format-backend format-frontend format-check api api-docs \
    check verify test test-frontend e2e lint typecheck \
    build build-backend build-frontend outdated clean

help:
	$(info $(HELP))
	@echo Read docs/SETUP.md for more help.

# ---- First time ----

setup: backend/.env frontend/.env install

# Runs only when the file does not exist, so it never replaces your settings.
backend/.env frontend/.env:
	node -e "require('fs').copyFileSync('$@.example', '$@')"

install:
	$(FRONTEND) install

# Only shows the key. Each one is new, and it is saved nowhere.
admin-key:
	@node -e "console.log(Array.from(require('crypto').randomBytes(32), b => 'ABCDEFGHIJKLMNOPQRSTUVWXYZ234567'[b % 32]).join(''))"

# ---- Run ----

# Two jobs run at the same time here. Press Ctrl+C to stop both.
# "cd ." makes old Windows versions of make accept a path with spaces.
dev:
	cd . && "$(MAKE)" -j2 backend frontend

# The backend cannot start without the database.
backend: db
	$(BACKEND) spring-boot:run

frontend:
	$(FRONTEND) dev

# ---- Database ----

db: backend/.env
	$(COMPOSE) up -d --wait postgres mailpit

db-stop:
	$(COMPOSE) stop postgres mailpit

db-shell:
	$(COMPOSE) exec postgres psql

db-logs:
	$(COMPOSE) logs -f postgres

db-reset:
ifeq ($(CONFIRM),yes)
	$(APP) down -v
else
	$(error This deletes all local data. To continue, run: make db-reset CONFIRM=yes)
endif

# Only reads the real database. The address is in BACKUP_DATABASE_ADDRESS in backend/.env.
backup:
	node backup/make-backup.mjs

# ---- Whole app in Docker ----

up: backend/.env
	$(APP) up -d --build --wait

down:
	$(APP) down

restart: down up

images: backend/.env
	$(APP) build

ps:
	$(APP) ps

logs:
	$(APP) logs -f

# ---- Format ----

format: format-backend format-frontend

format-backend:
	$(BACKEND) -q spotless:apply

format-frontend:
	$(FRONTEND) format

format-check:
	$(BACKEND) -q spotless:check
	$(FRONTEND) format:check

# ---- API contract ----

api:
	$(BACKEND) -q test -Dtest=ApiContractTests -Dapi.update=true
	$(FRONTEND) api:types
	$(FRONTEND) api:guide

# Only for reading. The page is not connected to our backend. Press Ctrl+C to stop it.
api-docs:
	docker run --rm --name veryplace-api-docs -p 127.0.0.1:8081:8080 -v "$(CURDIR)/backend/openapi.json:/app/swagger.json:ro" swaggerapi/swagger-ui:v5.36.0

# ---- Check and test ----

check: verify
	$(FRONTEND) format:check
	$(FRONTEND) lint
	$(FRONTEND) api:check
	$(FRONTEND) test
	$(FRONTEND) build

verify:
	$(BACKEND) verify

test:
	$(BACKEND) test $(if $(TEST),-Dtest=$(TEST))

test-frontend:
	$(FRONTEND) test

# Needs the running app and an installed Chrome.
e2e:
	$(FRONTEND) e2e

lint:
	$(FRONTEND) lint

typecheck:
	$(FRONTEND) typecheck

# ---- Build and clean ----

build: build-backend build-frontend

build-backend:
	$(BACKEND) package -DskipTests

build-frontend:
	$(FRONTEND) build

# "pnpm outdated" returns an error code when it finds updates, so "-" ignores it.
outdated:
	$(BACKEND) versions:display-dependency-updates versions:display-plugin-updates
	-$(FRONTEND) outdated

clean:
	$(BACKEND) -q clean
	node -e "require('fs').rmSync('frontend/.next', { recursive: true, force: true })"
