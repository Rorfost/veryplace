# Decisions: Technology

The tools, the shape of the code, the look, and how the real site runs. The list of all decisions is in [README.md](README.md).

## 1. One repo, organized by feature

- **What:** The frontend, backend and documents are in one repo. Code is grouped by feature.
- **Why:** One change often needs both the frontend and the backend. Code for one feature is easy to find.
- **How:** `backend/` has one module for each feature. `frontend/` has one folder for each feature.

## 2. Java and Spring Boot for the backend

- **What:** The backend uses Java 25 and Spring Boot 4.
- **Why:** It is the maintainer's strongest language. It is stable, and it works well for big apps.
- **How:** Created with Spring Initializr and built with Maven.
- **Other options:** Node.js (one language for everything) and Python (better for data work).

## 3. Next.js for the frontend

- **What:** The frontend uses Next.js, React, TypeScript and Tailwind CSS.
- **Why:** Pages load fast, and public pages work well with search engines and link previews.
- **How:** The frontend shows the screens only. All business rules stay in the backend.

## 4. One backend app with modules

- **What:** We build one backend app with clear modules, not many small services.
- **Why:** It is much simpler to build, test and run. We can still split it later.
- **How:** Spring Modulith checks that modules do not use each other's private code.

## 5. PostgreSQL as the main database

- **What:** PostgreSQL stores our data. The background jobs use it too (No. 67), and we plan to use it for search.
- **Why:** One strong database means fewer services to run.
- **How:** Flyway files make every database change. We add other tools, such as Redis, only when we need them.

## 6. ImageKit first, Cloudflare R2 later

- **What:** We store files in ImageKit now and plan to move to Cloudflare R2.
- **Why:** ImageKit has a free plan that is easy to start with. R2 is better for file sharing later, because it does not charge for downloads.
- **How:** All file code uses one storage interface. The limit is 20 MB for each file.
- **Check first:** Test that private ZIP and PDF files work on the ImageKit free plan.
- **Checked on 2026-12-26:** They work. PDF, ZIP, Word, pictures, programs and unknown types come back without a change, also with 20 MB. Nobody can open a file without a signature, and a link ends after its time.
- **Pictures:** ImageKit makes them smaller and changes their type, unless the link has `tr=orig-true`. The signature covers this, so nobody can remove it.
- **HTML:** ImageKit saves an HTML file but refuses to open it, also when it has another name. It looks into the file. It does not save an empty file.
- **Names:** When a visitor opens an ImageKit link, some files get a second ending, such as `setup.exe.dll` or `README.md.markdown`.
- **Deleting:** A link from before can still open the file until its time is over.

## 9. AGPL-3.0 license

- **What:** The code is open source under AGPL-3.0.
- **Why:** People can use and improve the code. If someone runs a changed version as a website, they must share their changes with its users.
- **How:** The full text is in the `LICENSE` file.
- **Other options:** MIT and Apache 2.0. Both let others make a closed copy.

## 10. Our own brand identity

- **What:** The logo is a V that holds a ball in its place. The tagline is "The very place for everything."
- **Why:** It shows the idea of the product: everything has its own place.
- **How:** Use the files and rules in `branding/` for every screen.
- **Replaced by No. 44** on 2026-12-25. The tagline and the idea are still the same.

## 11. Docker for local setup

- **What:** Docker Compose runs PostgreSQL, and can run the whole app.
- **Why:** Everyone gets the same setup with one command.
- **How:** Each app has its own `Dockerfile`. `docker-compose.yml` is in the repo root.

## 12. GitHub Actions for automatic checks

- **What:** GitHub builds and tests the code after each push, on every branch. A pull request starts no checks of its own. It shows the checks of the last push.
- **Why:** We find problems early.
- **How:** The backend and the frontend have separate checks, and both run after every push. The check of the whole app in Docker runs only when its files change.
- **Changed on 2026-12-31:** Before, the first two also ran only when their files changed. Now `main` is protected and needs both results. A check that does not start would stop a pull request forever.
- **Limits:** A pull request from a copy of the repo (a fork) shows no checks here. Run them on your own computer before you merge it.
- **Other options:** Checks on pull requests too (each push to an open pull request ran everything two times).

