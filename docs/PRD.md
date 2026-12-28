# Product Requirements

A PRD (Product Requirements Document) explains what we are building, for whom, and why.

**Status:** the feature list for the first release is accepted. We design and build one feature at a time, so small details may still change.

## The Problem

People keep their digital life in too many places. Notes are in one app, tasks in another, links in a chat, and files in an email. It is hard to remember where something is, and hard to share it safely.

## Our Solution

VeryPlace is one web app where people can **save** their things, **find** them quickly and **share** them safely.

## Who It Is For

This is our first guess. We need to check it with real people.

| User | What they need |
|---|---|
| Students and professionals | Keep notes, tasks and links together |
| People who share often | Send a link, file or secret, and control who can open it |
| People who open a shared link | See the content fast, without creating an account |
| Admin (our team) | See how the whole app is doing, read reports and stop bad content |

## Goals

- Saving something takes only a few seconds.
- People can find anything they saved from one search box.
- Sharing is safe and easy to control.
- The app feels fast and simple on mobile and desktop.

## What We Will Not Do

- We will not copy big services such as Google Drive or Google Calendar. We will connect to them later.
- We will not sell user data.
- We will not add many features at once. A few good features come first.

## First Release

### 1. Accounts

- Sign up and log in with email or Google.
- Confirm the email address, and reset a forgotten password.
- Choose a unique username after the first login. Everyone can see it. It can change once every 30 days.
- Add a profile photo, or use the one from my Google account. Without one, I see the first letter of my name.
- Change name, email, password and theme (light or dark). A new email address must be confirmed first.
- See what happened with the security of my account in the last 90 days, such as logins and a new password.
- Download all my data as one ZIP file, in formats that other apps can open.
- Delete my account. For 30 days, I can restore it with a link that I get by email. After that, everything is gone for good.

### 2. Sharing

A user can share four things: a **short link**, a **text**, a **secret** or a **file**.

| Control | What it does |
|---|---|
| Custom name | Choose the end of the link, such as `my-trip`. Not for secrets, because a name is easy to guess |
| Expiry | The link stops working after a set time |
| Password | People need a password to open it |
| Open limit | Only the first few opens work |
| One-time view | A secret can be seen only once |
| QR code | Open the link by scanning a code. For links, texts and files, in the look of VeryPlace |
| Turn off | The owner can stop the link at any time |

Rules:

- People can open a shared link without an account.
- If a link has expired or is turned off, show a clear message. Do not show any part of the content.
- A one-time secret is deleted after it is seen. The person must click a button to see it, so a chat app that loads a preview does not use it up.
- Nobody at VeryPlace can read a secret. The browser locks it, and only the complete link opens it.
- A secret that nobody opens is deleted after 7 days, or on another date in the next 30 days.
- If two people open the last allowed view at the same moment, only one gets in.
- A file can be up to 20 MB. It is private until its owner makes a link for it.
- People see the name and the size of a shared file first. The download starts only after a click.
- A program, such as a file that ends with `.exe`, cannot be shared, because it could harm the device of a visitor.
- The owner can see how many times a link was opened.

**Without an account**, people can try sharing with the basics:

| | Without an account | With an account |
|---|---|---|
| Short links and texts | yes, texts up to 10,000 characters | yes, texts up to 100,000 characters |
| Own name | `/s/my-trip`, if nobody else has it | `/s/raj/my-trip`, always free for other users |
| How long it works | 30 days | as long as the owner wants |
| Password, end date, open limit | no | yes |
| List, changes, numbers, QR code | no | yes |
| Secrets and files | no | yes |

- It works on the home page and on `/share`. The home page still shows first that VeryPlace is for much more than links.
- We say how long the link works before it is made.
- The browser remembers what the guest shared. The guest can delete it, or keep it after a sign-up or login. Then the link stays the same and has no end.
- A link of a guest first shows where it goes, because nobody knows who made it.
- We can turn off sharing without an account at any time.

### 3. Notes

- Write a note at once. It needs no title and no button to save.
- Format the text: headings, lists, checklists, quotes, code and links.
- Pin important notes to the top.
- Delete a note, and bring it back with "Undo".
- Group notes with folders and tags. Deleting a folder or a tag never deletes a note.
- Find a note with the search. It looks in the title and the text, and shows the place of the found words.
- Notes save automatically, and the user can see that they are saved.
- Two devices never overwrite each other. The user chooses which text to keep.
- Without internet, the text stays in the browser until VeryPlace has it.

### 4. Tasks

