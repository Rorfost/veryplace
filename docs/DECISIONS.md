# Decisions

This file lists our important choices, in short form.

- **What:** the choice we made
- **Why:** the reason
- **How:** how we use it in the project

**Accepted** means we follow it now. **Proposed** means it is a suggestion and still needs a final yes.

## Summary

| No. | Decision | Status |
|---|---|---|
| 1 | One repo, organized by feature | Accepted |
| 2 | Java and Spring Boot for the backend | Accepted |
| 3 | Next.js for the frontend | Accepted |
| 4 | One backend app with modules | Accepted |
| 5 | PostgreSQL as the main database | Accepted |
| 6 | ImageKit first, Cloudflare R2 later | Accepted |
| 7 | Login with secure cookies | Accepted |
| 8 | Feedback and reports inside our own app | Accepted |
| 9 | AGPL-3.0 license | Accepted |
| 10 | Our own brand identity | Replaced by No. 44 |
| 11 | Docker for local setup | Accepted |
| 12 | GitHub Actions for automatic checks | Accepted |
| 13 | pnpm with a fixed version | Accepted |
| 14 | 4 spaces everywhere | Accepted |
| 15 | Rules for future growth | Accepted |
| 16 | Features of the first release | Accepted |
| 17 | Trash, and how long we keep deleted data | Accepted |
| 18 | UUID version 7 for IDs | Accepted |
| 19 | Lombok for repeated Java code | Accepted |
| 20 | Sessions in PostgreSQL | Accepted |
| 21 | Sign-up and password rules | Accepted |
| 22 | Emails through the Gmail API | Accepted |
| 23 | Confirm the email with a link and the password | Accepted |
| 24 | Rate limits in PostgreSQL | Accepted |
| 25 | Shared parts and two themes | Accepted |
| 26 | The browser reaches the backend through the frontend | Accepted |
| 27 | A strict rule for scripts on every page | Accepted |
| 28 | Login rules | Accepted |
| 29 | Forgotten passwords | Accepted |
| 30 | Login with Google | Accepted |
| 31 | Names of API addresses | Accepted |
| 32 | Folders inside a module | Accepted |
| 33 | One contract for the API | Accepted |
| 34 | Libraries for forms and animation | Accepted |
| 35 | The server checks the login before a private page | Accepted |
| 36 | The menu of the app | Accepted |
| 37 | Usernames | Accepted |
| 38 | Settings belong to the account | Accepted |
| 39 | Change the password and see the devices | Accepted |
| 40 | Change the email address | Accepted |
| 41 | A security history for each account | Accepted |
| 42 | Long lists use a cursor | Accepted |
| 43 | Delete and restore an account | Accepted |
| 44 | New brand: a fan of four leaves | Accepted |
| 45 | One set of rules for everything that is shared | Accepted |
| 46 | Short random codes for links | Accepted |
| 47 | Which addresses a short link accepts | Accepted |
| 48 | Own names for links | Accepted |
| 49 | Stop spam and harmful links | Accepted |
| 50 | How a shared link opens | Accepted |
| 51 | What owners can change later | Accepted |
| 52 | Count opens, and nothing about the visitors | Accepted |
| 53 | Shared texts are only text | Accepted |
| 54 | Secrets open one time, and we cannot read them | Accepted |
| 55 | QR codes in our own look | Accepted |
| 56 | Our own small chart | Accepted |
| 57 | Check links with Google Web Risk | Accepted. Off until we have a key |
| 58 | Share without an account | Accepted |
| 59 | How the trash works | Accepted |
| 60 | One module for all stored files | Accepted |
| 61 | What people can upload | Accepted |
| 62 | How people share a file | Accepted |
| 63 | Harmful files | Accepted |
| 64 | Space and traffic for files | Accepted |
| 65 | How uploads work in the browser | Accepted |
| 66 | Sharing on the page of a file | Accepted |
| 67 | Background jobs without an extra library | Accepted |
| 68 | What we delete by ourselves, and when | Accepted |
| 69 | Profile photos | Accepted |
| 70 | Who the admin is, and how the admin area opens | Accepted |
| 71 | The admin panel is a part of our website | Accepted |
| 72 | What users can send us, and how long we keep it | Accepted |
| 73 | How people report something that others share | Accepted |
| 74 | How the admin decides about reports | Accepted |
| 75 | What the admin can see about one user | Accepted |
| 76 | What the admin can do with an account | Accepted |
| 77 | The text editor for notes, and a safe format | Accepted |
| 78 | Notes save by themselves, and never overwrite another text | Accepted |
| 79 | Folders and tags for notes | Folders replaced by No. 99 |
| 80 | How the search in notes works | Accepted |
| 81 | One list of tasks with views | Accepted |
| 82 | Due dates, reminders and time zones | Accepted |
| 83 | Reminders come by email | Accepted |
| 84 | The title of a bookmark comes from the website | Accepted |
| 85 | Folders and tags for bookmarks | Folders replaced by No. 99 |
| 86 | What the trash shows, and "Delete forever" | Accepted |
| 87 | One search for everything | Accepted |
| 88 | Download all my data as one ZIP file | Accepted |
| 89 | Remove an account for good | Accepted |
| 90 | The pages to leave | Accepted |
| 91 | The first real site runs on free plans | Accepted |
| 92 | How we see if VeryPlace works for people | Accepted |
| 93 | The privacy policy and the terms | Accepted |
| 94 | Journeys in a real browser with Playwright | Accepted |
| 95 | Who tells us when something is wrong | Accepted |
| 96 | Our own backup every night | Accepted |
| 97 | Fast pages that work for everybody | Accepted |
| 98 | Two addresses that show where a problem is | Accepted |
| 99 | Collections connect everything | Accepted |
| 100 | Who can open a thing, and what they can do | Accepted |
| 101 | Everything in a collection belongs to its owner | Accepted |
| 102 | What we do not build now | Accepted |
| 103 | Voting and sharing the work in a collection | Accepted |
| 104 | The owner is the admin of a collection | Accepted |
| 105 | Sharing notes and bookmarks | Accepted |
| 106 | One visit to a shared collection | Accepted |
| 107 | What visitors of a collection see | Accepted |
| 108 | Steps, and the words of the website | Accepted |
| 109 | One place decides what a person can do | Accepted |
| 110 | Old versions of a note | Accepted |
| 111 | Invitations by username and email | Accepted |
| 112 | A link that lets people edit | Accepted |
| 113 | "Shared by me" shows everything that is open | Accepted |
| 114 | Several people in one collection | Accepted |
| 115 | A short history of a collection | Accepted |
| 116 | One page for the owner of a collection | Accepted |
| 117 | Reports about things that only some people can open | Accepted |
| 118 | Save a copy: what comes along, and one content for all copies of a file | Accepted |
| 119 | A few examples to start with | Accepted |
| 120 | The public profile: the address, and who sees it | Accepted |
| 121 | Only open links come on a public profile | Accepted |
| 122 | How we stop a bad profile or a bad photo | Accepted |
| 123 | Collect from others: things wait for a yes of the owner | Accepted |
| 124 | Several links to the same thing | Accepted |
| 125 | Votes live in a collection | Accepted |
| 126 | Taking things, and what the owner of a wish list never learns | Accepted |
| 127 | A tap before the login is not lost | Accepted |
| 128 | Emails about groups, and one switch for each kind | Accepted |
| 129 | A link that opens on a day, and surprises | Accepted |
| 130 | Pictures in notes belong to the note | Accepted |
| 131 | Save from any website and any app without an extension | Accepted |
| 132 | The browser reads the files of an import | Accepted |
| 133 | Covers, a gallery, and one small copy of each picture | Accepted |
| 134 | Follow a collection with one email a day | Accepted |
| 135 | The browser prints a collection | Accepted |

Decisions 1 to 24 were made on 2026-12-23. Decisions 25 to 38 were made on 2026-12-24. Decisions 39 to 52 were made on 2026-12-25. Decisions 53 to 72 were made on 2026-12-26. Decisions 73 to 80 were made on 2026-12-27. Decisions 81 to 98 were made on 2026-12-28.

## Accepted

### 1. One repo, organized by feature

- **What:** The frontend, backend and documents are in one repo. Code is grouped by feature.
- **Why:** One change often needs both the frontend and the backend. Code for one feature is easy to find.
- **How:** `backend/` has one module for each feature. `frontend/` has one folder for each feature.

### 2. Java and Spring Boot for the backend

- **What:** The backend uses Java 25 and Spring Boot 4.
- **Why:** It is the maintainer's strongest language. It is stable, and it works well for big apps.
- **How:** Created with Spring Initializr and built with Maven.
- **Other options:** Node.js (one language for everything) and Python (better for data work).

### 3. Next.js for the frontend

- **What:** The frontend uses Next.js, React, TypeScript and Tailwind CSS.
- **Why:** Pages load fast, and public pages work well with search engines and link previews.
- **How:** The frontend shows the screens only. All business rules stay in the backend.

### 4. One backend app with modules

- **What:** We build one backend app with clear modules, not many small services.
- **Why:** It is much simpler to build, test and run. We can still split it later.
- **How:** Spring Modulith checks that modules do not use each other's private code.

### 5. PostgreSQL as the main database

- **What:** PostgreSQL stores our data. The background jobs use it too (No. 67), and we plan to use it for search.
- **Why:** One strong database means fewer services to run.
- **How:** Flyway files make every database change. We add other tools, such as Redis, only when we need them.

### 6. ImageKit first, Cloudflare R2 later

- **What:** We store files in ImageKit now and plan to move to Cloudflare R2.
- **Why:** ImageKit has a free plan that is easy to start with. R2 is better for file sharing later, because it does not charge for downloads.
- **How:** All file code uses one storage interface. The limit is 20 MB for each file.
- **Check first:** Test that private ZIP and PDF files work on the ImageKit free plan.
- **Checked on 2026-12-26:** They work. PDF, ZIP, Word, pictures, programs and unknown types come back without a change, also with 20 MB. Nobody can open a file without a signature, and a link ends after its time.
- **Pictures:** ImageKit makes them smaller and changes their type, unless the link has `tr=orig-true`. The signature covers this, so nobody can remove it.
- **HTML:** ImageKit saves an HTML file but refuses to open it, also when it has another name. It looks into the file. It does not save an empty file.
- **Names:** When a visitor opens an ImageKit link, some files get a second ending, such as `setup.exe.dll` or `README.md.markdown`.
- **Deleting:** A link from before can still open the file until its time is over.

### 7. Login with secure cookies

- **What:** Users log in with email and password, or with Google. The session is kept in a secure cookie.
- **Why:** JavaScript in the page cannot read the cookie, and we can end a session at any time.
- **How:** Spring Security handles login.

### 8. Feedback and reports inside our own app

- **What:** Users can send bugs, feedback and ideas. Anyone can report a bad link, even without an account.
- **Why:** Everything is in one place. We can turn off a bad link directly from its report.
- **How:** Reports are saved in our database. An admin page shows them as New, In progress or Resolved. New reports also send us an email (No. 74).
- **Other options:** Email only (hard to track) and an outside tool (user data leaves our app).

### 9. AGPL-3.0 license

- **What:** The code is open source under AGPL-3.0.
- **Why:** People can use and improve the code. If someone runs a changed version as a website, they must share their changes with its users.
- **How:** The full text is in the `LICENSE` file.
- **Other options:** MIT and Apache 2.0. Both let others make a closed copy.

### 10. Our own brand identity

- **What:** The logo is a V that holds a ball in its place. The tagline is "The very place for everything."
- **Why:** It shows the idea of the product: everything has its own place.
- **How:** Use the files and rules in `branding/` for every screen.
- **Replaced by No. 44** on 2026-12-25. The tagline and the idea are still the same.

### 11. Docker for local setup

- **What:** Docker Compose runs PostgreSQL, and can run the whole app.
- **Why:** Everyone gets the same setup with one command.
- **How:** Each app has its own `Dockerfile`. `docker-compose.yml` is in the repo root.

### 12. GitHub Actions for automatic checks

- **What:** GitHub builds and tests the code after each push, on every branch. A pull request starts no checks of its own. It shows the checks of the last push.
- **Why:** We find problems early.
- **How:** The backend and frontend have separate checks. Each one runs only when its files change.
- **Limits:** A pull request from a copy of the repo (a fork) shows no checks here. Run them on your own computer before you merge it.
- **Other options:** Checks on pull requests too (each push to an open pull request ran everything two times).

### 13. pnpm with a fixed version

- **What:** The frontend uses pnpm, and `frontend/package.json` sets the exact version. The `package.json` in the repo root has the same line, only because Vercel looks for it there. After an update of pnpm, change both.
- **Why:** Everyone installs the same packages. pnpm also blocks packages less than one day old, which helps against hacked releases.
- **How:** Run `corepack enable pnpm` once. Keep the protection on.

### 14. 4 spaces everywhere

- **What:** All files use 4 spaces, and the opening `{` stays on the same line.
- **Why:** The code looks the same everywhere and is easy to read.
- **How:** `.editorconfig` sets this in the editor. Spotless formats Java and Prettier formats the frontend. GitHub checks both.

### 15. Rules for future growth

- **What:** Four rules: use `/api/v1` in every API address, keep no user data on the server itself, let each module own its tables, and allow background jobs to run on their own server.
- **Why:** They cost little now, but are hard to add later.
- **How:** They are written in [ARCHITECTURE.md](ARCHITECTURE.md) and [CODE_RULES.md](CODE_RULES.md), and all new code follows them.

### 16. Features of the first release

- **What:** Accounts, sharing, notes, tasks, bookmarks, a dashboard, search, and feedback with an admin page.
- **Why:** Sharing brings new people in. Notes, tasks and bookmarks give them a reason to come back.
- **How:** We design and build one feature at a time. The details are in [PRD.md](PRD.md).

### 17. Trash, and how long we keep deleted data

- **What:** Users can restore deleted items for 30 days. Trash and restore is added to the first release in No. 16.
- **Why:** People delete things by mistake. After that, we should not keep data that nobody needs.
- **How:** Stored files are removed on day 30. All other data is removed from the database by day 60, counted from the day of deletion. This also applies when a user deletes their account: they can log in again within 30 days to restore it, and their email stays reserved until the account is removed. One-time secrets are removed as soon as they are seen.
- **Changed on 2026-12-25:** A login alone does not restore a deleted account anymore. The owner opens a link in an email. See No. 43.
- **Changed on 2026-12-26:** We do not wait until day 60. Everything is deleted right after day 30. Day 60 is only the last day for copies that our host makes for safety. See No. 59.

### 18. UUID version 7 for IDs

- **What:** Every row in our tables has a UUID version 7 as its ID.
- **Why:** The IDs are very hard to guess, and they do not show how many users or items we have. They follow the order of time, so the database stays fast. A mobile app can also create them without the server.
- **How:** PostgreSQL 18 and Hibernate can both create them. An ID is not a password: the backend still checks the owner on every request. The ID also shows when the row was created, so shared links use their own random codes.
- **Other options:** Numbers that count up (smaller and a little faster, but easy to guess) and UUID version 4 (fully random, but slower in big tables).

### 19. Lombok for repeated Java code

- **What:** Lombok writes getters and simple constructors when the code is built.
- **Why:** Less repeated code to write, read and change. Most Java developers know it.
- **How:** We use only the safe parts, listed in [CODE_RULES.md](CODE_RULES.md). Lombok depends on how the Java compiler works inside, so check that it supports a new Java version before we upgrade.
- **Other options:** Write this code by hand, or let the editor create it (more code to keep correct).

### 20. Sessions in PostgreSQL

- **What:** We save sessions in our own database, with Spring Session. The browser holds only a random session ID in a secure cookie. By default a user must log in again after closing the browser, or after 1 day without use. At login, a user can choose to stay logged in for 30 days.
- **Why:** We can end a session at once, for example when a phone is lost. Users stay logged in when we update the app, and more than one copy of the backend can run.
- **How:** Spring Session stores them in the `spring_session` tables and deletes them when they expire. A session holds only simple texts, so an update of Spring cannot make it unreadable: the account ID and the names of the browser and the system (see No. 39).
- **Other options:** JWT, a signed token that holds the login itself (it keeps working until it expires, so we could not end it at once without extra code). Server memory (every update logs everyone out). Redis (faster, but one more service to run).

### 21. Sign-up and password rules

- **What:** Sign-up gives the same answer for a new email and a used one. A password needs at least 6 characters, and we refuse passwords that were leaked from other websites.
- **Why:** Nobody can use sign-up to find out who has an account. Short passwords are easier for users, and the leak check stops the most common ones. We do not ask for capitals, numbers or symbols, because people then choose easy patterns such as `Password1!`.
- **How:** We save only a bcrypt hash. For the leak check we send the first 5 characters of another hash (SHA-1) to Have I Been Pwned, never the password. If that service does not answer in 2 seconds, sign-up continues without the check.
- **Other options:** Say "this email is already used" (easier for users, but anyone can test emails). A minimum of 8 characters or more (safer, but less comfortable).

### 22. Emails through the Gmail API

- **What:** The real site sends emails from a Gmail account, through the Gmail API. On a developer's computer, a test inbox (Mailpit) catches them.
- **Why:** It works without our own domain and is free. The API uses HTTPS, and hosts such as Render and Railway block SMTP on their cheaper plans.
- **How:** The rest of the code uses only `EmailSender`. All Gmail code is in one folder, so we can change to another service later by adding one class.
- **Limits:** Gmail limits how many emails an account can send in a day. The sender is a Gmail address, which looks less professional. Some of our emails can land in the spam folder: a new sender has no good name yet, and nobody can prove that the address belongs to our website. Every email says who sends it and why, and our pages tell people where to look. Only our own domain, with SPF, DKIM and DMARC, solves it. After a broken connection, a user can rarely get the same email twice.
- **Other options:** Resend or a similar service (better for a big product, but needs our own domain).

