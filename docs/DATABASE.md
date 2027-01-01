# Database

We use PostgreSQL 18. This page shows the tables, what belongs to what, and how to change something. The rules for code are in [CODE_RULES.md](CODE_RULES.md#database).

## The Most Important Ideas

- **Each table belongs to one module.** Only this module reads and writes it. Others ask its Java service.
- **A thing is a kind and an ID.** For example, `NOTE` and the ID of the note. So a collection, a link or a right can point to every kind of thing.
- **No foreign key between modules.** When something is deleted for good, its module sends an event, and the others clean up. Inside a module, foreign keys delete the parts together with the whole. The exceptions are the tables that belong to an account, such as `notifications`.
- **`deleted_at` means "in the trash".** After 30 days, a job deletes the row for good. See [Trash](ARCHITECTURE.md#trash).
- **Secrets are never saved.** Passwords, keys of visits and codes in emails are only hashes. We cannot read an encrypted secret of a user.
- **The ID** is a UUID version 7, so new rows are next to each other. Times are `timestamptz` in UTC.

## The Heart of It

```mermaid
erDiagram
    accounts ||--o{ collections : owns
    collections ||--o{ collection_sections : "has headings"
    collections ||--o{ collection_things : "has places"
    collection_things }o--|| things : "kind + ID"
    accounts ||--o{ things : owns
    accounts ||--o{ shared_items : "has links"
    shared_items }o--o| things : opens
    shared_items }o--o| collections : opens
    access_people }o--|| accounts : "may open"
    access_people }o--o| collections : "view, add or edit"
    collections ||--o{ votes : asks
    votes ||--o{ vote_ballots : gets
    collections ||--o{ collection_work : "is shared out"
```

`things` is not a table. It stands for `notes`, `files`, `bookmarks`, `tasks` and `shared_texts`.

- **A link knows its thing, and the thing does not know its links.** So one thing has up to 10 links (No. 124). `role` says which one is in the share box (`MAIN`), which ones the owner added (`EXTRA`), and which one only collects (`COLLECT`).
- **Files keep `files.shared_item_id`** for the link in the share box. The other links to a file have only `content_id`.
- **What people send waits in its own table,** `collection_waiting_things`. So nothing of a stranger is in a list, in the search or in the numbers before the owner keeps it. A waiting file is already in `files`, because it uses the space of the owner, and `is_waiting` keeps it out of every list.

## All Tables

### Accounts (`account`)

| Table | What a row says |
|---|---|
| `accounts` | one user: email, name, hash of the password, Google ID, blocked, deleted |
| `account_settings`, `account_photos` | the theme, the time zone and developer mode, and the profile photo |
| `active_users` | how many users came on a day, only the total |
| `usernames`, `banned_usernames` | who has a name, also old names, and names that nobody can take |
| `email_verifications`, `password_resets`, `email_changes`, `email_undos`, `account_restores` | the hash of a code that we sent by email, with its end |
| `security_events` | what happened with the security of an account, for 90 days |
| `spring_session`, `spring_session_attributes` | who is logged in on which device. Spring Session makes them, and `common` cleans them up |

### Things

| Table | Module | What a row says |
|---|---|---|
| `notes`, `note_versions`, `note_tags`, `note_pictures` | `notes` | a note, its old texts, its tags, and which pictures it can show |
| `files`, `file_previews` | `files` | a file of a user, and the small copy of a picture |
| `file_traffic`, `deleted_uploads`, `blocked_files`, `shared_file_downloads` | `files` | the traffic of a day, uploads that still count for the limit, forbidden content, and the key of one download |
| `storage_limits` | `files` | the limit for space of a user who has another one than everybody else |
| `stored_files` | `storage` | where the content is, at which storage service |
| `tasks`, `task_tags` | `tasks` | a task with its date and reminder |
| `bookmarks`, `bookmark_tags`, `website_checks` | `bookmarks`, and `sharing` for the last one | a saved website, and if Google warns about an address |
| `tags` | `tags` | one tag of one user, for all kinds |

### Collections (`collections`)

| Table | What a row says |
|---|---|
| `collections` | one collection: name, text, look, cover, steps, since when it is public on Discover, in the trash |
| `collection_things` | one place: which thing, the order, the section, private or not, who added it, and when it was new |
| `collection_sections` | a heading |
| `collection_ticks` | one person ticked one step |
| `collection_history` | who changed what, for 90 days |
| `collection_collecting`, `collection_waiting_things` | how people can add things, and what waits for a yes |
| `collection_work_places`, `collection_work` | how many people can take a thing, and who has it |
| `collection_followers` | who gets an email about news, with the key to stop it |

### Sharing and People

| Table | Module | What a row says |
|---|---|---|
| `shared_items` | `sharing` | one link: code or name, end, password, open limit, first day, blocked |
| `short_links`, `shared_texts`, `shared_secrets` | `sharing` | what is behind a link that has no other table |
| `open_counts` | `sharing` | how many opens in one hour, with the website and the kind of device. Nothing about a visitor |
| `shared_visits` | `sharing` | the hash of the key of one visit to a collection, for 24 hours |
| `access_people` | `access` | one person can view, add or edit one thing. Before the sign-up, the row has an email |
| `access_closed`, `access_copies_off`, `access_blocks` | `access` | a thing that is closed for all, a thing that nobody can copy, and who blocked whom |
| `votes`, `vote_answers`, `vote_ballots` | `votes` | a question, its answers, and what one person chose |
| `profiles`, `profile_links`, `profile_things` | `profiles` | the public page of a user |
| `people_followers` | `community` | one person follows another |
| `collection_thanks`, `collection_saves` | `community` | one person said thank you, or saved a copy. Only for the numbers |
| `collection_comments` | `comments` | one comment of the owner or of a person in the list |

### Admin, Emails and Jobs

| Table | Module | What a row says |
|---|---|---|
| `feedback`, `feedback_screenshots` | `feedback` | a message from a user, and its picture |
| `content_reports`, `report_cases`, `report_decisions` | `feedback` | a report, all reports about one thing, and what the admin decided |
| `admin_actions`, `daily_numbers` | `admin` | what the admin did, and the totals of each day |
| `visits` | `visits` | how many visits a day had, for each area, device and source |
| `switched_off`, `announcement` | `controls` | a part that the admin turned off, and the one message to everybody |
| `notifications`, `notification_off` | `notification` | which email we sent, without its words, and which kinds a user does not want |
| `job_runs`, `job_tries`, `given_up_events`, `rate_limits` | `common` | the last run of a job, work that failed, and the limits for requests |
| `event_publication` | Spring Modulith | events that still have to arrive |
| `flyway_schema_history` | Flyway | which migrations ran |

`note_folders`, `bookmark_folders` and `collections_from_folders` are from the time before collections (No. 99). Folders became collections in `V62`. No code uses the two old folder tables. They stay for one more release, so we can go back.

How long we keep each kind of data is in [What We Keep, and How Long](ARCHITECTURE.md#what-we-keep-and-how-long).

## Change the Database

1. Add a file to `backend/src/main/resources/db/migration`, with the next number: `V81__say_what_it_does.sql`.
2. Never change a file that is already on `main`. Flyway refuses to start when an old file is different.
3. Think of the real site. The old version of the app runs until the new one is ready. So first add a column that can be empty, and remove an old one in a later release.
4. Run the tests of the module. They start a new PostgreSQL with all migrations.

Make a backup before an update with new migrations goes online. See [Backups](OPERATIONS.md#backups).

## Look Into the Local Database

`make db-shell` opens a SQL shell. Useful commands are `\dt` for all tables and `\d notes` for one table.

```sql
-- What is in one collection?
SELECT position, kind, thing_id, is_private
FROM collection_things
WHERE collection_id = '...'
ORDER BY position;

-- Which migrations ran last?
SELECT version, description, installed_on
FROM flyway_schema_history
ORDER BY installed_rank DESC
LIMIT 5;
```

Look only at your own local data. Nobody reads the data of real users.