## 13. pnpm with a fixed version

- **What:** The frontend uses pnpm, and `frontend/package.json` sets the exact version. The `package.json` in the repo root has the same line, only because Vercel looks for it there. After an update of pnpm, change both.
- **Why:** Everyone installs the same packages. pnpm also blocks packages less than one day old, which helps against hacked releases.
- **How:** Run `corepack enable pnpm` once. Keep the protection on.

## 14. 4 spaces everywhere

- **What:** All files use 4 spaces, and the opening `{` stays on the same line.
- **Why:** The code looks the same everywhere and is easy to read.
- **How:** `.editorconfig` sets this in the editor. Spotless formats Java and Prettier formats the frontend. GitHub checks both.

## 15. Rules for future growth

- **What:** Four rules: use `/api/v1` in every API address, keep no user data on the server itself, let each module own its tables, and allow background jobs to run on their own server.
- **Why:** They cost little now, but are hard to add later.
- **How:** They are written in [ARCHITECTURE.md](../ARCHITECTURE.md) and [CODE_RULES.md](../CODE_RULES.md), and all new code follows them.

## 16. Features of the first release

- **What:** Accounts, sharing, notes, tasks, bookmarks, a dashboard, search, and feedback with an admin page.
- **Why:** Sharing brings new people in. Notes, tasks and bookmarks give them a reason to come back.
- **How:** We design and build one feature at a time. The details are in [PRD.md](../PRD.md).

## 18. UUID version 7 for IDs

- **What:** Every row in our tables has a UUID version 7 as its ID.
- **Why:** The IDs are very hard to guess, and they do not show how many users or items we have. They follow the order of time, so the database stays fast. A mobile app can also create them without the server.
- **How:** PostgreSQL 18 and Hibernate can both create them. An ID is not a password: the backend still checks the owner on every request. The ID also shows when the row was created, so shared links use their own random codes.
- **Other options:** Numbers that count up (smaller and a little faster, but easy to guess) and UUID version 4 (fully random, but slower in big tables).

## 19. Lombok for repeated Java code

- **What:** Lombok writes getters and simple constructors when the code is built.
- **Why:** Less repeated code to write, read and change. Most Java developers know it.
- **How:** We use only the safe parts, listed in [CODE_RULES.md](../CODE_RULES.md). Lombok depends on how the Java compiler works inside, so check that it supports a new Java version before we upgrade.
- **Other options:** Write this code by hand, or let the editor create it (more code to keep correct).

## 20. Sessions in PostgreSQL

- **What:** We save sessions in our own database, with Spring Session. The browser holds only a random session ID in a secure cookie. By default a user must log in again after closing the browser, or after 1 day without use. At login, a user can choose to stay logged in for 30 days.
- **Why:** We can end a session at once, for example when a phone is lost. Users stay logged in when we update the app, and more than one copy of the backend can run.
- **How:** Spring Session stores them in the `spring_session` tables and deletes them when they expire. A session holds only simple texts, so an update of Spring cannot make it unreadable: the account ID and the names of the browser and the system (see No. 39).
- **Other options:** JWT, a signed token that holds the login itself (it keeps working until it expires, so we could not end it at once without extra code). Server memory (every update logs everyone out). Redis (faster, but one more service to run).

## 22. Emails through the Gmail API

- **What:** The real site sends emails from a Gmail account, through the Gmail API. On a developer's computer, a test inbox (Mailpit) catches them.
- **Why:** It works without our own domain and is free. The API uses HTTPS, and hosts such as Render and Railway block SMTP on their cheaper plans.
- **How:** The rest of the code uses only `EmailSender`. All Gmail code is in one folder, so we can change to another service later by adding one class.
- **Limits:** Gmail limits how many emails an account can send in a day. The sender is a Gmail address, which looks less professional. Some of our emails can land in the spam folder: a new sender has no good name yet, and nobody can prove that the address belongs to our website. Every email says who sends it and why, and our pages tell people where to look. Only our own domain, with SPF, DKIM and DMARC, solves it. After a broken connection, a user can rarely get the same email twice.
- **Other options:** Resend or a similar service (better for a big product, but needs our own domain).