- Create, edit, complete and delete tasks.
- Add a priority and a due date.
- See what is due today, what comes next and what is late.
- Get an email reminder before the due date.

### 5. Bookmarks

- Save a website link. The app fills in the title.
- Group bookmarks with folders or tags.

### 6. Trash and Restore

- Deleted notes, tasks, files and bookmarks go to the trash.
- The user can restore them for 30 days, delete one forever, or empty the whole trash.
- The trash shows only the name of each item, and how many days are left.
- After 30 days, they are deleted for good.
- When an item is deleted, its shared links stop working at once. After a restore, they work again.
- Short links, texts and secrets do not go to the trash. Deleting them is final.

### 7. Dashboard

- See tasks that are due soon, recent notes, recent bookmarks and active short links, with the number of opens.
- Mark a task as done.
- It is the same for everybody. A user cannot choose the parts yet.
- Quickly add a task, a note, a bookmark or a short link from here.

### 8. Search

- Search notes, tasks, bookmarks, files, links, texts and secrets from one box. Every page leads to it.
- All words must be in the item, and the beginning of a word is enough. The result shows the place in the text.
- Files are found by their name, and secrets by their label.
- Filter results by kind, and by the last week, month or year.
- A user can only find their own items.

### 9. Feedback and Reports

- Send a bug, feedback or idea from any page, with an optional screenshot.
- Tell the user which page and browser details we collect.
- Anyone can report a shared link as spam, phishing (a page that tries to steal information), harmful or something else.
- The admin page lists all reports, with filters and a status: New, In progress or Resolved.
- An admin can turn off a reported link.
- Our team gets an email about new reports.
- People who report something get an answer when they leave their email. The owner of a link gets an email when we turn it off.

### 10. Admin Panel

- Only one account can open it. It needs the password again, and a code from an app on the phone.
- For everybody else, the pages of the panel do not exist.
- The start page shows the numbers of the whole app: users, shared things, files, space, traffic and the database.
- The panel shows only numbers here, never the private content of a user.
- A list shows all users, with filters (active, not confirmed, blocked, deleted) and a search by username, email or account ID.
- One page for each user shows the account, the open logins, the security history, numbers, and what people reported.
- The admin can log out a user, send a link for a new password, block an account, take away a bad username, delete or restore an account, and remove a deleted one for good.
- A blocked user gets an email with the reason. All links of this user stop until the admin ends the block.
- A history shows everything that the admin did, with who, what, when and why. Nobody can change it.
- Charts show how the app grows: new users, new shared things, opens, traffic and space, for 30 days, 90 days or one year.
- The admin sees if each background job works, and can start it. Failed emails show only their kind, never the address or the text.
- The admin sees the size of the database and of each table, but cannot change anything there.

## Quality Needs

| Area | What we want |
|---|---|
| Security | Users can see only their own data. Passwords are never saved as plain text |
| Privacy | We collect only what we need, and we tell the user |
| Speed | Pages open quickly, even on a slow mobile connection |
| Accessibility | The app works with a keyboard and a screen reader, and text is easy to read |
| Devices | Mobile, tablet and desktop |
| Safety | Limits, reports and a way to turn off bad links are ready before public sharing opens |

## Later Releases

The order is not fixed. We will choose based on what users ask for.

| Feature | Note |
|---|---|
| Calendar and Google Calendar | See events and tasks together |
| Public profile page | One page with your important links |
| Scheduled links | A link that opens only after a set date |
| Repeating tasks, read later | More help for daily work |
| Connected apps and notifications | Gmail, Slack and Discord first |
| Password vault | Needs very strong security, so it comes later |
| Smart assistant | Helps you find things and get tasks done |
| Browser extension and mobile app | Save things from anywhere |
| Import from other apps | Bring in bookmarks and notes |

## Risks

| Risk | What we do |
|---|---|
| People use our links for spam or phishing | Rate limits, reports and fast removal from day one |
| Too many features make the app confusing | Release in small steps |
| Other apps limit what we can connect to | Check their current rules before we plan a connection |
| Free storage has limits | 20 MB for each file, and an easy move to Cloudflare R2 |

## How We Will Know It Works

We will measure these after launch, and set target numbers when we have real data:

- How many new users save or share something on their first day
- How many users come back in the next week
- How many shared links are opened
- How fast we handle reports

The admin panel shows all four under "Over time", without a tracking tool.

## Open Questions

1. Who is the first group of users we should talk to?
2. How much storage and how many links does a free account get?
3. What is the final domain name?
