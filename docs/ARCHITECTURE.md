# Architecture

This document explains how VeryPlace is built and where new code should go.

**What exists today:** accounts with their login, profile and settings, sharing of links, texts, secrets and files, sharing without an account, the file library, notes, tasks, bookmarks, collections with their links, public profiles, the trash, the download of all data, feedback, reports, and the admin area. Everything below is built, except the parts marked **Planned**.

## Big Picture

```mermaid
flowchart LR
    User([User]) --> FE[Frontend<br>Next.js]
    FE -->|passes /api on| BE[Backend<br>Spring Boot]
    BE --> DB[(PostgreSQL)]
    BE --> PW[Leaked passwords<br>Have I Been Pwned]
    BE --> GO[Google login]
    BE -.->|Off without a key| WR[Bad websites<br>Google Web Risk]
    BE -.->|Off without a key| ST[File storage<br>ImageKit]
    BE --> EM[Email<br>Gmail API]
```

- The **frontend** shows the screens. It gets all data from the backend API. The browser talks only to the frontend, and the frontend passes every address that starts with `/api/` on to the backend.
- The **backend** holds all business rules and security checks.
- **PostgreSQL** stores the data. It also remembers what the background jobs still have to do, and it does the search.
- **Outside services** send emails, log users in with Google, and tell us when a password was leaked or a website is dangerous, and store files.

## Main Ideas

1. **Organize by feature.** All code for notes is in one place, so it is easy to find and change.
2. **One backend app, split into modules.** This is called a modular monolith. It is simpler to run than many small services. If one module gets too big, we can move it out later.
3. **Hide outside services.** The rest of the code does not know which storage or email service we use, so we can change it easily.
4. **Add things when we need them.** We do not create empty folders or add tools early.

## Backend

```
backend/src/main/java/com/veryplace/
├── account/         sign-up, login, profile, settings
├── sharing/         short links, text, secrets, access rules
├── files/           uploads, and the list of files of a user
├── notes/           the notes of a user
├── tags/            the tags of a user, for every kind of item
├── tasks/           the tasks of a user
├── bookmarks/       websites that a user wants to find again
├── collections/     things of all kinds that belong together, and their order
├── access/          which person can view or edit which thing
├── profiles/        the public page of a user
├── votes/           questions in a collection, votes and results
├── trash/           deleted items of all modules, to restore or delete forever
├── search/          one search for the items of all modules
├── dashboard/       a few items of each kind for the first page
├── export/          all data of a user as one ZIP file
├── feedback/        problems and ideas from users, content reports
├── notification/    reminders and other messages to users
├── email/           sends emails for every module
├── storage/         keeps the content of files for every module
├── admin/           the admin area
├── health/          shows if the server, the database and the storage work
└── common/          errors, security setup, shared settings
```

Only `account`, `sharing`, `files`, `notes`, `tags`, `tasks`, `bookmarks`, `collections`, `access`, `profiles`, `votes`, `trash`, `search`, `dashboard`, `export`, `feedback`, `notification`, `email`, `storage`, `admin`, `health` and `common` exist today. In `account`, the settings hold the theme and the time zone. `sharing` has short links, texts, secrets, their access rules, the numbers for the owner, QR codes and sharing without an account. `files` has uploads, downloads, new names, deleting and restoring. `notes` has the notes of a user. `tags` has the tags for notes, tasks and bookmarks. `bookmarks` has the bookmarks of a user. `collections` puts things of all kinds together, and shares them with one link. `access` knows which people can view or edit a thing of somebody else. `profiles` has the public page of a user. `votes` has the questions in a collection and their results. `tasks` has the tasks of a user. `trash` shows everything that a user deleted. `search` finds the items of a user in all modules. `export` puts everything of a user into one ZIP file. `feedback` has messages from users to us, and reports about shared content. `notification` sends messages to users, such as reminders for tasks. `common` has the errors, the security rules, the rate limits and the background jobs. `storage` keeps files in ImageKit, and refuses everything when the keys are missing. `admin` has the lock of the admin area, the numbers for its start page and for each day, and the addresses to work on reports and feedback, to find users, and to look at the background jobs and the database. `health` has the two addresses that show where a problem is. The other modules are **Planned**. We create each one when we start its feature.

A module starts with this shape:

```
notes/
├── NoteService.java      other modules may use this
└── internal/             private, other modules must not use it
    ├── web/              controllers, request and response records
    ├── service/          business rules
    └── persistence/      entities and repositories
```

A module that uses an outside service, such as `email` or `storage`, also has `internal/provider/`. All code for that service stays there.

A module with several features, such as `account`, has one folder for each feature instead of `web/` and `service/`:

```
account/
├── Account.java                 other modules may use these two
├── AccountService.java
└── internal/
    ├── DefaultAccountService.java
    ├── signup/                  sign-up
    ├── verification/            confirm the email, send a new link
    ├── login/                   login with a password, logout
    ├── passwordreset/           forgotten password
    ├── passwordchange/          a new password in the settings
    ├── emailchange/             a new email, and the way back for the owner of the old one
    ├── sessions/                the devices where the user is logged in
    ├── securityhistory/         the list of what happened with the security
    ├── deletion/                delete the account, and restore it
    ├── google/                  login with Google, and its settings
    ├── profile/                 the account of the user who is logged in
    ├── photo/                   the profile photo
    ├── username/                choose and change the username
    ├── settings/                what the user chose, such as the theme
    ├── shared/                  rules for names, emails and passwords, email links, the security history
    └── persistence/             all entities and repositories
```

- A feature folder holds everything for that feature: the controller, the requests, the service, the errors, the events and the emails.
- Most classes in it are not `public`, so no other folder can use them.
- `persistence/` stays one folder, because the features work with the same account.
- Put code in `shared/` only when two features already need it. `shared/` and `persistence/` never use a feature.
- Folders inside a module must not depend on each other in a circle.

Change a module to this shape when its `service/` folder holds more than one feature. `email` and `common` are small, so they keep the first shape.

Create each folder when it gets its first file. Tests use the same folders as the code they test. A controller calls a service, and a service calls a repository, never the other way around.

If nearly every module uses a module, make its public service an interface and keep the code behind it in `internal/`. `AccountService` works this way.

Spring Modulith is a tool that checks the borders between modules. `ModuleBorderTests` fails the build when a module breaks them, or when folders inside a module depend on each other in a circle.

### Module Rules

