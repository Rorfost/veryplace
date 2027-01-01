# API

The website talks to the backend with this API. This page helps you to find an address.

| Where | What you find |
|---|---|
| [`/developers/api`](ARCHITECTURE.md#developer-mode) on the website | every address in chapters, with each field, the errors, an example, and "Try it". It needs developer mode |
| `make api-docs`, then `http://localhost:8081` | the same contract in Swagger UI, without our app |
| `backend/openapi.json` | the contract itself (OpenAPI 3.1), made from the code by a test |
| this page | a short list of the addresses, with links to how they work |

The contract has 6 parts: Start, Account, Things, Sharing, Visitors and Admin. Each part has chapters, such as "Notes". They are in `ApiContractGroups`, and the text of the first page is in `backend/src/test/resources/api/introduction.md`.

Every address starts with `/api/v1`. Some tables below leave this part out.

## How It Works

- **Login:** a secure cookie. There are no tokens or keys for other programs.
- **Changes need a CSRF token.** The browser gets it from `GET /csrf-token` in a cookie, and sends it back in the header `X-XSRF-TOKEN`. So another website cannot change something for our user.
- **Errors** all have the same form, with a fixed `code`. See [Errors](CODE_RULES.md#errors).
- **404 also means "not yours".** So nobody can find out what exists.
- **Limits:** too many requests give 429, and the header `Retry-After` says how many seconds to wait.
- **Long lists** come in pages. The answer has `nextCursor`, and `?cursor=` gets the next page.
- **`PATCH` changes only the fields that you send.**
- **Dates** are in UTC, such as `2026-12-23T10:30:00Z`.

The rules for a new address are in [CODE_RULES.md](CODE_RULES.md#api). After a change, run `make api`.

## Login and Sign-Up

These are actions, so they are all under `/auth`:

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

`GET /api/v1/csrf-token` gives the browser its CSRF token. `GET /api/v1/status` tells a watching service if everything works. See [Background Jobs](ARCHITECTURE.md#background-jobs). `GET /api/v1/health` and `GET /api/v1/health/services` show where a problem is. See [Health](ARCHITECTURE.md#health).

## The Things of a User

All of them need a login, and show only what belongs to this user:

| Address | What it is |
|---|---|
| `/api/v1/accounts/me` | the account of the user who is logged in. `GET` reads it and `PATCH` changes the name |
| `/api/v1/accounts/me/photo` | the profile photo of that user. `POST` saves a new one and `DELETE` removes it |
| `GET /api/v1/accounts/me/google-photo` | the photo of the Google account, after a login with Google. It is only for a look and saves nothing |
| `GET /api/v1/profile-photos/{photoId}` | a profile photo, for its owner and for people who share something with them |
| `/api/v1/accounts/me/username` | the username of that user. `GET` also gives a suggestion before the first choice, and `PATCH` chooses or changes it |
| `/api/v1/accounts/me/settings` | the settings of that user. `GET` reads them and `PATCH` changes only the ones you send: the theme, the time zone and developer mode |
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
| `POST /api/v1/links` | creates a short link for that user. The answer has the address to share, such as `https://veryplace.example/s/k7m2xq9r`, or `/s/raj/my-guide` with a name |
| `GET /api/v1/links?search=photo&working=true` | the short links of that user, 20 at a time. `search` looks in the long address, the code and the name. `working` shows only links that people can open, or only the others. `targetUrl` shows only the links to exactly this address |
| `/api/v1/links/{linkId}` | one of these links. `GET` reads it, `PATCH` changes only the fields that you send or turns it off and on, and `DELETE` deletes it for good |
| `GET /api/v1/links/{linkId}/analytics?days=30&timeZone=Asia/Kolkata` | how often people opened this link in the last days: each day, the websites they came from, and their kinds of devices |
| `/api/v1/texts`, `/api/v1/texts/{textId}` and `/api/v1/texts/{textId}/analytics` | the same for shared texts. The list has only the first 200 characters of each text |
| `GET /api/v1/links/{linkId}/qr-code?format=SVG` and `GET /api/v1/texts/{textId}/qr-code?format=SVG` | a picture that opens the link when somebody scans it, as SVG or PNG |
| `/api/v1/files` and `/api/v1/files/{fileId}` | the files of that user. See [Downloading and Deleting a File](ARCHITECTURE.md#downloading-and-deleting-a-file) |
| `/api/v1/file-storage` | how much space the files of that user need, and if files are on |
| `/api/v1/files/{fileId}/share` | the link to a file. `POST` makes it, `PATCH` changes its rules, and `DELETE` deletes it, so the file is private again. The file itself shows the link in `share` |
| `/api/v1/files/{fileId}/analytics` and `/qr-code` | the same as for links |
| `/api/v1/secrets` and `/api/v1/secrets/{secretId}` | the secrets of that user. `POST` saves a locked secret, `GET` says if and when somebody opened it, and `DELETE` deletes it for good. No answer has the content |
| `/api/v1/notes` and `/api/v1/notes/{noteId}` | the notes of that user. The list has only the first 200 characters of each note. `collectionId`, `tagId` and `search` choose which ones. `DELETE` puts a note into the trash. See [Notes](ARCHITECTURE.md#notes) |
| `PATCH /api/v1/notes/{noteId}/text` | saves a new title or text, with the version that the user saw |
| `/api/v1/notes/{noteId}/share`, `/analytics` and `/qr-code` | the link to a note, the same as for files. The note shows it in `share`, and the list has `isShared` |
| `POST /api/v1/notes/{noteId}/restore` | takes a note out of the trash, for 30 days. Its link works again |
| `/api/v1/tasks` and `/api/v1/tasks/{taskId}` | the tasks of that user, 50 on each page. `view`, `priority` and `tagId` choose which ones, and `sort` the order. `PATCH` changes only the fields that it has, and `DELETE` puts a task into the trash. See [Tasks](ARCHITECTURE.md#tasks) |
| `POST /api/v1/tasks/{taskId}/restore` | takes a task out of the trash, for 30 days |
| `/api/v1/bookmarks` and `/api/v1/bookmarks/{bookmarkId}` | the bookmarks of that user, 50 on each page. `collectionId` and `tagId` choose which ones, and `collectionIds` in the answer says where each one is. `POST` also answers when the user has this website already: `isNew` is then false. `DELETE` puts a bookmark into the trash. See [Bookmarks](ARCHITECTURE.md#bookmarks) |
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
| `/api/v1/my-profile` | the public profile of that user, also when it is off. `PATCH` changes only the fields that it gets. See [Public Profiles](ARCHITECTURE.md#public-profiles) |
| `PUT /api/v1/my-profile/links` | saves all links of the profile, in their order |
| `PUT` and `DELETE /api/v1/my-profile/things/{kind}/{thingId}` | shows a thing on the profile, or takes it off. `PUT /api/v1/my-profile/things` saves the order |
| `GET /api/v1/my-profile/qr-code?format=SVG` | the QR code with the address of the profile |
| `POST /api/v1/files/{fileId}/restore` | takes a file out of the trash, for 30 days. Its link works again |
| `GET /api/v1/trash` | the deleted notes, tasks, bookmarks, files and collections of that user, 20 on each page, the last deleted first. Only their names. `DELETE` empties the trash. See [Trash](ARCHITECTURE.md#trash) |
| `DELETE /api/v1/trash/{kind}/{itemId}` | deletes one item in the trash forever |
| `POST /api/v1/search` | finds everything of that user that has all `words`, 20 on each page. Empty `words` show the newest things. `kind` and `period` choose which ones. It is a `POST` that changes nothing, so the words are not in an address. See [Search](ARCHITECTURE.md#search) |
| `GET /api/v1/dashboard` | at most 5 items of each kind: tasks that are due soon, the last notes and bookmarks, and links that work. See [Dashboard](ARCHITECTURE.md#dashboard) |
| `/api/v1/tags` and `/api/v1/tags/{tagId}` | the tags of that user. `DELETE` takes the tag off everything |
| `POST /api/v1/feedback` | tells us about a problem or an idea. See [Feedback](ARCHITECTURE.md#feedback) |
| `POST /api/v1/feedback/{feedbackId}/screenshot` | adds a picture to that message, for one hour. The user cannot open the message or the picture again |

## Collections Together

These also need a login. They work for the owner, and for people in the list as far as their right goes.

| Address | What it is |
|---|---|
| `/access/{kind}/{itemId}/people` and `/{personId}` | who can open a thing, and with which right. `POST /{personId}/restore` gives the access back |
| `/shared-with-me` and `/shared-by-me` | what other people share with me, and what of mine is open |
| `/blocked-people` | the people who cannot share with me anymore |
| `/thing-links/{kind}/{thingId}` | all links to one thing, up to 10 |
| `/collections/{collectionId}/collecting` | lets other people add things with a link. `PUT` switches it on, and `DELETE` off |
| `/collections/{collectionId}/waiting-things` | what people sent. `POST /keep` and `POST /delete` decide about it. `GET /waiting-files/{fileId}/content` looks into a file before |
| `/collections/{collectionId}/votes` and `/votes/{voteId}` | the votes. Below a vote are `/my-vote`, `/answers`, `/end`, `/chosen`, `/reopen`, `/reminders` and `/restore` |
| `/collections/{collectionId}/work`, `/work-rules` and `/given-work` | who does what, if people can take things, and giving a thing to somebody |
| `/collections/{collectionId}/things/{placeId}/take` and `/work-place` | takes a thing, and says how many people can take it and until when |
| `/my-work` and `/my-work/{workId}` | what I have to do in all collections |
| `/collections/{collectionId}/cover` | the own picture on a collection. The patterns and the look are in `PATCH /collections/{collectionId}` |
| `PUT` and `DELETE /collections/{collectionId}/follow` | gets an email when something is new, or stops it |
| `GET` and `POST /collections/{collectionId}/comments` | the comments, the newest first. Visitors with a link get nothing |
| `DELETE /collection-comments/{commentId}` | for its writer and the owner of the collection |
| `GET`, `PUT` and `DELETE /collections/{collectionId}/publication` | if everybody finds it on Discover, and what is missing for that. Only for the owner |
| `/public-collections/{collectionId}/thanks` | says thank you with `PUT`, and takes it back with `DELETE` |
| `GET /followed-collections` | the public collections of people who I follow |
| `/profiles/{username}/follow` | follows a person with `PUT`, and stops with `DELETE` |
| `GET /my-followers` and `GET /followed-people` | who follows me, and who I follow. `DELETE /my-followers/{followerId}` removes a follower |
| `/ready-starts` | ready collections to start with |
| `POST /saved-copies` and `/saved-copies/from-link` | saves an own copy of what somebody shares |
| `/email-settings` | which emails I get |

## Pictures, Old Versions and Import

| Address | What it is |
|---|---|
| `GET /files/{fileId}/preview` | the small copy of a picture |
| `/notes/{noteId}/pictures` and `/{pictureId}` | the pictures in a note |
| `/notes/{noteId}/versions` and `/{versionId}` | the old versions of a note. `POST /restore` brings one back |
| `POST /bookmarks/import/check` and `POST /bookmarks/import` | says which addresses the user has already, and saves up to 200 at a time |

## Sharing Without an Account

People without an account can share links and texts too. Only the last address here needs a login:

| Address | What it is |
|---|---|
| `GET /api/v1/guest-sharing` | says if sharing without an account is on |
| `POST /api/v1/guest-links` and `POST /api/v1/guest-texts` | shares something for 30 days. The answer has the link, and a secret key that only this browser gets |
| `DELETE /api/v1/guest-items/{itemId}` | deletes it, with the key in the header `X-Item-Key` |
| `POST /api/v1/accounts/me/guest-items` | moves such items into the account of the user who is logged in, with their keys |

## For Visitors of a Link

These are open to everyone who has a link, without a login. They are only for visitors, and show nothing about the owner, except the name in a collection when the owner wants it:

| Address | What it is |
|---|---|
| `GET /api/v1/shared-items/{code}` or `/{username}/{name}` | the kind of the item, and what the visitor needs: a password, a click or nothing. If it is nothing, a link opens with this request. Our page then opens every other kind by itself |
| `POST /api/v1/shared-items/{code}/opens` or `/{username}/{name}/opens` | opens the item, with the password if it needs one. The answer has the address of the website, the text, the locked secret or the address of a download |
| `GET /api/v1/shared-files/{downloadKey}` | the file that this visitor just opened |
| `GET /api/v1/shared-collection`, `/notes/{noteId}`, `POST /files/{fileId}/downloads` and `PUT /ticks` | the collection that this visitor opened, one note in it, the address of a download, and the own progress with a login. Each one needs the header `X-Visit-Key` |
| `GET /api/v1/profiles/{username}` | a public profile that is on. For an old username, the answer has the new one |
| `GET /api/v1/profiles/{username}/photos/{photoId}` | the photo on that profile |
| `GET /api/v1/profiles/{username}/community` | how many public collections, followers and followed people this person has |
| `GET /api/v1/public-collections?search=&author=&order=POPULAR` | the collections on Discover. Without `order`, the newest come first |
| `POST /api/v1/visits` | counts one visit, only as a total. See [Visits](ARCHITECTURE.md#visits) |
| `GET /api/v1/announcement` | the message of the admin to everybody, or nothing |
| `POST /api/v1/content-reports` | tells us that something is spam or harmful. See [Reports About Shared Content](ARCHITECTURE.md#reports-about-shared-content) |
| `POST /api/v1/content-reports/things` | the same for a collection, a note or a file that somebody shares with me, also without a link. Needs a login |

A visitor can also do these. The first ones need the header `X-Visit-Key`:

| Address | What it is |
|---|---|
| `/shared-collection/votes`, `/my-vote` and `/vote-answers` | the votes. Voting needs a login |
| `/shared-collection/work` and `/taken-things` | what is taken. Taking needs a login |
| `/shared-collection/follow` | follows this collection, with a login |
| `GET /shared-collection/community` | who made it, and the numbers, when the collection is public on Discover |
| `/collecting`, `/collecting/things` and `/collecting/files` | sends something to a collection, and takes it back |
| `/shared-pictures/{pictureKey}/...` | small pictures, the cover, pictures in notes and the QR code. The key is in the address, because a browser sends no header for a picture |
| `GET /shared-covers/{pictureId}` | the cover for the preview in a chat. Only when the link opens at once |
| `POST /stopped-follows` | stops the emails about a collection, with the key from an email |

## The Admin

The addresses for the admin all start with `/api/v1/admin/`. See [The Admin Area](ARCHITECTURE.md#the-admin-area) for their lock:

| Address | What it is |
|---|---|
| `/api/v1/admin/access` | if the area is open. `POST` opens it and `DELETE` locks it |
| `GET /api/v1/admin/overview` | the numbers of the whole app |
| `GET /api/v1/admin/daily-numbers?days=30` | the totals of each day, up to one year. See [Numbers of Each Day](ARCHITECTURE.md#numbers-of-each-day) |
| `GET /api/v1/admin/jobs` | how each background job is doing, and which emails failed. See [Background Jobs](ARCHITECTURE.md#background-jobs) |
| `POST /api/v1/admin/jobs/{name}/runs` | starts a job now. The answer 202 does not wait for its end |
| `POST /api/v1/admin/failed-events/tries` | tries all failed emails again |
| `GET /api/v1/admin/controls` | which parts of the app are on, and the message to everybody. See [Controls for the Admin](ARCHITECTURE.md#controls-for-the-admin) |
| `PUT /api/v1/admin/controls/switches/{part}` | turns a part off or on, such as `SIGN_UP` |
| `/api/v1/admin/controls/announcement` | `PUT` shows a message to everybody, and `DELETE` removes it |
| `/api/v1/admin/banned-usernames` and `/{username}` | the names that nobody can take. `PUT` adds one, and `DELETE` allows it again |
| `GET /api/v1/admin/users/{userId}/photos/{photoId}` | the photo of a public profile |
| `GET /api/v1/admin/database` | the size of the database and of each table |
| `/api/v1/admin/report-cases?status=NEW` and `/{caseId}` | shared items that people reported. `PATCH` says if the admin works on it. See [Deciding About Reports](ARCHITECTURE.md#deciding-about-reports) |
| `GET /api/v1/admin/report-cases/{caseId}/reports` | what each person wrote about that item |
| `POST /api/v1/admin/report-cases/{caseId}/decisions` | turns the item off, turns it on again, or says that nothing is wrong |
| `/api/v1/admin/feedback?status=NEW&kind=IDEA` and `/{feedbackId}` | the messages of users. `PATCH` changes the status |
| `GET /api/v1/admin/feedback/{feedbackId}/screenshot` | the picture of a message |
| `/api/v1/admin/users?status=ACTIVE&search=raj` and `/{userId}` | all users, and everything that the admin may know about one of them. See [One User for the Admin](ARCHITECTURE.md#one-user-for-the-admin) |
| `GET /api/v1/admin/users/{userId}/security-events` | what happened with the security of this account |
| `GET /api/v1/admin/users/{userId}/report-cases` | what people reported of this user |
| `POST /api/v1/admin/users/{userId}/actions` | does something with the account, such as `BLOCK`. See [What the Admin Does With an Account](ARCHITECTURE.md#what-the-admin-does-with-an-account) |
| `GET /api/v1/admin/top-users?by=SPACE` | the 50 users with the most space, or with the most opens |
| `GET /api/v1/admin/actions?group=CHANGES&userId=` | the history: what the admin did. `VIEWS` lists whose page the admin opened |