## 24. Rate limits in PostgreSQL

- **What:** We count how often someone does something, such as signing up, and stop them for a short time when it is too much. The library Bucket4j does the counting, and the numbers are in our own database.
- **Why:** All copies of the backend share the same numbers, and we do not need one more service.
- **How:** The first limits for each network (IP) address are 30 sign-ups, 30 new links and 60 confirmations per hour. Each account gets at most 10 confirmation emails and 3 "You already have an account" emails per day. We save only a hash of the address, and delete it when the row is no longer needed.
- **Limits:** Every counted request writes to the database. An attack from thousands of addresses needs other protection, such as a bot check.
- **Other options:** Redis (faster, but one more service to run). Counting in memory (each copy of the backend would have its own numbers).

## 25. Shared parts and two themes

- **What:** The app has a light and a dark theme. The user changes it with one button. Buttons, inputs, dialogs and messages are our own files, based on shadcn/ui and Base UI, with Lucide icons. Vitest tests them.
- **Why:** Base UI does the difficult work for keyboards and screen readers. The files are ours, so we can give them our own look. The same parts on every page keep the app easy to learn.
- **How:** All colors are in `branding/tokens.css`. A small script in the page sets the saved theme before the first paint, so the wrong theme never flashes. The choice is saved in the browser, and after a login also in the account (see No. 38). Until the user chooses, the page follows the theme of the device.
- **Changed on 2026-12-24:** There was a third choice, "System". One button for two themes is easier to understand, and the first visit still starts with the theme of the device.
- **Other options:** The `next-themes` library (does more than we need).

## 26. The browser reaches the backend through the frontend

- **What:** The browser sends every request to the frontend. Next.js passes requests that start with `/api/` on to the backend. Pages load and change data with one API client and TanStack Query.
- **Why:** Our login cookie and the CSRF token work only when the pages and the API have the same address. This also works with every host and without our own domain.
- **How:** The rule is in `next.config.ts`. `BACKEND_ADDRESS` says where the backend is, and it is saved when the frontend is built. `src/lib/api-client.ts` sends the requests. A failed read is tried again two times, a change never.
- **User address:** The backend sees only the address of the frontend, so all users would share one rate limit. On the real site, `FORWARD_HEADERS_STRATEGY=native` makes the backend read the real address from the `X-Forwarded-For` header. This is safe only when the host adds the address itself and nobody can reach the backend directly. We must test it on the chosen host before launch. On Render, everybody can reach the backend, so it needs one more step (No. 91).
- **Limits:** Next.js cuts requests at 10 MB. JSON has a limit of 1 MB, but file uploads need another way or a higher limit.
- **Other options:** The browser calls the backend directly (our cookies would need weaker rules). A separate proxy server such as Caddy (one more thing to run, but we can add it later without changing the pages).

## 27. A strict rule for scripts on every page

- **What:** Every page has a Content Security Policy. It tells the browser to run only our own scripts and to load nothing from other websites.
- **Why:** Notes and shared text come from users. If someone hides a script in them, the browser refuses to run it.
- **How:** `src/proxy.ts` makes a new random code (a nonce) for every visit, and only scripts with this code run. Inline styles are allowed, because dialogs need them.
- **The cost:** The server makes every page when someone opens it, so we cannot store finished pages.
- **Other options:** Allow all inline scripts (pages can be stored, but a hidden script would run too). Fixed codes made during the build (still an experiment in Next.js).

## 31. Names of API addresses