- A module may use another module only through its public service.
- Each module owns its tables. No other module may read them directly.
- Two modules must not depend on each other in a circle.
- Almost every module uses `account`, so `account` must not use them back. It may use only shared basics, such as errors, sending email and storing files. These must not know about accounts: `email` gets an address and a message, and `storage` gets a key and a file.
- `admin` may use the public services of every module, but no module may use `admin`. See [The admin area](#the-admin-area).
- When other modules only need to react to a change, publish an event. For example: the user deletes a tag, and each module takes it off its own items.
- **Data of a user needs an end.** When you add a table with data of a user, it needs an `AccountDataRemover`. See [Removing an Account for Good](#removing-an-account-for-good).
- **Where users save something, we count if they start.** Such a module needs a `FirstItems`. Most of them extend `TableFirstItems` and only name their table. See [Numbers of Each Day](#numbers-of-each-day).
- A deleted account stays for 30 days, and a blocked one stays too, but `AccountService` does not find them. Ask this service for the owner before you show something to other people, such as a shared link. Then the link stops at once, and works again when the account does.
- Put only IDs in an event, never emails or private content. Events are saved in the `event_publication` table until they are handled. A failed event stays there, and a job tries it again. See [Background jobs](#background-jobs).
- Send emails from an event too, so the user does not wait for them. If the email needs a secret code, create the code when the event is handled, so it is never saved in the event.
- Expiry dates, passwords and open limits are written once, in `sharing`. Links, text and files all use the same rules. See [Shared items](#shared-items).

### Shared Items

A shared item is something that a user shares: a link, a text, a secret, a file or a note. Its rules are in the table `shared_items`, and its content is in a table of its own. `SharingService` is the only way to the rules, also for other modules such as `files` and `notes`.

| Method | What it does |
|---|---|
| `checkLimits` | stops a user who shares too much. Call it before every `share`, and before a transaction starts |
| `share` | saves the rules and the name, and gives back an ID and the link. The content keeps the ID. For something that also exists without a link, such as a note, the item keeps the ID of the content instead. Then each thing has at most one link |
| `findLinksTo`, `deleteLinksTo` | the links to the things of another module, and deletes them when a thing is gone for good. A blocked link stays |
| `look` | says if a visitor needs a password or a click. Refuses a closed item, and counts nothing |
| `checkStillOpen` | for content that a visitor loads a moment after `open`, such as a file. Refuses a closed item, but not one without an open left |
| `open` | checks all rules, counts one open and gives back the content. Give it the code that reads the content, and never show any part without it. A `Visitor` says who opens it |
| `findPage`, `find` | what the owner sees: the link, the rules, the number of opens, and a `status` that says if it works |
| `findAnalytics` | how often people opened the item in the last days. Every kind gives the same `AnalyticsResponse` to its owner |
| `checkChangeLimit` | stops a user who changes more than 300 times in one hour. Call it before every `change`, and before a transaction starts |
| `change` | changes the name or the rules, and turns the item off or on. Only what you send changes |
| `delete` | deletes the item for good, together with its content |
| `deleteUnlessBlocked` | only for a job, when the content is gone for good. A blocked item stays |
| `block`, `unblock` | only for an admin. The owner cannot undo a block |
| `blockWhileDangerous` | only for the check of websites. It never touches a block that a person made |

The methods for the owner answer 404 `SHARED_ITEM_NOT_FOUND` for an item of another user. `change` and `delete` refuse a blocked item with 403 `SHARED_ITEM_LOCKED`.

`share` and `change` refuse an end date that is less than 1 minute or more than 10 years away, with 400 `INVALID_END_DATE`. They refuse a limit for opens below 1 or above 1,000,000 with 400 `INVALID_OPEN_LIMIT`. Without them, the item has no end and no limit. Check a new password with `@ValidPassword` before.

All kinds count together for these limits:

| Who | Limit | Error |
|---|---|---|
| An account in its first 24 hours | 20 items. Only what is really saved counts | 429 `NEW_ACCOUNT_LIMIT` |
| Every account | 100 tries in one hour and 500 in one day | 429 `TOO_MANY_REQUESTS` |

`open` checks the rules in this order, and `look` only the first five. The visitor gets the first error that fits:

| Rule | Error |
|---|---|
| The item exists | 404 `SHARED_ITEM_NOT_FOUND` |
| VeryPlace did not block it | 410 `SHARED_ITEM_BLOCKED`, or `SHARED_ITEM_DANGEROUS` when Google warns about its website |
| It is not turned off, and its owner still has an account | 410 `SHARED_ITEM_TURNED_OFF` |
| Its end date is not over | 410 `SHARED_ITEM_EXPIRED` |
| It has an open left | 410 `SHARED_ITEM_USED_UP`, or `SECRET_ALREADY_OPENED` for a secret |
| The visitor sent a password, if it needs one | 403 `SHARE_PASSWORD_NEEDED` |
| Not too many wrong passwords before: 10 in 15 minutes for one visitor, 100 in one hour for one item | 429 `TOO_MANY_REQUESTS` |
| The password is right | 400 `WRONG_SHARE_PASSWORD` |

At the end, one step in the database checks the rules again and counts the open. So only one of two people can use the last open at the same moment. The content is read in the same transaction. If this goes wrong, the open does not count, and a secret is deleted exactly when it opens.

In the same transaction, `OpenCounts` adds the open to the table `open_counts`: one number for each 15 minutes, website and kind of device. It never saves anything about one visitor. A bot, such as the preview of a chat app, does not count when the item has no limit. Secrets have no numbers at all. The numbers are deleted after one year, but the total in `shared_items` stays.

Each item has a random code for its link, such as `/s/k7m2xq9r`. The code never changes. An item can also have a name. Then the link is `/s/raj/my-trip`: first a username of the owner, then the name. The code still works too. `shared_items` holds only the name, never the username, so the link works with every username that the owner ever had. `SharedItemKind` lists what a user can share, and how long the code of each kind is. These work today:

| Kind | Content | Table | Code |
|---|---|---|---|
| `LINK` | the address of a website | `short_links` | 8 characters |
| `TEXT` | a title and up to 100,000 characters, as normal text or code | `shared_texts` | 22 characters |
| `SECRET` | a text with up to 10,000 characters that opens only one time | `shared_secrets` | 22 characters |
| `FILE` | a file of the user | `files` | 22 characters |
| `NOTE` | the title and the text of a note, always the latest ones | `notes` | 22 characters |

The module `files` uses `sharing`, so `sharing` must not use `files` back. It has the interface `SharedFiles` for what a visitor needs from a file, and `files` answers it. `SharedNotes` is the same for `notes`. It gives only the title, the text and the time of the last change, never the folder, the tags or the pin.

A bookmark has no kind of its own (No. 105 in [DECISIONS.md](DECISIONS.md)). "Share" makes a normal short link to its website, or shows the one that the user already has. The website finds it with `GET /api/v1/links?targetUrl=…`.

A secret is locked in the browser (`secret-lock.ts`), and the key is only in the link, after `#`. So the backend saves something that it cannot read. The first open deletes the content, and a job deletes the content of expired secrets every hour. The row stays with its label and the time of the open, so the owner can see what happened. 30 days after the secret was opened or expired, a job deletes the row too.

### API Addresses

Every address starts with `/api/v1`. There are two kinds. The rules for new addresses are in [CODE_RULES.md](CODE_RULES.md#api).

**Login and sign-up are actions.** They are all under `/auth`, and they all work today:

| Address | What it does |
|---|---|
| `POST /api/v1/auth/signup` | creates an account and sends a link to confirm the email |
| `POST /api/v1/auth/verify-email` | confirms the email with the code from the link and the password |
| `POST /api/v1/auth/resend-verification` | sends a new link |
| `POST /api/v1/auth/login` | logs in |
| `POST /api/v1/auth/logout` | logs out on this browser |
| `POST /api/v1/auth/forgot-password` | sends a link to choose a new password |
| `POST /api/v1/auth/reset-password` | saves the new password |
| `POST /api/v1/auth/confirm-email-change` | gives the account its new email, with the code from the link. The only action here that needs a login |
| `POST /api/v1/auth/undo-email-change` | brings the old email back, with the code from the link and a new password |
| `POST /api/v1/auth/restore-account` | brings a deleted account back, with the code from the link |
| `GET /api/v1/auth/google` | opens the login page of Google |
| `GET /api/v1/auth/google/callback` | Google sends the user back here |

The exact fields, answers and errors are in the API contract, `backend/openapi.json`. Only `/auth/google/callback` is missing there, because only Google uses it.

`GET /api/v1/csrf-token` also works today. It gives the browser its CSRF token. `GET /api/v1/status` tells a watching service if everything works. See [Background Jobs](#background-jobs). `GET /api/v1/health` and `GET /api/v1/health/services` show where a problem is. See [Health](#health).

**Everything else is a thing.** These work today:

| Address | What it is |
|---|---|
| `/api/v1/accounts/me` | the account of the user who is logged in. `GET` reads it and `PATCH` changes the name |
| `/api/v1/accounts/me/photo` | the profile photo of that user. `POST` saves a new one and `DELETE` removes it |
| `GET /api/v1/accounts/me/google-photo` | the photo of the Google account, after a login with Google. It is only for a look and saves nothing |
| `GET /api/v1/profile-photos/{photoId}` | a profile photo, for its owner and for people who share something with them |
| `/api/v1/accounts/me/username` | the username of that user. `GET` also gives a suggestion before the first choice, and `PATCH` chooses or changes it |
| `/api/v1/accounts/me/settings` | the settings of that user. `GET` reads them and `PATCH` changes only the ones you send. Today it is only the theme |
| `PATCH /api/v1/accounts/me/password` | changes the password of that user and logs out all other devices |
| `/api/v1/accounts/me/email-change` | a new email that is not confirmed yet. `GET` reads it, `POST` sends the link and `DELETE` cancels it |
| `POST /api/v1/accounts/me/export` | confirms the download of all data with the password, or with the username when there is no password. It counts for 10 minutes and only on this device |
| `GET /api/v1/accounts/me/export` | downloads all data as a ZIP file |
| `POST /api/v1/accounts/me/deletion` | deletes that account. The owner can restore it for 30 days |
| `GET /api/v1/accounts/me/security-events` | what happened with the security of that account in the last 90 days, the newest first |
| `/api/v1/sessions` | the devices where that user is logged in |
| `DELETE /api/v1/sessions/{sessionId}` | logs out one device |
| `DELETE /api/v1/sessions/others` | logs out all other devices |
| `GET /api/v1/username-availability?username=raj` | says if a username is free |
| `POST /api/v1/links` | creates a short link for that user. The answer has the address to share, such as `https://veryplace.example/s/k7m2xq9r`, or `/s/raj/my-trip` with a name |
| `GET /api/v1/links?search=goa&working=true` | the short links of that user, 20 at a time. `search` looks in the long address, the code and the name. `working` shows only links that people can open, or only the others. `targetUrl` shows only the links to exactly this address |
| `/api/v1/links/{linkId}` | one of these links. `GET` reads it, `PATCH` changes only the fields that you send or turns it off and on, and `DELETE` deletes it for good |
| `GET /api/v1/links/{linkId}/analytics?days=30&timeZone=Asia/Kolkata` | how often people opened this link in the last days: each day, the websites they came from, and their kinds of devices |
| `/api/v1/texts`, `/api/v1/texts/{textId}` and `/api/v1/texts/{textId}/analytics` | the same for shared texts. The list has only the first 200 characters of each text |
| `GET /api/v1/links/{linkId}/qr-code?format=SVG` and `GET /api/v1/texts/{textId}/qr-code?format=SVG` | a picture that opens the link when somebody scans it, as SVG or PNG |
| `/api/v1/files` and `/api/v1/files/{fileId}` | the files of that user. See [Downloading and Deleting a File](#downloading-and-deleting-a-file) |
| `/api/v1/file-storage` | how much space the files of that user need, and if files are on |
| `/api/v1/files/{fileId}/share` | the link to a file. `POST` makes it, `PATCH` changes its rules, and `DELETE` deletes it, so the file is private again. The file itself shows the link in `share` |
| `/api/v1/files/{fileId}/analytics` and `/qr-code` | the same as for links |
| `/api/v1/secrets` and `/api/v1/secrets/{secretId}` | the secrets of that user. `POST` saves a locked secret, `GET` says if and when somebody opened it, and `DELETE` deletes it for good. No answer has the content |
| `/api/v1/notes` and `/api/v1/notes/{noteId}` | the notes of that user. The list has only the first 200 characters of each note. `collectionId`, `tagId` and `search` choose which ones. `DELETE` puts a note into the trash. See [Notes](#notes) |
| `PATCH /api/v1/notes/{noteId}/text` | saves a new title or text, with the version that the user saw |
| `/api/v1/notes/{noteId}/share`, `/analytics` and `/qr-code` | the link to a note, the same as for files. The note shows it in `share`, and the list has `isShared` |
| `POST /api/v1/notes/{noteId}/restore` | takes a note out of the trash, for 30 days. Its link works again |
| `/api/v1/tasks` and `/api/v1/tasks/{taskId}` | the tasks of that user, 50 on each page. `view`, `priority` and `tagId` choose which ones, and `sort` the order. `PATCH` changes only the fields that it has, and `DELETE` puts a task into the trash. See [Tasks](#tasks) |
| `POST /api/v1/tasks/{taskId}/restore` | takes a task out of the trash, for 30 days |
| `/api/v1/bookmarks` and `/api/v1/bookmarks/{bookmarkId}` | the bookmarks of that user, 50 on each page. `collectionId` and `tagId` choose which ones, and `collectionIds` in the answer says where each one is. `POST` also answers when the user has this website already: `isNew` is then false. `DELETE` puts a bookmark into the trash. See [Bookmarks](#bookmarks) |
| `POST /api/v1/bookmarks/{bookmarkId}/restore` | takes a bookmark out of the trash, for 30 days |
| `/api/v1/collections` and `/api/v1/collections/{collectionId}` | the collections of that user. The list says how many things of each kind are in each one, the last changed first. One collection has all its things in their order. `DELETE` moves it to the trash, and its things stay. `PATCH` also switches on steps and the name of the owner |
| `POST /api/v1/collections/{collectionId}/restore` | takes a collection out of the trash, for 30 days, with its things and their order |
| `GET /api/v1/collections/{collectionId}/history` | who added, changed or took out something in the last 90 days. Only for the owner |
| `/api/v1/collections/{collectionId}/things` and `/{placeId}` | `POST` adds up to 100 things. `PATCH` moves one behind another place, or to the start of a section, or keeps it private. `DELETE` takes it out, and `POST /{placeId}/put-back` brings it back to the same place |
| `DELETE /api/v1/collections/{collectionId}/people/{personId}/things` | puts everything that one person added into the trash of the owner |
| `/api/v1/collections/{collectionId}/sections` and `/{sectionId}` | the headings between the things. `DELETE` keeps the things |
| `PUT /api/v1/collections/{collectionId}/ticks` | the own progress in a collection with steps |
| `/api/v1/collections/{collectionId}/share`, `/analytics` and `/qr-code` | the link of the collection, as for a file or a note |
| `GET /api/v1/collection-places?kind=NOTE&thingId=` | in which collections one thing is |
| `/api/v1/my-profile` | the public profile of that user, also when it is off. `PATCH` changes only the fields that it gets. See [Public Profiles](#public-profiles) |
| `PUT /api/v1/my-profile/links` | saves all links of the profile, in their order |
| `PUT` and `DELETE /api/v1/my-profile/things/{kind}/{thingId}` | shows a thing on the profile, or takes it off. `PUT /api/v1/my-profile/things` saves the order |
| `GET /api/v1/my-profile/qr-code?format=SVG` | the QR code with the address of the profile |
| `POST /api/v1/files/{fileId}/restore` | takes a file out of the trash, for 30 days. Its link works again |
| `GET /api/v1/trash` | the deleted notes, tasks, bookmarks, files and collections of that user, 20 on each page, the last deleted first. Only their names. `DELETE` empties the trash. See [Trash](#trash) |
| `DELETE /api/v1/trash/{kind}/{itemId}` | deletes one item in the trash forever |
| `POST /api/v1/search` | finds everything of that user that has all `words`, 20 on each page. Empty `words` show the newest things. `kind` and `period` choose which ones. It is a `POST` that changes nothing, so the words are not in an address. See [Search](#search) |
| `GET /api/v1/dashboard` | at most 5 items of each kind: tasks that are due soon, the last notes and bookmarks, and links that work. See [Dashboard](#dashboard) |
| `/api/v1/tags` and `/api/v1/tags/{tagId}` | the tags of that user. `DELETE` takes the tag off everything |
| `POST /api/v1/feedback` | tells us about a problem or an idea. See [Feedback](#feedback) |
| `POST /api/v1/feedback/{feedbackId}/screenshot` | adds a picture to that message, for one hour. The user cannot open the message or the picture again |

People without an account can share links and texts too. Only the last address here needs a login:

| Address | What it is |
|---|---|
| `GET /api/v1/guest-sharing` | says if sharing without an account is on |
| `POST /api/v1/guest-links` and `POST /api/v1/guest-texts` | shares something for 30 days. The answer has the link, and a secret key that only this browser gets |
| `DELETE /api/v1/guest-items/{itemId}` | deletes it, with the key in the header `X-Item-Key` |
| `POST /api/v1/accounts/me/guest-items` | moves such items into the account of the user who is logged in, with their keys |

These are open to everyone who has a link, without a login. They are only for visitors, and show nothing about the owner, except the name in a collection when the owner wants it:

| Address | What it is |
|---|---|
| `GET /api/v1/shared-items/{code}` or `/{username}/{name}` | the kind of the item, and what the visitor needs: a password, a click or nothing. If it is nothing, a link opens with this request. Our page then opens every other kind by itself |
| `POST /api/v1/shared-items/{code}/opens` or `/{username}/{name}/opens` | opens the item, with the password if it needs one. The answer has the address of the website, the text, the locked secret or the address of a download |
| `GET /api/v1/shared-files/{downloadKey}` | the file that this visitor just opened |
| `GET /api/v1/shared-collection`, `/notes/{noteId}`, `POST /files/{fileId}/downloads` and `PUT /ticks` | the collection that this visitor opened, one note in it, the address of a download, and the own progress with a login. Each one needs the header `X-Visit-Key` |
| `GET /api/v1/profiles/{username}` | a public profile that is on. For an old username, the answer has the new one |
| `GET /api/v1/profiles/{username}/photos/{photoId}` | the photo on that profile |
| `POST /api/v1/content-reports` | tells us that something is spam or harmful. See [Reports About Shared Content](#reports-about-shared-content) |
| `POST /api/v1/content-reports/things` | the same for a collection, a note or a file that somebody shares with me, also without a link. Needs a login |

The addresses for the admin all start with `/api/v1/admin/`. See [The Admin Area](#the-admin-area) for their lock:

| Address | What it is |
|---|---|
| `/api/v1/admin/access` | if the area is open. `POST` opens it and `DELETE` locks it |
| `GET /api/v1/admin/overview` | the numbers of the whole app |
| `GET /api/v1/admin/daily-numbers?days=30` | the totals of each day, up to one year. See [Numbers of Each Day](#numbers-of-each-day) |
| `GET /api/v1/admin/jobs` | how each background job is doing, and which emails failed. See [Background Jobs](#background-jobs) |
| `POST /api/v1/admin/jobs/{name}/runs` | starts a job now. The answer 202 does not wait for its end |
| `POST /api/v1/admin/failed-events/tries` | tries all failed emails again |
| `GET /api/v1/admin/database` | the size of the database and of each table |
| `/api/v1/admin/report-cases?status=NEW` and `/{caseId}` | shared items that people reported. `PATCH` says if the admin works on it. See [Deciding About Reports](#deciding-about-reports) |
| `GET /api/v1/admin/report-cases/{caseId}/reports` | what each person wrote about that item |
| `POST /api/v1/admin/report-cases/{caseId}/decisions` | turns the item off, turns it on again, or says that nothing is wrong |
| `/api/v1/admin/feedback?status=NEW&kind=IDEA` and `/{feedbackId}` | the messages of users. `PATCH` changes the status |
| `GET /api/v1/admin/feedback/{feedbackId}/screenshot` | the picture of a message |
| `/api/v1/admin/users?status=ACTIVE&search=raj` and `/{userId}` | all users, and everything that the admin may know about one of them. See [One User for the Admin](#one-user-for-the-admin) |
| `GET /api/v1/admin/users/{userId}/security-events` | what happened with the security of this account |
| `GET /api/v1/admin/users/{userId}/report-cases` | what people reported of this user |
| `POST /api/v1/admin/users/{userId}/actions` | does something with the account, such as `BLOCK`. See [What the Admin Does With an Account](#what-the-admin-does-with-an-account) |
| `GET /api/v1/admin/top-users?by=SPACE` | the 50 users with the most space, or with the most opens |
| `GET /api/v1/admin/actions?group=CHANGES&userId=` | the history: what the admin did. `VIEWS` lists whose page the admin opened |

### Sharing Without an Account

`GuestItems` in `sharing/internal/access` holds the rules for guests, and `sharing/internal/guests` their API. An item of a guest is a normal row in `shared_items`, with these differences:

- `account_id` is empty, and `guest_key_hash` has the hash of the key. The database refuses a row with both or with none.
- It always has an end, 30 days after it was made. A job deletes it 30 days after the end, so nobody else can take its name before.
- `guest_name` is for links such as `/s/my-trip`. `name` is only for links with a username. Both can exist after the item moved into an account, and both links work.
- A code and a name of a guest have the same address. So a name cannot have 8 or more characters that all could be in a code. A username, or a word such as `login`, cannot be a name of a guest either.
- A password, an end date or a limit gives an error with the field and "needs an account". We never ignore them.
- One network can share 20 things in one hour and 50 in one day. Then the error is 429 `GUEST_LIMIT`.

It works only with `GUEST_SHARING_ENABLED=true`. Without it, the error is 403 `GUEST_SHARING_OFF`. Links from before still open.

### Access for Other People

The module `access` knows which person can do what with a thing of somebody else (No. 100 and 109 in [DECISIONS.md](DECISIONS.md)). Every other module asks it, and has no rule of its own:

```java
NoteEntity note = access.open(accountId, notes.findOfAnybody(noteId), Right.EDIT)
        .orElseThrow(NoteNotFoundException::new);
```

- **`open` has three answers.** The thing, when the right is high enough. Nothing, when the person has no access, and then the module says 404, as for a thing that does not exist. Or 403 `RIGHT_TOO_LOW`, when the person may see the thing but not change it.
- **The owner is only one more right.** So there is one way for everybody, and nobody can forget the check. An action that is only for the owner, such as deleting, does not ask `access`. It looks only for things of this user.
- **An entity that other people can open** has the interface `OwnedThing`. `AccessKind` says the highest right that others can get: a collection, a note, a task and a bookmark can be edited, and a file, a text and a short link only viewed.
- **The highest right counts.** Somebody can have access directly, or through a collection. `access` asks the interface `ThingDirectory` in which collections a thing is, and `collections` answers it. So `access` needs only `account`.
- **A private thing in a shared collection** is only for the owner. It looks as if it does not exist, also for an editor.
- **A thing in the trash, a deleted or a blocked owner** ends the access of everybody else at once. After a restore it works again.
- **The field `access` in an answer** says what this user can do, and whose thing it is. Data that is only for the owner, such as tags, reminders and the link, is empty for others.

`access_people` has the people of a thing, up to 50. The owner adds them at `/api/v1/access/{kind}/{itemId}`, and only the owner sees them. The right `ADD` is in the database already, but nobody can choose it yet.

- **A row has an account or an email.** Somebody with this confirmed email sees the thing on "Shared with me". When this person opens it for the first time, the row gets the account and forgets the email. The job `delete-old-invitations` deletes the others after 30 days.
- **A row stays when the access ends**, with `ended_by`. So "Undo" works, and a removed person cannot come back with a link.
- **`InvitationEmails` sends after the transaction**, and `InvitationLimits` counts. Without an email left, an invitation by email is refused, because nobody would know about it.
- **`access_blocks`** has who blocked whom. A blocked owner can still add the person, and gets the same answer as always, but nothing arrives.
- **`access_closed`** has the things that the owner closed for all others. Every question for access looks at it. `had_link` remembers if the link opens again too.
- **"People with the link can edit"** is `shared_items.visitors_can_edit`. The page of the visitor gets the key of the visit, and sends it to `POST /api/v1/joined-things` in the header `X-Visit-Key` after the login. This makes a normal row in `access_people`, with `came_with_link`.
- **`/shared-by-me` is in `collections`,** because it needs the people and the links together. `access` does not know links.

**When several people change one collection** (No. 114 to 116 in [DECISIONS.md](DECISIONS.md)):

- **A new thing goes directly into the collection.** `POST /notes`, `/tasks`, `/bookmarks` and `/files` take `?collectionId=`. The module asks `NewThings` of `collections` who the owner will be, saves the thing for this owner, and puts it in. All of it is one transaction.
- **"Save to my VeryPlace" copies a whole collection.** `SaveCopyService` finds what the person can see, `AllThings.save` lets each module copy its own kind, and `FullCollections` puts the copies into a new collection. The switch of the owner is in `CopyRules`. Several rows in `files` can have the same `storage_key`, and `FileCleanup` deletes the content with the last one (No. 118 in [DECISIONS.md](DECISIONS.md)).
- **The examples to start with** are in the enum `ReadyStart`. A new entry there is enough on the server. The website needs only its icon, in `ready-start-list.tsx`.
- **An own thing goes in as a copy.** `ThingAdder` asks the interface `Things`, and each module copies its own kind. `ThingWithoutCopyException` means that this kind has no copy.
- **`collection_things.added_by`** is the person who added a thing, and empty for the owner. `files.added_by` counts how much space of the owner this person uses.
- **`collection_history`** has one row for each action. For something that was taken out, it also has the old place, so "Put back" needs nothing else. `access` publishes `ThingChanged` when somebody else gets a thing to change it, and `CollectionHistory` listens. The job `delete-old-collection-history` deletes rows after 90 days.
- **When an account is gone,** its ID becomes `AccountDataRemover.SOMEBODY_WHO_LEFT` in these tables, and the things stay.

**`OwnershipTests` tries every address with every right.** For a new kind of thing that people can share, write a `SharedPrivateItem`. It says which address needs which right. The test then tries all of them as somebody who can view, somebody who can edit, and after the access ended: taken away, in the trash, and with a blocked or deleted owner.

### Votes, Work and Surprises

The module `votes` has questions and their results. Who takes which thing is in `collections`, because it belongs to the place in the collection. The reasons are in No. 125 to 129 in [DECISIONS.md](DECISIONS.md).

```mermaid
flowchart TD
    VO[votes] --> COL[collections]
    COL --> ACC[access]
    COL --> SH[sharing]
    COL --> CONTENT[notes, tasks, bookmarks, files]
    ACC --> A[account]
    SH --> A
```

- **`OpenCollections` is the door.** It answers for a login or for the key of a visit: which collection, with which right, and if this person can take part. `votes` and the work use it, and have no rule of their own.
- **The same thing has two addresses.** People with access use `/collections/{id}/votes`. A visitor uses `/shared-collection/votes` with the key of the visit, and never sees an ID of the collection.
- **`VoteViews` decides what one person may see** of a vote, and says why something is hidden. No other class puts a result into an answer.
- **`WorkService.find` does the same for work.** In a wish list, the numbers are `null` for the owner, and not 0. Keep every new address on this one method.
- **Votes without names:** `vote_ballots` has who voted what as long as the vote is open. At the end, the numbers go to the vote and these rows are deleted.
- **When an access ends,** nothing has to be cleaned up at once. `findStillWelcome` leaves out what does not count anymore, each time somebody reads.
- **A task and its work change together.** `WorkService.changeState` ticks the task when everybody finished, but never in a wish list.
- **`notification_topics`** has the kinds of emails that a user does not want. Each `NotificationKind` belongs to one `NotificationTopic`, or to none when it always comes.
- **`shared_items.opens_at`** is the opening day. `sharing` checks it before the password, and the answer has only this day.
- **In the browser,** `features/wanted-tap` keeps a tap until after the login. `CollectionPlace` is the one type for "my collection" and "a visit", so votes and work have one component for both.

#### Who Can Do What

The rights go from low to high, and each one includes the ones before it.

| | View | Add | Edit | Owner |
|---|---|---|---|---|
| Open the thing and download its files | yes | yes | yes | yes |
| Put new things into a collection, and change or take back the own ones | | yes | yes | yes |
| Change and sort everything | | | yes | yes |
| Give access, change links, delete for good, hand over | | | | yes |

- **Without an account,** a link gives at most "view" and, when the owner allows it, "add" with a yes of the owner for each new thing. "Edit", voting and taking a thing always need a login.
- **Voting and taking a thing are not rights.** `votes` and `collections` ask two questions: can this account open the thing, and did the owner allow it here?
- **A private thing in a shared collection** is only for the owner. No other right opens it, not even "edit".

#### The Most Important Tables

| Table | Module | What a row says |
|---|---|---|
| `collections` | `collections` | one collection: owner, name, text, look, closed for all, in the trash |
| `collection_things` | `collections` | one place in a collection: the kind and the ID of the thing, the order, private or not, who added it |
| `collection_work` | `collections` | one person takes one thing, or got it: open, waiting or done |
| `votes`, `vote_answers`, `vote_ballots` | `votes` | one question, its answers, and what one person chose |
| `access_people` | `access` | one person can view, add or edit one thing. A thing is a kind and an ID. Before the sign-up, the row has an email |
| `shared_items` | `sharing` | one link, as today. `content_id` is the thing that it opens, such as a note or a collection |

- **A link knows its thing, and the thing does not know its links.** So one thing has up to 10 links (No. 124). `role` says which one is in the share box (`MAIN`), which ones the owner added (`EXTRA`), and which one only collects (`COLLECT`).
- **Files keep `files.shared_item_id`** for the link in the share box. The other links to a file have only `content_id`.
- **What people send waits in its own table,** `collection_waiting_things`. So nothing of a stranger is in a list, in the search or in the numbers before the owner keeps it. A waiting file is already in `files`, because it uses the space of the owner, and `is_waiting` keeps it out of every list.
- **No foreign key between modules,** as everywhere. When a thing is deleted for good, its module publishes an event, and `collections`, `access` and `sharing` clean up.

### Checking Websites

`WebRisk` in `sharing/internal/links` asks Google Web Risk if a website is known as dangerous. It is the only class that talks to Google about links, and it is off without a key. `WebsiteChecks` decides when to ask:

| When | What happens with a dangerous website |
|---|---|
| Someone creates a link or changes its address | 400 `LINK_TARGET_DANGEROUS`, and nothing is saved |
| Someone opens a link, or its owner looks at it, and the last answer is too old | The link gets the block `DANGEROUS_WEBSITE`. The next check removes it when the website is fine again |

- `short_links.check_again_at` says how long an answer is good: one day for a safe website, and as long as Google says for a dangerous one.
- Google gets the address without the parts after `?` and `#`, because they can be private.
- We wait at most about one second. Without an answer, the link works, and the next visitor after one minute asks again. Only one of many visitors asks at the same moment.
- Never ask Google inside a database transaction.

### The Admin Area

One account is the admin (No. 70 in [DECISIONS.md](DECISIONS.md)). Everything for the admin has an address below `/api/v1/admin/`.

- **One rule protects all of them.** `AdminAreaFilter` in `common` checks every request below this address before it reaches a controller. So a controller for the admin needs no check of its own, and nobody can forget it.
- **It asks the interface `AdminAccess`.** The module `admin` answers it, because `common` must not know about accounts.

| Who asks | Answer |
|---|---|
| Nobody is logged in | 401, like every other address |
| A user | 404, exactly like an address that does not exist |
| The admin, while the area is locked | 403 `ADMIN_LOCKED`. Only `/api/v1/admin/access` works, which shows, opens and locks the area |
| The admin, while the area is open | the normal answer. Each request starts the 30 minutes again |

- **The login remembers that the area is open.** It is saved in the session of this browser, so every logout locks the area too.
- **`isAdmin` in `/accounts/me`** tells the website if it should show the link. It is not a protection.
- **Each module counts its own data.** `AccountStatistics`, `SharingStatistics`, `FileStatistics`, `NoteStatistics`, `TaskStatistics` and `FeedbackStatistics` give the numbers for the start page, `GET /api/v1/admin/overview`. They are only totals, with nothing about one user (No. 71 in [DECISIONS.md](DECISIONS.md)).

To add something for the admin, put its controller in `admin` with an address below `/api/v1/admin/`. The tests in `OwnershipTests` check the new address by themselves.

### Numbers of Each Day

`DailyNumbers` in `admin/internal/numbers` shows how the app grows (No. 71 in [DECISIONS.md](DECISIONS.md)).

- **The table `daily_numbers` has one row for each day in UTC, only with totals.** A job saves the day after it ended. Rows are never deleted.
- **After a break, the job also saves the missing days**, up to 30 days back. Only the space is empty for them, because nobody can count it later.
- **Today is not in the table.** It is counted when the page opens.
- **An empty number means that we do not know it.** It is not a zero, and the website says so.
- **A user counts on the day when the email was confirmed**, and only with a new account. A new email address of an old account does not count.
- **Two numbers say if new users stay** (No. 92). They come some days later than the others, because the users need time:
    - `started_users`: they saved or shared something in their first 24 hours. Each module tells `account` the first moment with `FirstItems`.
    - `returned_users`: they came back on one of the next 7 days. `LastActiveDay` saves only the last day of each user, when the website asks for the account.
- **The speed of our decisions about reports** is not saved. It is counted from the reports and decisions, which stay for one year.

### One User for the Admin

The admin finds an account and sees how it uses the app, but nothing private (No. 75 in [DECISIONS.md](DECISIONS.md)).

- **`UserDirectory` in `account` finds users**, also deleted and blocked ones. It is only for what the admin sees, in `admin` and `feedback`. Everything else uses `AccountService`, which does not find them.
- **Each module adds only numbers.** `SharingStatistics`, `FileStatistics`, `NoteStatistics` and `TaskStatistics` count for one user or for a list of users. The module `admin` puts them together.
- **Never add a title, a name of a file or an address of a link** to these answers. `UserControllerTests` saves private things in every feature, and fails when one of them appears.
- **The search does not use `LIKE`**, so signs such as `%` are normal letters.
- **An error in the logs has the ID of the account**, never the email or the username.

### What the Admin Does With an Account

`UserActions` in `account` has one method for each action, and `UserActionService` in `admin` decides if the admin may do it now (No. 76 in [DECISIONS.md](DECISIONS.md)).

| Action | What happens | Needs |
|---|---|---|
| `LOG_OUT_DEVICE`, `LOG_OUT_EVERYWHERE` | ends one login, or all of them | the device, for one login |
| `SEND_PASSWORD_RESET` | the user gets the same email as after "Forgot password" | |
| `REMOVE_USERNAME` | the name goes into `banned_usernames`, and nobody can choose it again. The user gets an email | the username |
| `REMOVE_PHOTO` | the photo is gone everywhere. The user gets an email, and can choose another one | |
| `BLOCK` | stops the account and everything that it shares. The user gets an email | a reason, and the password of the admin. With the reason `OTHER`, also a note |
| `UNBLOCK` | everything works like before, but the user must log in again | |
| `DELETE` | starts the normal deletion, with 30 days to restore the account | a note, and the password of the admin |
| `RESTORE` | stops the deletion | |
| `DELETE_FOR_GOOD` | removes a deleted account at once, with everything in it. Nobody can undo it, so the answer is empty | a note, and the password of the admin |

- **`possibleActions` in the answer about a user** says which buttons the page shows. When the account changed since then, the answer is 409 `USER_CHANGED`.
- **`isUsable()` in `AccountEntity`** is false for a deleted and for a blocked account. In a repository, use `findUsableById`.
- **A block closes every open door:** `OpenAccess` ends the logins and deletes the links that wait in emails. The link to undo an email change stays, because it is only for the real owner. It brings the old address back, but not the access.
- **`SecurityHistory.recordOurChange`** saves an action in the history that the user sees, without a device.
- **`AdminHistory.record`** saves it in `admin_actions`, and works only inside the transaction of the change. Add a kind to `AdminActionKind` for every new thing that the admin can change.
- **Users never see the note of the admin.** They see only the reason.

### Feedback

Users tell us about a problem or an idea with `POST /api/v1/feedback` (No. 72 in [DECISIONS.md](DECISIONS.md)). The message is saved in the table `feedback`. How the admin works on it is in [Deciding About Reports](#deciding-about-reports).

| What we save | Where it comes from |
|---|---|
| Kind and message | the user. A message can have up to 5,000 characters |
| Account | the login |
| Page and size of the window | our website |
| Browser and system | the request. Only the names, such as "Chrome" and "Windows" |

- **The page never holds a secret.** What comes after `?` or `#` can be a search, a token or the key of a secret. The server takes it away, and a rule in the database refuses it too.
- **Only the message must be right.** The user cannot see or correct the page and the size of the window. When one of them is wrong, we leave it empty.
- `FeedbackCleanup` deletes a message after one year.

**The form** is a dialog above the current page, so nothing on that page is lost. `FeedbackProvider` is around all private pages, and `useOpenFeedback()` opens the form from anywhere: from the user menu, from the menu of a phone, and from a page that did not open. When the user closes the form, it keeps the text and the picture until they are sent, or until the page loads again.

**A picture** comes with a second request, after the message. So the text has already arrived when a large picture fails.

- The user chooses, drops or pastes it. The browser makes it smaller first: at most 4 million pixels, so a long picture of a whole page stays readable.
- `ScreenshotService` works like the profile photo: `Pictures` in `common` opens only a real JPEG or PNG, and draws a new JPEG in the same size. Then come the row in `feedback_screenshots`, the picture in the storage, and last `feedback.screenshot_id`.
- `ScreenshotCleanup` deletes a picture after 90 days, and one that no message uses after one hour. To delete a picture earlier, delete only the message.

### Reports About Shared Content

Anyone can report a link, a text, a secret or a file with `POST /api/v1/content-reports`, also without an account (No. 73 in [DECISIONS.md](DECISIONS.md)). The report is saved in the table `content_reports`, and all reports about one item belong to one row in `report_cases`.

| What we save | Where it comes from |
|---|---|
| The link, without the domain | the person |
| Reason: `SPAM`, `PHISHING`, `HARMFUL` or `OTHER` | the person |
| Details, up to 2,000 characters | the person. Only `OTHER` needs them |
| Email | the person, only if they want an answer. Nobody checked it |
| The item, its kind and its owner | `sharing` |
| The website behind a short link | `sharing`. It is the proof, because the owner can change it later |

- **A report never blocks anything.** Otherwise everybody could stop the links of other people. Only the admin decides.
- **We do not save who sent it**, so no network address and no account. The owner never learns who it was.
- **An email for the reporter never holds the link or the details**, see [Emails About Reports](#emails-about-reports).
- **The key of a secret is never saved.** The server takes away what comes after `?` or `#`, and a rule in the database refuses it too.
- **Closed items can be reported too**, because the owner may turn them on again. When VeryPlace already blocked the item, the answer is 410 `SHARED_ITEM_BLOCKED`, and we save nothing.
- **Limits:** One network can send 20 reports in one hour and 50 in one day. A link that does not exist counts for the same limit as on the visitor pages, so nobody can use this address to guess links.
- `ReportCleanup` deletes a report after one year, and a case together with its last report.

`feedback` finds the item with `ReportedItems`, a small public service of `sharing`. `sharing` does not know that reports exist, so there is no circle.

**Something without a link** (No. 117 in [DECISIONS.md](DECISIONS.md)): people who have access to a collection, a note or a file report the thing itself. `ReportedThings` in `collections` finds its owner, and only for somebody who can open it. For everybody else, the answer is 404, so nobody finds out what exists.

- The case has a `thing_id` and no link. The admin sees the owner, the kind and the words of the reports, and never the name or the content. If the thing also has a link that works, the admin can open this link like every visitor.
- To stop the thing, we block its link. A thing without one gets a link that is turned off, only for this. So there is one rule for "VeryPlace stopped it", and `access` asks it before it lets somebody in. The people stay in the list, and get in again when the admin undoes it.
- A stopped collection also gives nobody the things in it.

**A public profile** (No. 122 in [DECISIONS.md](DECISIONS.md)): the report has the link `/u/username`. `ReportedProfiles` in `profiles` finds the page, also with an old username. The case belongs to the account, so a new username does not start a new case. "Turn off" sets `block_reason` in `profiles`, and nothing else of the account changes.

### Deciding About Reports

Everybody who reports the same item adds to the same case, so the admin decides only one time (No. 74 in [DECISIONS.md](DECISIONS.md)). `ReportCases` in `feedback` does the work, and the addresses are in `admin`.

| Status of a case | When |
|---|---|
| `NEW` | after the first report, and again after a new report about something that was resolved |
| `IN_PROGRESS` | the admin said so. A new report does not change it |
| `RESOLVED` | after a decision |

| Decision | What happens | Possible when |
|---|---|---|
| `TURNED_OFF` | `SharingService.block` stops the item for everybody at once. It needs a reason: `SPAM`, `PHISHING` or `HARMFUL` | the item is not blocked by a person |
| `NOTHING_WRONG` | nothing changes for the item | the case is open, and the item is not blocked |
| `TURNED_ON` | `SharingService.unblock` undoes it | a person blocked the item |
| `ITEM_GONE` | nothing | the case is open, and the owner deleted the item |

- **The backend decides what is possible.** `PossibleDecisions` holds the rules of this table, and every case tells the website its list. So a page that is too old cannot do something wrong. It gets 409 `REPORT_CASE_CHANGED`.
- **The automatic check has its own block.** It removes the block again when the website is fine. So the admin cannot turn such a link on, but can turn it off with an own reason. Then it stays off.
- **The admin sees no content.** An answer has the link, the owner, and the website of a short link. It never has a text, a secret or a file. When a link has a password, its website now is missing too, and only the one from the report is there.
- **A report and a decision wait for each other.** Both lock the row in `report_cases`. So a report that arrives during the decision cannot open the case of a link that is already off.
- **Every decision stays in `report_decisions`**, with the time, the reason and the admin. A new one is a new row.

A message from a user has the same three statuses in `feedback.status`, and the admin can change them in every direction. `FeedbackMessages` gives the message, the sender and the picture.

### Emails About Reports

Three groups of people get emails about reports (No. 74 in [DECISIONS.md](DECISIONS.md)). All the code is in `feedback`:

| Who | When | How |
|---|---|---|
| The team | something new arrived: reports, or messages from users | `TeamAlerts` looks once a minute, and sends one email in 15 minutes. A failed one is tried again a minute later. It holds only numbers. Its button leads over the login page, because the admin area does not exist without a login. It needs `TEAM_EMAIL` |
| The reporter, with an email | the report arrived | the event `AnswerWanted`, handled by `ReporterEmails` |
| The reporter, with an email | the admin decided | a job in `ReporterEmails`, every 5 minutes with `DueWork` |
| The owner, with an account | the admin turned the item off, or on again | the event `CaseDecided`, handled by `OwnerEmails` |

- **`team_told_at` and `answered_at` say who already got an email.** They are filled in after the email went out, so a failed email comes again.
- **Nobody checked the email of a reporter.** A stranger could type the address of somebody else, with an advertisement in the details. So our email says only the kind of the item and the time. One address gets at most 5 emails of each sort in one day. An answer over the limit comes later.
- **One answer for one person and one item**, also after two reports. It has the last decision. When somebody reports the item again before the job runs, everybody waits for the next decision.
- **The owner reads the reason, and what to do against a mistake.** The email never says who reported it, or what this person wrote.

### Background Jobs

A job is a method with our annotation `@BackgroundJob("name")`. It runs in every copy of the backend, a minute after the start and then once an hour, or more often with `everyMinutes`. We need no extra library for it (No. 67 in [DECISIONS.md](DECISIONS.md)). Do not use `@Scheduled`, because then the admin does not see the job.

There are two kinds:

| Kind | Example | How |
|---|---|---|
| One quick query | delete expired links from emails | Only the query. It does no harm when two copies run it |
| Slow work for each thing | delete a file from the storage, send a reminder | `DueWork` in `common` |

**The time is always in the table of the thing itself**, such as `files.deleted_at`. Nobody has to plan, move or cancel a job when the user changes something. A job finds what is due with a query, and gives the IDs to `DueWork.run`:

- It does one thing after the other. An error does not stop the rest.
- After an error, a thing waits 5 minutes, 15 minutes, one hour, 6 hours, and then one day each time. From the fifth try on, the log has an error and not only a warning.
- After 5 errors in a row, the rest waits for the next run, because then the service itself has a problem.
- Two copies of the backend never do the same thing at the same moment. After a crash, the thing comes back after its wait.
- The work must look first if the thing is still due, and it must be safe to do twice.

`DueWork` keeps the number of tries in the table `job_tries`.

**The team hears about problems without looking.** `GET /api/v1/status` answers 200 with `OK`, or 503 with `PROBLEM`. Everybody can open it, so it never says what is wrong. It is a problem when:

- a job is `FAILED` or `LATE`
- the same thing failed 3 times, such as a reminder or deleting a file
- an email waits for more than one hour
- the app gave up an email in the last day

UptimeRobot opens the address every 5 minutes and writes to the team (No. 95 in [DECISIONS.md](DECISIONS.md)). An email from our own app is not enough, because the emails can be the problem.

**The admin sees all jobs on `/admin/system`.** `BackgroundJobs` in `common` finds them by their annotation, and saves the last run of each one in the table `job_runs`:

| Status | What it means |
|---|---|
| `NEW` | It did not run yet |
| `RUNNING` | It is running now |
| `WORKED` | The last run ended without an error. Single things can still have failed, and `failedItems` counts them |
| `FAILED` | The last run ended with an error |
| `LATE` | It did not start for 3 hours, or it never ended. The time when the backend was off does not count |

The admin can start a job now. Then everything that failed gets its next try at once, without the rest of the wait.

To add a job, write the method with its annotation, and give it a title and a short text in `features/admin/system/job-texts.ts` of the website. `BackgroundJobsTests` has the list of all jobs and reminds you.

**Failed events:** `DefaultFailedEvents` handles them again every 5 minutes, with the same waits. The first new try comes after 2 minutes at the earliest, because we never create two links for one account in the same minute. An earlier try would send nothing. So an email that could not go out is sent when the email service works again. After one day it is too late for the email. Then the event is deleted, and the log has an error. The table `given_up_events` remembers its kind and the time for 30 days, but never an address. An event that is still not handled after 10 minutes has failed too, for example because the server stopped.

**When the server sleeps, no job runs.** Some free hosts stop a server that has no visitors. The jobs go on when it wakes up, so nothing is lost, but a reminder would come too late. So the server of the real site must stay awake (No. 91 in [DECISIONS.md](DECISIONS.md)).

### Health

Two addresses show where a problem is. Everybody can open them, because the login needs the database, and it can be the database that is away.

| Address | What it shows |
|---|---|
| `GET /api/v1/health` | the server only: since when it runs, the commit that runs, the memory and the processor. It asks no other service |
| `GET /api/v1/health/services` | the database and the file storage. It asks both a small question, and shows `UP`, `DOWN` or `OFF` and how long the answer took. It answers 503 when one is `DOWN` |

- They never read the login cookie (`SessionCookie`). Without this, a logged-in browser would wait 30 seconds for the database first.
- A service that needs more than 5 seconds counts as `DOWN`.
- The answer of the services is kept for 30 seconds. So many visitors never become many questions.
- The answers never have a secret, an address or an error text. The reason for a `DOWN` is in the log.

### Trash

Notes, tasks, files, bookmarks and collections have a trash (No. 59 in [DECISIONS.md](DECISIONS.md)). The user sees all of them on one page, see [The page for the trash](#the-page-for-the-trash). Each module with a trash follows the same rules:

- **`deleted_at`:** It is empty for a normal item. "Delete" fills it in, and "Restore" makes it empty again. "Delete forever" deletes the row. A file is different, see below.
- **Normal queries never return a deleted item.** Its normal address answers 404, also for the owner. Only the trash reads deleted items. One shared test tries this for every kind of item, like `OwnershipTests`.
- **One list for all kinds:** Each module keeps its own deleted items, and gives them to the module `trash` through the interface `Trash`. `trash` knows no other module, so there is no circle. `TrashService` asks every kind for its next items, and puts them in one order.
- **Only the names:** The list has no text, no address and no file. To read or change an item, the user restores it first. A note without a title shows its first words.
- **A new kind joins in three steps:** a value in `TrashKind`, a class that extends `TableTrash` with the table and the name of an item, and the index for the list as in `V56__show_the_trash.sql`. `TrashTests` tries the same rules for every kind.
- **Thirty days** are only in `TrashTime`. The list, "Restore" and the jobs all ask there.
- **When something is gone for good,** `TableTrash` publishes `ItemsDeleted` with its ID. `collections` listens and forgets its places.
- **After 30 days:** Every module has a job that runs once an hour and gives its old items to `DueWork`. Notes have it in `NoteTrash`, tasks in `TaskTrash`, bookmarks in `BookmarkTrash`, collections in `CollectionTrash`, and files in their own job, see [Deleting Files for Good](#deleting-files-for-good). It locks the item and checks the time again, because the user may restore it at the same moment. "Restore" must refuse an item that is in the trash for more than 30 days.
- **Files:** The file leaves the storage first, and then the row goes. Otherwise a file could stay there and nobody would know about it. So "Delete forever" sets `deleted_at` to the year 1970. The file is too old for the trash at once, and the next run of the job deletes its content, its link and its row.
- **Shared links:** The rows in `shared_items` stay. A visitor gets the content only from the module, and a deleted item gives none. So nobody has to turn a link off and on. "Delete forever" and the job also delete the link in the same transaction. For this, `TableTrash` has the method `afterDelete`, and notes call `SharingService.deleteLinksTo` there.
- **Unique names:** A rule such as "each name of a collection only once" must count only items that are not in the trash.

### Removing an Account for Good

`AccountRemovalService` has the job `delete-old-accounts` (No. 89 in [DECISIONS.md](DECISIONS.md)). It removes an account that was deleted 30 days ago, and one whose email nobody confirmed for 7 days. The admin can remove a deleted account at once.

- **Each module deletes its own data** through the interface `AccountDataRemover` in `account`. Most of them extend `TableRemover` and only name their tables. So `account` knows no other module.
- **All of it is one transaction**, together with the account itself. When one module has a problem, nothing is gone, and `DueWork` tries again later. So a username is never free while an old link with it still works.
- **Inside `account`**, the tables have `ON DELETE CASCADE`. Other modules cannot have it, because no table points to a table of another module.
- **Files:** A transaction cannot delete something in the storage. So `FileRemover` does the same as "Delete forever", and `delete-old-files` deletes the content a little later. The photo and the pictures in feedback go away with their own jobs.
- **Blocked files:** `FileRemover` runs before the links are gone, and marks their checksums with `is_forever` in `blocked_files`. So the same content can never come back.
- **What stays:** reports with their decisions and the history of the admin for one year, banned usernames, checksums of blocked files, the size of new uploads for one day, and the size of the traffic for 30 days. They have only the ID of the account.
- **`AccountRemovalTests` finds every table with `account_id` by itself.** It fails when a new table has no data in `FullAccount`, or when data stays behind.

### What We Keep, and How Long

The privacy policy on `/privacy` tells our users the same. When you change a time here, change it there too.

| Data | How long |
|---|---|
| Account, settings, usernames, profile photo, the last active day | as long as the account, and 30 days after the user deletes it |
| A sign-up that nobody confirmed | 7 days |
| Notes, tasks, bookmarks, files, collections, links and texts | until the user deletes them. Notes, tasks, bookmarks, files and collections stay 30 days in the trash |
| Old versions of a note | 30 days, and at most 50 for each note. The owner can delete them at any time |
| Who has access to a thing | until the owner takes it away, or one of the two accounts is gone |
| Who added a thing to a collection | as long as the thing is in the collection. After the account is gone, only "somebody who left" |
| Who added, changed or took out something, without the words | 90 days |
| The email of an invited person without an account | 30 days |
| A secret | its text until it was opened or its time is over. Its label and its rules 30 days longer |
| Things shared without an account | 30 days after they end |
| An old email address after a change | 7 days, so the owner can undo it |
| Login of a device | one day without a visit, or 30 days with "keep me logged in" |
| Security history, with time, browser and system | 90 days |
| Which reminders we sent, without the words | 90 days |
| How often a link was opened, for each 15 minutes, with website and kind of device | one year |
| Messages to us | one year, a picture 90 days |
| Reports and our decisions | one year. The email of the person who reported only until our answer |
| History of the admin | one year |
| Limits, saved as a hash of the network address or the account | until the limit is full again, at most about one day |
| Size of new uploads, and of the traffic | one day, and 30 days |
| An event that failed again and again, only its kind | 30 days |
| Checksums of blocked files, banned usernames, totals of each day | for ever, without a person |
| Sent emails in our Gmail account | about 5 weeks. See [Send Real Emails with Gmail](SETUP.md#send-real-emails-with-gmail) |

- **A blocked account stays** until the owner asks us to delete it. Otherwise a block would end by itself.
- **The logs have only IDs**, never an email, a name or words of a user.
- **Not in the download of all data:** our technical traces, such as limits, traffic and sent reminders. The user can ask us for them.

### Search

One search finds everything that a user has (No. 87 in [DECISIONS.md](DECISIONS.md)):

- **Each module searches its own items**, and gives them to the module `search` through the interface `Search`. `search` knows no other module, so there is no circle.
- **`TableSearch` has the rules for every kind:** only the items of this user, all words, the order, and the part of the text around the found word. A module only says in SQL which items it has.
- **`SearchWords` makes the query out of what the user typed.** It leaves out all signs, so nobody can change the query. The notes page uses it too.
- **Without words, the newest items come first.** The window for "Something that I have" starts this way. When the user typed only signs, the search finds nothing.
- **The order is the same everywhere:** first the items with all words in their name, then the newest. For a note, the time is its last change.
- **`to_search_words` in the database makes the words of an item.** Tasks, bookmarks and shared texts keep them in the column `search_words`, because their text can be long. A name is short, so files, links and secrets make them during the search.
- **There is no index for it**, because the search looks only through the items of one user.
- **Links** are found by their name, their code and the page that they open.
- **A new kind joins in two steps:** a value in `SearchKind`, and a class that extends `TableSearch`. It must leave out the trash. `SearchTests` tries the same rules for every kind.

### Download of All Data

A user can download everything as one ZIP file (No. 88 in [DECISIONS.md](DECISIONS.md)):

- **Each module writes its own part** through the interface `ExportPart`. `export` knows only `account`, so there is no circle. When you build something new that belongs to a user, write its part in the same task. `ExportTests` has the list of all files.
- **`ExportFiles` is what a part can do:** add a text, a list as JSON, or a file from the storage. It makes every name safe and unique, so the ZIP opens on Windows, macOS and Linux.
- **Nothing is saved on our side.** The ZIP goes to the browser while we write it. A part reads its items in small pages with `ExportPages`, so a large account needs no more memory than a small one.
- **Never open a transaction for a whole part.** The download is as slow as the connection of the user, and it would keep a connection to the database for this time.
- **Two steps:** `POST` checks the password, and `GET` downloads. A browser saves a large file only from a normal link, and a password must never be in an address. The session remembers for 10 minutes that this device may download.
- **A missing file does not stop the rest.** When the storage does not answer, `files-not-included.txt` in the ZIP has the names of the missing files.
- **Any other error closes the connection.** The first files are with the user already, so we cannot send an error anymore. Then the browser shows a failed download, and never a broken file that looks complete. `ApiExceptionHandler` does the same for every other answer that breaks in the middle.
- **It is not in the trash:** Deleted items are not in the ZIP. The page says so.

### Dashboard

The first page after the login needs a few items of each kind. It gets all of them in one request, with at most 5 of each:

- **Tasks** that are open, and late or due in the next 7 days. "Today" is the day in the time zone of the user.
- **Notes** that changed last, **bookmarks** that are new, and new **links** that people can open now.

The module `dashboard` only puts the answer together. Each module chooses its own items and gives them out in its package `dashboard`, such as `tasks.dashboard`. These items have private titles, so this package is a named interface: a module can use it only when its own `package-info.java` says so. Only `dashboard` does, and the admin area must never do it. `ModuleBorderTests` checks this.

### Notes

The module `notes` keeps a note two times: `content` has the text with its format as JSON, and `text` has only the words. The list and the search use `text`.

- **`NoteReader` is the only way into the database.** It reads what the browser sent and builds a clean copy, out of the parts that we know. An unknown part gives 400 `INVALID_NOTE`, so HTML or a dangerous link is never saved.
- **A new text needs the version that the user saw.** When the note has a newer one, nothing is saved, and the answer is 409 `NOTE_CHANGED`. Sending the same text again is fine, because the answer of the first try can get lost.
- **Only the title and the text have a version.** Pinning a note is another request, and never fails because of a new text.
- **The browser can choose the ID of a new note.** When it sends the same note two times, there is still only one. The ID of a note of another user gives 409 `NOTE_EXISTS`, and shows nothing about it.
- **A note has up to 100,000 characters.** The number of notes has no limit.
- **An empty title is no title.** Then the list shows the first line of the text.
- **A note does not know its collections.** For the filter, `NoteService` asks `ThingsInCollections`, see [Collections](#collections).
- **Lock the tags first, and then the note.** Every change follows this order, so two requests never wait for each other.
- **The module `tags` knows nothing about notes.** `notes` has the table `note_tags`, and asks `UserTags` which tags belong to the user. When a tag is deleted, the event `TagDeleted` takes it off the notes in the same transaction. `tasks` and `bookmarks` do the same.

**Old versions** let the owner bring a text back (No. 110 in [DECISIONS.md](DECISIONS.md)):

- **`NoteVersionService` keeps the text before a change**, in `note_versions`: when the last version is 10 minutes old, when somebody else wrote it, or when a large part of a long note disappears at once.
- **Up to 50 for each note, and 30 days.** When there are too many, a text that another person replaced goes last. So nobody can push it out with many small changes.
- **Bringing one back is a normal change.** The text from before becomes an old version too, so nothing is lost.
- **Only the owner can see, use and delete them**, because an old text can hold words that were deleted on purpose.
- **`notes.written_by`** says who wrote the text. It is empty for the owner.

**The search** is a part of the list (No. 80 in [DECISIONS.md](DECISIONS.md)):

- **PostgreSQL makes `notes.search_words` by itself** after each change. The words of the title have the weight A.
- **`SearchWords` makes the query out of what the user typed**, see [Search](#search).
- **It has no index of its own.** The search looks only through the notes of one user: 10 ms for 500 notes, and 0.2 seconds for 10,000. An index would have to change with every autosave.
- **`found` is the text around the first found word.** The list shows it, so the user sees why the note is there.

#### Pictures in Notes

- **A picture is a file of the kind "part".** `files` saves it, counts the space and has the content. Another module says who may see it. The door is `PartPictures`, and `PictureUsers` tells `files` which pictures are still needed.
- **`note_pictures`** says which note may show which picture. So nobody can put the ID of a foreign picture into an own note.
- **In the text,** a picture is a node with the ID, the size and a description. `NoteReader` in `format` accepts only these. The size keeps the place free, so the page does not jump.
- **`StoredNotePictures`** asks nobody for rights, because the modules that decide about rights need it for copies. `NotePictures` is for people and checks the rights.
- **A visitor** uses `/shared-pictures/{pictureKey}/...`. `SharedVisits.checkPictures` finds the visit with this key. It opens nothing else.
- `delete-unused-pictures` deletes what no text has after one day.

#### Import

`features/import` reads the files in the browser: `read-bookmarks.ts`, `read-markdown.ts` and `read-notes.ts` turn them into groups. `run-import.ts` saves all bookmarks in parts of 200 with `POST /bookmarks/import`, then the notes one by one, and then it puts everything into collections. `POST /bookmarks/import/check` tells before which addresses the user has already.

### Tasks

A task has a title, and maybe a description of up to 5,000 characters as plain text. The number of tasks has no limit.

- **There is one list with views**, and no lists or projects to manage. `TaskView` has the views, and `TaskList` makes the query for them.
- **A change has only the changed fields.** Two devices can change different fields at the same time, and both changes stay. For the same field, the last one wins. A title is short, so it does not need a version like a note.
- **A priority is `NONE`, `LOW`, `MEDIUM` or `HIGH`.** A new task has `NONE`, because most people do not want to choose one each time.
- **The due date has no time zone.** `due_on` and `due_time` are what the user chose, so "9:00" stays 9:00 in every country. The time can be empty.
- **`remind_at` is the exact moment of the reminder.** Java calculates it with the time zone of the user when a task is saved. It is empty when no reminder will come: because there is none, because we sent it, or because its time was over already. So the job needs only this one column.
- **The job `send-task-reminders` runs every minute.** `TaskReminders` sends everything that is due for one user in one email, and then empties `remind_at`. Tasks that are done or in the trash are left out.
- **A reminder can come up to 12 hours late**, for example when the email service had a problem. After that, it does not come anymore, and the task only shows as overdue.
- **Without a time, a reminder counts from 9:00 in the morning.**
- **A new time zone moves the reminders.** The module `account` sends `TimeZoneChanged`, and `RemindersAfterMove` calculates them again in the same transaction.
- **"Today" is the day of the user.** `AccountService.findTimeZone` gives the zone. It is UTC until the website sends the one of the browser.
- **`done_at` says when a task was done.** It is empty while the task is open.
- **Tags work like in notes**, with the table `task_tags`. Lock the tags first, and then the task.

### Bookmarks

A bookmark is a website that a user wants to find again: an address, and maybe a title of up to 200 and a description of up to 1,000 characters. The number of bookmarks has no limit.

- **Every website only once.** The unique index `bookmarks_url_unique` makes sure of it. Bookmarks in the trash do not count. `BookmarkUrls` writes every address in one way, so `Example.com` and `https://example.com/` are the same.
- **Saving never waits for a website.** `BookmarkService` saves the bookmark without a title, and `WebsiteLookup` asks the website after the transaction, in its own threads. Until then, `lookingUp` is true in the answer.
- **The words of the user always win.** The answer of the website fills only empty fields. When the address changed in the meantime, the answer is forgotten.
- **With a title from the user, nobody opens the website.** We open it only when the title is empty after a new address or title.
- **After a crash, the title stays empty.** `looking_up_since` counts for one minute only, so the page does not wait forever. Removing the title asks the website again.
- **Tags and the filter for a collection work like in notes**, with the table `bookmark_tags`.

`WebsiteVisitor` opens websites that users typed. Without care, our server could be used to reach computers that only the server can reach. So these rules must stay (No. 84 in [DECISIONS.md](DECISIONS.md)):

- **Only public websites.** `PublicAddresses` answers the question which computer belongs to a domain, and leaves out all private ones. The connection goes to exactly this answer. A check before the visit would not be enough, because the answer can change in between.
- **Every redirect is checked like the first address**, and there can be at most 5.
- **Only the normal ports**, 80 and 443.
- **At most 10 seconds and 1 MB**, also when a website sends its page very slowly. Not more than 10 visits at the same time, and 300 in one hour for one user.
- **We read only the text of the page.** Its scripts never run, and we load no pictures. We send no cookies and nothing about the user.
- **A redirect to a login gives no title**, because "Sign in" says nothing about a private document.

### Collections

A collection holds things of all kinds that belong together (No. 99 in [DECISIONS.md](DECISIONS.md)): notes, files, bookmarks, tasks, short links and texts. A secret cannot be in one.

- **`collections` never reads the content of a thing.** It saves only the kind and the ID in `collection_things`. Each kind has a class with the interface `Things`, which gives the name and a short text. Most of them extend `TableThings` and only name their table. Links and texts come from `SharedContents` in `sharing`.
- **One question for each kind**, never one for each thing. So a large collection is as fast as a small one.
- **A thing in the trash keeps its place.** The collection does not show it, and after "Restore" it is back where it was. Only `ItemsDeleted` removes the place for good.
- **Taking out and deleting never delete a thing.** A deleted collection keeps its places for 30 days, so it comes back as it was.
- **Limits:** 200 collections for each user, 500 things in one, and one thing in up to 20 of them.
- **A section is only a heading.** A thing belongs to the heading above it, and deleting the heading keeps the things.
- **Ticks are not "done".** `collection_ticks` has the progress of one person, and nobody else gets it. A task is done for everybody who sees it.
- **Adding is all or nothing.** What is already there stays at its place, and a new thing goes to the end.
- **A new kind joins in two steps:** a value in `ThingKind`, and a class with `Things`.
- **Other modules ask `ThingsInCollections`** which things are in a collection, or in which collections a thing is. `notes`, `bookmarks` and `export` need it.
- **Folders became collections** in the migration `V62`. Folders of notes and bookmarks with the same name are one collection now. The table `collections_from_folders` remembers which folder became which collection, so `GET /collections/{id}` also understands the ID of an old folder. The old tables and columns stay for one more release, so we can go back. No code uses them.

#### A shared collection

A collection has its link in `shared_items`, with all the usual rules. But it has many parts, and a visitor must not send the password again for each one:

1. The visitor opens the link. `sharing` checks all rules and counts one open. The answer is only a key for this visit.
2. The browser sends the key in the header `X-Visit-Key`, so it is never in an address or in a log. The table `shared_visits` has only its hash.
3. For every part, `SharedVisits` checks the link again: turned off, blocked, too old or deleted ends the visit at once, with the same errors as always. A new password also ends it. After 24 hours, the answer is 410 `VISIT_ENDED`.
4. `SharedCollectionService` finds the collection with the visit, never with an ID from the visitor. A thing that is not in it, is private or is hidden gets the same 404.

- **Each module says what a visitor may get.** `Things.findForVisitors` leaves out what is only for the owner, such as the priority of a task. `Things.findHidden` says which things nobody gets, and why. Only the owner reads the reason.
- **Hidden things:** programs, what the admin blocked, links that are closed, and websites that Google warns about. `website_checks` remembers the answer for a website, and has only the hash of the address. A new account shows up to 20 websites, so nobody uses a collection for spam.
- **A short link in a collection keeps its own rules.** With a password, visitors see only "Protected link".

On the website, the code is in `features/collections`. Two rules hold everywhere:

- **"Add to collection" is always the same window**, `AddToCollectionDialog`: on the page of a thing, in the search, in the menu of a bookmark and above every list.
- **`?collection=` in an address** says where the user comes from. So "Back" leads to the collection, and a new note or text goes into it. On `/notes`, `/bookmarks` and `/search`, it is also the filter of the list.

#### Covers, the gallery and small pictures

- **`collections.cover_pattern`, `cover_picture_id` and `look`** have the choice of the owner. The six patterns are code on the website, in `cover-pattern.tsx`. A chat cannot draw them, so `look/chat-covers` has each one as a picture. After a change of a pattern, make its picture again.
- **`file_previews`** has the small copy of a picture. `PreviewMaker` makes it at the first look and saves it in the storage. `JpegFacts` reads the size before the picture is opened, so a very large one cannot use up the memory.
- **`collections` does not know files.** Its interfaces `Covers` and `CoverCopies` are the door, and `files` uses them.
- **A visitor** gets small pictures with the picture key of the visit, like the pictures in notes. A cover that a chat may show has an own address without a key.
- **`preview` in `GET /shared-items`** is what everybody may know before opening: the name and the cover. It is empty with a password, a limit or an opening day. `describePreview` makes the tags for a chat from it.
- `delete-unused-previews` deletes the copies of deleted files.

#### What is new, and following

- **`news_at`** of a place in a collection is the moment of the last news. The browser compares it with the last visit in `features/collections/news`.
- **`collection_followers`** has one row for each person, with the link that the person came through. `tell-followers` checks again that this person can still open the collection. Then it sends one email at most in 23 hours.
- **`COLLECTION_NEWS` is a kind of email that can wait.** `Notifications.send` returns false after 200 emails in one day, and the job tries again later.
- **The link "Stop following"** has a random key for only this one row. So the page `/stop-following` needs no login.

#### Printing a collection

`features/collections/print` has one screen for the owner and for a visitor. `usePrintedNotes` loads the complete notes, four at a time. `styles/print.css` hides everything that is not the paper. The visitor stays in the same visit, so nothing is counted.

### Public Profiles

The page at `/u/username` (No. 120 and 121 in [DECISIONS.md](DECISIONS.md)). The module `profiles` has three tables: `profiles` with one row for each account, `profile_links`, and `profile_things`. The row comes with the first change, so an account without one has a normal, empty profile that is off.

- **`profile_things` remembers the link of the thing, not only the thing.** So a new link of the same thing does not bring it back to the profile. When a thing is deleted for good, `ItemsDeleted` removes its row.
- **`ThingsWithLink` in `collections` gives the names and the links.** `profiles` asks it on every visit, so a link that was turned off or got a password is gone from the page at once. `WhyHidden` tells the owner the reason.
- **`PublicProfileService` is the only code that a visitor reaches.** An unknown name, a profile that is off, a stopped one and a blocked account give the same 404. After 100 of them in 10 minutes, one network has to wait.
- **`LinkAddresses` checks every link:** a website with `http` or `https`, or an email address. So a link can never run a script. A website that Google warns about is not on the page. The names and icons of known websites are only on the website, in `link-looks.ts`.

On the website, the code is in `features/public-profile`. `ProfileView` draws the page for visitors and also the preview in the editor, so both are always the same. `ProfileSwitch` is the switch next to a link. `checkProfileAddress` runs in `proxy.ts`, before the page starts: an unknown name gets the status 404, and an old username leads to the new one. The page tells search engines not to list it.

### Messages to Users

The module `notification` sends every message about the things of a user (No. 83 in [DECISIONS.md](DECISIONS.md)). A module gives it a `Notification` with the things, and `Notifications` does the rest. Emails about the account itself, such as a new password, do not go through it.

- **`NotificationEmails` has the words.** For a new kind of message, add it to `NotificationKind`, to the list in the database, and there.
- **Nobody gets the same message two times.** The table `notifications` remembers each thing with its moment, for 90 days. It never has the words of a message, because a title is private.
- **Limits for each day:** 20 emails for one user, and 300 for all users together. Our email service allows about 500, so the emails for a login or a new password always have room.
- **`send` returns false when one user had enough.** Over the limit for all users, it throws an error, so the admin sees it on `/admin/system`. In both cases, the caller tries again later.

### Opening a Shared Link

Visitors need no login. They open `/s/k7m2xq9r` or `/s/raj/my-trip`, and capital letters are fine.

| The link | What happens |
|---|---|
| Has no password and no limit | `proxy.ts` sends the visitor to the website at once, with the status 307 |
| Was made without an account | A page that says where it goes, such as `example.com`, with the button "Open link" |
| Has a limit | A page with the button "Open link". Only the button counts an open |
| Goes to a file | A page with the name, the size and the button "Download file". Only the button counts an open |
| Has a password | A page that asks for the password. The page never contains the address of the website or anything about the owner |
| Does not exist | The page for unknown addresses, with the status 404 |
| Is closed, or the visitor must wait | A page that says why, with the status 200. Next.js starts to send a page before it knows more. The API answers with the right status |

1. `findSharedItem` in `features/sharing/visitor` runs inside `proxy.ts`. It asks the backend one time, before the page starts.
2. The proxy gives the answer to the page in the header `x-shared-item`, written like a part of an address, because a header cannot hold every letter of a file name. It always writes this header itself, so a visitor cannot send a false one.
3. The button and the password form send a `POST`. The answer has the address of the website, and the browser goes there. The Back button skips our page.

In the backend, `VisitorController` in `sharing/internal/visitors` is the only code that a visitor can reach. After 100 links that do not exist in 10 minutes, `SharedItemFinder` refuses every link for this network address, also the right ones. So nobody can search for links by guessing.

The proxy asks the backend with `askBackend` (`frontend/src/lib/ask-backend.ts`), like every question from the server of the website. It also passes on three headers of the visitor. Without `X-Forwarded-For`, the backend would see only the address of our own frontend, and all visitors would share one limit. `User-Agent` and `Referer` are for the numbers of the owner. When the visitor clicks on our page, the browser sends our own address as the `Referer`. So the page sends the website before in the field `referrer`.

Some browsers load a page before the click, and say so in the header `Sec-Purpose`. For a shared link, the proxy answers with the status 503. Then the browser asks again at the real click, and the visit counts one time.

## Frontend

```
frontend/src/
├── app/              pages and addresses only
│   ├── (public)/     home page, sharing without an account, shared links, reports
│   ├── (auth)/       login, sign-up, links from emails
│   ├── (app)/        every page that needs a login: dashboard, notes, tasks, files
│   └── (admin)/      the admin area
├── features/         screens and data code for each feature
├── components/       shared parts, such as the logo, the fan, the leaves and the theme button
│   └── ui/           buttons, inputs, menus, dialogs, messages and progress
├── lib/              theme, API client and helpers
├── styles/           brand colors and movement
├── test/             helpers for tests
└── proxy.ts          runs before every page: sets the rule for scripts, opens the login page and shared links
```

Today `app/` has `(public)` with the home page, `/share`, `/report` and shared links, `(auth)` with the pages of an account, `(app)` with collections, notes, tasks, bookmarks, links, files, texts, secrets, the trash, the search, the profile, the settings and the dashboard, and `/design`, a page with all shared parts in every state. `(admin)` has its lock, its start page, the reports, the feedback, the users and the history. The other pages of `(app)` and `(admin)` are **Planned**. `/design` exists only while you develop. A production build does not contain it.

### Data from the API

- The backend and the frontend share one **API contract**. A backend test makes `backend/openapi.json` from the code, and `lib/api-types.ts` is made from that file. `make api` updates both.
- `lib/api-client.ts` sends every request. TypeScript checks the address and the fields with these types. It adds the CSRF token and turns every error into one `ApiError` with a message for the user.
- Use it inside `useQuery` and `useMutation` from TanStack Query. They keep the loading, error and saved data for the screen.
- `api.upload` sends one file and says how much of it is sent. It is the only request that uses the older `XMLHttpRequest`, because `fetch` cannot do this.
- It works only in the browser. Pages on the server load only three things: who is logged in (see [Pages that need a login](#pages-that-need-a-login)), what a visitor needs for a [shared link](#opening-a-shared-link), and if [sharing without an account](#pages-for-sharing-without-an-account) is on.

### Pages for links, texts and secrets

The code is in `features/sharing`. Links, texts and secrets each have their own folder, and they share these parts. Files, notes and bookmarks use them too:

| Folder | What is inside |
|---|---|
| `box/` | the share box, see below |
| `options/` | the form fields for name, end date, password and limit |
| `owner/` | what all of them need: a row in a list, the message why something does not work, and the part to delete it |
| `analytics/` | the chart and the numbers of a link, a text, a file or a note |
| `qr-code/` | the dialog with the QR code |
| `visitor/` | what other people see when they open something |
| `guests/` | sharing without an account, see [below](#pages-for-sharing-without-an-account) |
| `report/` | the form to report something, see [below](#reporting-a-link) |

- **One share box for everything** (`ShareBox`). It first answers the question "Who can see this?", and then has the link, "Copy link", the QR code, "Only me" and the options. It stands on the page of a link, a text and a file, and in a window (`ShareWindow`) for a note and a bookmark. A secret has none, because nobody can change it.
- **The box knows no address of the API.** It gets `ShareActions`: what "Create link", a change and "Delete link" do. For something with the address `/share`, `useShareActions` makes them.
- **"Only me" turns the link off and keeps it.** So the same link works again later, also from a printed QR code. "Delete link" is for good.
- **The focus moves on** when the pressed button goes away: after "Create link" it is on "Copy link", and after "Delete link" on "Create link".
- **After a change, the screen shows the answer of the backend.** `useItemCache` puts it into the page at once, and loads the list again in the background.
- **A form keeps what the user is typing** when newer data arrives. After saving, `rememberSent` makes the saved values the new start.
- **The browser locks a secret** before it sends it. The key is only in the link that we show one time. The page forgets it when the user leaves.

### Pages for files

The code is in `features/files`. `/files` shows the list, and `/files/{id}` is the page of one file. The folder `upload/` sends new files:

| File | What it does |
|---|---|
| `upload-queue.ts` | Sends the files one after the other, and knows what waits, runs and failed. It has no React code |
| `uploads-provider.tsx` | Keeps one queue around all private pages, so an upload goes on while the user opens another page |
| `check-file.ts` | Finds an empty or a too large file before the upload |
| `use-file-drop.ts` | Takes files that the user drops anywhere on the page `/files` |
| `upload-card.tsx` | The button to choose files, the progress and the files that failed |

- **At 100%, the file is not saved yet.** Our server still sends it to the storage service. So the screen says "Saving…", and the user cannot cancel anymore.
- **When one file is wrong, the others go on.** Without space, without a login or without internet, the queue stops, because the next files would fail too. "Try again" sends all files that can still work.
- **When the answer gets lost, the queue asks if the login has ended.** The server refuses a large file before it has all of it, and then the browser shows only a broken connection.
- **The browser asks before the user closes the tab** during an upload.
- **A download is a normal link** to the backend, so the browser shows its own progress. `DownloadLink` is the shared part for it.

The folder `share/` connects a file with the share box, see [above](#pages-for-links-texts-and-secrets).

- **The backend answers only with the link** after a change, and `use-file-sharing.ts` puts it into the saved file. So the page never loses the name or the size.
- **Files count downloads, not opens.** The shared parts get `counted="download"` and then use this word everywhere.

### Pages for notes

The code is in `features/notes`. `/notes` is the list, `/notes/new` a new note, and `/notes/{id}` one note.

- **All three are one screen**, `NotesScreen` in the layout of `app/(app)/notes`. On a large screen, the list and the note are next to each other. On a phone, the note takes the place of the list.
- **Opening a note does not ask the server for a page.** `openPlace` and `PlaceLink` in `notes-address.tsx` change only the address. Use them for every link inside the notes. `lib/screen-places.tsx` makes them, for the tasks too.
- **A new note is ready before the user clicks.** It gets its address with the first letter, and an empty one is never saved.
- **The chosen collection and tag are in the address**, such as `/notes?collection=…&tag=…`. So they are still there after a reload, and Back works. A new note goes into both. An old address with `?folder=…` changes to the collection by itself.
- **The filters for collections and tags share their code**, in `features/groups`. `group-kinds.ts` has the few things that are different. The tasks and the bookmarks use the same parts.
- **The search looks only in the chosen collection and tag.** Without a result, one click searches in all notes. The words are not in the address, because they can be private.
- **`FoundText` marks the found words**, with the same rules as the backend. The found notes stay in their order while the user changes one of them.

- **An open note always says if it is shared.** The button is "Share" or "Shared" (`share/share-note.tsx`), and the list has a small globe.

- **The old versions of a note** are in `features/notes/versions`. The window saves the last words first, so they are not lost when an old text comes back.

### The text editor

The code is in `features/notes/editor`, and `styles/note-text.css` has the look of a text (No. 77 in [DECISIONS.md](DECISIONS.md)).

- **`note-extensions.ts` has every part that a note can have.** `NoteReader` in the backend has the same list, and `note-reader.tsx` in `features/sharing/visitor` shows a shared note without the editor. Change all three together.
- **`useTextEditor` makes the editor.** `EditorTools` shows its buttons, and `EditorText` the text. `tools.ts` has the list of all buttons.
- **The editor works only in the browser**, so a page must load it with `dynamic` and without the server.
- **The keys of other editors work too**, such as `Ctrl+B` for bold, or `#` and a space for a heading.

### Saving while the user writes

The code is in `features/notes/saving` (No. 78 in [DECISIONS.md](DECISIONS.md)).

| File | What it does |
|---|---|
| `note-saver.ts` | Decides when to save, tries again without a connection, and notices a newer version. It has no React code |
| `use-note-saver.ts` | Connects it with the page and the API. When the page closes, it sends the last letters |
| `drafts.ts` | Keeps a text in the browser until VeryPlace has it |
| `use-unsent-notes.ts` | Sends the texts that are still in the browser from before |

- **Drafts are in `lib/private-storage.ts`.** Everything in it is deleted after a logout, so use it for all private things in the storage of the browser.
- **The lists change at once.** `showNote` in `note-cache.ts` puts a saved note into every list, with the same rules as the backend. So the list does not load again after each save.

### Pages for tasks

The code is in `features/tasks`. `/tasks` is the list, and `/tasks/{id}` is the list with one open task. The button in a reminder opens this page too.

- **Both are one screen**, `TasksScreen`, like the notes. A task opens on the right, and on a phone it takes the place of the list. `lib/screen-places.tsx` has the shared code for this.
- **The view and the filters are in the address**, such as `/tasks?view=today&priority=high&tag=…`.
- **A new task always fits to the list**, so it does not disappear. It gets the chosen tag and priority, and in the view "today" it is due today.
- **Every change is visible at once.** `useChangeTask` first changes the saved data in the browser, and then asks the backend. If that fails, the old values come back with a message.
- **A done task keeps its place** until the list loads again. So nothing moves under the finger, and a click by mistake is easy to undo.
- **The title and the description save by themselves** after a short pause, and when the user leaves them. `useTaskText` does this. It is much smaller than the saver for notes, because a task is short.

**Days and times** (No. 82 in [DECISIONS.md](DECISIONS.md)):

- **`lib/calendar-day.ts` works with days as texts**, such as `2027-01-31`. A `Date` has a time zone, and then a day can become the day before.
- **`useTimeZone` says where the user is.** Use it for "today", and never the clock of the device.
- **`AccountTimeZone` tells a new account the time zone of the browser**, one time. After that, only the settings change it.
- **Only the backend knows when a reminder comes.** The page shows its `comesAt`.

### Pages for bookmarks

The code is in `features/bookmarks`. There is only one page, `/bookmarks`, because a click on a bookmark opens the website in a new tab.

- **Saving needs only an address.** `SaveBookmark` sends it, and the new bookmark is in the list at once. It goes into the chosen collection and gets the chosen tag.
- **The title comes a moment later.** While `lookingUp` is true for one bookmark in the list, `useBookmarks` asks again every 1.5 seconds.
- **For the same website again, a message shows the old bookmark**, with a button to edit it.
- **Everything else is in the menu of a row**: edit, copy the address and delete. The page has one `EditBookmarkDialog` for all rows.
- **A row shows the first letter of the website**, and not its icon. Loading icons would tell others what our users save (No. 84 in [DECISIONS.md](DECISIONS.md)).

### The one box

The code is in `features/one-box`. The box is on the dashboard and on every collection. The user pastes, types or drops anything, and `readInput` finds out what it is:

| What | Becomes |
|---|---|
| one address, or several on their own lines | one bookmark each |
| a file | a file |
| something that looks like a password or a card number | nothing yet. The box offers a secret link |
| everything else | a note |

- **It never asks before saving**, but it says what it saved, with "Undo" and a button for another kind. The new thing is saved first, and only then the old one goes to the trash.
- **Only the browser looks for passwords.** The text goes nowhere before the user chooses, so the check must stay in `read-input.ts`.
- **Pasting works on the whole page** (`use-page-paste.ts`), but not while a text field is in use or a window is open.

### Saving from other websites and apps

- **`/incoming` needs no login.** It takes what is behind the `#`, keeps it in `sessionStorage` for 30 minutes and goes to `/save`. So it also survives the login.
- **`/incoming/shared`** gets the form of the Share menu (`share_target` in `manifest.ts`) and answers with a redirect to `/incoming#...`.
- **The button for the bookmarks bar** is a short program in `browser-button-program.ts`. React does not allow such an address in JSX, so the component sets it after the start.
- `/save` shows a website as a form and everything else in the one box. Without anything to save, it explains how it works.

### The dashboard

The code is in `features/dashboard`. It is the first page after the login, and its name in the menu is "Home".

- **Five lists:** what is due soon, and the newest collections, notes, bookmarks and links. The collections come from their own request, which many pages share. Each one has a link to all items of its kind, and says what will stand there when it is empty.
- **It has no own rules.** The texts come from the features, such as `describeNote`, `describeBookmark` and `describeOpens`.
- **A task can be done here.** It stays in its place until the next load, so a wrong click does no harm.
- **The one box is on top**, with a choice of the collection. See [The one box](#the-one-box).
- **Somebody new sees one question first**, `FirstCollection`. It goes away as soon as the user has anything, or skips it.
- **Each visit loads it again.** A change that the user can make on the page itself has to do this too, with `DASHBOARD_KEY`.

### The page for the search

The code is in `features/search`. There is one page, `/search`, and every page after the login leads to it: a box at the top of the side menu, an icon at the top of a phone, and the keys Ctrl + K.

- **It searches while the user types**, after a short break. The words are not in the address, because they can be private.
- **A row shows the kind, the name and the place in the text**, with the found words in our color. `FoundText` in `components/` marks them, also on the notes page.
- **Collections come first**, up to 5 of them, and only on the first page of the results.
- **Three filters:** only one kind, only the last 7 days, 30 days or year, or only one collection. When a filter hides everything, one click takes it away.
- **A click opens the item.** `addressOf` in `components/item-kinds.ts` knows its page. A bookmark opens its website in a new tab.
- **The results stay when the user comes back** from an item, because Next.js keeps the page in memory.
- **`useSearchShortcut` does nothing in a dialog**, and lets the editor of a note use the same keys for a link.

### The page for the trash

The code is in `features/trash`. There is one page, `/trash`, for every kind of item.

- **`trash-kinds.ts` has everything that is different for a kind**: how to restore it, and which lists must load again. A new kind only needs a new entry there.
- **A row shows how long the item still has**, such as "12 days left". The last 3 days have the color of a warning.
- **"Restore" works at once**, and the message after it has a button that opens the item. When it does not work, the item stays and a message says why, for example when the user saved the same website again.
- **"Delete forever" and "Empty trash" ask first**, because nobody can undo them.
- **Deleting an item asks nothing.** The message after it has "Undo", also for a file, and later there is the trash.

### Pages to leave

The settings have the download of all data, and the way to `/settings/delete-account` (No. 90 in [DECISIONS.md](DECISIONS.md)).

- **`OwnerProofForm` asks for the proof** before both: the password, or the username when the account has none.
- **The download is a normal link.** `POST` checks the password first, and then `startDownload` lets the browser save the file. So even a large file needs no memory of the page. `download` on the link keeps our page open when the server answers with an error.
- **After the deletion**, `useDeleteAccount` does the same as a logout and opens `/account-deleted`. Before it, open texts are saved, so they are there again after a restore.

### Pages for sharing without an account

The code is in `features/sharing/guests`. The home page and `/share` show the same field, `GuestComposer`. A visitor pastes a link or writes a text, and `recognizeKind` finds out which one it is. The visitor can change it.

- **The browser remembers what the visitor shared**, with the secret key of each item. `guest-items.ts` keeps this list in the storage of the browser, and it is the only code that reads or writes it. Without the key, nobody can delete or keep the item.
- **After a login, `KeepGuestItems` asks** if the user wants these items in the account. It never moves them by itself, because on a shared computer they may belong to another person.
- **The server asks the backend if sharing without an account is on**, at most once a minute. Without an answer after 3 seconds it is off. On the home page, only the field waits for the answer. When it is off, the home page has no field, and `/share` says that people need an account.
- **A user who is logged in** gets no field on the home page, and `proxy.ts` opens `/links` in place of `/share`.

### Reporting a Link

The code is in `features/sharing/report`. A simple short link opens the website at once, so there is no page of ours that could have a button. That is why there are two ways to the same form:

- **`/report`** asks for the link. The footer of the home page leads there. `readPastedLink` accepts only a link or a public profile of our own website, with or without `https://`.
- **"Report this link"** is at the end of every page of a shared link that works, and "Report this profile" at the end of a public profile. `ReportButton` opens the form above the page, because an opened secret would be gone on another page.

`useReport` holds the answers and sends them. It lives outside the dialog, so closing the dialog keeps the text. When VeryPlace already turned off the link, the person sees this in place of an error. The browser never sends the part after `#`, because it is the key of a secret.

### The privacy policy and the terms

The code is in `features/legal` (No. 93 in [DECISIONS.md](DECISIONS.md)). `LegalPage` is the layout, and `privacy-policy.tsx` and `terms.tsx` have the words.

- **Change the words together with the app:** what we save, how long, and which company works for us. Change the date too.
- **`AgreementNote`** belongs next to every button that makes an account or shares something without one.
- **For search engines and chats:** `robots.ts`, `sitemap.ts` and `opengraph-image.png` in `src/app`. A shared link shows the same picture and never its content. Private pages and shared links tell search engines to stay away.

### Pages that need a login

Every page in `app/(app)` needs a login. The code for this is in `features/account/session`.

| What happens | What the user sees |
|---|---|
| Nobody is logged in | The login page. After the login, the page that the user wanted |
| The user has no username yet | "Choose your username", in place of every page. After it, the page that the user wanted |
| The login ends while a page is open | A message on top of the page. The page stays, so the user can copy a text that was not saved |
| The user logs out | The login page, in all open tabs of this browser |
| Someone else logs in in another tab | The page loads again for that user |
| The backend does not answer | "VeryPlace is not available", not the login page |

- **The server decides.** `PrivatePages` asks the backend who the user is, before it sends anything of the page. This is only for the user. The backend still checks every request by itself.
- **Every page can trust that the user has a username.** `UsernameGate` shows the step to choose one in place of the page, and the address stays the same. This is not a security check. The backend works without a username too.
- **`proxy.ts` is only faster.** It opens the login page before the private page starts, when there is no login cookie. It also skips the login page for a user who is logged in.
- **The code of a link in an email comes after `#`.** Browsers never send this part to a server, and they keep it when the server sends them to the login page. The login page gives it to the next page. Only a redirect of `proxy.ts` keeps it, so on `/confirm-new-email` the proxy also asks the backend about the login.
- **The browser keeps looking.** `LoginWatcher` asks again when the user comes back to the tab, and when any request gets the answer that the login has ended.
- **After a login and a logout, the browser loads the page completely.** Next.js and TanStack Query keep pages and data in memory, and the next user must not see them.
- **Only our own pages open after a login.** `pageAfterLogin` checks the address, and the backend gives it back only to our login page.
- **"1 Insight" is expected here while you develop.** Next.js shows it when a message or the username step takes the place of a page, because it cannot check the page behind it.

### Pages for the admin

Every page in `app/(admin)` is only for the admin. The code for this is in `features/admin/access`.

- **For everybody else, the page does not exist.** `proxy.ts` asks the backend who the user is and shows the 404 page, also when nobody is logged in. `AdminPages` checks it again on the server, before it sends anything of the page.
- **`AdminGate` shows the page only while the area is open.** While it is locked, the form for the password and the code is in its place, and the address stays the same.
- **The page goes away by itself.** The browser asks again at the time when the area should lock. After that, it loads the page completely, so it forgets everything from the admin area.
- **`AdminShell` in `features/admin/shell` is the layout, with its own menu.** To add a page, put it in the list `adminPages` when it works. See [The layout of the app](#the-layout-of-the-app).

What people sent us is on two pages that look the same: the reported links on `/admin/reports`, and the feedback of users on `/admin/reports/feedback`. Their shared parts are in `features/admin/inbox`, such as the list, the frame of one page and the names of the statuses.

- **The buttons for a decision come from the backend.** The page shows only what is in `possibleDecisions`. When something changed in the meantime, it loads the report again.
- **Nobody opens a reported website by accident.** The addresses are only words, and a link can only be copied. A text or a file has a button to its public page. There the admin sees what every visitor sees, and it counts as an open like for everybody.
- **An admin page never loads again by itself**, only when the admin comes back to the tab. Otherwise an open page would count as a use, and the area would never lock.

The users are on `/admin/users`, one user on `/admin/users/{userId}`, and the history on `/admin/users/history`. The code is in `features/admin/users` and `features/admin/history`.

The start page has a second tab, `/admin/numbers`, with one chart for each number. Its code is in `features/admin/numbers`. The background jobs are on `/admin/system`, and the database is on `/admin/system/database`. Their code is in `features/admin/system`:

- **After "Start now", the page looks again every 2 seconds, but only for half a minute.** A page that asks for ever would keep the admin area open.
- **A new job or a new email needs a text** in `job-texts.ts` or `email-names.ts`. Without one, the page shows its name from the backend in normal words.

`BarChart` in `components/` draws every chart, also the opens of a link. A value of `null` means that nobody knows it.

- **The buttons come from `possibleActions`.** To add an action, add its words in `action-texts.ts`. `ActionButton` opens the same dialog for all of them, with a note for the history. `schemas.ts` says which action needs more, such as the password.
- **Write the name of a user with `UserLink`.** It opens the page of this user, and says when the account is blocked or deleted.
- **What happened is shown with `HistoryRow`**, for the logins of a user and for the actions of the admin.

### The theme

The browser keeps the theme, so a page has the right colors from the start. The account keeps it too, so all devices of the user look the same. **The last choice of the user counts.**

| What happens | What the app does |
|---|---|
| The user chooses a theme, with any theme button | The page changes at once. After a login, the account saves it |
| The user chooses on a page without a login, or has no internet | The browser marks the choice as not saved. The account gets it on the next page after the login, or when the internet is back |
| The user logs in on a new device | The page changes to the theme of the account |
| The user chose another theme on another device | The page changes when the user comes back to it |
| Nobody has chosen a theme | The page follows the device |

`lib/theme.ts` does the part of the browser. `AccountTheme` in `features/account/settings` does the part of the account. It is around every page after the login, so the theme buttons do not know about the account.

### The layout of the app

`AppShell` in `features/shell` is around every page after the login.

| Screen | Menu |
|---|---|
| Desktop, from 1024 px | On the left, with icons and words |
| Tablet, from 768 px | On the left and narrow, with an icon above each word |
| Phone | The logo and the search at the top. A bar at the bottom with the first 4 pages. "Menu" opens a full page with all pages, the trash, the profile, the settings, the theme and the logout |

- All menus use one list, `menu-pages.ts`.
- `PageFrame` is the layout itself: the menu on the left, the bar on a phone and the part in the middle. `AppShell` and `AdminShell` both use it, and only their menus are different.
- The open page in the menu is as light as the front leaf of the logo. In the bar on a phone, it has a small mark. `aria-current` says the same to screen readers.
- The menu on the left ends with the user menu: name, email, profile, settings, theme and logout.
- The layout stays while the user moves between pages. Only the part inside `<main>` changes.

When a page cannot open, the user sees a `Message` in its place:

| What happens | Message | File |
|---|---|---|
| The page takes long | A loader. The menu stays | `app/(app)/loading.tsx` |
| A page after the login fails | "This page did not open". The menu stays | `app/(app)/error.tsx` |
| Another page fails | "This page did not open" | `app/error.tsx` |
| The root layout fails | "This page did not open" | `app/global-error.tsx` |
| The address does not exist | "There is nothing in this place" | `app/not-found.tsx` |

### Pages stay in memory

When the user opens another page, Next.js hides the old one and keeps it, so going back is fast. What the user typed also stays there. A page or form that must start again, such as the login or a form with a password, is inside `FreshVisit`.

## File Storage

The module `storage` keeps the content of files. Every other module uses it only through the interface `FileStorage`:

| Method | What it does |
|---|---|
| `isOn` | says if a storage service is connected. Without one, all other methods refuse |
| `save` | saves a file under our own random key (`FileKey`). It refuses a web page (`UnsupportedContentException`), because ImageKit never gives one back |
| `open` | gives back the content exactly as it was saved |
| `delete` | deletes the file. A file that is already gone is fine |

We use ImageKit and can move to another service later, such as Cloudflare R2. The three settings are in "Store Files with ImageKit" in [SETUP.md](SETUP.md). Without them, `SwitchedOffStorage` takes the place of ImageKit and refuses everything.

- The code for one service is one class in `storage/internal/provider/`, such as `ImageKitStorage`. Another service is another class with the same interface.
- The database stores our own file key and the storage name, never an address of the service. ImageKit deletes a file only by its own ID, so the small table `stored_files` remembers it. Only `storage` uses this table.
- `storage` does not know who owns a file. The module that uses it checks the owner, or the rules of a shared link, before it opens a file.
- Uploads and downloads go through our backend (No. 60 in [DECISIONS.md](DECISIONS.md)). An address of the storage service never leaves it, also not in an error.
- A file goes through in small parts. It never sits in our memory as a whole.
- `save` tries again after a short problem, such as no answer. When it still fails, a part of the file can be there, so the module that called it must delete the key.
- Save the key in the database first, then the file. After a crash, we still know the key and can delete the file. Deleting goes the other way: first the file, then the row.
- Never keep a database transaction open while a file goes to the storage or comes back. It can take seconds.
- The size limit is 20 MB for each file. Three places know it: `application.yaml`, `next.config.ts` (21 MB with the form around the file) and the table `files`.

### Uploading a File

`POST /api/v1/files` takes a form with one file:

1. The server puts the file on its own disk for a moment and counts the size. A larger file gets 413 `FILE_TOO_LARGE`, and one that did not arrive as a whole gets 400.
2. When a virus scanner is connected, it checks the file. A virus gets 400 `HARMFUL_FILE`. When the scanner does not answer, the user gets the general error, and nothing is saved.
3. `UploadService` saves a row in `files` without `uploaded_at`. In the same transaction, it checks that the user stays below 200 MB in one day, and that the whole app has space left (409 `STORAGE_FULL`). One lock lets only one upload do this at a time, so uploads at the same moment cannot pass a limit together.
4. The content goes to the storage. A web page gets 400 `WEB_PAGE_NOT_ALLOWED`, and nothing of it stays.
5. The row gets its `uploaded_at`. Only now the owner can see the file.

When the storage does not answer in step 4, the row stays without `uploaded_at`, because the content may still arrive later. Nobody sees such a row. After 10 minutes, it does not count as used space anymore. After one hour, a job deletes its content and the row.

### Downloading and Deleting a File

| Address | What it does |
|---|---|
| `GET /api/v1/files` | The newest files first, 20 on each page |
| `GET /api/v1/files/{fileId}` | The facts of one file, such as its name and size |
| `GET /api/v1/files/{fileId}/content` | The file itself |
| `PATCH /api/v1/files/{fileId}` | A new name |
| `DELETE /api/v1/files/{fileId}` | Moves the file to the trash. Its content stays in the storage |
| `POST /api/v1/files/{fileId}/restore` | Takes the file out of the trash |

- The file of another user, a file in the trash and a file that never arrived all get the same 404 `FILE_NOT_FOUND`. `FileEntity` has this rule in one place, so no search can forget it.
- The content goes from the storage to the visitor in small parts. When it breaks in the middle, the connection ends with an error, so half of a file never looks like the whole file.
- The browser always saves a file and never shows it (`Content-Disposition: attachment`). So a file can never run as a page of VeryPlace.

### Limits for Space and Traffic

Our storage service allows only some space, and some traffic in one month (No. 64 in [DECISIONS.md](DECISIONS.md)):

- **Space** is the sum of `files.size_bytes`, also for files in the trash. There is no second counter that could be wrong. A file that is deleted forever does not count for its user anymore, but for the whole app until its content is gone. For the whole app, the photos of the users count too: a module that keeps something in the storage says how much with `StorageUsage`.
- **Uploads of one day** (200 MB for each user) also count files that are gone already. Before the job deletes a young row, it writes its size into `deleted_uploads` and keeps it there for one day. Otherwise somebody could upload and delete all day long.
- **Traffic** is in `file_traffic`: one row for each day and user, and one more for the visitors of this user. `FileDownloads` is the only way to the content of a file. It checks the limits first, and counts the size when the download starts. Rows older than 30 days go away.
- Too much traffic gets 429 `DOWNLOAD_LIMIT_REACHED`. A visitor gets it before the open of the link counts.
- `GET /api/v1/file-storage` tells the website how much space the user has in use, and if files are on.
- `UsageWarnings` looks once an hour and warns the team at 80% and 95%, also about the size of the database.
- The numbers are settings, `veryplace.usage` in `application.yaml`. See "Watch the Free Plans" in [SETUP.md](SETUP.md).

### Profile Photos

The photo of a user belongs to `account`, not to the file library (No. 69 in [DECISIONS.md](DECISIONS.md)):

1. The user chooses a picture and moves it inside a square. The browser cuts it out and sends a JPEG. So every kind of picture works that the device can open.
2. `SquarePicture` checks the content, with `Pictures` in `common`. Only a real JPEG or PNG with at most 2048 x 2048 pixels passes, and we look at the size before we open the picture. Then it draws a new JPEG with at most 512 x 512 pixels. Nothing else from the file stays, such as the place where a photo was taken.
3. `PhotoService` saves a row in `account_photos`, then the picture in the storage, and only then sets `accounts.photo_id`. When the storage does not answer, the user keeps the old photo.

- A new photo is a new row with a new random address. So a browser can keep a photo for a year, and still nobody sees an old one. The old address stops at once.
- A visitor of a public profile gets the photo from an address of the profile (`PublicPhotos`). It works only while the profile is on and shows the photo, and a browser keeps it for 10 minutes.
- A row that no account uses is old. A job deletes its picture and the row one hour later. This also cleans up when an account is deleted for good.
- Without a storage service there are no photos, and everybody has the first letter of their name.

**The photo of a Google account:** Google sends its address only at a login. `GooglePhotos` keeps the address in the session. The server loads the picture only when the user wants to see it, only from Google's own address, without following it anywhere else, and with a limit for time and size. The browser never asks Google. A login never changes the photo.

### Sharing a File

`files.shared_item_id` is the link of a file. It is empty when the file is private. `FileShareService` is for the owner, and `SharedFileService` for the visitors:

1. The visitor clicks on "Download file". `sharing` checks all rules and counts the open.
2. In the same step, `SharedFileService` makes a random key for the download and saves only its hash in `shared_file_downloads`. The answer has the address with the key.
3. The browser loads the file from this address. It works for 10 minutes and 10 downloads. Each time, `checkStillOpen` looks if the owner stopped the link.
4. A job deletes old keys every hour.

Two kinds of files cannot have a link (No. 63 in [DECISIONS.md](DECISIONS.md)):

- A program. `ProgramNames` has the list of endings. A shared file cannot get such a name later.
- A file with the same content as one that VeryPlace blocked. `files.sha256` finds it.

A file in the trash keeps its `shared_item_id`, but nobody finds it, so the visitor sees that the link is turned off.

### Deleting Files for Good

`FileCleanup` has two jobs that run once an hour (No. 68 in [DECISIONS.md](DECISIONS.md)). They do nothing while no storage service is connected:

| Job | What it deletes |
|---|---|
| `delete-failed-uploads` | an upload that did not arrive within one hour |
| `delete-old-files` | a file that is in the trash for more than 30 days, or that its owner deleted forever, together with its link. Also the files of a removed account |

- The content leaves the storage first, and then the row goes. When the storage does not answer, the row stays, and `DueWork` tries again later.
- **A blocked link stays.** Its file goes away like every other one, but the table `blocked_files` keeps the checksum. So nobody can share the same content again. When an admin unblocks the link, the checksum does not count anymore. When the account of the owner is gone, it counts forever.
- To take a file out of the trash, lock its row and refuse a file that is there for more than 30 days. The job locks the row too, so only one of them wins.

The website passes uploads and downloads on to the backend, so Next.js has its own limits for the size and the time of a request. They are in `next.config.ts`.

## Security

| Topic | Plan |
|---|---|
| Login | Email and password, or Google |
| Private data | The backend checks the owner on every request |
| Shared items | The backend checks expiry, password and open limit before it shows anything |
| Bad content | Links to dangerous websites are found automatically. Anyone can report a shared link, and an admin can block it |
| Too many requests | Rate limits on login, sharing and public pages |
| Secrets | Stored in settings outside the code, never in Git |

All of this works today. The rules are mostly in `common/internal/security` and `application.yaml`:

| Topic | Rule |
|---|---|
| Access | Every address needs a login, unless it is in the list of public addresses |
| Admin area | Only for the account from `ADMIN_EMAIL`, with the password and a code from an app. For everybody else, its addresses do not exist. Everything that the admin changes is saved for one year |
| Blocked accounts | Nobody can log in, and everything that they share stops. Only the admin can end a block |
| Session | Saved in PostgreSQL. The browser holds only its ID, in a cookie that JavaScript cannot read. It ends when the browser closes, or after 1 day without use. A user can choose to stay logged in for 30 days. It also holds the names of the browser and the system, for the list of devices in the settings |
| Login with Google | Two addresses with their own rules, in `account/internal/google`. It is off without the keys from Google |
| Requests from other websites (CSRF) | Every change needs the token from the `XSRF-TOKEN` cookie in the `X-XSRF-TOKEN` header. A token in a form does not count, so the server never reads an upload that it then refuses |
| Other websites that read our API (CORS) | Not allowed |
| Headers | No caching, no showing in frames, no guessing of file types, and no use of our files on other websites |
| Files | The browser saves a file and never shows it. Programs cannot be shared. A virus scanner can check every new file, but is off until we have a larger server |
| Too many requests | Each module sets its own limits with `RateLimiter`. The numbers are in PostgreSQL, so all copies of the backend share them |
| Space and traffic for files | One user can upload 200 MB and download 500 MB of their own files in one day. Visitors can download 300 MB in one day from the files of one user. The whole app stops before the plan of the storage service ends |
| Large requests | JSON can have up to 1 MB, and an upload 21 MB. Only the addresses for files, for the profile photo and for a picture in feedback read an upload |
| Shared items | End date, password, limit for opens, "turned off" and "blocked" work inside the backend, with limits for wrong passwords and for new items. A new link can have an end date, a password and a limit. Owners can change, turn off and delete their links, and see how often people opened them. Visitors can open links, with a limit for those who guess. With a key, links to websites that Google knows as dangerous are refused or stopped. Anyone can report an item, and the admin can turn it off |
| Security history | Logins and changes such as a new password are saved for 90 days, for the owner of the account. No IP address and no wrong logins |
| Scripts on our pages | Only our own scripts run, and pages load nothing from other websites (`frontend/src/proxy.ts`) |
| Only our website | On the real site, the backend answers only requests with the secret of our website (`FRONTEND_SECRET`). `FrontendOnlyFilter` checks it before everything else |
| Address of the user | On the real site, the website sends it in `X-Forwarded-For`, and the backend believes it only together with the secret. Without a secret, it is the address of the connection, or `FORWARD_HEADERS_STRATEGY=native` reads it from a proxy in a private network |

## Ready for Growth

| What may happen | What we do |
|---|---|
| New feature | Add one backend module and one frontend feature folder |
| Many more users | Run more copies of the backend. It keeps no user data on the server itself |
| Heavy background jobs | Run the jobs on their own server, with the same code |
| Mobile app or browser extension | Use the same API. `/api/v1` keeps old versions working |
| More files than the free plan allows | Choose a larger plan and change `MAX_FILE_STORAGE` and `MAX_FILE_TRAFFIC` |
| New storage service | Write one new class for the interface `FileStorage`, and copy the files |
| One module is too heavy | Move that module to its own service |

## Docker and Automatic Checks

- Each app has its own `Dockerfile`, so each one can be deployed alone.
- The apps do not run as the root user inside Docker.
- `docker-compose.yml` starts only the database by default. The `app` profile starts everything.

| File | Runs when | What it does |
|---|---|---|
| `backend.yml` | backend files change | builds and tests with a real PostgreSQL |
| `frontend.yml` | frontend files or the API contract change | checks code, types and tests, then builds |
| `docker.yml` | Docker files or backend app files change | builds and starts the whole app |
| `e2e.yml` (planned) | push to `main` | tests full user flows |
| `deploy.yml` (planned) | not decided | puts the app online |

**The real site (Planned):** The website runs on Vercel, the backend on Render, the database at Aiven and the files at ImageKit, all with free plans. The limits and what we change before are in No. 91 in [DECISIONS.md](DECISIONS.md).

## Not Decided Yet

- The detailed database design

The reasons for our choices are in [DECISIONS.md](DECISIONS.md).
