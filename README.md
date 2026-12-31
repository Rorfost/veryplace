<picture>
    <source media="(prefers-color-scheme: dark)" srcset="branding/social/banner-dark.svg">
    <img alt="VeryPlace" src="branding/social/banner-light.svg">
</picture>

# VeryPlace

**The very place for everything.**

Put anything together. Share it with one link.

VeryPlace is a web app for your notes, files, websites, tasks and links. Everything about one topic stands in one collection. Keep it private, or send one link.

> **Status:** early development. Everything in the list below works. The next steps come from the people who use it.

## What You Can Do Today

- **Save:** notes with pictures, tasks with reminders, bookmarks and files. Save from any website, or import what you have
- **Put together:** collections about one topic, with sections, steps to tick off, a cover, and a list or a gallery
- **Share:** a whole collection or one thing, with one link. With end dates, passwords, open limits, a first day and QR codes
- **Choose who:** only you, people you add, or anyone with the link. They can view, add or edit
- **Do it together:** collect things from others, vote, and take or give work
- **Come back:** follow a collection, see what is new, save your own copy, and print it as a PDF
- **Show yourself:** a public profile with the collections that you want to show
- **Find:** one search for everything you save
- **Look inside:** a hidden developer mode with the whole API, the design and a live X-ray. Tap the version in the settings until it opens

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
| [User guide](docs/USER_GUIDE.md) | How to use VeryPlace, for everybody |
| [Setup](docs/SETUP.md) | How to run and test the project |
| [Product requirements](docs/PRD.md) | What we are building, and for whom |
| [Operations](docs/OPERATIONS.md) | How to run the real site, and what to do when something breaks |
| [Architecture](docs/ARCHITECTURE.md) | How the parts fit together |
| [Database](docs/DATABASE.md) | All tables, and how to change them |
| [API](docs/API.md) | The addresses of the backend |
| [Code rules](docs/CODE_RULES.md) | How we write code |
| [Decisions](docs/DECISIONS/README.md) | What we chose, and why |
| [Brand guide](branding/README.md) | How to use the logo, colors and fonts |

## Contributing

Read [CONTRIBUTING.md](CONTRIBUTING.md) before you start. To report a security problem, follow [SECURITY.md](SECURITY.md).

## License

Copyright (C) 2026 Raj Patel

Licensed under the [GNU Affero General Public License v3.0](LICENSE).
