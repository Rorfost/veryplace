# Decisions

This folder has our important choices, in short form.

- **What:** the choice we made
- **Why:** the reason
- **How:** how we use it in the project

**Accepted** means we follow it now. **Proposed** means it is a suggestion and still needs a final yes.

Every decision has a number that never changes. Code and documents use it, such as "No. 45".

| File | What is in it |
|---|---|
| [Technology](TECHNOLOGY.md) | The tools, the shape of the code, the look, and how the real site runs. |
| [Accounts and Safety](ACCOUNTS_AND_SAFETY.md) | Login, the data of a person, the admin, reports, and privacy. |
| [Notes, Files and Tasks](NOTES_FILES_AND_TASKS.md) | The things that people save: notes, files, tasks, bookmarks, the search and the trash. |
| [Sharing and Collections](SHARING_AND_COLLECTIONS.md) | Links, collections, access for other people, votes, public profiles and shared pages. |

## All Decisions

### Technology

| No. | Decision | Status |
|---|---|---|
| 1 | [One repo, organized by feature](TECHNOLOGY.md#1-one-repo-organized-by-feature) | Accepted |
| 2 | [Java and Spring Boot for the backend](TECHNOLOGY.md#2-java-and-spring-boot-for-the-backend) | Accepted |
| 3 | [Next.js for the frontend](TECHNOLOGY.md#3-nextjs-for-the-frontend) | Accepted |
| 4 | [One backend app with modules](TECHNOLOGY.md#4-one-backend-app-with-modules) | Accepted |
| 5 | [PostgreSQL as the main database](TECHNOLOGY.md#5-postgresql-as-the-main-database) | Accepted |
| 6 | [ImageKit first, Cloudflare R2 later](TECHNOLOGY.md#6-imagekit-first-cloudflare-r2-later) | Accepted |
| 9 | [AGPL-3.0 license](TECHNOLOGY.md#9-agpl-30-license) | Accepted |
| 10 | [Our own brand identity](TECHNOLOGY.md#10-our-own-brand-identity) | Replaced by No. 44 |
| 11 | [Docker for local setup](TECHNOLOGY.md#11-docker-for-local-setup) | Accepted |
| 12 | [GitHub Actions for automatic checks](TECHNOLOGY.md#12-github-actions-for-automatic-checks) | Accepted |
| 13 | [pnpm with a fixed version](TECHNOLOGY.md#13-pnpm-with-a-fixed-version) | Accepted |
| 14 | [4 spaces everywhere](TECHNOLOGY.md#14-4-spaces-everywhere) | Accepted |
| 15 | [Rules for future growth](TECHNOLOGY.md#15-rules-for-future-growth) | Accepted |
| 16 | [Features of the first release](TECHNOLOGY.md#16-features-of-the-first-release) | Accepted |
| 18 | [UUID version 7 for IDs](TECHNOLOGY.md#18-uuid-version-7-for-ids) | Accepted |
| 19 | [Lombok for repeated Java code](TECHNOLOGY.md#19-lombok-for-repeated-java-code) | Accepted |
| 20 | [Sessions in PostgreSQL](TECHNOLOGY.md#20-sessions-in-postgresql) | Accepted |
| 22 | [Emails through the Gmail API](TECHNOLOGY.md#22-emails-through-the-gmail-api) | Accepted |
| 24 | [Rate limits in PostgreSQL](TECHNOLOGY.md#24-rate-limits-in-postgresql) | Accepted |
| 25 | [Shared parts and two themes](TECHNOLOGY.md#25-shared-parts-and-two-themes) | Accepted |
| 26 | [The browser reaches the backend through the frontend](TECHNOLOGY.md#26-the-browser-reaches-the-backend-through-the-frontend) | Accepted |
| 27 | [A strict rule for scripts on every page](TECHNOLOGY.md#27-a-strict-rule-for-scripts-on-every-page) | Accepted |
| 31 | [Names of API addresses](TECHNOLOGY.md#31-names-of-api-addresses) | Accepted |
| 32 | [Folders inside a module](TECHNOLOGY.md#32-folders-inside-a-module) | Accepted |
| 33 | [One contract for the API](TECHNOLOGY.md#33-one-contract-for-the-api) | Accepted |
| 34 | [Libraries for forms and animation](TECHNOLOGY.md#34-libraries-for-forms-and-animation) | Accepted |
| 35 | [The server checks the login before a private page](TECHNOLOGY.md#35-the-server-checks-the-login-before-a-private-page) | Accepted |
| 36 | [The menu of the app](TECHNOLOGY.md#36-the-menu-of-the-app) | Accepted |
| 42 | [Long lists use a cursor](TECHNOLOGY.md#42-long-lists-use-a-cursor) | Accepted |
| 44 | [New brand: a fan of four leaves](TECHNOLOGY.md#44-new-brand-a-fan-of-four-leaves) | Accepted |
| 56 | [Our own small chart](TECHNOLOGY.md#56-our-own-small-chart) | Accepted |
| 67 | [Background jobs without an extra library](TECHNOLOGY.md#67-background-jobs-without-an-extra-library) | Accepted |
| 91 | [The first real site runs on free plans](TECHNOLOGY.md#91-the-first-real-site-runs-on-free-plans) | Accepted |
| 94 | [Journeys in a real browser with Playwright](TECHNOLOGY.md#94-journeys-in-a-real-browser-with-playwright) | Accepted |
| 95 | [Who tells us when something is wrong](TECHNOLOGY.md#95-who-tells-us-when-something-is-wrong) | Accepted |
| 96 | [Our own backup every night](TECHNOLOGY.md#96-our-own-backup-every-night) | Accepted |
| 97 | [Fast pages that work for everybody](TECHNOLOGY.md#97-fast-pages-that-work-for-everybody) | Accepted |
| 98 | [Two addresses that show where a problem is](TECHNOLOGY.md#98-two-addresses-that-show-where-a-problem-is) | Accepted |
| 139 | [A calm design for the pages to work in](TECHNOLOGY.md#139-a-calm-design-for-the-pages-to-work-in) | Accepted |
| 102 | [What we do not build now](TECHNOLOGY.md#102-what-we-do-not-build-now) | Accepted |

### Accounts and Safety

| No. | Decision | Status |
|---|---|---|
| 7 | [Login with secure cookies](ACCOUNTS_AND_SAFETY.md#7-login-with-secure-cookies) | Accepted |
| 8 | [Feedback and reports inside our own app](ACCOUNTS_AND_SAFETY.md#8-feedback-and-reports-inside-our-own-app) | Accepted |
| 21 | [Sign-up and password rules](ACCOUNTS_AND_SAFETY.md#21-sign-up-and-password-rules) | Accepted |
| 23 | [Confirm the email with a link and the password](ACCOUNTS_AND_SAFETY.md#23-confirm-the-email-with-a-link-and-the-password) | Accepted |
| 28 | [Login rules](ACCOUNTS_AND_SAFETY.md#28-login-rules) | Accepted |
| 29 | [Forgotten passwords](ACCOUNTS_AND_SAFETY.md#29-forgotten-passwords) | Accepted |
| 30 | [Login with Google](ACCOUNTS_AND_SAFETY.md#30-login-with-google) | Accepted |
| 37 | [Usernames](ACCOUNTS_AND_SAFETY.md#37-usernames) | Accepted |
| 38 | [Settings belong to the account](ACCOUNTS_AND_SAFETY.md#38-settings-belong-to-the-account) | Accepted |
| 39 | [Change the password and see the devices](ACCOUNTS_AND_SAFETY.md#39-change-the-password-and-see-the-devices) | Accepted |
| 40 | [Change the email address](ACCOUNTS_AND_SAFETY.md#40-change-the-email-address) | Accepted |
| 41 | [A security history for each account](ACCOUNTS_AND_SAFETY.md#41-a-security-history-for-each-account) | Accepted |
| 43 | [Delete and restore an account](ACCOUNTS_AND_SAFETY.md#43-delete-and-restore-an-account) | Accepted |
| 69 | [Profile photos](ACCOUNTS_AND_SAFETY.md#69-profile-photos) | Accepted |
| 70 | [Who the admin is, and how the admin area opens](ACCOUNTS_AND_SAFETY.md#70-who-the-admin-is-and-how-the-admin-area-opens) | Accepted |
| 71 | [The admin panel is a part of our website](ACCOUNTS_AND_SAFETY.md#71-the-admin-panel-is-a-part-of-our-website) | Accepted |
| 72 | [What users can send us, and how long we keep it](ACCOUNTS_AND_SAFETY.md#72-what-users-can-send-us-and-how-long-we-keep-it) | Accepted |
| 73 | [How people report something that others share](ACCOUNTS_AND_SAFETY.md#73-how-people-report-something-that-others-share) | Accepted |
| 74 | [How the admin decides about reports](ACCOUNTS_AND_SAFETY.md#74-how-the-admin-decides-about-reports) | Accepted |
| 75 | [What the admin can see about one user](ACCOUNTS_AND_SAFETY.md#75-what-the-admin-can-see-about-one-user) | Accepted |
| 76 | [What the admin can do with an account](ACCOUNTS_AND_SAFETY.md#76-what-the-admin-can-do-with-an-account) | Accepted |
| 88 | [Download all my data as one ZIP file](ACCOUNTS_AND_SAFETY.md#88-download-all-my-data-as-one-zip-file) | Accepted |
| 89 | [Remove an account for good](ACCOUNTS_AND_SAFETY.md#89-remove-an-account-for-good) | Accepted |
| 90 | [The pages to leave](ACCOUNTS_AND_SAFETY.md#90-the-pages-to-leave) | Accepted |
| 92 | [How we see if VeryPlace works for people](ACCOUNTS_AND_SAFETY.md#92-how-we-see-if-veryplace-works-for-people) | Accepted |
| 93 | [The privacy policy and the terms](ACCOUNTS_AND_SAFETY.md#93-the-privacy-policy-and-the-terms) | Accepted |
| 117 | [Reports about things that only some people can open](ACCOUNTS_AND_SAFETY.md#117-reports-about-things-that-only-some-people-can-open) | Accepted |
| 122 | [How we stop a bad profile or a bad photo](ACCOUNTS_AND_SAFETY.md#122-how-we-stop-a-bad-profile-or-a-bad-photo) | Accepted |
| 136 | [We count visits, and nobody who visits](ACCOUNTS_AND_SAFETY.md#136-we-count-visits-and-nobody-who-visits) | Accepted |
| 137 | [More control for the admin, but no private content](ACCOUNTS_AND_SAFETY.md#137-more-control-for-the-admin-but-no-private-content) | Accepted |
| 138 | [A developer mode that people find by themselves](ACCOUNTS_AND_SAFETY.md#138-a-developer-mode-that-people-find-by-themselves) | Accepted |

### Notes, Files and Tasks

| No. | Decision | Status |
|---|---|---|
| 17 | [Trash, and how long we keep deleted data](NOTES_FILES_AND_TASKS.md#17-trash-and-how-long-we-keep-deleted-data) | Accepted |
| 59 | [How the trash works](NOTES_FILES_AND_TASKS.md#59-how-the-trash-works) | Accepted |
| 60 | [One module for all stored files](NOTES_FILES_AND_TASKS.md#60-one-module-for-all-stored-files) | Accepted |
| 61 | [What people can upload](NOTES_FILES_AND_TASKS.md#61-what-people-can-upload) | Accepted |
| 63 | [Harmful files](NOTES_FILES_AND_TASKS.md#63-harmful-files) | Accepted |
| 64 | [Space and traffic for files](NOTES_FILES_AND_TASKS.md#64-space-and-traffic-for-files) | Accepted |
| 65 | [How uploads work in the browser](NOTES_FILES_AND_TASKS.md#65-how-uploads-work-in-the-browser) | Accepted |
| 68 | [What we delete by ourselves, and when](NOTES_FILES_AND_TASKS.md#68-what-we-delete-by-ourselves-and-when) | Accepted |
| 77 | [The text editor for notes, and a safe format](NOTES_FILES_AND_TASKS.md#77-the-text-editor-for-notes-and-a-safe-format) | Accepted |
| 78 | [Notes save by themselves, and never overwrite another text](NOTES_FILES_AND_TASKS.md#78-notes-save-by-themselves-and-never-overwrite-another-text) | Accepted |
| 79 | [Folders and tags for notes](NOTES_FILES_AND_TASKS.md#79-folders-and-tags-for-notes) | Folders replaced by No. 99 |
| 80 | [How the search in notes works](NOTES_FILES_AND_TASKS.md#80-how-the-search-in-notes-works) | Accepted |
| 81 | [One list of tasks with views](NOTES_FILES_AND_TASKS.md#81-one-list-of-tasks-with-views) | Accepted |
| 82 | [Due dates, reminders and time zones](NOTES_FILES_AND_TASKS.md#82-due-dates-reminders-and-time-zones) | Accepted |
| 83 | [Reminders come by email](NOTES_FILES_AND_TASKS.md#83-reminders-come-by-email) | Accepted |
| 84 | [The title of a bookmark comes from the website](NOTES_FILES_AND_TASKS.md#84-the-title-of-a-bookmark-comes-from-the-website) | Accepted |
| 85 | [Folders and tags for bookmarks](NOTES_FILES_AND_TASKS.md#85-folders-and-tags-for-bookmarks) | Folders replaced by No. 99 |
| 86 | [What the trash shows, and "Delete forever"](NOTES_FILES_AND_TASKS.md#86-what-the-trash-shows-and-delete-forever) | Accepted |
| 87 | [One search for everything](NOTES_FILES_AND_TASKS.md#87-one-search-for-everything) | Accepted |
| 110 | [Old versions of a note](NOTES_FILES_AND_TASKS.md#110-old-versions-of-a-note) | Accepted |
| 130 | [Pictures in notes belong to the note](NOTES_FILES_AND_TASKS.md#130-pictures-in-notes-belong-to-the-note) | Accepted |
| 131 | [Save from any website and any app without an extension](NOTES_FILES_AND_TASKS.md#131-save-from-any-website-and-any-app-without-an-extension) | Accepted |
| 132 | [The browser reads the files of an import](NOTES_FILES_AND_TASKS.md#132-the-browser-reads-the-files-of-an-import) | Accepted |

### Sharing and Collections

| No. | Decision | Status |
|---|---|---|
| 45 | [One set of rules for everything that is shared](SHARING_AND_COLLECTIONS.md#45-one-set-of-rules-for-everything-that-is-shared) | Accepted |
| 46 | [Short random codes for links](SHARING_AND_COLLECTIONS.md#46-short-random-codes-for-links) | Accepted |
| 47 | [Which addresses a short link accepts](SHARING_AND_COLLECTIONS.md#47-which-addresses-a-short-link-accepts) | Accepted |
| 48 | [Own names for links](SHARING_AND_COLLECTIONS.md#48-own-names-for-links) | Accepted |
| 49 | [Stop spam and harmful links](SHARING_AND_COLLECTIONS.md#49-stop-spam-and-harmful-links) | Accepted |
| 50 | [How a shared link opens](SHARING_AND_COLLECTIONS.md#50-how-a-shared-link-opens) | Accepted |
| 51 | [What owners can change later](SHARING_AND_COLLECTIONS.md#51-what-owners-can-change-later) | Accepted |
| 52 | [Count opens, and nothing about the visitors](SHARING_AND_COLLECTIONS.md#52-count-opens-and-nothing-about-the-visitors) | Accepted |
| 53 | [Shared texts are only text](SHARING_AND_COLLECTIONS.md#53-shared-texts-are-only-text) | Accepted |
| 54 | [Secrets open one time, and we cannot read them](SHARING_AND_COLLECTIONS.md#54-secrets-open-one-time-and-we-cannot-read-them) | Accepted |
| 55 | [QR codes in our own look](SHARING_AND_COLLECTIONS.md#55-qr-codes-in-our-own-look) | Accepted |
| 57 | [Check links with Google Web Risk](SHARING_AND_COLLECTIONS.md#57-check-links-with-google-web-risk) | Accepted. Off until we have a key |
| 58 | [Share without an account](SHARING_AND_COLLECTIONS.md#58-share-without-an-account) | Accepted |
| 62 | [How people share a file](SHARING_AND_COLLECTIONS.md#62-how-people-share-a-file) | Accepted |
| 66 | [Sharing on the page of a file](SHARING_AND_COLLECTIONS.md#66-sharing-on-the-page-of-a-file) | Accepted |
| 99 | [Collections connect everything](SHARING_AND_COLLECTIONS.md#99-collections-connect-everything) | Accepted |
| 100 | [Who can open a thing, and what they can do](SHARING_AND_COLLECTIONS.md#100-who-can-open-a-thing-and-what-they-can-do) | Accepted |
| 101 | [Everything in a collection belongs to its owner](SHARING_AND_COLLECTIONS.md#101-everything-in-a-collection-belongs-to-its-owner) | Accepted |
| 103 | [Voting and sharing the work in a collection](SHARING_AND_COLLECTIONS.md#103-voting-and-sharing-the-work-in-a-collection) | Accepted |
| 104 | [The owner is the admin of a collection](SHARING_AND_COLLECTIONS.md#104-the-owner-is-the-admin-of-a-collection) | Accepted |
| 105 | [Sharing notes and bookmarks](SHARING_AND_COLLECTIONS.md#105-sharing-notes-and-bookmarks) | Accepted |
| 106 | [One visit to a shared collection](SHARING_AND_COLLECTIONS.md#106-one-visit-to-a-shared-collection) | Accepted |
| 107 | [What visitors of a collection see](SHARING_AND_COLLECTIONS.md#107-what-visitors-of-a-collection-see) | Accepted |
| 108 | [Steps, and the words of the website](SHARING_AND_COLLECTIONS.md#108-steps-and-the-words-of-the-website) | Accepted |
| 109 | [One place decides what a person can do](SHARING_AND_COLLECTIONS.md#109-one-place-decides-what-a-person-can-do) | Accepted |
| 111 | [Invitations by username and email](SHARING_AND_COLLECTIONS.md#111-invitations-by-username-and-email) | Accepted |
| 112 | [A link that lets people edit](SHARING_AND_COLLECTIONS.md#112-a-link-that-lets-people-edit) | Accepted |
| 113 | ["Shared by me" shows everything that is open](SHARING_AND_COLLECTIONS.md#113-shared-by-me-shows-everything-that-is-open) | Accepted |
| 114 | [Several people in one collection](SHARING_AND_COLLECTIONS.md#114-several-people-in-one-collection) | Accepted |
| 115 | [A short history of a collection](SHARING_AND_COLLECTIONS.md#115-a-short-history-of-a-collection) | Accepted |
| 116 | [One page for the owner of a collection](SHARING_AND_COLLECTIONS.md#116-one-page-for-the-owner-of-a-collection) | Accepted |
| 118 | [Save a copy: what comes along, and one content for all copies of a file](SHARING_AND_COLLECTIONS.md#118-save-a-copy-what-comes-along-and-one-content-for-all-copies-of-a-file) | Accepted |
| 119 | [A few examples to start with](SHARING_AND_COLLECTIONS.md#119-a-few-examples-to-start-with) | Accepted |
| 120 | [The public profile: the address, and who sees it](SHARING_AND_COLLECTIONS.md#120-the-public-profile-the-address-and-who-sees-it) | Accepted |
| 121 | [Only open links come on a public profile](SHARING_AND_COLLECTIONS.md#121-only-open-links-come-on-a-public-profile) | Accepted |
| 123 | [Collect from others: things wait for a yes of the owner](SHARING_AND_COLLECTIONS.md#123-collect-from-others-things-wait-for-a-yes-of-the-owner) | Accepted |
| 124 | [Several links to the same thing](SHARING_AND_COLLECTIONS.md#124-several-links-to-the-same-thing) | Accepted |
| 125 | [Votes live in a collection](SHARING_AND_COLLECTIONS.md#125-votes-live-in-a-collection) | Accepted |
| 126 | [Taking things, and what the owner of a wish list never learns](SHARING_AND_COLLECTIONS.md#126-taking-things-and-what-the-owner-of-a-wish-list-never-learns) | Accepted |
| 127 | [A tap before the login is not lost](SHARING_AND_COLLECTIONS.md#127-a-tap-before-the-login-is-not-lost) | Accepted |
| 128 | [Emails about groups, and one switch for each kind](SHARING_AND_COLLECTIONS.md#128-emails-about-groups-and-one-switch-for-each-kind) | Accepted |
| 129 | [A link that opens on a day, and surprises](SHARING_AND_COLLECTIONS.md#129-a-link-that-opens-on-a-day-and-surprises) | Accepted |
| 133 | [Covers, a gallery, and one small copy of each picture](SHARING_AND_COLLECTIONS.md#133-covers-a-gallery-and-one-small-copy-of-each-picture) | Accepted |
| 134 | [Follow a collection with one email a day](SHARING_AND_COLLECTIONS.md#134-follow-a-collection-with-one-email-a-day) | Accepted |
| 135 | [The browser prints a collection](SHARING_AND_COLLECTIONS.md#135-the-browser-prints-a-collection) | Accepted |
| 140 | [Public collections and the page "Discover"](SHARING_AND_COLLECTIONS.md#140-public-collections-and-the-page-discover) | Accepted |
| 141 | [Followers and thanks](SHARING_AND_COLLECTIONS.md#141-followers-and-thanks) | Accepted |
| 142 | [Comments are only for the people of a collection](SHARING_AND_COLLECTIONS.md#142-comments-are-only-for-the-people-of-a-collection) | Accepted |
| 143 | [A public profile looks like a page in a social network](SHARING_AND_COLLECTIONS.md#143-a-public-profile-looks-like-a-page-in-a-social-network) | Accepted |
| 144 | [The website is the app](TECHNOLOGY.md#144-the-website-is-the-app) | Accepted |

## Add a New Decision

Copy this into the file that fits, and use the next number of all four files. Also add a line to the table above. If a decision changes, do not delete it. Mark it as **Replaced by No. X**.

```
## 145. Short title

- **What:**
- **Why:**
- **How:**
- **Date:**
```