### 23. Confirm the email with a link and the password

- **What:** After sign-up we send a link. The user opens it and types the password from the sign-up. Only then is the email confirmed.
- **Why:** Anyone can sign up with another person's email. With only a link, that person could open it by mistake and confirm an account that has a stranger's password.
- **How:** A link works once, for 24 hours. The database holds only a hash of its code. A new link stops the old one, and each account gets at most one link per minute. Until the email is confirmed, a new sign-up replaces the name and the password.
- **Other options:** Only a link (one step less, but has the problem above). A 6-digit code (easy to type on a phone, but easier to guess).

### 24. Rate limits in PostgreSQL

- **What:** We count how often someone does something, such as signing up, and stop them for a short time when it is too much. The library Bucket4j does the counting, and the numbers are in our own database.
- **Why:** All copies of the backend share the same numbers, and we do not need one more service.
- **How:** The first limits for each network (IP) address are 30 sign-ups, 30 new links and 60 confirmations per hour. Each account gets at most 10 confirmation emails and 3 "You already have an account" emails per day. We save only a hash of the address, and delete it when the row is no longer needed.
- **Limits:** Every counted request writes to the database. An attack from thousands of addresses needs other protection, such as a bot check.
- **Other options:** Redis (faster, but one more service to run). Counting in memory (each copy of the backend would have its own numbers).

### 25. Shared parts and two themes

- **What:** The app has a light and a dark theme. The user changes it with one button. Buttons, inputs, dialogs and messages are our own files, based on shadcn/ui and Base UI, with Lucide icons. Vitest tests them.
- **Why:** Base UI does the difficult work for keyboards and screen readers. The files are ours, so we can give them our own look. The same parts on every page keep the app easy to learn.
- **How:** All colors are in `branding/tokens.css`. A small script in the page sets the saved theme before the first paint, so the wrong theme never flashes. The choice is saved in the browser, and after a login also in the account (see No. 38). Until the user chooses, the page follows the theme of the device.
- **Changed on 2026-12-24:** There was a third choice, "System". One button for two themes is easier to understand, and the first visit still starts with the theme of the device.
- **Other options:** The `next-themes` library (does more than we need).

### 26. The browser reaches the backend through the frontend

- **What:** The browser sends every request to the frontend. Next.js passes requests that start with `/api/` on to the backend. Pages load and change data with one API client and TanStack Query.
- **Why:** Our login cookie and the CSRF token work only when the pages and the API have the same address. This also works with every host and without our own domain.
- **How:** The rule is in `next.config.ts`. `BACKEND_ADDRESS` says where the backend is, and it is saved when the frontend is built. `src/lib/api-client.ts` sends the requests. A failed read is tried again two times, a change never.
- **User address:** The backend sees only the address of the frontend, so all users would share one rate limit. On the real site, `FORWARD_HEADERS_STRATEGY=native` makes the backend read the real address from the `X-Forwarded-For` header. This is safe only when the host adds the address itself and nobody can reach the backend directly. We must test it on the chosen host before launch. On Render, everybody can reach the backend, so it needs one more step (No. 91).
- **Limits:** Next.js cuts requests at 10 MB. JSON has a limit of 1 MB, but file uploads need another way or a higher limit.
- **Other options:** The browser calls the backend directly (our cookies would need weaker rules). A separate proxy server such as Caddy (one more thing to run, but we can add it later without changing the pages).

### 27. A strict rule for scripts on every page

- **What:** Every page has a Content Security Policy. It tells the browser to run only our own scripts and to load nothing from other websites.
- **Why:** Notes and shared text come from users. If someone hides a script in them, the browser refuses to run it.
- **How:** `src/proxy.ts` makes a new random code (a nonce) for every visit, and only scripts with this code run. Inline styles are allowed, because dialogs need them.
- **The cost:** The server makes every page when someone opens it, so we cannot store finished pages.
- **Other options:** Allow all inline scripts (pages can be stored, but a hidden script would run too). Fixed codes made during the build (still an experiment in Next.js).

### 28. Login rules

- **What:** A wrong email and a wrong password get the same answer. Deleted accounts and accounts that only use Google get it too. Only a user with the right password sees that the email is not confirmed yet. We slow down wrong tries, but we never lock an account.
- **Why:** Nobody can use login to find out who has an account. If we locked accounts, a stranger could lock out the owner by typing wrong passwords.
- **How:** The password check always runs, also when there is no account, so the answer takes about the same time. One email can be tried 10 times in 15 minutes from one network (IP) address, and one address can try 100 times per hour. Correct logins count too. Every login gets a new session and a new CSRF token.
- **Limits:** Someone with many network addresses gets more tries. A bot check or a second login step would help against that.
- **Other options:** Say which part is wrong (easier for users, but anyone can test emails). Lock the account after some wrong tries (has the problem above).
- **Changed on 2026-12-25:** Someone with the right password of a deleted account now learns that it was deleted, and gets a link to restore it. With a wrong password, the answer is still the same as always. See No. 43.

### 29. Forgotten passwords

- **What:** A user who forgot the password gets a link by email and chooses a new one. This logs them out on all devices, and then they log in with the new password. We also send an email that the password was changed.
- **Why:** Someone who knew the old password loses access at once. The second email warns the owner if it was not them.
- **How:** A link works once, for 1 hour. The database holds only a hash of its code. A new link stops the old one. Each account gets at most 1 link per minute and 10 per day. Each network (IP) address can ask 30 times and try 60 links per hour.
- **Who gets the link:** Only the email that is saved in the account, and the link works only for this account. For an address without an account, we send nothing, and the page says that there is no account (since 2026-12-29).
- **In the settings (since 2026-12-29):** Someone who is logged in never types an address. "Forgot password?" sends the link to the own email, and `/forgot-password` opens the settings.
- **Limits:** This page shows if an address has an account. Before, it gave the same answer for every address, but then people waited for an email that never came. One network can ask only 30 times per hour, so nobody can check a long list. The login (No. 28) and the sign-up still do not show it. For a blocked account the page says that we sent a link, because the block is private.
- **Also:** The link proves that the email belongs to the user, so it confirms an email that was not confirmed yet. Someone who only uses Google can choose a first password this way.
- **Other options:** Log the user in right after the reset (one step less, but then a login starts in one more place, which is easier to get wrong). A 6-digit code (easier to guess). Security questions (the answers are often easy to find).

### 30. Login with Google

- **What:** A user can log in with a Google account. At the first login we create an account without a password. We recognize the user by the ID that Google gives, not by the email, because an email can change.
- **Why:** It is quick, and the user needs no new password.
- **How:** Spring Security talks to Google and checks every answer. The login starts at `/api/v1/auth/google`, and Google sends the user back to `/api/v1/auth/google/callback`. After that it is a normal login of ours. We ask Google only for the basic profile: the ID, the name, the email and the address of the photo. We keep none of Google's tokens, and we copy the photo only when the user wants it (No. 69). One network (IP) address can start 100 logins and come back 100 times per hour.
- **The same email in an older account:**
    - We connect Google only when Google runs the mailbox (Gmail or Google Workspace), and we tell the owner by email. For other addresses, Google cannot be sure who owns them today, so the user logs in with the password.
    - If the email was not confirmed yet, the owner gets the account, and the name and the password from the sign-up are removed. A stranger could have chosen them.
    - A deleted account, or an account with another Google ID, is never opened this way.
- **Limits:** For a new account we trust that Google checked the email, also when it is not a Gmail address.
- **Other options:** Google's own button script (our pages would have to load code from another website, see No. 27). A login service such as Auth0 (one more company that has our users' data).

### 31. Names of API addresses