- **What:** Login and sign-up addresses are actions under `/api/v1/auth`, such as `/auth/login`. All other addresses name a thing, such as `/notes`.
- **Why:** Everyone understands `/auth/login` at once, and many login services use names like this. A login is something the user does. A note is something the user has.
- **How:** The list is in [API.md](../API.md) and the rules are in [CODE_RULES.md](../CODE_RULES.md#api). Logout uses `POST` and needs the CSRF token, so another website cannot log a user out. `/sessions` stays free for the list of devices.
- **Other options:** Name everything as a thing, such as `POST /sessions` for login (we had this first; it follows the rules of REST more closely, but it is harder to guess). Put logins under `/accounts` (mixes the actions with the data of the account).

## 32. Folders inside a module

- **What:** A small module has folders for `web`, `service` and `persistence`. A module with several features has one folder for each feature. `account` is the first one.
- **Why:** In `account`, one folder had 24 classes for five features. Now all code for one feature is together, and most classes can stay private to their folder.
- **How:** `account` stays one module, and other modules still use only `AccountService`. The features share one `persistence` folder. Each feature writes its own emails and gives them to the `email` module, which knows nothing about accounts. A test stops circles between the folders.
- **Other options:** A module for each feature (they all change the same account, so the borders would not be real). Keep one big `service` folder (harder to read with each new feature). An extra `auth` folder around the login features (one more level that explains nothing).

## 33. One contract for the API

- **What:** The file `backend/openapi.json` describes every address, field and error of our API. It is made from the backend code, and the frontend types are made from it.
- **Why:** When someone renames a field in the backend, the checks fail at once. Without this, we would first see it on a broken page.
- **How:** A backend test uses springdoc to make the file, and fails when the file is old. `openapi-typescript` makes the frontend types. Both files are in Git, so every change of the API is easy to see. The error codes come from our own exception classes, so nobody has to type them twice.
- **Limits:** The file cannot say everything. For example, a password may have 72 bytes, but the file can only count characters. The backend always does the real check.
- **Other options:** Write the types by hand (they get old without anyone noticing). Let the running app show the file or a page to try the API (one more public address, and nobody else uses our API yet). Write the file first and the code after it (more work for a small team).

## 34. Libraries for forms and animation

- **What:** Forms use React Hook Form with Zod. Animations use CSS first. We use the Motion library only when things enter, leave or change places in a list.
- **Why:** React Hook Form keeps the values and errors of a form, and typing stays fast. Zod describes the rules in one place and gives us the types. CSS cannot move the rows of a list to a new place by itself.
- **How:** Each feature has its rules in `schemas.ts`, and they are the same as in the backend. The backend always checks again. `showServerError` in `lib/form-errors.ts` puts an error of the backend next to the right input. React changes from one page to the next with its own `ViewTransition`.
- **Limits:** Motion makes a page larger, so it is only on the home page today. Nothing moves for users who want less motion.
- **Other options:** Forms without a library (the same code again in every form). Animate everything with Motion (a larger page for effects that CSS can do too).

## 35. The server checks the login before a private page

- **What:** Before the frontend server sends a private page, it asks the backend who is logged in. This is the only private data that pages on the server load. The browser loads everything else, as before.
- **Why:** A visitor never sees a part of a private page, and a user who refreshes never sees the login page for a moment.
- **How:** The server sends the login cookie to `GET /api/v1/accounts/me`, which gives only the ID, the name, the email and the username. The details are in [ARCHITECTURE.md](../ARCHITECTURE.md#pages-that-need-a-login).
- **When the login ends on an open page:** We show a message and leave the page open, because the user may have a text there that is not saved yet.
- **When the backend does not answer:** We say that VeryPlace is not available. We do not ask for the password, because the user may still be logged in. The server waits 5 seconds at most.
- **Limits:** Entering the private part, and every refresh there, needs one more request to the backend.
- **Other options:** Check the login only in the browser (every page starts with a loading screen, or shows the wrong page for a moment). Look only at the cookie (fast, but a cookie can be old). Load all private data on the server (two ways to load data in place of one).

## 36. The menu of the app

- **What:** A desktop has the menu on the left, with icons and words. A tablet has a narrow menu with an icon above each word. A phone has a bar at the bottom. "Menu" opens a sheet with all pages, and the photo at the top opens the account.
- **Why:** Icons help to find a page quickly when the menu gets longer. The tinted menu looks like VeryPlace on every screen. On a phone, the thumb reaches the bottom of the screen easily.
- **How:** One list of pages feeds all menus. CSS picks the right one for the screen, so nothing jumps when the page opens. The details are in [ARCHITECTURE.md](../ARCHITECTURE.md#the-layout-of-the-app).
- **Limits:** The bar on a phone has space for 4 pages. The others are one tap away, in "Menu".
- **Changed on 2026-12-25:** On a desktop, the menu had large words without icons. This looked good with one page, but not with ten. See No. 44.
- **Changed on 2027-01-02:** On a phone, "Menu" filled the screen with large words, and the profile, the settings and the logout were below them. Now the pages and the account each have their own sheet, as people know it from other apps.
- **Other options:** Large words only (no space for more pages). A menu behind a button on every screen (one more click each time). A menu at the top (no space for many pages).

## 42. Long lists use a cursor

- **What:** A list that can grow is sent in pages of 20. Each page says where the next one starts, with the ID of its last entry (the cursor). The page in the settings with the security activity is the first one, and later lists work the same way.
- **Why:** With page numbers, a new entry moves all others by one place, and the user sees one entry twice or misses one. A cursor stays correct, and it is fast on page 100 too.
- **How:** Our IDs are UUIDv7, so they are in the order of time, and an index on the owner and the ID is enough. The query still filters by the owner, so the ID of a stranger shows nothing.
- **A button, not endless scrolling:** The user clicks "Show older". The end of the page stays in reach, and it works well with a keyboard and a screen reader.
- **Limits:** The user cannot jump to page 7. A list that the user can sort needs a cursor with the sorted field in it. We decide that with the first such list.
- **Other options:** Page numbers (see above). The whole list at once (it gets slower with every entry).

## 44. New brand: a fan of four leaves

- **What:** The logo is a fan of four leaves that one point holds together. Each leaf is a sheet of paper for a kind of thing, such as notes, tasks, links and files. The one at the front has a folded corner and two lines of text, so people see that it is a sheet. The open fan is also a V. The colors are cool blues: deep navy for the app icon, ultramarine for actions, and a light ice blue as the marker. Headings use Familjen Grotesk, and all other text uses Atkinson Hyperlegible Next.
- **Why:** The old look had three strong colors and many colored tiles. It was loud for an app that people use every day, and every new feature needed a new color. The fan shows what the product does, many things in one place, and it also works inside the app: it opens while the user fills in a form, and a leaf comes up when something is saved.
- **How:** The rules are in [branding/README.md](../../branding/README.md), also those for new features. An area with `data-field="brand"` changes the colors of everything inside it. The large fan is `components/fan.tsx`, and the small leaves are in `components/leaf.tsx`.
- **Themes:** The top of the home page is light blue in the light theme and almost black in the dark one. So both themes have their own character and are still one brand.
- **Changed on 2026-12-28:** The dark theme was a deep navy with bright blue areas. It looked blue and not dark. Now it is almost black with a small cool tint, and blue is only for actions, links and the leaves.
- **Changed on 2026-12-30:** The large areas in the light theme were deep navy, so that theme had two strong colors and the dark one had none. Now they are the light blue from the top of the home page (Sky). Both themes follow the same rule: one color for the page, one tint of it for large areas, and blue for actions. Only the app icon and the QR codes are still navy.
- **Fonts:** Atkinson Hyperlegible Next makes letters and numbers easy to tell apart. This matters for links, usernames and one-time secrets.
- **Animation:** We looked at many effects of [React Bits](https://reactbits.dev). Two ideas fit, "TiltedCard" and "DecryptedText". We wrote small versions of them, because we need only a small part of the original files.
- **Limits:** Blue is a common color for software. The four leaves together make the look our own, so use the fan and the leaves, and not only blue.
- **Other options:** A line that dips in one spot, with green and yellow (people did not understand the symbol, and the green did not fit). A box, a cube or two crossing lines (they look like the logos of many other products). One color for each kind of thing (not enough colors that look different, and hard for people who are color-blind).
- **Date:** 2026-12-25

## 56. Our own small chart

- **What:** We draw the chart for opens ourselves, with normal HTML and CSS. We do not use a chart library.
- **Why:** We need one kind of chart: bars for one number. A library would make the page slower to load, and we would still have to add our colors, the keyboard and the screen reader.
- **Days and weeks:** 7, 30 and 90 days have one bar for each day. "1 year" has one bar for each week, because 365 thin bars are hard to read and to tap. It has 364 days, so all 52 weeks are complete and can be compared.
- **For everyone:** The arrow keys go through the bars. A table has the same numbers for people who do not use the chart.
- **Limits:** It can show only one row of numbers. If we need lines, more colors or zoom later, we should look at a library again.
- **Other options:** Recharts or a similar library (many kinds of charts that we do not need today).

## 67. Background jobs without an extra library

- **What:** The time of a reminder, or of a deletion, is only in the row of the task or the file itself. A small job looks again and again for what is due. We do not use JobRunr or another library for jobs.
- **Why:** A library for jobs keeps its own list of what to do and when. This is a second copy of our data. We would have to change it each time a user moves, finishes, deletes or restores something, and one forgotten place would send a wrong reminder.
- **How:** Spring starts the jobs. `DueWork` does the rest: one error does not stop the others, the waits between the tries get longer, and two copies of the backend never do the same thing. See [Background jobs](../ARCHITECTURE.md#background-jobs).
- **The admin sees every job:** Each job has a name, and we save when it ran the last time and if it worked. The admin area warns when a job failed or did not run for 3 hours. The admin can start each one earlier. This is always safe, because the job only does sooner what it does anyway.
- **Failed emails:** A job sends them again for one day, with longer and longer waits. The first new try comes after 2 to 7 minutes. After that, nobody waits for the email anymore. In a very rare case, somebody gets the same email twice. This is better than no email. The admin sees only the kind of a failed email and the time, never the address or the text. We remember a given-up email for 30 days, also only with its kind.
- **The price:** Something that is due can start one minute later. We have a few lines of our own code to remember the runs.
- **Other options:** JobRunr (the second copy above, and one more thing to update). A cron job of the host (each host works in another way, and it does not know our data). A queue such as RabbitMQ (one more server to run).

## 91. The first real site runs on free plans

- **What:** The real site uses only free plans for now, and no own domain:

| Part | Service | Address or limit |
|---|---|---|
| Website | Vercel, plan "Hobby" | `veryplace.vercel.app` |
| Backend | Render, free web service | `veryplace.onrender.com`. 512 MB of memory and 0.1 CPU |
| Database | Aiven for PostgreSQL, free plan | 1 GB of space and 20 connections |
| Files | ImageKit, free plan, with an own account for the real site | 3 GB of space and 20 GB of traffic in one month |

- **If a name is taken:** `getveryplace.vercel.app` for the website and `veryplace-api.onrender.com` for the backend. Users see only the address of the website.
- **Why:** It costs nothing. We can start with real users and choose a larger plan for one part when we need it. The code stays the same.
- **We tested it on 2026-12-28:** We gave the backend 512 MB and 0.1 CPU on our own computer, with a database next to it. The version of that day was not ready after 7 minutes. Spring Modulith reads all our classes at each start, and this filled the memory. Without this part and with two Java settings, the backend was ready after less than 3 minutes and needed about 300 MB. A login took 1.5 to 2 seconds, and most lists 0.1 to 0.3 seconds. With 20 people at the same moment, the slowest answer took 5 seconds. On Render, the numbers will be a little different.
- **What we changed for it:**
    - **A lighter start:** Only the tests check the borders of the modules, not the running app. The Docker image has the libraries as normal files.
    - **Only our website can use the backend:** Everybody can reach the address at Render. So the website sends a secret with each request, and the backend refuses all others. The website also sends the address of the user, and the backend believes it only together with the secret. Without this, all users could share one rate limit (No. 26). A rule in `vercel.json` adds the secret to the requests of the browser. Our own `proxy.ts` cannot do it, because Vercel allows only 4 MB for a request that goes through it.
    - **Few connections to the database:** The app uses at most 4, and the rate limits 2 of their own. An old and a new version run at the same time during an update, so this is at most 12 of 20. The limits need their own, because some services count a try while they already hold a connection. With one place for all, a few people at the same moment would wait for each other.
    - **A safe connection:** The backend can check with a certificate that it talks to our database.
    - **Less traffic for files:** Render allows only 5 GB in one month and stops the server when it is used up. Uploads and downloads both count. So the limit for the whole app is now 4,000 MB in 30 days (No. 64).
- **What we do when we put it online (Planned):**
    - **The server stays awake:** Render stops a free server after 15 minutes without visitors, and then no reminder is sent (No. 83). A free service opens our website every 5 minutes (No. 95). One server can run the whole month with the 750 free hours, but not two.
    - **Uploads:** Vercel waits at most 2 minutes for an answer. We must test a file with 20 MB on the real site.
    - **Database:** It must be PostgreSQL 18, because we use its `uuidv7()`.
    - **The same region:** Singapore for the backend and the website. The database is as close as the free plan allows. Render cannot change the region later.
    - **Health check:** Render only checks that the port answers. A check that needs a quick answer could restart a server that is only busy.
- **The price:** Render says that its free plan is not for real sites, and it can restart the server at any time. Then the site is away for some minutes. Aiven can move a free database, and gives no support for it. ClamAV does not fit, so files are not checked for viruses (No. 63).
- **When we must pay:** Vercel allows the free plan only without earning money. The first step for more users is Render, because its next plan never sleeps (7 dollars in one month on 2026-12-28).
- **A domain later:** Old links and QR codes keep working while the project at Vercel exists.
- **Other options:** Everything on Render (its free database ends after 30 days, and the website would share the 750 hours). An own server (cheap, but we would do all updates and backups ourselves).
- **Date:** 2026-12-28

## 94. Journeys in a real browser with Playwright

- **What:** A few tests walk through the whole running app in Chrome, like a user: sign up, forget the password, delete the account and come back, write a note, share a link, a text and a secret. GitHub runs them after it started the app in Docker.
- **Why:** Our other tests look at one part. They cannot see a problem between the browser, the website, the backend, the database and the emails.
- **Only the important journeys:** They are slow, and they break easily when a text changes. The rules of each feature stay in the backend and frontend tests.
- **How:** Each journey makes its own users and reads its emails in the test inbox. So all journeys can run at the same time, on every running app.
- **Other options:** Cypress (it cannot work well with two users in one test). Only trying by hand (we would forget it).
- **Date:** 2026-12-28

## 95. Who tells us when something is wrong

- **What:** UptimeRobot (free) opens `/api/v1/status` through the website every 5 minutes. It writes an email when the answer is not `OK`.
- **Why:** One address checks the website, the backend, the database and the work in the background. It also keeps the free server awake (No. 91).
- **No Sentry and no log service for now:** Both would get data about our users, and we would have to name them in the privacy policy. Render keeps the logs for 7 days, and the admin area shows failed jobs and emails. When we cannot find a problem with this, we look again.
- **What it cannot see:** An error that only one browser shows. The user can tell us with "Send feedback".
- **Other options:** An email from our own app (it does not come when the app or the emails are the problem). GitHub Actions as a clock (it often starts late).
- **Date:** 2026-12-28

## 96. Our own backup every night

- **What:** A job in a second, private GitHub repo copies the database every night, locks the copy, and deletes it after 30 days. A script puts a copy into a new, empty database. How to use both is in [OPERATIONS.md](../OPERATIONS.md#backups).
- **Why:** The database is on a free plan without support. When the account or the service has a problem, we need a copy at another place.
- **Locked:** The job has only the key that locks. The key that opens a copy is not at GitHub, so a stolen GitHub account does not give away the data of our users.
- **30 days:** After that, deleted things are gone from the copies too (No. 17 and No. 59).
- **No secrets in a copy:** A secret opens one time. If it came back from a copy, somebody could open it again.
- **What is missing:** The files of the users have no second copy. They would need 3 GB at another service, and the download would use up the traffic of a whole month. We look again when we pay for the storage.
- **At most one day is lost.** For less, we would need a paid database.
- **Other options:** Only the backups of the database host (they are gone together with the account). A backup on the computer of the team (somebody has to think of it).
- **Changed on 2026-12-31:** `make backup` also saves a copy on the computer of the team, for the moment before an update. It is not locked, so it stays on this computer and for at most 30 days. The nightly copy is still the main one.
- **Date:** 2026-12-28

## 97. Fast pages that work for everybody

- **What:** A test in the browser opens the public pages and the main private pages, in light and dark. It fails when a page loads too much code, or when axe finds a problem for people who use a keyboard or a screen reader.
- **The limits:** 470 kB of code for a public page and 640 kB for a private page. Today they need 203 to 430 kB and 566 to 582 kB.
- **Why:** Pages get slow in small steps that nobody sees. We measured with a slow phone and a slow connection: the main pages show their content after about 1 second. This should stay so.
- **What axe cannot see:** If a text is easy to understand, or if the order of the parts makes sense. We still try new pages with the keyboard.
- **No cache service:** We found no slow question to the database that a cache would solve. Redis would be one more service to run, to pay for and to keep safe. We look again when the numbers show a problem.
- **Other options:** Lighthouse in GitHub Actions (its points change from run to run, so the check would fail without a reason).
- **Date:** 2026-12-28

## 98. Two addresses that show where a problem is

- **What:** `/api/v1/health` shows how our server is doing. `/api/v1/health/services` really asks the database and the file storage, and shows which one is down.
- **Why:** `/api/v1/status` (No. 95) says only that there is a problem. With these two, the team finds the place in seconds.
- **Open for everybody:** The login needs the database. With a login, the address would not work when we need it most. So the answers never have a secret, an address or an error text.
- **Not too many questions:** The answer of the services is kept for 30 seconds. So nobody can use the address to make the database or ImageKit slow.
- **Other options:** Only in the admin area (away together with the database). The health page of Spring with all details (it shows more than strangers should see).
- **Date:** 2026-12-28

## 102. What we do not build now

- **What:** No calendar, no connected apps, no notifications from other apps, no password vault, no assistant, no extension and no apps for phones or computers for now. The list with the reasons is in [PRD.md](../PRD.md#not-now).
- **Why:** Each one is a large product of its own, and none of them makes collections or sharing better. With a small team, we do one thing well.
- **How:** A new feature must make it better to put things together, to find them or to share them. If it does not, it waits.
- **When we look again:** When many people use VeryPlace and ask for it.
- **Date:** 2026-12-29

## 139. A calm design for the pages to work in

- **What:** On all pages after the login, buttons and inputs are 36 px high for a mouse, titles are 30 px instead of 48 px, and filters have no boxes. Lists use more of a wide screen, and on a very wide one the page is in the middle. The home page and the login keep their large words. Colors, fonts and leaves stay.
- **Why:** Filters, a search and buttons had the same dark line and the same height. So everything asked for attention, and the page looked like a toy. In a tool for every day, the content is the important part.
- **How:** The sizes are tokens in `globals.css`. The small ones count everywhere, and `data-roomy` on a page gives the large ones back. So a new page is calm by itself.
- **Fingers:** An input keeps 44 px and 16 px letters on a phone. With smaller letters, an iPhone zooms into the page.
- **Other options:** Make every space on every page smaller (we tried it: the home page lost its character). A switch for "compact" in the settings (two designs to test).
- **Date:** 2027-01-01

## 144. The website is the app

- **What:** People install the website itself. There is no app in a store and no file to download. The page `/download` has a button, or the steps where a browser allows no button.
- **Why:** One program for all devices, and every start opens the newest version. A store needs its own app, a review, and for Apple a paid account.
- **How:** The browser sends its offer to install only one time, so a small script in the `<head>` keeps it. The app starts at `/open`, which looks like the start screen of the phone and moves until the first page is ready.
- **Limits:** It needs the internet. On an iPhone, people install it by hand.
- **Date:** 2027-01-02
