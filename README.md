<picture>
    <source media="(prefers-color-scheme: dark)" srcset="branding/social/banner-dark.svg">
    <img alt="VeryPlace" src="branding/social/banner-light.svg">
</picture>

# VeryPlace

**The very place for everything.**

Put anything together. Share it with one link.

VeryPlace is a web app for your notes, files, websites, tasks and links. Everything about one topic stands in one collection. Keep it private, or send one link.

> **Status:** early development. You can already sign up with email or Google, choose a username, change your profile and settings, see the security activity of your account, write notes, plan your tasks with reminders, save bookmarks, keep your files, put all of these together in collections, bring back what you deleted, share a whole collection or a single link, text, secret, file or note, find everything again with one search, and download all your data.

## What You Can Do Today

- **Save:** notes, tasks, bookmarks and files
- **Put together:** collections with notes, files, websites, tasks, links and texts about one topic, with sections and with steps to tick off
- **Share:** a whole collection with one link, or single links, texts, secrets, files and notes. With end dates, passwords, open limits and QR codes
- **Find:** one search for everything you save

## What Comes Next

- **Access:** choose who can open something: only you, people you add, or anyone with the link. Choose if they can view or edit
- **Together:** vote on things, take a task from a shared list, or give one to somebody. For friends, families and group projects
- **Save a copy:** keep a collection that somebody shared with you
- **Public profile:** your own page, with the collections that you want to show

The full plan is in the [product requirements](docs/PRD.md).

## Tech Stack

| Part | Technology |
|---|---|
| Frontend | Next.js, React, TypeScript, Tailwind CSS |
| Backend | Java 25, Spring Boot |
| Database | PostgreSQL |
| Local setup | Docker Compose |
| Automatic checks | GitHub Actions |

## Quick Start

You only need Git and Docker for this.

```bash
git clone https://github.com/Rorfost/veryplace.git
cd veryplace
cp backend/.env.example backend/.env
docker compose --env-file backend/.env --profile app up -d --build
```

Open `http://localhost:3000`. The first build can take a few minutes.

To write code, follow the [setup guide](docs/SETUP.md). Run `make` to see all the short commands.

## Project Structure

```
veryplace/
├── backend/              Spring Boot app
├── frontend/             Next.js app
├── branding/             logo, colors and brand guide
├── docs/                 project documents
├── .github/workflows/    automatic checks
├── docker-compose.yml    runs the project on your computer
└── Makefile              short commands for daily work
```

## Documents

| Document | What it tells you |
|---|---|
| [Setup](docs/SETUP.md) | How to run and test the project |
| [Product requirements](docs/PRD.md) | What we are building, and for whom |
| [Operations](docs/OPERATIONS.md) | How to run the real site, and what to do when something breaks |
| [Architecture](docs/ARCHITECTURE.md) | How the parts fit together |
| [Code rules](docs/CODE_RULES.md) | How we write code |
| [Decisions](docs/DECISIONS.md) | What we chose, and why |
| [Brand guide](branding/README.md) | How to use the logo, colors and fonts |

## Contributing

Read [CONTRIBUTING.md](CONTRIBUTING.md) before you start. To report a security problem, follow [SECURITY.md](SECURITY.md).

## License

Copyright (C) 2026 Raj Patel

Licensed under the [GNU Affero General Public License v3.0](LICENSE).