- **What:** Login and sign-up addresses are actions under `/api/v1/auth`, such as `/auth/login`. All other addresses name a thing, such as `/notes`.
- **Why:** Everyone understands `/auth/login` at once, and many login services use names like this. A login is something the user does. A note is something the user has.
- **How:** The list is in [ARCHITECTURE.md](ARCHITECTURE.md#api-addresses) and the rules are in [CODE_RULES.md](CODE_RULES.md#api). Logout uses `POST` and needs the CSRF token, so another website cannot log a user out. `/sessions` stays free for the list of devices.
- **Other options:** Name everything as a thing, such as `POST /sessions` for login (we had this first; it follows the rules of REST more closely, but it is harder to guess). Put logins under `/accounts` (mixes the actions with the data of the account).

### 32. Folders inside a module

- **What:** A small module has folders for `web`, `service` and `persistence`. A module with several features has one folder for each feature. `account` is the first one.
- **Why:** In `account`, one folder had 24 classes for five features. Now all code for one feature is together, and most classes can stay private to their folder.
- **How:** `account` stays one module, and other modules still use only `AccountService`. The features share one `persistence` folder. Each feature writes its own emails and gives them to the `email` module, which knows nothing about accounts. A test stops circles between the folders.
- **Other options:** A module for each feature (they all change the same account, so the borders would not be real). Keep one big `service` folder (harder to read with each new feature). An extra `auth` folder around the login features (one more level that explains nothing).

### 33. One contract for the API

- **What:** The file `backend/openapi.json` describes every address, field and error of our API. It is made from the backend code, and the frontend types are made from it.
- **Why:** When someone renames a field in the backend, the checks fail at once. Without this, we would first see it on a broken page.
- **How:** A backend test uses springdoc to make the file, and fails when the file is old. `openapi-typescript` makes the frontend types. Both files are in Git, so every change of the API is easy to see. The error codes come from our own exception classes, so nobody has to type them twice.
- **Limits:** The file cannot say everything. For example, a password may have 72 bytes, but the file can only count characters. The backend always does the real check.
- **Other options:** Write the types by hand (they get old without anyone noticing). Let the running app show the file or a page to try the API (one more public address, and nobody else uses our API yet). Write the file first and the code after it (more work for a small team).

### 34. Libraries for forms and animation

- **What:** Forms use React Hook Form with Zod. Animations use CSS first. We use the Motion library only when things enter, leave or change places in a list.
- **Why:** React Hook Form keeps the values and errors of a form, and typing stays fast. Zod describes the rules in one place and gives us the types. CSS cannot move the rows of a list to a new place by itself.
- **How:** Each feature has its rules in `schemas.ts`, and they are the same as in the backend. The backend always checks again. `showServerError` in `lib/form-errors.ts` puts an error of the backend next to the right input. React changes from one page to the next with its own `ViewTransition`.
- **Limits:** Motion makes a page larger, so it is only on the home page today. Nothing moves for users who want less motion.
- **Other options:** Forms without a library (the same code again in every form). Animate everything with Motion (a larger page for effects that CSS can do too).

### 35. The server checks the login before a private page

- **What:** Before the frontend server sends a private page, it asks the backend who is logged in. This is the only private data that pages on the server load. The browser loads everything else, as before.
- **Why:** A visitor never sees a part of a private page, and a user who refreshes never sees the login page for a moment.
- **How:** The server sends the login cookie to `GET /api/v1/accounts/me`, which gives only the ID, the name, the email and the username. The details are in [ARCHITECTURE.md](ARCHITECTURE.md#pages-that-need-a-login).
- **When the login ends on an open page:** We show a message and leave the page open, because the user may have a text there that is not saved yet.
- **When the backend does not answer:** We say that VeryPlace is not available. We do not ask for the password, because the user may still be logged in. The server waits 5 seconds at most.
- **Limits:** Entering the private part, and every refresh there, needs one more request to the backend.
- **Other options:** Check the login only in the browser (every page starts with a loading screen, or shows the wrong page for a moment). Look only at the cookie (fast, but a cookie can be old). Load all private data on the server (two ways to load data in place of one).

### 36. The menu of the app

- **What:** A desktop has the menu on the left, with icons and words. A tablet has a narrow menu with an icon above each word. A phone has a bar at the bottom, and "Menu" opens a full page.
- **Why:** Icons help to find a page quickly when the menu gets longer. The navy menu looks like VeryPlace on every screen. On a phone, the thumb reaches the bottom of the screen easily.
- **How:** One list of pages feeds all menus. CSS picks the right one for the screen, so nothing jumps when the page opens. The details are in [ARCHITECTURE.md](ARCHITECTURE.md#the-layout-of-the-app).
- **Limits:** The bar on a phone has space for 4 pages. The others are one tap away, in "Menu".
- **Changed on 2026-12-25:** On a desktop, the menu had large words without icons. This looked good with one page, but not with ten. See No. 44.
- **Other options:** Large words only (no space for more pages). A menu behind a button on every screen (one more click each time). A menu at the top (no space for many pages).

### 37. Usernames

- **What:** Every account has one unique username. The user chooses it after the first login, also with Google. It has 3 to 30 letters, numbers or `_`, and starts with a letter. Capital letters become small ones.
- **Why:** People need a name for each other that is easy to type and that nobody else has. Names are not unique, and an email is private.
- **Login:** Still with the email. Sign-up does not ask for a username, because a name that stays free would show that the email already has an account.
- **Suggestion:** We make it from the name, such as `rajpatel`, and add a number when it is taken. We never use the email, because everyone can see a username.
- **Changes:** The user can choose a new username once every 30 days. The first choice does not count. An old one stays with its owner forever, so nobody can take it and act as the old owner. The owner can take the last one back at any time, and every older one with the next change.
- **Deleted accounts:** For 30 days, nobody can take the usernames of a deleted account, because the owner can still restore it (No. 43). After that, we remove the account with its links and everything else, and its usernames are free again.
- **Where:** A user without a username sees the step to choose one in place of every page, so nobody can skip it. The suggestion is already filled in, so most users need one click. Later changes are in the profile.
- **Names that no user can take:** For example `admin`, `support`, and every name with `veryplace` in it, such as `team_veryplace`. `_` does not help, so `ad_min` is blocked too. Also `raj` (since 2026-12-29), because the website shows `/s/raj/goa-trip` as an example, and that link must not belong to a stranger. Someone called Raj gets a suggestion with a number, such as `raj42`.
- **Our own accounts can take them (since 2026-12-29):** An account with the confirmed email from `TEAM_EMAIL` or `SUPPORT_EMAIL` can choose a name such as `admin_veryplace`. So people can see that it is really us. Only the private settings decide this, so nobody can get it inside the app.
- **How:** The table `usernames` holds the current and the old names together, so the database makes sure that each name has only one owner. Other tables use the ID of the account, never the username. A check shows only if a name is free, never why, and one user can do 100 checks in 10 minutes.
- **Limits:** A user who is logged in can find out which usernames exist. This is normal for public names. One user can keep about 12 new names in a year.
- **Changed on 2026-12-25:** Before, an old username was free for everyone after 30 days. Then an old link, such as `/s/raj/my-trip`, could open something of a stranger. See No. 48.
- **Other options:** The part of the email before "@" (shows most of the email). A username at sign-up (one more field, and it shows who has an account). A column in `accounts` (the database cannot compare it with the old names).

### 38. Settings belong to the account

- **What:** The account saves what the user chose in the settings. The first setting is the theme.
- **Why:** A user who logs in on a new phone should find the app as they left it on the laptop. So there is one theme for all devices, not one for each device.
- **How:** The table `account_settings` has one row for each account and one column for each setting. The database refuses a value that we do not know. An empty column means that the user has not chosen yet, and then the page follows the device. The row goes away with the account.
- **Both copies:** The browser still keeps its own copy of the theme (see No. 25), so the page has the right colors before the first paint. The last choice of the user counts, also one from before the login. The details are in [ARCHITECTURE.md](ARCHITECTURE.md#the-theme).
- **Limits:** On a new device, the first page after the login starts in the theme of the device and changes a moment later.
- **Other options:** One JSON column for all settings (the database cannot check the values). Columns in `accounts` (login and every other feature would load them too). Only in the browser (each device starts from zero).

### 39. Change the password and see the devices

- **What:** In the settings, a user can change the password, see where they are logged in, and log out one device or all others.
- **Password:** The user types the current password first. After the change, this device stays logged in with a new session, and all others are logged out. We also send an email. The link for a forgotten password (see No. 29) still logs out every device, because there we do not know who has the old password.
- **Only Google:** A user without a password gets a link by email to choose the first one. Without it, anyone at an open laptop could add a password and come back later.
- **Devices:** We save only three things: the name of the browser, the name of the system and the last use. We do not save the network (IP) address or a place, because a place from an IP address is often wrong, and we do not want to keep private data without a good reason.
- **How:** The two names are in the session itself, so they go away with it and need no new table. The session ID in the cookie is a secret, so the list uses a second ID that opens nothing. A user can try to change the password 10 times in 15 minutes.
- **Limits:** A login from before this change shows as "Unknown device" until the next login. Safari on an iPad often says that it is a Mac.
- **Other options:** Log out this device too (safe, but annoying, and the user just typed the current password). A library that knows every browser (much more than we need). Show the IP address (most people cannot use it).

### 40. Change the email address

- **What:** In the settings, a user types a new email and the current password. We send a link to the new address. The old address works until the user opens the link and confirms with one click. All devices stay logged in.
- **The way back:** We tell the old address about the change. That email has the button "Take your account back". It works for 7 days. The owner chooses a new password, the account gets the old address back, and everyone else is logged out.
- **Why:** Someone who changes the email of another person's account owns it from then on, because the link for a forgotten password goes to the new address. The password stops a stranger at an open laptop. The way back helps when the stranger knows the password too.
- **How:** Both links work once, and the database holds only a hash of their codes. The link to the new address works for 24 hours, and only in a browser that is logged in to the same account. After a typing mistake, a stranger gets this link and can do nothing with it. A new password cancels a change that waits.
- **Used addresses:** The user sees the same answer when another account has the address. Only its owner learns it, by email. A sign-up with this address that nobody has confirmed is deleted when the user confirms the change.
- **Once in 7 days:** After a change, the email cannot change again for 7 days. Otherwise a second change would replace the way back. After "Take your account back", the owner can change it at once.
- **Only Google:** A user without a password chooses one first (see No. 39). Google still opens the same account after the change, because we recognize it by its ID. The way back also restores the Google login from before.
- **Limits of requests:** One link per minute to the same address and 10 per day for each account. Wrong passwords count together with the ones from the password change: 10 tries in 15 minutes.
- **Limits:** Someone who can still read the old inbox can take the account back for 7 days, even if the user changed the email because of this person. We tell the new address when it happens. The old address is free after the change. If someone makes a new account with it, the way back is closed. A login with Google in between loses the code of the link, so the user opens the link again.
- **Other options:** Change it at once and only send a message (a typing mistake locks the user out). A link that also works without a login (after a typing mistake, a stranger could confirm it). Only a message to the old address, without a way back (the owner would have to write to us).

### 41. A security history for each account

- **What:** We remember what happened with the login and the security of an account: logins, logouts, a new password, email or username, and a new Google login. The user can see it in the settings.
- **Why:** The owner can see when someone else was in the account, and what this person changed.
- **What we save:** What happened, when, and the names of the browser and the system, such as "Chrome" and "Windows". Never a password, a code or an email address.
- **No IP address:** We do not save the network (IP) address, for the same reasons as in No. 39. It is private data, most people cannot use it, and a place from it is often wrong.
- **No wrong logins:** A stranger can type a wrong password for any email, and could fill the history of someone else. The rate limits already stop someone who guesses (see No. 28). For the same reason, we do not save that someone asked for a link to choose a new password.
- **How:** The table `security_events` has one row for each entry. `SecurityHistory` saves it in the same transaction as the change, so there is never a change without its entry. A login is the only exception: the entry comes first and the login after it. We delete an entry after 90 days, or together with the account.
- **Limits:** Someone with the same browser and system as the owner looks like the owner in the list. Only the time helps then. We can add more later, but only for new entries.
- **Other options:** MongoDB (one more database to run, and an entry could not be saved together with the change). A column with extra details as JSON (no entry needs it today, and we can add it later). The logs of the app (users cannot see them, and they must not hold data about people).

### 42. Long lists use a cursor

- **What:** A list that can grow is sent in pages of 20. Each page says where the next one starts, with the ID of its last entry (the cursor). The page in the settings with the security activity is the first one, and later lists work the same way.
- **Why:** With page numbers, a new entry moves all others by one place, and the user sees one entry twice or misses one. A cursor stays correct, and it is fast on page 100 too.
- **How:** Our IDs are UUIDv7, so they are in the order of time, and an index on the owner and the ID is enough. The query still filters by the owner, so the ID of a stranger shows nothing.
- **A button, not endless scrolling:** The user clicks "Show older". The end of the page stays in reach, and it works well with a keyboard and a screen reader.
- **Limits:** The user cannot jump to page 7. A list that the user can sort needs a cursor with the sorted field in it. We decide that with the first such list.
- **Other options:** Page numbers (see above). The whole list at once (it gets slower with every entry).

### 43. Delete and restore an account

- **What:** A user can delete the account. It is closed at once, and all devices are logged out. For 30 days, the owner can restore it with everything in it. After that, we remove the data (see No. 17).
- **The proof:** The user types the current password. Someone who only uses Google types the username, so nobody deletes an account by mistake. The username never replaces a password, because everyone can see it.
- **The way back:** We always send an email with the button "Restore my account". The link works once, until the last day. Restoring needs one more click on our page, because some mail programs open every link by themselves. It does not log the user in.
- **A new link:** People lose emails. So we send a new link when someone tries to use the deleted account: a login with the right password, Google, a forgotten password or a new sign-up. We send at most one per minute and 10 per day, and only the newest link works.
- **Why one link for everyone:** It works in the same way with a password, with Google and with a forgotten password. It also helps when a stranger deleted the account, because the owner hears about it and can bring it back.
- **Privacy:** The pages for a forgotten password and for sign-up look the same as for every other email. Only the inbox shows that there was an account.
- **After a stolen account:** Someone can change the email first and then delete the account. Our email about that goes to the wrong person. So "Take your account back" (see No. 40) also restores the account.
- **How:** The account gets the time of the deletion, and nothing else changes in it. Links to choose a password and to change the email stop working. Other modules ask `AccountService`, which does not find a deleted account. So shared links stop at once, and work again after a restore.
- **Limits:** A user without a password and without a username cannot delete the account. In the app, this user first has to choose a username. Someone who can read the emails of the owner can bring the account back, in the same way as with a forgotten password (see No. 29). For 7 days after an email change, this is also true for the old inbox (see No. 40).
- **Other options:** A login restores the account at once (a user who only wants to look would bring it back without wanting it, and it does not help with a forgotten password). Pause an account (one more state in every part of the app, and nobody has asked for it). Remove everything at once (no help after a mistake or a stolen password).

### 44. New brand: a fan of four leaves

- **What:** The logo is a fan of four leaves that one point holds together. Each leaf is a sheet of paper for a kind of thing, such as notes, tasks, links and files. The one at the front has a folded corner and two lines of text, so people see that it is a sheet. The open fan is also a V. The colors are cool blues: deep navy for large areas, ultramarine for actions, and a light ice blue as the marker. Headings use Familjen Grotesk, and all other text uses Atkinson Hyperlegible Next.
- **Why:** The old look had three strong colors and many colored tiles. It was loud for an app that people use every day, and every new feature needed a new color. The fan shows what the product does, many things in one place, and it also works inside the app: it opens while the user fills in a form, and a leaf comes up when something is saved.
- **How:** The rules are in [branding/README.md](../branding/README.md), also those for new features. An area with `data-field="brand"` changes the colors of everything inside it. The large fan is `components/fan.tsx`, and the small leaves are in `components/leaf.tsx`.
- **Themes:** The top of the home page is light blue in the light theme and almost black in the dark one. So both themes have their own character and are still one brand.
- **Changed on 2026-12-28:** The dark theme was a deep navy with bright blue areas. It looked blue and not dark. Now it is almost black with a small cool tint, and blue is only for actions, links and the leaves.
- **Fonts:** Atkinson Hyperlegible Next makes letters and numbers easy to tell apart. This matters for links, usernames and one-time secrets.
- **Animation:** We looked at many effects of [React Bits](https://reactbits.dev). Two ideas fit, "TiltedCard" and "DecryptedText". We wrote small versions of them, because we need only a small part of the original files.
- **Limits:** Blue is a common color for software. The four leaves together make the look our own, so use the fan and the leaves, and not only blue.
- **Other options:** A line that dips in one spot, with green and yellow (people did not understand the symbol, and the green did not fit). A box, a cube or two crossing lines (they look like the logos of many other products). One color for each kind of thing (not enough colors that look different, and hard for people who are color-blind).
- **Date:** 2026-12-25

### 45. One set of rules for everything that is shared

- **What:** Links, texts, secrets and files share one table for their rules, `shared_items`: an end date, a password, a limit for opens, and "turned off". Each kind keeps only its content in its own table.
- **Why:** A rule that is written four times will be wrong in one place some day. With one table, a new kind of item gets all rules at once, and one page can open every kind.
- **How:** `SharingService` in the `sharing` module saves the rules and opens an item. Other modules, such as `files`, use this service and never look at the rules themselves.
- **End date:** The owner can choose one between 1 minute and 10 years from now. The limit finds typing mistakes, such as 2062 instead of 2026. Without a date, the item has no end. An expired item stays until its owner deletes it, and it keeps its name. So an old link never suddenly opens something else.
- **What counts as one open:** Every time that someone really gets to see the content, also when it is the same person or the owner. A limit is optional, between 1 and 1,000,000. Other services for links and files count like this too, and the number is always exact. Refused visitors and wrong passwords do not count.
- **Previews do not count:** Chat apps open links by themselves to show a preview, and people reload pages. So an item with a limit first shows a page with a button. Only the button counts, never the page.
- **The last open:** The database checks the rules and counts the open in one step. So when two people use the last open at the same moment, only one gets in. An open counts before the content is sent, so nobody gets one too many.
- **Passwords:** At least 6 characters, as for accounts. We do not refuse leaked ones, because people choose a simple password to tell their friends. We save only a hash, so nobody can read the password again, and the owner can only choose a new one. Visitors type it every time. Before that, they learn nothing about the content.
- **Wrong passwords:** They do not use up an open. Otherwise a stranger could use up a link by guessing. One visitor has 10 wrong tries in 15 minutes for each item, and all visitors together have 100 in one hour. So trying all numbers with 6 digits would take more than a year. Right passwords do not count. A stranger can use up the 100 tries to block an item, but only for a short time.
- **Order of the checks:** A closed item says so before it asks for the password, because a password would not help.
- **Deleted accounts:** The items of a deleted account say "turned off", and work again after a restore. Visitors do not learn that the account was deleted.
- **No foreign key to `accounts`:** This table belongs to another module. When an account is removed for good, `sharing` removes its own rows.
- **Limits:** If our server stops in the short time between the count and the answer, the visitor loses this open. For a secret, this is the safe side, because nobody can ever see it twice.
- **Other options:** Count every person only once (we would have to recognize visitors. For that, they would need an account, a cookie or a saved IP address, and a whole college can share one IP address). The same columns in every table (every rule and every count would exist four times). Lock the row while we check the password (this check is slow on purpose, so all other visitors would wait).

### 46. Short random codes for links

- **What:** Everything that a user shares gets a random code, such as `k7m2xq9r`. The public link is `/s/` and this code. A short link has 8 characters.
- **Why:** People send these links in chats, print them and read them aloud, so they must be short. But nobody should find the links of other people by trying codes in order.
- **How:** Each character comes from a secure random generator. We use 28 characters: small letters and numbers without 0, 1 and l, because they look like other characters, and without vowels, so a code almost never spells a word. This gives about 378 billion codes. With one million links, about one of 378,000 guesses finds a link.
- **Never the same code twice:** We look first and try another code if it is taken. The database also refuses a used code, so a new link can never replace an old one.
- **The code never changes:** It also works when the link gets an own name later.
- **Limits:** A code is not a password. A short link can be found by luck, so a user with private content needs a password too. Each new kind chooses its own length, and secrets and files must use longer codes.
- **Only websites:** The database saves only addresses that start with `http://` or `https://`, up to 2,048 characters. So a link can never run code with something like `javascript:`.
- **Other options:** Numbers that count up (short, but everybody can read all links and see how many we have). A hash of the address (two users with the same page would share one link and its rules). Capital letters too (one character less, but hard to read aloud and easy to type wrong).

### 47. Which addresses a short link accepts

- **What:** A short link opens only public websites: `http://` or `https://`, and a domain with a name. We add `https://` when it is missing.
- **Refused:** Everything that is not a website, such as `javascript:`. Addresses with a user name, because `https://google.com@evil.com` looks like Google and opens `evil.com`. Names that work only at home or in an office, such as `localhost` or `nas.local`. Addresses that are only numbers, such as `http://192.168.1.1`, because they often lead to a router or to a fake page.
- **Our own website:** Refused too. Otherwise a short link could open another short link, or itself, in a circle.
- **How:** `TargetUrls` allows only one strict form. We save the domain that we checked, and never a strange spelling that a browser could read in another way. Everything after the domain stays the same, except characters that a web address cannot have, such as a space.
- **The same address twice:** This gives two links. Each one has its own rules and its own count.
- **Limit:** The same as for everything that a user shares (No. 49).
- **Limits of this check:** It does not know if a website is dangerous. For this, there is the check of No. 57. A public name can also lead to a private network, and we do not look this up.
- **Other options:** The address parser of Spring (it changes the order of the parts after `?`, and this breaks signed links, such as downloads). Open the page once to see if it works (slow, and our server would visit every address that a stranger types).

### 48. Own names for links

- **What:** A user can give a name to everything that they share. The link is then `/s/raj/my-trip`: the username and the name. A name has 1 to 50 letters, numbers, `-` or `_`. Capital letters become small ones.
- **Why:** People remember a name, and see who shared it. The username comes first, so two users can both have `my-trip`.
- **Everything shared starts with `/s/`:** So a link can never look like a page of ours, and `/u/raj` is only for the profile.
- **After a new username:** Old links keep working, because an old username stays with its owner forever (No. 37). The same link also works with the new username.
- **How:** `shared_items` holds the name together with the account, and the database refuses the same name twice for one account. This is true for links, texts, secrets and files together, because they share one address.
- **The code still works:** Every item also has its code, such as `/s/k7m2xq9r`.
- **No blocked words:** `/s/raj/login` clearly belongs to `raj`. The names that nobody can take are only for usernames.
- **Limits:** A name is easy to guess, so a user with private content needs a password too.
- **Other options:** One list of names for all users (only one person could ever have `my-trip`). `/u/raj/my-trip` (mixes links with the profile). Save the username in the link (then the link would not work with the new username).

### 49. Stop spam and harmful links

- **What:** VeryPlace can block everything that a user shares. A block has a time and a reason: spam, phishing (a page that tries to steal information) or harmful. There are also limits for how much one user can share.
- **Why:** People use free links to hide bad websites. If we do not stop this fast, browsers and email services may start to warn about all of our links, also the good ones.
- **A block is not "turned off":** "Turned off" belongs to the owner, and a block belongs to us. So the owner cannot undo a block. After a mistake, we remove the block, and the rules of the owner are still the same.
- **What visitors see:** "VeryPlace turned off this link because it may be harmful." They do not see the exact reason.
- **Limits:** An account can share 20 things in its first 24 hours, because people who send spam often use new accounts. After that, it is 100 in one hour and 500 in one day. Links, texts, secrets and files count together. We chose these numbers ourselves, and they are easy to change.
- **What counts:** For new accounts, only what is really saved, so a typing mistake costs nothing. For the other two limits, every try counts, because they also protect the server.
- **How:** `SharingService` has `block`, `unblock` and `checkLimits`. For a new account, the requests of one user wait for each other, so many requests at the same moment cannot pass the limit.
- **Limits of this decision:** We block something only after somebody finds it. People can report a link (No. 73), and the admin decides about it (No. 74). The check against a list of bad websites (No. 57) has no key yet. The first real site starts without it (see No. 57 and No. 58).
- **Other options:** Delete a bad item (nobody could undo a mistake, and the proof would be gone). Block the whole account at once (one mistake would stop all links of a good user). A limit for each kind (one user could share four times as much).

### 50. How a shared link opens

- **What:** A link without a password and without a limit goes to the website at once, if somebody with an account made it (No. 58). Every other link first shows a page of ours, with a button or a field for the password.
- **Why:** Most people only want to see the website, so an extra page would be in their way. But an open that uses something up needs a click, because chat apps open links by themselves to show a preview.
- **A temporary redirect (307), never a permanent one:** Browsers remember a permanent redirect and do not ask us again. Then a link that is turned off, expired or blocked would still open for some people.
- **The page says nothing about the website or the owner:** The address of the website is the content that the password protects. The preview in a chat app says only "Shared link". Search engines do not list these pages.
- **How:** The proxy of the frontend asks the backend before the page starts. So the redirect is fast and works without JavaScript.
- **Guessing links:** After 100 links that do not exist in 10 minutes, one network address must wait. Links that exist do not count. The number is high because many people can share one address, for example in a college.
- **Limits:** The page of a closed link has the status 200 and not 410, because Next.js starts to send a page before it knows more. When someone guesses a lot, the other people in the same network must wait too.
- **Other options:** Always show a page with the address of the website first (safer, but one more click for every link). The backend sends the redirect itself (then the pages for passwords and errors would live in two places).

### 51. What owners can change later

- **What:** Owners see a list of their links. They can change the address of the website, the name and all rules, turn a link off and on, and delete it. Texts, secrets and files will use the same code.
- **Why:** People make typing mistakes, also in links that they already sent. Without this, they would have to send a new link to everyone.
- **A new address for the website:** It goes through the same checks as the first one, and works at once. The number of opens stays.
- **A new name:** The old name stops at once, and the owner can use it for something else. The link with the code always works. So does a link with an old username.
- **A new limit:** Opens from before still count. So a link that is used up works again only with a higher limit.
- **Deleting is final:** Links do not go to the trash of No. 17, because "turn off" already stops a link and keeps it. The app must ask before it deletes.
- **A blocked link cannot be changed or deleted:** The owner sees that VeryPlace blocked it, and why. Otherwise someone could remove the proof, or change the address after a report.
- **How:** In a `PATCH` request, a missing field stays the same and `null` removes the rule. Every item has one `status`: active, turned off, expired, used up or blocked. When several things stop it, the owner sees the same one as the visitors.
- **Limits:** Someone can share a good website and change the address later. So the check against a list of bad websites (No. 57) also looks at a link when it opens, not only when it is new. One user can change 300 things in one hour.
- **Other options:** Never change an address (safer, but a mistake would stay forever). Keep the old name for 30 days (the owner could not use it for a new link). A trash for links (one more place to look, for something that is quick to make again).

### 52. Count opens, and nothing about the visitors

- **What:** The owner can see how often people opened a link: on which days, from which websites, and with a phone, a tablet or a computer. We save only these numbers.
- **Why:** People want to know if a link was useful, and where to share the next one. For this they do not need to know who the visitors are.
- **What we never save:** A network (IP) address, a country, a cookie, an account, or a list with one line for each visit. From the website before, we save only the domain, such as `instagram.com`. The rest of the address can be private.
- **How:** One row counts everyone who came in the same 15 minutes, from the same website and with the same kind of device. We use 15 minutes because the days of every time zone start at one of these moments. The API gives only whole days to the owner, in the time zone of the owner.
- **What the owner sees:** The last 1 to 365 days of one link: all opens, the opens of each day, the 10 websites with the most opens, and the kinds of devices. Nobody else can see these numbers.
- **Bots do not count:** Chat apps open a link to show a preview, and search engines open it too. They still get through a link without a limit, so previews work. A link with a limit counts every open. Otherwise anyone could pretend to be a bot and open the link again and again.
- **A browser that loads the page before the click:** The proxy refuses it with the status 503, and the browser asks again at the real click. So a visit counts one time.
- **How long:** One year. The total of a link stays as long as the link.
- **Limits:** We cannot say how many different people came, because we do not know the visitors. Bots say who they are by themselves, so one that pretends to be a browser counts. Many apps do not say where the click was, and this shows as unknown. An iPad often says that it is a Mac. After 20 different websites in 15 minutes, the others count as unknown, so nobody can fill our database with made-up ones.
- **Other options:** A service such as Google Analytics (it gets data about our visitors, and needs a cookie banner). One row for each visit (more questions would have an answer, but it is private data and grows without end).

### 53. Shared texts are only text

- **What:** A user can share a text with up to 100,000 characters and a title. It is normal text or code. It has the same rules as a link: an own name, a password, an end date, a limit, numbers, and a way to turn it off.
- **Why:** People want to send a long message, a list or a piece of code without a file, also to someone without an account.
- **Only text, no HTML and no Markdown:** Our page shows every character as it is. So nobody can hide a script, a picture or a fake login form in a text on our website. Code gets letters with the same width, and long lines stay whole.
- **A longer code in the link:** 22 characters and not 8. A text shows its content at once, so nobody may find one by trying codes. Nobody reads a link to a text aloud, so it can be long.
- **How:** The page asks for the text only when it opens. So the first answer, and the preview in a chat app, never have a part of it. A text without a password and a limit opens by itself, without a click.
- **Lists show only the start:** The owner sees the first 200 characters of each text, so a page with 20 long texts stays fast.
- **What we change in a text:** Only characters that the database cannot save. Spaces and empty lines stay, because they matter in code.
- **Limits:** There is no limit for all texts of one account together. The limits of No. 49 are the only ones, so one account could save up to 50 million characters in a day. We can add a limit later.
- **Other options:** Markdown (nicer, but links with other words can hide a bad website, and everybody would need to learn it). Colors for code (needs one more package, so the design of the page decides). Save a text as a file (needs the file storage, and a text can then not be changed so easily).

### 54. Secrets open one time, and we cannot read them

- **What:** A user can share a secret, such as a password, with up to 10,000 characters. It opens exactly one time, after a click. Then it is deleted.
- **Why:** A password in a chat or an email stays there for years. A secret that is gone after the first look cannot be found later.
- **The browser locks it:** The browser of the owner locks the secret with a new random key (AES-256-GCM). The key is only in the link, after `#`, and a browser never sends this part to a server. So a thief with our whole database, and we ourselves, cannot read a secret.
- **It is gone when it opens:** Counting the open and deleting the content happen together. When two people click at the same moment, only one gets the secret.
- **What the visitor sees:** First a page with a button, because chat apps open links by themselves. If the end of the link is missing, the page says so and does not open the secret. If somebody else was faster, the page says: tell the person who sent it.
- **What the owner sees:** A private label, and if and when the secret was opened. The exact time is important here: a time that does not fit means that the wrong person was faster. We save nothing else about this person, so a secret has no numbers like a link (No. 52).
- **No own name:** A name is easy to guess, and a stranger who opens the link also deletes the secret. So a secret has only its code with 22 characters.
- **End date:** 7 days without a choice, and at most 30 days. A job deletes the content of expired secrets every hour. The label and the time leave the list of the owner 30 days later (No. 68). A password is possible.
- **No changes later:** The owner can only delete a secret and make a new one.
- **Limits:** Nobody can show the complete link again later, also not the owner. If the connection breaks while a secret opens, it is gone. We cannot check if a secret is harmful, only block it after a report. Someone who controls our website could change the page that locks the secrets.
- **Other options:** Lock it on our server (we could read every secret, and so could a thief who gets the server and the key). Several opens (then the owner never knows who saw it). Show it without a click (a preview in a chat app would delete it).

### 55. QR codes in our own look

- **What:** The owner of a link or a text can get a QR code for it, as SVG for printing or as PNG with 1024 x 1024 pixels. It has our colors, soft shapes and our app icon in the middle.
- **Why:** People put a QR code on a poster, a table or a slide. With our look, everyone sees that it is from VeryPlace.
- **It always has the link with the code:** The link with an own name stops when the user changes the name. The link with the code works as long as the item, so a printed QR code does too.
- **Easy to read first:** The highest error correction (H) lets a reader lose about 30% of the code, and the icon hides less than 10%. We compared our look with plain QR codes on small, turned, noisy and tilted pictures, with two different readers. Gaps between the squares, thin lines and folded corners in the eyes were harder to read, so we do not use them. Tests read our codes again after every change.
- **How:** The library ZXing finds the squares, and we draw them ourselves. We make the picture for each request and do not save it, because it is always the same.
- **Not for secrets:** A secret needs the key at the end of its link, and only the browser of the owner has it (No. 54). So our server cannot make a QR code that works.
- **Limits:** The QR code has the address of our website in it. If we move to another domain, the old address must still work. We cannot count scans on their own: they count as opens from an unknown website.
- **Other options:** A library that also draws the look (one more package that we would have to trust, and we need only one look). Let users choose colors and a logo (nice, but many colors make a code hard to read. We can add it later).

### 56. Our own small chart

- **What:** We draw the chart for opens ourselves, with normal HTML and CSS. We do not use a chart library.
- **Why:** We need one kind of chart: bars for one number. A library would make the page slower to load, and we would still have to add our colors, the keyboard and the screen reader.
- **Days and weeks:** 7, 30 and 90 days have one bar for each day. "1 year" has one bar for each week, because 365 thin bars are hard to read and to tap. It has 364 days, so all 52 weeks are complete and can be compared.
- **For everyone:** The arrow keys go through the bars. A table has the same numbers for people who do not use the chart.
- **Limits:** It can show only one row of numbers. If we need lines, more colors or zoom later, we should look at a library again.
- **Other options:** Recharts or a similar library (many kinds of charts that we do not need today).

### 57. Check links with Google Web Risk

- **What:** Before we save a short link, we ask Google Web Risk if the website is known for phishing, malware or unwanted software. When a link opens, we ask again if the last answer is older than one day. We refuse a dangerous new link, and stop a link that became dangerous.
- **Why:** People use short links to hide bad websites. Google already knows many of them. Without this check, we would find one only after somebody was hurt and told us.
- **It is off until we have a key:** Google asks for a card, also for the free part. Without a key, nothing goes to Google and everything else works. **Changed on 2026-12-28:** The first real site starts without the key, because it has only a few users. We get the key when more people come, or after the first dangerous link.
- **What Google gets:** Only the address of the website, without the parts after `?` and `#`, because they can hold private codes. Google does not learn who made or opened the link. The privacy policy must say this.
- **When Google does not answer:** The link works. We wait at most about one second, and ask again at a later open. A problem at Google must not stop all links of VeryPlace.
- **It can end by itself:** Google often warns about a good website that someone attacked, until it is clean again. So a stopped link works again when Google does not warn any more. This is only for blocks of this check. A block that a person made always stays (No. 49).
- **What people see:** That the website **may** be dangerous, and "Advisory provided by Google". The rules of Google ask for both.
- **Cost:** 100,000 questions in one month were free in December 2026. We ask at most 3,000 times in one day, so we never pay. After that, links work without the check until the next day.
- **Limits:** Google does not know every bad website, and a new one is often missing for some hours. We do not see where another short link leads, and we do not check links inside a text or a secret. So people can also report a link (No. 73), and the admin decides about it (No. 74).
- **Other options:** Google Safe Browsing (free, but not allowed for a product that earns money). A free list of bad websites that we download (fewer websites, and we would have to keep it new). Only reports from people (always too late for the first ones).

### 58. Share without an account

- **What:** Everyone can make a short link or share a text without an account. It works for 30 days. Everything else needs an account: a password, an own end date, a limit, changes, numbers, a QR code, secrets and files.
- **Why:** People see in a few seconds what VeryPlace does. They have a good reason to sign up later, and nothing that they made before is lost.
- **Names:** A guest can choose a name too: `/s/my-trip`. It must be free in all of VeryPlace. With an account, the link has the username (`/s/raj/my-trip`), so a name is only taken by the own links.
- **Names that no guest gets:** A username that somebody has or had, words such as `login` or `support`, everything with `veryplace`, and everything that looks like one of our codes.
- **The key:** The browser gets a secret key for each item, and we save only its hash. With the key, a guest can delete the item, or keep it after a sign-up or login. Then the link stays the same and has no end.
- **After the end:** The name stays taken for 30 more days. Otherwise a stranger could take it at once, and send the people who still have the old link to another website. When a guest deletes an item, the name is free at once, because this is how a typing mistake is fixed.
- **A page before the website:** A link of a guest first says "This link goes to example.com", and opens after a click. Nobody knows who made it, so the visitor must be able to decide. After the item moves into an account, it opens at once.
- **Against spam:** One network can share 20 things in one hour and 50 in one day. Texts have at most 10,000 characters. Websites are checked like all others (No. 57), and an admin can block everything.
- **It can be turned off:** With one setting (`GUEST_SHARING_ENABLED`), nobody can share something new without an account.
- **Changed on 2026-12-28:** It is on at the real site from the start, also without the check of websites (No. 57). People should be able to try VeryPlace at once, and there are only a few users at the beginning. Three things still protect visitors: the page before the website, the limits for each network, and the reports. When somebody misuses it, we turn it off with the setting.
- **Limits:** Whoever clears the data of the browser, or uses another one, cannot delete or keep the items any more. They end by themselves. Someone could take many names, but only 50 in one day and for 60 days. Someone can later choose a username that is already the name of a guest. Then `/s/raj` is not a link of `raj`.
- **Other options:** One key for the whole browser (simpler, but we could see everything that one guest shared together). A test against bots (it needs a script of another company on our pages. We can add it if spam comes). An account for everything (safer, but people cannot try it first).

### 59. How the trash works

- **What:** Deleted notes, tasks, files and bookmarks go to the trash. For 30 days, the user can restore them, delete them forever, or empty the trash. Right after day 30, we delete them for good.
- **Why not on day 60:** Nobody can use an item after day 30, so we have no reason to keep it. Our host also makes copies of the database for safety. These copies must end after at most 30 days. Then everything is really gone by day 60, as No. 17 promises.
- **In the trash:** The user cannot find, change or share the item, and gets no reminders for it. A file still takes up space until it is gone.
- **Shared links:** They stop as soon as the item is in the trash. After a restore, they work again with the same rules, as after the restore of an account (No. 43). "Delete forever" also deletes the links.
- **Files:** First the file leaves the storage, then its row leaves the database. When the storage does not answer, we try again later (No. 67). Until then, nobody can open the file.
- **What has no trash:** Short links, texts and secrets. Deleting them is final, and the page says so before. To stop a link or a text only for some time, the owner can turn it off.
- **How:** Each table has the time of the deletion, and every module looks after its own items. See [Trash](ARCHITECTURE.md#trash).
- **Other options:** One table for all deleted things (we would have to copy each item there and back, and a mistake could lose it). Links stay off after a restore (safer for someone who deleted the item because of the link, but then a deletion by mistake breaks every link that people already have). Keep the row until day 60 (more private data for longer, and no use for the user).

### 60. One module for all stored files

- **What:** A module `storage` saves, opens and deletes files for every other module. Uploads and downloads both go through our own backend. Nobody ever sees an address of the storage service.
- **Why its own module:** Shared files, profile photos and pictures in feedback all need it. If the code were a part of `files`, `account` would have to use `files`, and `files` also needs `account`. That would be a circle.
- **Why uploads go through us:** We check the size and the type of a file before anybody keeps it. We know at once if the file arrived.
- **Why downloads go through us too:** Every file keeps its right name. A straight link to ImageKit gives some files a wrong one (No. 6). A deleted or turned off file stops at once, because there is no second link that still works. The browser needs no other address, and nothing changes there when we change the service.
- **How:** Without a storage service, files are switched off, like the login with Google without its keys. Tests do not need a real service.
- **The price:** Each upload and each download uses the traffic of our own server. The free plan of ImageKit stops at 20 GB in one month, so it stays small. When it is too much, a service like R2 can give the files straight to the browser with the right name.
- **Other options:** Links that go straight to the storage service (less traffic for us, but the wrong names above, and a link still works for some minutes after the file is deleted). Upload straight from the browser (files without an owner when the browser stops halfway). Storage code inside `files` (one module less, but the circle above).

### 61. What people can upload

- **What:** Every type of file, up to 20 MB, except a web page (HTML). A web page must be in a ZIP file, and the error says so. One user can upload 200 MB in one day.
- **Why no web pages:** ImageKit saves them but never gives them back (No. 6). It is better to say it at the upload than at the download.
- **Why all other types:** A list of allowed types always misses something that people need. We never open or run a file, and the browser saves it and does not show it.
- **Why a limit for each day:** The free plan of ImageKit has 3 GB of space for all users and 20 GB of traffic in one month. Without a limit, one person could use all of it. A limit for the whole space of one user comes later.
- **How:** ImageKit tells us the real type of a file after the upload, so another name does not help. Files that the user deleted on the same day count too.
- **Programs:** People can keep a program such as `.exe` for themselves, but cannot share it (No. 63).

### 62. How people share a file

- **What:** A file is private until its owner makes a link for it. One file has one link, with the same rules as a link or a text: name, end date, password, limit for downloads, turning it off, numbers and a QR code.
- **What visitors see:** The name and the size, and then a button. With a password, they see the name only after the password, because a name such as "salary-raj.pdf" can already say too much. A download never starts by itself.
- **How the download works:** The click counts one open and gives this browser a secret address for the file. It works for 10 minutes, so a broken download can start again without using up another open. When the owner turns the link off, deletes it or moves the file to the trash, the address stops at once too.
- **Limits:** One network can open 300 shared files in one hour, which is enough for a college. One address works for 10 downloads, so nobody can use it as a free server for a file. Making links counts together with links, texts and secrets.
- **In the trash:** Visitors see that the link is turned off. After a restore, it works again with the same rules (No. 59).
- **A blocked link:** The owner keeps the private file, but cannot delete the link or make a new one for this file. Otherwise a block would end after two clicks. When the file is deleted for good, the blocked link stays, without the file.
- **Other options:** A download that starts with the first click on the link (a chat app that makes a preview would use up a download). Many links for one file (more to explain, and turning one off would not stop the others). The address of the storage service (it cannot stop at once, see No. 60).

### 63. Harmful files

- **What:** People can keep every program for themselves, but a program such as `.exe`, `.apk` or `.js` cannot have a link. A shared file also cannot get such a name later. Visitors read that the file comes from another person before they download it.
- **Why:** A link to a program is a common way to attack people, and such links would give our whole address a bad name in browsers. A device decides by the ending of the name what it does with a file, so we look at the ending too. The list starts with the types that Gmail refuses.
- **After a block:** When VeryPlace blocks a link to a file, nobody can share a file with exactly the same content, from any account. When the block was a mistake, unblocking the link is enough.
- **Reports:** People can report a file (No. 73). When the admin turns it off (No. 74), its link and every prepared download stop at once.
- **Virus scanner:** The backend can ask ClamAV about every new file. ClamAV is free and runs on our own server, so no file goes to another company. It needs about 1 GB of memory, and free hosts do not have this. So it is off until we have a larger server, like Web Risk without its key. When it is on but does not answer, we refuse the upload, because an unchecked file is worse than a second try.
- **What stays possible:** A program inside a ZIP file, and a harmful document. Only the scanner can find these. Files from before we turn it on are not checked.
- **Other options:** No programs at all (people could not keep their own installers). A service such as VirusTotal (its free version is not for products, and files would go to another company). A separate address for downloads, as Google has (safer when a browser shows files, but ours only saves them).

### 64. Space and traffic for files

- **What:** The app counts how much space and traffic all files need, and stops a little before the free plan of the storage service ends. The team gets a warning at 80% and at 95%.
- **Why:** The free plan has 3 GB of space and 20 GB of traffic in one month, for all users together. When we pass it, the service can stop everything, and then nobody gets their own files anymore.
- **Space:** Nobody can upload when 2.8 GB are used. The user reads that VeryPlace has no space right now and that the other files are safe. Files in the trash count, because they still use space.
- **For one user:** There is no limit for the space of one user. The setting `MAX_FILE_STORAGE_PER_USER` turns one on. 200 MB for uploads in one day stay.
- **Traffic:** Visitors can download 300 MB in one day from all files of one user, so one popular file cannot use up everything. Owners can download 500 MB of their own files in one day, and their uploads of this day count too. At 90% of the traffic of the last 30 days, visitors must wait, and owners still get their files.
- **Why so little for one day:** Our free server allows only 5 GB in one month for everything (No. 91). Until 2026-12-28, it was 500 MB for uploads, 2 GB for owners and 1 GB for visitors, so the files of one user could use up almost the whole month in one day. Now it is at most 1 GB. The price: the ZIP file with all data (No. 88) has at most 500 MB of files. The user can download the others on the next days.
- **What visitors notice:** When a file cannot be downloaded right now, they read it before the open counts. So nobody loses one of the opens.
- **Database:** We only warn, because the database service itself refuses more than its plan allows.
- **How we count:** Space comes from the list of files itself. For traffic, we add the size of the file when a download starts, also when it stops in the middle. So we count a little too much and never too little.
- **Other options:** Ask the storage service for its numbers (they come late, and it does not know our users). A limit for each user from the start (users would meet it before the app needs it). No limit for visitors (one shared video could close the files of everybody).

### 65. How uploads work in the browser

- **What:** The user chooses files with a button, or drops them anywhere on the page "Files". They go up one after the other, with the progress of the current one. The user can open other pages of VeryPlace while they run.
- **Why one after the other:** On a slow connection, five uploads at once all take very long, and all of them break together. Our server also has less to do at the same time.
- **Why it goes on over all pages:** A large file can need some minutes. A small message says when everything is done, on every page.
- **When something fails:** Each file says why. One wrong file does not stop the others. When there is no space or no internet, the rest waits for "Try again", because every file would fail.
- **Who can see a file:** Every row says "Only you can see it", so nobody has to guess if an upload is public.
- **The menu on a phone:** The bar has place for 4 pages. Files is one of them now, and Secrets moved into "Menu".
- **A new name:** The user can change every part of the name, also the ending. The page warns when the ending is gone, because the device then does not know how to open the file.
- **Other options:** Start again in the middle after a broken connection (needs much more code, and 20 MB are quick to send again). A preview of pictures (every view would use our small traffic, see No. 64). A library for uploads (our queue is one small file).

### 66. Sharing on the page of a file

- **What:** The owner shares a file on its own page, with one button. End date, password, name and download limit are behind "Options". After that, the page shows the link, the QR code, the numbers and the options.
- **Why on the page of the file:** One file has one link (No. 62), so a second list for shared files would only repeat the first one. The list of files says in every row who can get the file: "Only you can see it", "Shared, 3 of 10 downloads" or "Link turned off".
- **Why the options are hidden at first:** Most people only want a link. The link has a long code that nobody can guess, so it is safe without any option.
- **Downloads, not opens:** For files, the numbers and the limit are called downloads. Looking at the page of a file counts nothing, and only the button "Download file" does (No. 62).
- **Deleting:** "Delete link" and "Delete file" are two different parts of the page, and each question says what stays.
- **A program:** The user can press "Create link", and then reads why a program cannot have one (No. 63). The rule is only in the backend, so there is no second list of programs that could get old.
- **A blocked link:** The owner sees why, and can still download and delete the file.
- **Other options:** A dialog on top of the list (too small for the numbers and all options, and it has no own address). Choose the options during the upload (one more step for everybody, also for files that nobody shares).

### 67. Background jobs without an extra library

- **What:** The time of a reminder, or of a deletion, is only in the row of the task or the file itself. A small job looks again and again for what is due. We do not use JobRunr or another library for jobs.
- **Why:** A library for jobs keeps its own list of what to do and when. This is a second copy of our data. We would have to change it each time a user moves, finishes, deletes or restores something, and one forgotten place would send a wrong reminder.
- **How:** Spring starts the jobs. `DueWork` does the rest: one error does not stop the others, the waits between the tries get longer, and two copies of the backend never do the same thing. See [Background jobs](ARCHITECTURE.md#background-jobs).
- **The admin sees every job:** Each job has a name, and we save when it ran the last time and if it worked. The admin area warns when a job failed or did not run for 3 hours. The admin can start each one earlier. This is always safe, because the job only does sooner what it does anyway.
- **Failed emails:** A job sends them again for one day, with longer and longer waits. The first new try comes after 2 to 7 minutes. After that, nobody waits for the email anymore. In a very rare case, somebody gets the same email twice. This is better than no email. The admin sees only the kind of a failed email and the time, never the address or the text. We remember a given-up email for 30 days, also only with its kind.
- **The price:** Something that is due can start one minute later. We have a few lines of our own code to remember the runs.
- **Other options:** JobRunr (the second copy above, and one more thing to update). A cron job of the host (each host works in another way, and it does not know our data). A queue such as RabbitMQ (one more server to run).

### 68. What we delete by ourselves, and when

- **What:** Jobs delete what nobody can use anymore. Each one runs once an hour.

| What | When it is deleted for good |
|---|---|
| A file in the trash, with its link | after 30 days |
| An upload that broke off | after one hour |
| A profile photo that was changed or removed | after one hour |
| The content of a secret | when somebody opens it, or after its end date |
| The label of a secret, and when it was opened | 30 days after that |
| A link or a text of a guest | 30 days after its end |
| A link or a text of a user | never. Only the owner deletes it, or it goes away with the account |
| A deleted account with everything in it | after 30 days (No. 89) |
| A sign-up that nobody confirmed | after 7 days (No. 89) |

- **Why links and texts of a user stay:** The owner chose the end date and may want to open the item again. Without its row, the name would be free, and an old link could suddenly show something else (No. 45).
- **Why the label of a secret goes away:** After 30 days, nobody asks anymore if the secret was opened. A label such as "Password of the bank" is private, so we do not keep it without a reason.
- **Blocked files:** They leave the storage like all others. We keep only a checksum of the content, so nobody can share the same file again (No. 63). Nobody can get the file back from a checksum. A blocked link and a blocked secret stay, so an admin can still see and undo the block.
- **The order:** First the file leaves the storage, then its row leaves the database. The other way round, a crash could leave a file in the storage that nobody knows about.
- **Other options:** Delete expired links after some time (old links could open something new). Keep a blocked file forever (it uses our small space, and we would keep harmful content). Delete the checksum too (then the same file could come back after 30 days).

### 69. Profile photos

- **What:** A user can have a photo. The user moves and zooms it inside a square, and we keep only a new JPEG with at most 512 x 512 pixels. People see it when they share something with this user, and everybody sees it on the public profile, if the user shows it there (No. 120).
- **Why a new picture:** The file from a phone can hold the place where the photo was taken, and it can be 10 MB large. A new picture has only what everybody can see, and it usually has less than 100 KB.
- **The browser does the first part:** It cuts out the square, so the user sees exactly what will be saved. It also turns every kind of picture into a JPEG. So our server only needs to open JPEG and PNG, and never the harder kinds such as SVG or HEIC. The server still checks everything, because a browser can send anything.
- **The library `react-easy-crop`:** It moves the picture with the mouse, one finger, two fingers and the keyboard. It is small, and doing this well by ourselves would be a lot of code.
- **The photo of the Google account:** At the first login, the step for the username offers this photo. It is already chosen, and the user can take it away. We save it only when the user continues. On the profile, the user can take it later too. A login never replaces a photo by itself.
- **Limits:** One user can save 20 photos in one hour. Photos count for the space of the whole app, but a full storage does not stop them, because 1,000 of them need less than 100 MB. Their traffic is not counted, because each browser loads a photo only once. Google may send a picture with a letter for people who have no photo, and we cannot see the difference for sure. A picture that this browser cannot open does not work, for example a HEIC photo in Chrome on Windows. Safari on an iPhone can open it.
- **Other options:** Put the photo in the file library (it is not a file that the user wants to see there, and it would count for the user's own space). Show the photo directly from Google (Google would see when our users open a page). Let the storage service make it small (then the original with its hidden data would stay there). Gravatar (one more company that would learn about our users).

### 70. Who the admin is, and how the admin area opens

- **What:** One account is the admin: the one with the confirmed email from the setting `ADMIN_EMAIL`. The admin area asks for the password again, and for a code from an app on the phone. It is open only in this browser. It locks after 30 minutes without use, and after 8 hours at the latest.
- **Why a setting and not a field in the database:** A mistake in our code, or a change in the database, can then never make somebody an admin. Only a person who can change the settings of the server can do that. The email must be confirmed, so nobody becomes the admin by signing up with that address.
- **Why a second lock:** A normal login can last 30 days. Somebody who finds an open laptop, or who steals a login, still does not get in. The password alone is not enough either, because people can guess it or trick us.
- **Codes from an app (TOTP):** They work without internet, cost nothing, and no other company takes part. The key is in the setting `ADMIN_CODE_KEY`. Each code works only once, and 20 wrong tries in one day are the limit.
- **For everybody else, the area does not exist:** The pages and all addresses below `/api/v1/admin/` give the same 404 as an address that nobody has made. One rule in front of all of them checks this, so a new address cannot forget it. A test opens every address as a visitor, as a user, and as an admin whose area is locked.
- **After opening:** The login of the browser gets a new ID. If somebody has stolen the old one, it stops working. Every opening is in the security history of the admin.
- **Limits:** There is one admin. If the phone is lost, the way back is a new key in the settings. Somebody who can read the settings of the server can also read the key, but they could read the database anyway.
- **Other options:** A role in the database (a mistake could give it away, and we need only one admin). A code by email (whoever gets into the inbox can also reset the password). A passkey (a good choice, and we can add it later, but it is much more code today). A separate website only for the admin (one more app to build, host and protect).

### 71. The admin panel is a part of our website

- **What:** The admin has an own panel at `/admin`, with its own menu. Its start page shows the numbers of the whole app: users, what people share, files, space, traffic and the database. It is part of the first release.
- **Why our own panel:** The numbers are already in our database, and only our app knows what they mean. A ready-made tool would need its own login and its own access to the database, so there would be one more door to protect.
- **An own menu:** The panel looks like VeryPlace, but it has other pages. So the admin always sees where they are, and nothing for the admin comes into the pages of the users.
- **Only numbers on the start page:** It counts all users together. It shows no names, no emails and no content.
- **The numbers of now are counted when the page opens:** There are no saved totals that could be wrong. This is fast enough for the size of our first release. If it gets slow, we can keep the result for some minutes.
- **The numbers over time are saved:** Once a day, we save one small row with the totals of the day before: new users, new shared things, opens, traffic, and the size of the files and of the database. Nobody can count the space of an old day later, and users delete things. The row has nothing about one person, so it stays forever. A day starts at midnight in UTC.
- **The admin sees the size of the database and of each table, but cannot change anything there:** There is no field for own SQL, and there will never be one. One mistake in it could destroy the data of everybody, and it would show private things.
- **Logs stay where they are:** The host keeps them. The panel only has a link to them, from the setting `ADMIN_LOGS_ADDRESS`. Showing them ourselves would mean to save them a second time, and logs can hold private details.
- **Other options:** Metabase, Grafana or a ready-made admin tool (good for charts, but one more service to run and to protect). Only looking into the database by hand (easy to break something, and hard on a phone).

### 72. What users can send us, and how long we keep it

- **What:** A user can tell us about a problem, an idea or something else. We save the message with the account, the page, the size of the window, and the names of the browser and its system. The form shows all of this before the user sends it.
- **Only with a login:** We know who asks, so we can answer, and nobody can fill our database without a name. For people who cannot log in, the privacy page will show an email address (**Planned**).
- **The admin sees who sent it:** The username and the email are a part of the message, because the admin may want to answer. This is not the private content that the admin never sees (No. 71), because the user sends it to us on purpose.
- **Only the path of the page:** The rest of an address can hold a secret, such as the key of a shared secret.
- **One picture:** The user can add a screenshot. We draw it again, like a profile photo (No. 69), so hidden data in the file is gone. Only the admin can open it.
- **The picture goes away after 90 days:** It can show more than the user wanted, and it needs much more space than a text.
- **The text comes first:** The browser sends the picture after the message. When the picture fails, we still have the message, and the user sees that the picture is missing.
- **We keep a message for one year:** By then, we have solved the problem, or it is not important anymore. If the user deletes the account for good, the messages go away too (No. 89).
- **Limits:** One user can send 5 messages in one hour and 20 in one day, and 10 pictures in one hour. Pictures count for the space of the whole app, but a full storage does not stop them, because each one usually has less than 1 MB.
- **Other options:** Feedback without a login (more spam, and we could not answer). An outside tool (see No. 8). Taking a picture of the page automatically (it could show something private that the user does not notice).

### 73. How people report something that others share

- **What:** Anyone can report a link, a text, a secret or a file, also without an account. There are four reasons: spam, phishing (a page that tries to steal information), harmful, or something else. "Something else" needs a few words, for all others they are optional.
- **Two ways to the form:** A normal short link opens the website at once, so we cannot show a button there. The page `/report` asks for the link. Our own pages for visitors have a button, and the form opens above the page.
- **A report never stops a link by itself:** Otherwise a few people could stop every link that they do not like. The admin looks at it and decides.
- **We save proof:** A short link can go to another website tomorrow. So we save where it goes at the moment of the report.
- **We do not save who sent it:** No network address and no account, so nobody has to be afraid to report something. The owner never learns who it was.
- **The email is optional:** It is only for our answers (No. 74), so we delete it after the last one. We do not check if it belongs to this person.
- **The key of a secret stays with the person:** It comes after `#` in the link, and we take that part away. So the admin can block a secret after a report, but never read it.
- **When we already blocked the item**, we say so and save nothing. One more report would only be more work.
- **Limits:** One network can send 20 reports in one hour and 50 in one day, the same numbers as for sharing without an account. Many people can share one network, for example in a college.
- **We keep a report for one year:** Then we can still see if the same person shares bad things again. It stays when the owner deletes the item.
- **Other options:** Reports only with an account (most visitors have none). Stop a link after a number of reports (easy to misuse). Save the network address against misuse (the limits already need only a short time, and it is private data). An email address in place of a form (the link or the reason is often missing).

### 74. How the admin decides about reports

- **What:** All reports about one shared item are one case. A case is New, In progress or Resolved. The admin turns the item off because of spam, phishing or harm, or says that nothing is wrong.
- **One case for one item:** When 30 people report the same link, the admin reads and decides one time.
- **A new report opens a case again:** The link can go to another website now. The admin sees the earlier decisions next to it.
- **The admin sees only what every visitor can see:** The link, who shared it and where a short link goes. For a text or a file, the admin opens the public link like everybody else. When it has a password, or when it is a secret, the admin decides from the reports. This keeps our promise that the admin never sees private content (No. 71).
- **No password again to turn something off:** The admin area is already locked, and the admin can undo it.
- **We save every decision from the first day:** What it was, when, why and which admin. It goes away with the case, one year after the last report.
- **The team gets an email with numbers only**, such as "3 new reports", and at most one in 15 minutes. When 50 people report the same link, 50 emails help nobody. It holds no details, because an inbox is not as safe as the admin area. New feedback counts too.
- **People who left an email get two emails:** One says that the report arrived, and one says what we decided. They never hold the link or the details. Nobody checked the address, so a stranger could use our emails to send an advertisement to somebody else. For the same reason, one address gets only a few emails in one day.
- **The owner gets an email when the admin turns something off, or on again:** It has the reason, and says how to tell us about a mistake. The European law for online services (Digital Services Act, articles 16 and 17) asks for these emails to the reporter and to the owner.
- **A person counts more than the automatic check (No. 57):** The check removes its own block when Google does not warn anymore. When the admin turned the link off, it stays off.
- **Other options:** One decision for each report (the same work many times). Showing the content in the panel (easier to decide, but the admin would read private things). Deleting the item in place of turning it off (nobody could undo a mistake).

### 75. What the admin can see about one user

- **What:** The admin has a list of all users, and one page for each user. It shows the account (name, username, email, status, how the user logs in, and the last login), the devices that are logged in, the security history, numbers about what the user shares and saves, and what people reported.
- **Why:** When somebody asks for help, or misuses the app, we must find the account and understand what happened. Looking into the database by hand is slow, and it shows much more than we need.
- **Only numbers, never content:** The admin sees that a user has 12 links and 3 texts, but not one title, address, file name or text. This keeps our promise from No. 71. A test saves private things in every feature and fails when one of them appears in an answer.
- **Search by username, email or account ID:** A part of the email or the name is enough. Old usernames find the user too, because a report can hold an old link.
- **The lists of the top 50** show who needs the most space, and whose links people open most. So we notice misuse and high costs early.
- **No login as another user:** Some panels have this button. The admin would see everything that is private, and nobody could tell later who did what.
- **Errors in the logs have the ID of the account:** So the admin can look for the problems of one user. The email and the username never go into the logs.
- **Other options:** Showing the titles of links and texts (easier to recognize something, but they are private). Only a search without a list (more private, but nobody would notice many new accounts of a spammer).

### 76. What the admin can do with an account

- **What:** The admin can log out one device or all of them, send a link for a new password, block and unblock the account, take away a bad username, and start or stop the deletion.
- **A block stops everything at once:** Nobody can log in, all devices are logged out, and all shared links and files stop. Nothing is deleted. After the end of the block, the links work again. A spammer has many links, so stopping them one by one is too slow.
- **The user learns why:** We send an email with the reason, and the login shows it after the right password. Both say where to write (`SUPPORT_EMAIL`) when it is a mistake. The European law for online services (Digital Services Act, article 17) asks for this. With a wrong password, nobody learns that the account is blocked.
- **Only the admin can bring a blocked account back:** Deleting and restoring the account does not end the block. The email address stays taken, so the same person cannot start again with it.
- **A deletion by the admin is the normal deletion (No. 43):** The user has 30 days and gets the link to restore the account, but not when it is blocked. Nobody can remove an account at once.
- **A bad username is gone forever:** Nobody can choose it again, and links with it stop. The user chooses a new one at the next visit, also when the last change was less than 30 days ago. Then the links work with the new name.
- **The admin never sees or sets a password, and never changes an email address:** The link for a new password goes only to the address of the user. Otherwise the admin could take over an account.
- **The password of the admin again, only to block and to delete:** These two hurt a user the most. More questions would only make the admin type the password without thinking.
- **The admin cannot change the own account here.** One wrong click would lock everybody out of the admin area.
- **A history of the admin:** Every action is saved with who, what, when and why, and also when the admin opens the page of a user. It stays for one year, and no page or address can change it. The action and its entry are saved together, so one never exists without the other.
- **Other options:** Turning off every link in place of the account (the user makes new ones). Removing an account at once (nobody could undo a mistake). Deleting old entries by hand (then the history proves nothing).

### 77. The text editor for notes, and a safe format

- **What:** Notes have a text editor made with Tiptap 3: headings, bold, italic, underline, strike, code, lists, checklists, quotes, lines and links. We use only its free parts (MIT license).
- **Why:** A text editor in a browser is hard to build, above all on phones and for languages such as Hindi. Tiptap is built on ProseMirror, which many products have used for years. It has no look of its own, so it fits to our design.
- **Never HTML:** The browser sends the text as JSON, with a name for each part. The server builds a clean copy out of the parts that it knows, and refuses everything else. So a note can never hold a script, also when somebody sends it without our website.
- **Links only to `http`, `https`, `mailto` and `tel`:** Other addresses, such as `javascript:`, can run code.
- **The website and the server have the same list of parts.** A new part must be added in `note-extensions.ts` and in `NoteReader`.
- **Size:** One note has up to 100,000 characters, about 40 pages. A longer one would make typing slow.
- **Not now:** Pictures in a note, and old versions of a note. Both are planned for later.
- **Other options:** Markdown (small and simple, but many people do not know the signs). Lexical (also good, but we would have to build more parts by ourselves). Saving HTML (the usual way to get a security hole).

### 78. Notes save by themselves, and never overwrite another text

- **What:** There is no button to save. A note saves about one second after the last letter, and at least every 10 seconds for somebody who writes without a break. The user always sees if everything is saved.
- **Two devices:** Each saved text has a version. When another device saved a newer one, we do not overwrite it. The user chooses: take the new version, or keep the own text as a second note. So no text is lost, and nobody has to compare long texts word by word.
- **No connection:** A text that is not saved yet stays in this browser, and goes to VeryPlace as soon as it can. It also survives closing the tab. After saving it is deleted here, and after a logout too, because other people may use the same computer. The logout first saves what it can, and asks when a text is still not saved.
- **The browser chooses the ID of a new note.** So the first letter never waits for the server, and the same note cannot arrive two times.
- **Deleting has "Undo":** A deleted note goes to the trash (No. 59). Right after it, one click brings it back, so we do not need to ask before.
- **Other options:** Putting two texts together by a program (needed when people write together, but too much for one person, and the result can be wrong). The last text wins (simple, but it loses work without a word). Locking a note that is open somewhere else (a forgotten tab would lock it for ever).

### 79. Folders and tags for notes

**The folders became collections (No. 99). What this says about tags is still true.**

- **What:** A note is in one folder or in none, and can have up to 20 tags. There are no folders inside folders.
- **Why:** With folders in folders, people forget where they put something. One level is easy on a phone too.
- **Deleting a folder never deletes a note.** Its notes stay, without a folder. A note from the trash goes back to its folder when it still exists.
- **Names:** A user has each name only once, and capital letters do not matter. "Travel" and "travel" would look like a mistake.
- **One list of tags for the whole account:** Bookmarks will use the same tags. So `goa` finds everything about a trip, and nobody has to write the same tag again for each kind of item.
- **Limits:** 200 folders and 500 tags for one user. Nobody needs more, and the whole list loads at once.
- **Other options:** Folders in folders (for thousands of notes. The search helps more). A note in many folders (then a folder is the same as a tag).

### 80. How the search in notes works

- **What:** The search finds notes that have all typed words, in the title or in the text. The beginning of a word is enough, so `mum` finds "Mumbai". Notes with all words in the title come first, and then the ones that changed last.
- **Why:** This is what people know from other apps. It needs no new service, because PostgreSQL can do it (No. 5).
- **All languages work the same way.** We use the setting `simple`, which keeps every word as it is. The settings for English also find "run" for "running", but they do nothing for Hindi and Gujarati.
- **It does not correct typing mistakes.** Results for a word that nobody typed confuse more than they help, as long as people have a few hundred notes.
- **Never in the trash**, and never in the notes of another user.
- **The words are private too.** Our app never logs them, and they are not in the address of the page, because the history of a browser keeps addresses.
- **Other options:** `LIKE` (also finds the middle of a word, but has no order and slows down with long notes). A search service such as Elasticsearch or Meilisearch (corrects mistakes, but it is one more server with a copy of all private notes).

### 81. One list of tasks with views

- **What:** All tasks of a user are in one list. The user looks at it with views: open, today, upcoming, overdue and done. Tags and four priorities (none, low, medium, high) make a long list shorter.
- **Why:** Most people have some dozens of tasks. One list needs no work before the first task, and nobody has to remember in which list something is.
- **The tags are the same as for notes** (No. 79), so everything about "Travel" has one tag.
- **A new task has no priority.** Most people do not want to choose one each time, and then the few important ones are easy to see.
- **A done task is not deleted.** It moves to the view "done", and can open again.
- **The description is plain text** of up to 5,000 characters. For more, there are notes.
- **Other options:** Several lists or projects (good for teams, but more to manage for one person). A board with columns (nice to look at, but hard to use on a phone).

### 82. Due dates, reminders and time zones

- **What:** A task can have a day, and a time only when the user wants one. It can have one reminder: when it is due, 1 hour before, 1 day before, or at a time that the user picks. A new task has none.
- **The due date is saved as the user wrote it**, without a time zone. So "9:00" stays 9:00 on a journey. Only the moment of the reminder is an exact time.
- **The account has one time zone.** The first browser sends its own, and the user can change it in the settings. After a change, all reminders move with it. We do not change it by ourselves when somebody travels, because reminders would then come at surprising times.
- **"Overdue" starts the next day.** A task for today at 9:00 is still in "today" at 10:00, because most people do it later on the same day.
- **Without a time, a reminder counts from 9:00 in the morning.** Midnight would be correct, but it helps nobody.
- **Other options:** Save every due date as an exact moment (simple, but a task for Friday becomes a task for Thursday after a flight to the west). A time zone for each task (needed for meetings with other people, but not for tasks).

### 83. Reminders come by email

- **What:** A reminder is an email with the title of the task and a button that opens it. All tasks with the same moment are in one email.
- **Why:** Everybody already has email, and it works on every device without an app. A message inside VeryPlace can follow later (it is **Planned**), and uses the same module `notification`.
- **Only the title is in the email, never the description.** Emails stay in mailboxes for years, and our email account keeps a copy of each one.
- **Limits for each day:** 20 emails for one user, and 300 for all users together. Our Gmail account may send about 500 emails for each day (No. 22), so there is always room for a login or a new password. When we have more users, a real email service comes first, and then higher limits.
- **A reminder can come up to 12 hours late**, for example when the email service has a problem. After that it helps nobody, so it does not come anymore. The task shows as overdue.
- **We remember what we sent for 90 days**, only with the ID and the moment. So nobody gets the same reminder two times, also after a crash.
- **A job looks every minute**, so the server must always run. A free plan that sleeps without visitors cannot send reminders.
- **Other options:** Push messages from the browser (faster, but the user must allow them on each device, and iPhones need an installed app). SMS (costs money for each message).

### 84. The title of a bookmark comes from the website

- **What:** The user only pastes an address. We save it at once, and our server opens the website in the background to read its title and its description. When the website does not answer, we show the address, such as `bbc.com/news`.
- **Why:** Most people do not want to write a title, and a list of addresses is hard to read.
- **The words of the user always win.** A title or description of the user is never replaced. With an own title, we do not open the website at all.
- **Every website only once:** Who saves the same address again sees the bookmark that is there already. Two equal ones help nobody.
- **How we open websites safely:** Only public websites, never a computer inside our own network. At most 10 seconds and 1 MB. We read only the text and never run the code of the website. The rules are in [ARCHITECTURE.md](ARCHITECTURE.md#bookmarks).
- **Two libraries for it:** Apache HttpClient, because we can tell it which computers it may reach, and the client in Java cannot do this. jsoup, because it reads broken pages like a browser does. Reading HTML with our own code would be full of mistakes. Both are free, old and used by very many projects.
- **What can go wrong:** A link that works only once, such as for a new password, is used up by our visit. Nearly nobody saves such a link as a bookmark, and an own title prevents the visit.
- **No small pictures of websites for now.** Loading them in the browser would tell each website, or a service such as the one of Google, what our users save.
- **Other options:** The browser of the user reads the title (websites do not allow this). A service for previews (costs money, and it would see every address that our users save).

### 85. Folders and tags for bookmarks

**The folders became collections (No. 99). What this says about tags is still true.**

- **What:** Both work exactly like for notes (No. 79): one folder or none, up to 20 tags, and no folders inside folders. Deleting a folder never deletes a bookmark.
- **Why:** Who knows it from the notes has nothing new to learn.
- **Bookmarks have their own folders.** "Recipes" with 40 websites and "Recipes" with 3 notes are different lists, and each page shows only the folders that it can use.
- **The tags are the same everywhere.** `goa` finds the notes, the tasks and the bookmarks of a trip.
- **Other options:** The same folders for everything (then a folder on the notes page often looks empty, because it has only bookmarks).

### 86. What the trash shows, and "Delete forever"

- **What:** One list has the deleted notes, tasks, bookmarks and files together, the last deleted first. It shows only the name of each item, and how long the user can still restore it.
- **Why only the name:** The trash is for getting something back. To read or change an item, the user restores it first. So there is no second way to the content that we must protect.
- **Restore:** An item comes back with its tags, and to its place in every collection that still exists. A bookmark does not come back when the user saved the same website again, because every website is there only once (No. 84). The page says so.
- **"Delete forever" is final.** Nobody can undo it, also not our team. The website asks before.
- **Space for files:** A file in the trash still uses space. "Delete forever" gives the space back to the user at once. The content leaves the storage within about one hour, and until then nobody can open it.
- **The 200 MB of one day (No. 61) do not come back.** Otherwise somebody could upload and delete all day long, and use up our storage service.
- **A blocked file stays blocked** (No. 68). Its link does not work after a restore, and nobody can share the same content again after "Delete forever".
- **Other options:** A trash on each page (the user must remember where the item was). Show the whole item in the trash (more pages, and more ways to the content). Delete the content of a file while the user waits (slow, and an error of the storage service would be a problem of the user).

### 87. One search for everything

- **What:** One box finds notes, tasks, bookmarks, files, links, texts and secrets. The rules are the same as in notes (No. 80): all words must be there, the beginning of a word is enough, and mistakes are not corrected. Items with all words in their name come first, and then the newest.
- **Each module searches its own items.** The module `search` only puts the results in one order. So no module reads the tables of another one, and a new kind of item joins with one small class.
- **What it looks in:** the title and the text of a note, a task, a bookmark and a shared text, and the address of a bookmark and a link.
- **Files only by their name.** Reading the text inside a PDF or a picture needs a new service, and most people remember the name.
- **Secrets only by their label.** The browser locks the secret itself, so we cannot read it (No. 54).
- **Never in the trash**, and never the items of another user.
- **The words stay private.** They are not in the address of the page and not in our logs. They also go to the backend inside the request and not in its address, because many servers write every address into a log.
- **Other options:** A search service (see No. 80). One table with a copy of the words of all items (faster for a million items, but every module must keep the copy right, and a mistake would show deleted things).

### 88. Download all my data as one ZIP file

- **What:** A user can download everything in one ZIP file: the account, the photo, the security history, notes, tasks, bookmarks, files, links, texts, the labels of secrets, and the messages to us with their pictures.
- **Why:** The data belongs to the user. People trust an app more when they can leave it, and the law asks for it in many countries. It also makes a good backup before somebody deletes the account.
- **Formats that other apps can open:** Notes are Markdown. A note can be in several collections, but it is in the ZIP only once: a line on top names its collections. Bookmarks are one HTML page that every browser can import, and each one is in the folder of its first collection. `collections.json` says what is in each collection, and in which order. Texts and files are normal files. The rest is JSON. A README in the ZIP explains all of it.
- **The trash is not in it.** A user can restore an item first. Secrets are only there with their label, because we cannot read them (No. 54).
- **We never save the ZIP.** We make it while the user downloads it. So there is no second copy that somebody could steal, and nothing to delete later. The price: the browser does not know the size, and a download that breaks starts again from the beginning.
- **The proof:** The user types the current password first, or the username when there is no password, like before a deletion (No. 43). So nobody can take everything from an open laptop. It counts for 10 minutes, only on this device, and the security history shows it.
- **Limits:** 5 times in one day. The files count for the traffic of the user (No. 64). When it is used up, the rest of the files is missing, and a text in the ZIP names them.
- **Other options:** Make the ZIP in the background and send an email with a link (we would keep a copy of everything, and the link would open it for everybody who has it). One JSON file for everything (a user cannot read it). An own download for each kind (many clicks, and people forget one).
- **Date:** 2026-12-28

### 89. Remove an account for good

- **What:** 30 days after a user deleted the account, a job removes it with everything in it. Nobody can bring it back. The job runs once an hour.
- **Everything at once:** All data and the username go in one step. So nobody can take the username while an old link with it still works. The files leave our storage a little later, and nobody can open them in this time.
- **A sign-up that nobody confirmed goes after 7 days.** Somebody may have typed a wrong email, and then its real owner could not sign up in a normal way. A new sign-up or a new link starts the 7 days again.
- **The admin can do it at once** with "Delete for good now", for example when somebody asks us by email. Only for an account that is deleted already, so it always needs two steps. The admin types the own password and says why.
- **What stays, and why:** Reports and our decisions about them, and the history of the admin, for one year (No. 74 and No. 76). Banned usernames, and the checksums of blocked files, so harmful content cannot come back. How much a user uploaded and downloaded, for one day and 30 days. All of this has only the ID of the account, and no name or email.
- **Blocked links go away too.** Nobody can open them, and without the account there is nothing left to unblock.
- **No last email:** We told the user the day when the account was deleted. After that day, we have no reason to use the address again.
- **Other options:** One step for each kind of data (after an error, a half of the account would stay). Keep the empty account and only remove the name and the email (easier, but it is not what we promise). Ask the admin before each one (nobody would do it for years).
- **Date:** 2026-12-28

### 90. The pages to leave

- **What:** The settings have "Download my data" and "Delete my account". The deletion has its own page. It says what happens, offers the download, and asks for the password only at the end.
- **Why an own page:** It is a large step, so people need the time and the space to read. A small window over the settings would hide the download behind it.
- **After the deletion:** All tabs of the browser are logged out, and a page says that the email with the way back is on its way. It has no name and no date, because nobody is logged in anymore.
- **Date:** 2026-12-28

### 91. The first real site runs on free plans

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

### 92. How we see if VeryPlace works for people

- **What:** The admin panel shows how many new users save or share something on their first day, how many come back in the next 7 days, how often people open shared links, and how fast we decide about reports.
- **Why:** The number of sign-ups alone says little. Many people try an app one time and never come back.
- **What we save for it:** Only one new thing: the last day on which a user opened VeryPlace. No time, no page and no list of days. Each new day replaces the one before. The user finds it in the download of all data.
- **How:** A job counts the users of each day, and saves only the two totals. The admin never sees the day of one user.
- **What it cannot say:** Our days are in UTC. Somebody who signs up shortly before midnight in UTC and stays a little longer counts as "came back".
- **Other options:** A tool such as Google Analytics (it would see every page of our users, and needs a cookie banner). Counting only users who save something new (people who only read their notes come back too). The times of the logins (most people stay logged in for weeks).
- **Date:** 2026-12-28

### 93. The privacy policy and the terms

- **What:** Two public pages, `/privacy` and `/terms`, in easy English and written by us. Each one starts with the most important points. The footer, the sign-up, the login with Google, sharing without an account and the settings link to them.
- **At least 18 years old:** Younger people need the checked permission of a parent in some countries, for example in India. The user agrees with the sign-up. There is no field for the birthday, because it would be one more private thing to save.
- **No question about cookies:** We have only the two cookies that the login needs, and no tracking.
- **We are honest about notes:** Only secrets are locked in the browser. The policy says that somebody with access to the database could technically read a note.
- **Who runs VeryPlace:** The name, the country and the email are settings of the website (`OPERATOR_NAME`, `OPERATOR_COUNTRY` and `CONTACT_EMAIL`), because this repo is public and other people can run the code too. Vercel does not build the real site without them.
- **One text, one place:** The times in the policy are the same as in [What We Keep, and How Long](ARCHITECTURE.md#what-we-keep-and-how-long). Whoever changes what we save also changes the policy.
- **Complaints:** The terms name the person who takes care of complaints. They promise an answer within 24 hours and a solution within 7 days, because the law of India asks for this.
- **Not checked by a lawyer:** A person who knows the law should read both texts before many people use VeryPlace.
- **Other options:** A text from a generator (long, hard to read, and it says things that are not true for us). A box to tick at the sign-up (one more step, and the sentence next to the button says the same).
- **Date:** 2026-12-28

### 94. Journeys in a real browser with Playwright

- **What:** A few tests walk through the whole running app in Chrome, like a user: sign up, forget the password, delete the account and come back, write a note, share a link, a text and a secret. GitHub runs them after it started the app in Docker.
- **Why:** Our other tests look at one part. They cannot see a problem between the browser, the website, the backend, the database and the emails.
- **Only the important journeys:** They are slow, and they break easily when a text changes. The rules of each feature stay in the backend and frontend tests.
- **How:** Each journey makes its own users and reads its emails in the test inbox. So all journeys can run at the same time, on every running app.
- **Other options:** Cypress (it cannot work well with two users in one test). Only trying by hand (we would forget it).
- **Date:** 2026-12-28

### 95. Who tells us when something is wrong

- **What:** UptimeRobot (free) opens `/api/v1/status` through the website every 5 minutes. It writes an email when the answer is not `OK`.
- **Why:** One address checks the website, the backend, the database and the work in the background. It also keeps the free server awake (No. 91).
- **No Sentry and no log service for now:** Both would get data about our users, and we would have to name them in the privacy policy. Render keeps the logs for 7 days, and the admin area shows failed jobs and emails. When we cannot find a problem with this, we look again.
- **What it cannot see:** An error that only one browser shows. The user can tell us with "Send feedback".
- **Other options:** An email from our own app (it does not come when the app or the emails are the problem). GitHub Actions as a clock (it often starts late).
- **Date:** 2026-12-28

### 96. Our own backup every night

- **What:** A job in a second, private GitHub repo copies the database every night, locks the copy, and deletes it after 30 days. A script puts a copy into a new, empty database. How to use both is in [OPERATIONS.md](OPERATIONS.md#backups).
- **Why:** The database is on a free plan without support. When the account or the service has a problem, we need a copy at another place.
- **Locked:** The job has only the key that locks. The key that opens a copy is not at GitHub, so a stolen GitHub account does not give away the data of our users.
- **30 days:** After that, deleted things are gone from the copies too (No. 17 and No. 59).
- **No secrets in a copy:** A secret opens one time. If it came back from a copy, somebody could open it again.
- **What is missing:** The files of the users have no second copy. They would need 3 GB at another service, and the download would use up the traffic of a whole month. We look again when we pay for the storage.
- **At most one day is lost.** For less, we would need a paid database.
- **Other options:** Only the backups of the database host (they are gone together with the account). A backup on the computer of the team (somebody has to think of it).
- **Date:** 2026-12-28

### 97. Fast pages that work for everybody

- **What:** A test in the browser opens the public pages and the main private pages, in light and dark. It fails when a page loads too much code, or when axe finds a problem for people who use a keyboard or a screen reader.
- **The limits:** 470 kB of code for a public page and 640 kB for a private page. Today they need 203 to 430 kB and 566 to 582 kB.
- **Why:** Pages get slow in small steps that nobody sees. We measured with a slow phone and a slow connection: the main pages show their content after about 1 second. This should stay so.
- **What axe cannot see:** If a text is easy to understand, or if the order of the parts makes sense. We still try new pages with the keyboard.
- **No cache service:** We found no slow question to the database that a cache would solve. Redis would be one more service to run, to pay for and to keep safe. We look again when the numbers show a problem.
- **Other options:** Lighthouse in GitHub Actions (its points change from run to run, so the check would fail without a reason).
- **Date:** 2026-12-28

### 98. Two addresses that show where a problem is

- **What:** `/api/v1/health` shows how our server is doing. `/api/v1/health/services` really asks the database and the file storage, and shows which one is down.
- **Why:** `/api/v1/status` (No. 95) says only that there is a problem. With these two, the team finds the place in seconds.
- **Open for everybody:** The login needs the database. With a login, the address would not work when we need it most. So the answers never have a secret, an address or an error text.
- **Not too many questions:** The answer of the services is kept for 30 seconds. So nobody can use the address to make the database or ImageKit slow.
- **Other options:** Only in the admin area (away together with the database). The health page of Spring with all details (it shows more than strangers should see).
- **Date:** 2026-12-28

### 99. Collections connect everything

- **What:** A collection holds everything about one topic: notes, files, bookmarks, tasks, short links and texts. People share the whole collection with one link, or one single thing.
- **Why:** Short links, notes, bookmarks and files are good tools, but they stand next to each other. For each one alone, people already have another website. Together in one place with one link, they are something new.
- **For everybody:** We do not build for one group, such as students. A trip, a course or a project are only examples.
- **One level:** No collection inside a collection, for the same reason as No. 79.
- **One thing can be in several collections.** Then a file can be in "Documents" and in "Trip to Goa" without a second copy. Taking it out never deletes it.
- **In place of folders:** Two ways to group things would confuse people. The folders of notes and bookmarks became collections, and folders with the same name became one. Tags stay. Nobody lost a folder, also not somebody with more than 200 of them.
- **Private things:** One thing can stay private in a shared collection. Otherwise people would need a second collection only for their passport number.
- **No secrets:** Only the browser has the key of a secret (No. 54), so nobody could open it from a collection.
- **Other options:** Keep folders and add collections next to them (nobody knows which one to use). Sharing a tag (a tag is easy to add by mistake, and then something private is public). One place for each thing (easier to explain, but people would need copies).
- **Date:** 2026-12-29

### 100. Who can open a thing, and what they can do

- **What:** The owner chooses who can open a thing: only me, people I add, or anyone with the link. For people and for the link, the owner chooses "Can view" or "Can edit". Later, "Can add" follows.
- **Why:** Many people know this from Google Drive, so there is nothing new to learn.
- **To edit, people need a login, also with a link.** So we always know who changed something, and we can stop somebody who destroys things.
- **Without an account, people can only look and add a few things.** The owner has to switch it on and accepts each thing first, so nobody can put something bad into a shared collection. There are limits for one day and for the size of files.
- **A shared note is always up to date.** People see the latest text, not a copy from the day when it was shared.
- **Only the owner gives access.** An editor cannot share further, delete for good or change the link. So the owner always knows who can see a thing.
- **The highest right counts** when somebody has access in two ways, such as directly and through a collection.
- **Rules of a link** (password, end date, open limit) stay as they are (No. 45). They are only for the link, not for the people in the list.
- **Invitations:** By username or email. The email holds no text of the owner, because strangers could use our emails for advertising. The owner does not learn if an email has an account.
- **Before others can edit:** A note needs older versions first, so the owner can always bring a text back.
- **No live writing together:** Two people are like two devices today (No. 78). Nobody overwrites the other one, and the second one chooses. Writing at the same moment needs much more code, and a server that stays connected to every browser.
- **Other options:** Editing without a login (nobody knows who did it). Editors who can invite others (the owner loses the overview). A role for comments (a good idea for later).
- **Date:** 2026-12-29

### 101. Everything in a collection belongs to its owner

- **What:** When other people make something in a collection, it belongs to the owner of the collection and uses the space of the owner. When they add a thing that they already have, a copy goes in, and their own stays private.
- **Why:** Nothing disappears when somebody leaves or deletes the account. Every thing has exactly one owner, so the rules for access, the trash, the download of all data (No. 88) and the end of an account (No. 89) stay simple.
- **The page says it before** somebody adds the first thing, and shows "added by" next to it.
- **Limits:** Other people can use up the space of the owner. So the owner sees who added what, and can stop it at any time.
- **Other options:** Each thing stays with the person who made it, as in Google Drive (a collection gets holes when somebody leaves). Two owners (nobody knows who can delete it).
- **Date:** 2026-12-29

### 102. What we do not build now

- **What:** No calendar, no connected apps, no notifications from other apps, no password vault, no assistant, no extension and no apps for phones or computers for now. The list with the reasons is in [PRD.md](PRD.md#not-now).
- **Why:** Each one is a large product of its own, and none of them makes collections or sharing better. With a small team, we do one thing well.
- **How:** A new feature must make it better to put things together, to find them or to share them. If it does not, it waits.
- **When we look again:** When many people use VeryPlace and ask for it.
- **Date:** 2026-12-29

### 103. Voting and sharing the work in a collection

- **What:** People can vote on the things of a shared collection, answer a question, take a thing ("I'll take this"), and get work from the owner. A thing is open, taken or done, and the owner can check finished work first.
- **Why:** A group decides in a chat today, and 50 messages later nobody knows the result. The things are already in the collection, so the decision and the work belong there too. A short link or a file folder cannot do this.
- **No new right:** Who can open a thing and has a login can also take part, or only the people in the list. The owner chooses it. A fourth right next to view, add and edit (No. 100) would make every share box harder to understand.
- **Voting and work need an account.** So one person has one vote, and we can remind people of their work. Somebody without an account can look, and a tap on "Vote" leads through the sign-up to the vote.
- **Votes without names,** when the owner allows it: Nobody sees who chose what, also not the owner. The result appears only when 3 people have voted, because with 2 votes everybody knows it. We must know who voted, so nobody votes twice. When the vote ends, we delete this and keep only the numbers.
- **Wish lists keep their secret:** The server never tells the owner who takes a present: not on the page, not in the numbers, not in an email and not in the download of all data.
- **It stays small:** For friends, families and group projects, not for companies. No hours, no reports, no points and no comparison of people.
- **Other options:** Only hearts (not enough to find a day). A vote with only a name (easier for friends, but one person can vote again in every browser). Work only for tasks (a wish list has websites, and a trip has files to bring).
- **Date:** 2026-12-29

### 104. The owner is the admin of a collection

- **What:** The owner decides everything about a collection: the people and what they can do, the links, what others may add, votes, work, and what is deleted. One page has all of it.
- **Why:** In a small group, one person has to be able to say how it works. With several admins, people must learn who may do what.
- **Closed for the owner too:** Votes without names, who takes a present from a wish list, the email of a person who was added by username, and private things of other people.
- **Removing somebody:** The access ends at once. Open work is open again, and the things that this person added stay. The owner can delete them together. When a link is open, the page says that this person can still use it.
- **Close for all:** One switch stops all access, and nothing is lost. This is better than deleting everything and starting again.
- **Handing over:** Everything in a collection belongs to its owner (No. 101). So a group would lose it when the owner deletes the account. The owner can give the collection to another person, who has to accept it. Private things stay with the old owner. A wish list cannot be handed over, because the old owner would learn its secret.
- **Up to 50 people** in one collection.
- **Other options:** Several admins (we look again when groups ask for it). The oldest member becomes the owner by itself (somebody would get things and use space without a yes).
- **Date:** 2026-12-29

### 105. Sharing notes and bookmarks

- **What:** A note can have a link, with the same rules as a text. A bookmark gets a normal short link to its website.
- **A shared note always shows the latest text.** People share a plan or a list and then go on writing. The page of the note says clearly that it is shared. A fixed copy would need a new link after each change.
- **A visitor sees only the title, the text and the time of the last change.** The folder, the tags and the pin stay private. In the trash, the link is closed. After a restore, it works again.
- **"Only me" turns the link off and does not delete it.** When the user shares again, the old link works again, also a printed QR code. "Delete link" is separate.
- **A bookmark does not know its link.** "Share" looks for a link of the user to the same address, and makes one if there is none. The link works on its own, so it stays when the bookmark is deleted.
- **How:** `shared_items.content_id` is the ID of the note. `sharing` reads the note through the interface `SharedNotes`, as it does for files.
- **Other options:** A copy of the note at the time of sharing (people would see an old text and not know it). The link in a column of the note, as for files (then a note could never have two links without a big change).
- **Date:** 2026-12-29

### 106. One visit to a shared collection

- **What:** Somebody who opens a shared collection can look at everything in it for up to 24 hours. This counts as one open, and the password is asked one time.
- **Why:** A collection has many parts. Without this, one person who reads five notes would count five times, use up the open limit, and type the password again and again.
- **How:** The browser gets a random key for this visit, and we save only its hash. The key says nothing about the person. For each part, the server checks again that the link is still open.
- **It ends at once** with "Only me", when the link or the collection is deleted, when VeryPlace blocks it, and when the owner changes the password.
- **Other options:** A cookie (visitors would need a new entry in the cookie list, and two collections would get in each other's way). Everything in one answer (slow for 500 things, and a file cannot be in it).
- **Date:** 2026-12-29

### 107. What visitors of a collection see

- **What:** Everything that is not private, with only what they need: the text of a note, the name and size of a file, the address of a website, and the title, text, due date and "done" of a task. Never tags, priorities, or in which other collections a thing is.
- **New things are visible at once** in a shared collection. The page says this before the owner adds something, and "Keep private" is one click away. The other way, new things would be missing for the visitors, and the owner would not know it.
- **The name of the owner is hidden** until the owner switches it on for this collection. So nobody shows a name by accident.
- **A short link inside keeps its own password and end date.** Otherwise a collection would be a way around them.
- **Bad things stay hidden:** programs, blocked links, and websites that Google warns about. The owner reads why, and visitors do not learn that something is missing.
- **Date:** 2026-12-29

### 108. Steps, and the words of the website

- **Steps:** The owner can turn a collection into steps. Each person ticks off the own ones, and nobody else sees it, also not the owner. Without an account, only the browser remembers it. This is not the same as "done" of a task, which everybody sees.
- **The main sentence** of the website is "Put anything together. Share it with one link.", because it says in a few words what people can do here. The tagline "The very place for everything." stays.
- **"Home" in the menu:** The first page after the login was called "Dashboard". "Home" is easier to understand, and this page has the one box now.
- **Date:** 2026-12-29

### 109. One place decides what a person can do

- **What:** A person can view or edit a collection or a note of somebody else, and view a file. The module `access` works out the right, and all other modules ask it.
- **An editor can change** notes, tasks and bookmarks, and the order and headings of a collection. The name, the switches and the link of a collection stay with the owner.
- **Files, texts and short links can only be viewed.** A new content would come from another person, but the link still has the name of the owner.
- **For the owner only:** tags, reminders, the pin, the link, the trash, and in which other collections a thing is. Other people do not see them.
- **"Can add" is ready in the database**, and nobody can choose it yet. It comes together with things that are added without an account.
- **Why one place:** A rule in every module is easy to forget once, and then strangers read private notes. Now one test tries every address of the API with every right.
- **Other options:** The right as a column of each thing (a thing in three collections would need three answers). A permission service from outside (one more server, for a few simple rules).
- **Date:** 2026-12-30

### 110. Old versions of a note

- **What:** While somebody writes, we keep about one text for each 10 minutes, for 30 days, up to 50 for each note. The owner can read them, bring one back, and delete them.
- **Why:** Other people can change a note now. The owner must be able to bring a text back.
- **Not every save:** A note saves itself every few seconds. All of these texts would fill the free database, and nobody finds the right one in them.
- **A large loss is kept at once**, also after one minute, because this is when people look for an old text.
- **A text that somebody else replaced is thrown away last.**
- **Only the owner sees them.** An old text can hold words that were deleted before the note was shared. The window says this too.
- **Other options:** Only the changes between two texts (less space, but one mistake breaks all later texts). Versions for ever (more space, and people do not expect that deleted words stay).
- **Date:** 2026-12-30

### 111. Invitations by username and email

- **What:** The owner adds people by username or by email. A person with an account sees the thing on the page "Shared" at once. Everybody else gets one email, and can open the thing after a login with exactly this email.
- **The owner never learns if an email has an account here.** The list, the answer and the email are the same in both cases. The name appears after the person opened the thing.
- **An invitation by email waits 30 days.** Then we delete the address. Nobody gets a second email from the same person in this time, also not for another thing.
- **The email has no words of the owner:** no message, no name of the thing, and the username in place of the name. Otherwise people could send advertising with our emails.
- **Limits for each day:** 20 emails for each user, 5 in the first week of an account, 3 for each inbox, and 100 for all users together. Our email service sends 300 a day, and reminders and new passwords need them too. For somebody with a username, a missing email is no problem, because the thing is on their page.
- **A person can remove a thing from the own list, and block the owner.** From then on, nothing of this owner arrives, and the owner does not learn it.
- **Other options:** A list of contacts (people would see who uses VeryPlace). A yes from the person before a thing appears (one more step for friends, and blocking already helps against strangers).
- **Date:** 2026-12-30

### 112. A link that lets people edit

- **What:** The owner of a note or a collection can switch on "People with the link can edit". It is never on by itself.
- **Only with a login.** After "Edit", the person is in the list of the owner, with the words "came with the link". So the owner always knows who can change something.
- **Removed is removed.** Somebody whom the owner removed cannot come back with the same link.
- **When the owner switches it off,** people who came in this way still have access. The owner sees them in the list and can remove them there.
- **How:** The shared page gives the browser a key for this visit. The browser sends it once after the login, in a header and never in an address.
- **Other options:** Edit without an account (nobody would know who deleted something). A second link only for editing (two links are easy to mix up, and then the wrong one is in a group chat).
- **Date:** 2026-12-30

### 113. "Shared by me" shows everything that is open

- **What:** One page shows every collection, note and file that somebody else can open, and how: through people, through a link, or both. "Close" ends it for everybody with one click.
- **Closing deletes nothing.** The people and the link stay, and "Open again" brings back exactly what was open before.
- **Short links and texts** are only a number there. They are public from the start and have own pages.
- **Why:** People forget what they shared one year ago. Nobody should have to open every thing to find out.
- **Date:** 2026-12-30

### 114. Several people in one collection

- **What:** Everything new in a shared collection belongs to the owner of the collection, and says who added it. The page says this below the box, before somebody adds the first thing.
- **An own thing goes in as a copy.** The original stays private, and later changes of one do not change the other. There are copies of notes, tasks, bookmarks and files. A short link or a text has an address with the name of its owner, so nobody else can add one.
- **Whose space:** A new file uses the space of the owner. One other person can use at most a quarter of it, over all collections of this owner together. So nobody can fill the space of a friend.
- **An editor can take a thing out, but not delete it.** "Undo" brings back the own click, also for an editor.
- **Two people in one note** are like two devices (No. 78): nobody overwrites the other one, and the second person chooses. The note says who it was.
- **When somebody leaves,** the things stay. After the account is gone, "Added by" says "somebody who left".
- **Other options:** Things that belong to the person who adds them (they disappear when this person leaves). Writing together live, as in Google Docs (a very large change, and a server that is always connected to every reader).
- **Date:** 2026-12-30

### 115. A short history of a collection

- **What:** The owner sees who added, changed or took out something, and when, for 90 days. "Put back" brings a thing back to its old place.
- **Never the words.** The history has only the person, the kind and the ID of the thing. The name comes from the thing itself, so a deleted thing has no name there.
- **Not every save:** The changes of one person in one thing are one line for each hour.
- **Only the owner sees it.** Between friends, a list of everything that a person did feels like control.
- **Why:** The first question after a mistake is "who took this out, and how does it come back?".
- **Other options:** A history of every word (old versions already do this for notes). A list for everybody in the collection.
- **Date:** 2026-12-30

### 116. One page for the owner of a collection

- **What:** "People and history" has the people, the link, a switch that closes the collection for everybody else, and the history. People who can edit see only a list of who is there.
- **Removing somebody asks only when there is something to choose:** delete what this person added, and turn off the link. A removed person could still use an open link like everybody else, so the question says it.
- **"Also delete" means the trash of the owner,** so also this can be undone for 30 days.
- **No empty switches.** Votes, work and adding without an account come with their own tasks, and get their switch there.
- **Other options:** Everything in the share window (too long for a phone). A role "admin" for other people (harder to understand, and groups of friends do not need it).
- **Date:** 2026-12-30

### 117. Reports about things that only some people can open

- **What:** Everybody who can open a collection, a note or a file of somebody else can report it, also when it has no link. The admin sees who the owner is, the kind, and the words of the reports. Never the name or the content.
- **Why:** An invitation can be spam or harmful, and there may be no public link to report. But the admin must never see private content (No. 74).
- **How:** The report needs details, because the admin has nothing else. "Turn off" ends the access of everybody except the owner. The owner keeps the thing and gets an email with its name and the reason.
- **We never save who reported it,** and tell nobody. The page says it before the person sends the report.
- **The security history** of the owner has a line when access is given, changed or taken away. It never says who got it, or to which thing.
- **Before an account is deleted,** the page says how many other people lose something. Giving a collection to another owner comes later.
- **Other options:** The admin may open the thing for a short time (breaks our promise). The reporter sends a copy of the content (then we would keep private words of other people).
- **Date:** 2026-12-30

### 118. Save a copy: what comes along, and one content for all copies of a file

- **What:** Everybody who can open a collection, a note, a file or one thing in a collection can save an own copy: with a link, or because they are in the list of people. The copy is private and has no connection to the original. Later changes do not come over.
- **Only what the person can see.** Private and blocked things stay out, and so do people, tags, links and "added by". A task starts as not done, without a person, a date or a reminder.
- **A short link becomes a bookmark, and a text becomes a note.** So the copy still works when the owner closes the original. One with a password or a limit, or a closed one, has no copy.
- **The answer names everything that did not come along,** with the reason. A copy with a hole that nobody mentions is worse than no copy.
- **Files: many copies, one content.** A copy is a new row in `files` with the same `storage_key`. So 100 people can save a video, and our small storage has it once. For each person it counts in full, because they can keep it when the others delete theirs.
- **The content goes with the last row.** `FileCleanup` and the copying take the same lock (`lockUploads`), so nobody can copy a file in the moment when its content is deleted.
- **The owner can turn it off** ("People can save a copy", on for everything new). Off for a collection also counts for the things in it. The page says honestly that people can still copy a text by hand.
- **Limit:** 20 copies in one hour for each person.
- **Without an account,** the browser remembers what the visitor wanted to save. After the login it is there.
- **Other options:** A copy that follows the original (then the owner can change what somebody else has). A second upload for each copy (fills the storage). Off for everything new (then almost nobody would find it).
- **Date:** 2026-12-30

### 119. A few examples to start with

- **What:** Trip, course, group project, recipes, event and new home. Each one makes a normal, private collection with a few notes and tasks. The user can change or delete everything.
- **Why:** An empty page is hard to begin with, and an example shows better than words what a collection is for.
- **They live in the code** (`ReadyStart`), and the server makes the things. So a new example is one more entry, with a test for it by itself, and the admin needs no editor.
- **A look before it starts:** The page first shows everything that is in an example. Without this, somebody who only looks would have notes and tasks to clean up.
- **At most eight,** and for everybody. A long list is again something that people have to read. First there were six. The sign-up list and the wish list came later (No. 126), because they show something that no other example has: people take things.
- **Other options:** Collections of other users as examples (somebody has to check them). Examples in the database (an editor and more tables for six short texts).
- **Date:** 2026-12-30

### 120. The public profile: the address, and who sees it

- **What:** One page at `/u/username` with the name, a photo, a short text, up to 10 links, and the things that the user puts there. It is off until the user turns it on.
- **The username is the address.** There is no second name to choose and to remember. After a change of the username, the old address leads to the new one, because an old username stays with its owner forever (No. 37).
- **The email is never there by itself.** Everything on the page is something that the user typed or chose for it. The photo comes from the account, so it has its own switch.
- **A page that is off does not exist.** An unknown name, a page that is off and a stopped one give the same 404. So nobody can find out who has an account.
- **Search engines do not list the page.** Most people want to send the address to somebody, and not to be found. A switch for this can come later.
- **Turning it off closes only the page.** The links of the things on it still work, and the editor says so.
- **Any website can be a link.** We know the name and the icon of many, such as GitHub, LinkedIn, Codeforces and LeetCode. The real address is always below the name, so a link cannot pretend to be another website.
- **Few choices for the look:** a list or cards, and what comes first. The page has our colors, light or dark as the visitor likes it.
- **Other options:** An own name for the page (one more name that somebody can take). On for everybody (then a sign-up would publish a name). Own colors and backgrounds (pages that are hard to read, and a lot of work).
- **Date:** 2026-12-30

### 121. Only open links come on a public profile

- **What:** Collections, notes, files, short links and texts can be on the profile, up to 24. Each one needs a link that is on, without a password, an end date or a limit.
- **Why a link:** The thing already has one page for visitors, with all its rules. The profile only leads there, so it can never show more than the link does.
- **Why without a password and a limit:** The page is for everybody. A row that asks strangers for a password does not help anybody, and strangers would use up a limit.
- **Nothing comes by itself.** Making a link does not put a thing on the profile. The user does it with a switch next to the link, or in the editor.
- **When the link changes, the thing hides.** The editor says why, and it comes back when the link is open again. After the link is deleted, a new one does not bring the thing back, because the user made the new link for other people.
- **Secrets never come there.** They open one time, for one person.
- **Other options:** Show things without a link (a second way to open private things, with own rules). Refuse a password for things on the profile (the profile would change how a link works).
- **Date:** 2026-12-30

### 122. How we stop a bad profile or a bad photo

- **What:** Everybody can report a profile, without an account. The admin sees the page, and can turn it off with a reason. The owner gets an email, and cannot turn the page on again. Only the admin can.
- **Only the page stops.** The account and its links go on, because a bad text is no reason to take away the files of somebody. For everything else, there is the block of the account.
- **A bad photo** can be anywhere, not only on a profile. So the admin takes it away from the account, and the user can choose another one.
- **Names that look official:** "veryplace" cannot be in a username. When it is in the name of a person, the profile shows the username in its place. The page also says that VeryPlace did not check who this person is.
- **Other options:** Check every page before it is public (nobody has the time, and honest people wait). Real names only (we would have to ask for papers).
- **Date:** 2026-12-30

### 123. Collect from others: things wait for a yes of the owner

- **What:** A collection can have one link that only collects. People add notes, websites and files with it, also without an account. Everything waits, and only the owner sees it. "Keep" puts it into the collection, "Delete" removes it for good.
- **Why a second link:** Looking and adding are two different wishes. A guest at a party sends photos, and does not need to see what others sent.
- **People with the right "Can add" do not wait.** The owner knows them, and can take their right away. They change and take out only what they added.
- **Without an account:** 10 things in one day, files up to 10 MB, a note up to 10,000 characters, and a name that the person writes. The page says "no account" next to the name, because nobody checked it. The owner can also ask for a login.
- **The browser makes a random key.** With it, somebody without an account sees and takes back the own things, until the owner keeps them. We save only a hash of the key.
- **Nobody sees what others sent.** The owner can show the names of what is in the collection already, never what waits.
- **Everything belongs to the owner** and uses the space of the owner, from the first moment (No. 101). At most 100 things wait in one collection, and each one is deleted after 30 days.
- **One email a day at most** tells the owner that something waits. It has the number and a link, and no words of a stranger.
- **Other options:** Put everything into the collection at once (a stranger could fill it with bad pictures). A form with own fields (another product). An upload without a name (the owner would not know from whom a photo is).
- **Date:** 2026-12-30

### 124. Several links to the same thing

- **What:** A collection, a note and a file can have up to 10 links. Each one has a label that only the owner sees, its own rules, its own numbers and its own "Turn off". "Turn off all links" stops all of them with one click.
- **Why:** One link for the family and one with a password for a client. When one goes to the wrong person, only this one stops.
- **The share box still shows one link.** "New link" is a small button below it, because most people never need a second one. When the first link is deleted, the oldest other one takes its place.
- **A block counts for the thing.** When VeryPlace blocks one link, all links to the same thing are blocked, and there is no new one.
- **"Close for others"** closes all links, and opens the same ones again.
- **Short links and texts have one link.** They are their link, and a second one is a second short link.
- **Other options:** One link with several passwords (nobody can see which one is used). Links with rights for single things (that is what a second collection is for).
- **Date:** 2026-12-30

### 125. Votes live in a collection

- **What:** Every question belongs to one collection, and everybody who can open the collection sees it. People vote on the things in it, on own answers, or on days. A question alone is a collection with only this question.
- **Why:** The answer is nearly always about something in the collection, and the people are already there. A second place for questions would need its own link, its own people and its own rules.
- **One tap is the vote.** There is no "Send" button. Another tap changes it until the end.
- **The three ways** are hearts, choose one or up to a number, and yes, maybe or no. For days, yes, maybe and no is the first choice, because it finds a day more often than one vote for each person.
- **Who counts:** With names, a vote counts as long as the person can open the collection. Without names, it always counts. Otherwise the owner could remove somebody and read the vote from the numbers.
- **Without names is for good.** The result appears from 3 voters on. At the end, we delete who voted, so nobody can open the vote again.
- **The owner decides, not the numbers.** The chosen answer goes to the top and the vote ends. A task for it, or taking the other things out, is one more click. Nothing happens by itself.
- **Limits:** 20 votes in a collection, 30 answers in a question, and 500 voters.
- **Other options:** A question with its own link and no collection (a second kind of shared page for the same thing). Comments below each answer (a chat, No. 102).
- **Date:** 2026-12-30

### 126. Taking things, and what the owner of a wish list never learns

- **What:** The owner chooses for a collection: nobody takes something, everybody can, or it is a wish list. The owner and the editors can also give things to people, with one sentence. One thing can have several places and a day.
- **It belongs to the place in the collection,** not to the thing. So a website or a file can be taken too. A task keeps its own date and its own "done", and both change together.
- **"I can't" is one click** and gives the thing back. When somebody loses the access, the open things are free again, and finished ones stay finished.
- **A wish list keeps its secret on the server.** The owner gets no names, no numbers, no email and no error that says something is taken. A visitor without a login gets no numbers either, or the owner could look with a private window. The owner can choose to see the numbers.
- **We say what we cannot stop:** Somebody with a second account can look into the own wish list. The page says so.
- **When a wish list becomes a normal list,** everything that people took is free again, because they took it as a secret.
- **Two new examples** (No. 119): a sign-up list and a wish list.
- **Other options:** A new kind of task that belongs to two people (every place with tasks would have to know it). A hidden list with only a promise in the text (one mistake in one address, and the secret is gone).
- **Date:** 2026-12-30

### 127. A tap before the login is not lost

- **What:** Everybody with the link sees the buttons to vote and to take something. A tap without a login says why it needs one. The browser remembers the tap for one hour, and after the login or the sign-up it counts and the person is back on the page.
- **Why:** An empty page with "Please log in" stops people. A button that they already used brings them back.
- **How:** The tap is only in the browser, together with the address of the page. The server knows nothing about it, and refuses every vote without a login.
- **Other options:** Votes without an account that become real later (somebody could vote again in every browser). The tap in the address of the login page (it would be in the history and in our logs).
- **Date:** 2026-12-30

### 128. Emails about groups, and one switch for each kind

- **What:** There are few emails: somebody got something to do, an own reminder, a reminder to vote, the end of an own vote, what waits for a yes, and a surprise that opens soon. In the settings, there is one switch for work, one for votes and one for collected things.
- **Things that somebody gives come in one email.** The server waits 10 minutes, so ten clicks are not ten emails.
- **No words of other people.** An email has the number and a link, and never a title or a sentence. So nobody can send bad words through us.
- **Finished work** comes only when the owner switched it on, and at most one time a day.
- **Emails about the account** cannot be switched off.
- **Other options:** One switch for everything (somebody who does not want votes would miss own reminders). A bell with a list on the website (one more place to look at, and nobody comes back for it).
- **Date:** 2026-12-30

### 129. A link that opens on a day, and surprises

- **What:** Every link can have a day when it opens. Before it, a visitor sees only "Something is waiting for you" and the day in the own time zone: no name, no kind and no person.
- **A surprise uses what is there:** the link to collect (No. 123), and the normal link with an opening day. The share box makes both with one click, and says for each one who gets it.
- **People in the list can look earlier,** because they work on it. The page says so.
- **Two days before,** the owner gets one email to look at what still waits.
- **The fan of our logo opens** when a surprise opens, one time and for less than two seconds. Somebody who does not want movement sees everything at once.
- **Other options:** A clock that counts the seconds (nice for a minute, and noisy for a week). Hiding only the content and showing the name (the name is the surprise).
- **Date:** 2026-12-30

### 130. Pictures in notes belong to the note

- **What:** A note can have pictures. The user chooses, drops or pastes them. A picture has no link and no rights of its own: who can read the note sees it, and who can edit the note can add one.
- **Our own copy.** The browser makes a large photo smaller, and the server draws it again as a JPEG. So the place where a photo was taken is gone, and we never keep the file of the user.
- **The space** of the owner of the note pays for it, like for a file. A picture is not in the list of files, because it is a part of the note.
- **A visitor** sees pictures with a key that opens only the pictures of this visit. The key is in the address, because a browser sends no header for a picture. It works for 24 hours and ends when the link is turned off.
- **A picture that no text has** goes away after one day. Old versions of a note keep theirs.
- **Pictures of other websites stay out.** They would tell that website who reads the note.
- **Other options:** A file with its own link for each picture (one more thing that the user has to manage). The picture as text inside of the note (every save would send it again).
- **Date:** 2026-12-30

### 131. Save from any website and any app without an extension

- **What:** On a computer, a button in the bookmarks bar opens a small window with the address, the title and the marked words. On Android, VeryPlace is in the Share menu when somebody installs the website. One click saves it, and the window remembers the last collection.
- **Why no extension:** Each browser wants its own extension with a review for each version, and it can read every page. Our button reads only the page where somebody clicks it.
- **What comes goes behind the "#" of the address.** A browser does not send this part, so no title and no text is in a log. The Share menu sends it to our server, which only passes it on.
- **Without a login,** the browser keeps it for 30 minutes and brings it back after the login.
- **iPhone:** Apple does not let websites into its Share menu. The page says so, and shows the shortest way.
- **Other options:** An app (later, when many people use VeryPlace). A key for other programs (one more secret that can get lost, and nobody asked for it).
- **Date:** 2026-12-30

### 132. The browser reads the files of an import

- **What:** Bookmarks come from the file that every browser can export. Notes come from Markdown, text and HTML files, one by one or as a whole folder. Every folder becomes a collection, and the user can leave folders out.
- **The file stays on the device.** We get only what the user chose. So a large export costs us no traffic and no memory.
- **Nothing comes twice.** A bookmark that exists stays as it is. A note gets its ID from its content, so the same file cannot make a second note.
- **Limits:** 60 requests with 200 bookmarks and 1000 new notes in one hour. After a stop, the same files go on where they stopped.
- **What stays behind:** pictures, programs and the look of a page. The page says it before.
- **Other options:** Reading a ZIP file on the server (a small ZIP can unpack to a very large one). A connection to each other app (much work for each one).
- **Date:** 2026-12-30

### 133. Covers, a gallery, and one small copy of each picture

- **What:** A collection can have a cover and looks like a list or like a gallery. The cover is an own picture, or one of six patterns with the leaves of our fan. There are no own colors, fonts or HTML, so every page still looks like VeryPlace.
- **One small copy.** The server makes a copy of 720 pixels when somebody looks at a picture the first time, and keeps it. A page never loads the large file for a preview. This saves the traffic of the free plan (No. 64 and 91).
- **The space** of the owner does not count these copies, because the user did not make them. An own cover does count.
- **JPEG and PNG** get a small copy. Other pictures are normal cards with a download, because Java cannot read them.
- **In a chat,** a link shows the name and the cover, but only when it opens at once. With a password, a limit or an opening day, the chat shows only VeryPlace.
- **Other options:** Let the storage make the small pictures (it counts each new size, and the free plan has few of them). Pictures of other websites as a cover (they would learn who opens the page).
- **Date:** 2026-12-30

### 134. Follow a collection with one email a day

- **What:** Somebody with a login can follow a collection. When something new is in it, one email comes, at most one time a day. It has the number of new things and the link, and no words of the owner.
- **Each email has "Stop following".** It works with one click and without a login.
- **The owner sees how many people follow,** and never who.
- **No access, no email.** When the link is off and the person is not in the list, nothing comes.
- **These emails wait.** After 200 emails in one day, they come on the next day, because a login code or a reminder is more important.
- **"New" marks** show what came since the last visit. Only the browser remembers the visit, for the last 100 collections. So the owner never sees who came back.
- **Other options:** An email at once for each change (too many emails). Following without a login (then we must check each email address first).
- **Date:** 2026-12-30

### 135. The browser prints a collection

- **What:** Every collection has a clean page for paper. The user can leave out sections, and prints it or saves it as a PDF with the browser.
- **What is on it:** complete notes, the address of each website, an empty box for each open task and the name of each file. A small QR code leads back to the link.
- **Only what this person can see.** Private things of other people are never on it. For a visitor, it belongs to the same visit, so it does not count as one more open.
- **Always light,** because paper is white.
- **Other options:** The server makes the PDF (it needs a library, much memory and time, and every browser can do it already).
- **Date:** 2026-12-30

## Add a New Decision

Copy this and use the next number. Also add a line to the summary table. If a decision changes, do not delete it. Mark it as **Replaced by No. X**.

```
### 75. Short title

- **What:**
- **Why:**
- **How:**
- **Date:**
```
