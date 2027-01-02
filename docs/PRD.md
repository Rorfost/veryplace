# Product Requirements

A PRD (Product Requirements Document) explains what we are building, for whom, and why.

**Status:** the first release and the parts 11 to 19 are built. The reasons are in No. 99 to 102 in [DECISIONS](DECISIONS/README.md). We design and build one feature at a time, so small details may still change.

## The Problem

People keep their digital life in too many places. Notes are in one app, tasks in another, links in a chat, and files in an email. It is hard to remember where something is, and hard to share it safely.

Things that belong together are also in different places. For one course, there are notes, two files, three websites and a list of what to do. To share them, people send ten messages, and a week later nobody finds them.

## Our Solution

**Put anything together. Share it with one link.**

VeryPlace is one web app where people can **save** their things, **find** them quickly and **share** them safely: one single thing, or everything about a topic at once.

## Who It Is For

VeryPlace is for everybody. The work of a creator, a course, a project for a client or a trip are only examples. This is our first guess, and we need to check it with real people.

| User | What they need |
|---|---|
| People who make something: creators, teachers, designers, developers | Show their work and what they know with one link |
| Everybody who plans, learns or collects something | Keep the notes, files, websites and tasks for it together |
| People who share often | Send a link, file or secret, and control who can open it |
| People who do something together | Look at the same things, decide together, and share the work |
| People who open a shared link | See the content fast, without creating an account |
| Admin (our team) | See how the whole app is doing, read reports and stop bad content |

## Goals

- Saving something takes only a few seconds.
- People can find anything they saved from one search box.
- Things that belong together can be shared with one link.
- Sharing is safe and easy to control. People always know who can see something.
- The app feels fast and simple on mobile and desktop.

## What We Will Not Do

- We will not copy big services such as Google Drive or Google Docs. We only want giving access to be as easy as there. Two people cannot write in the same note at the same moment.
- We will not add a feature that has nothing to do with putting things together, finding them or sharing them. The list is in [Not Now](#not-now).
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
| Custom name | Choose the end of the link, such as `my-guide`. Not for secrets, because a name is easy to guess |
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
| Own name | `/s/my-guide`, if nobody else has it | `/s/raj/my-guide`, always free for other users |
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
- Group notes with collections and tags. Deleting a collection or a tag never deletes a note.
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
- Group bookmarks with collections or tags.

### 6. Trash and Restore

- Deleted notes, tasks, files and bookmarks go to the trash.
- The user can restore them for 30 days, delete one forever, or empty the whole trash.
- The trash shows only the name of each item, and how many days are left.
- After 30 days, they are deleted for good.
- When an item is deleted, its shared links stop working at once. After a restore, they work again.
- Short links, texts and secrets do not go to the trash. Deleting them is final.

### 7. Dashboard

- See tasks that are due soon, recent collections, notes and bookmarks, and active short links with the number of opens.
- Mark a task as done.
- It is the same for everybody. A user cannot choose the parts yet.
- Paste, type or drop anything into one box, and choose the collection where it goes.
- Somebody new is asked first: "What do you want to put together?" The answer is the name of the first collection. One click skips it.

### 8. Search

- Search collections, notes, tasks, bookmarks, files, links, texts and secrets from one box. Every page leads to it.
- All words must be in the item, and the beginning of a word is enough. The result shows the place in the text.
- Files are found by their name, and secrets by their label. Collections are found by their name and description, and come first.
- Filter results by kind, by the last week, month or year, and by collection.
- A user can only find their own items.

### 9. Feedback and Reports

- Send a bug, feedback or idea from any page, with an optional screenshot.
- Tell the user which page and browser details we collect.
- Anyone can report a shared link as spam, phishing (a page that tries to steal information), harmful or something else.
- Somebody who can open a collection, a note or a file of another person can report it, also when it has no link. The admin sees the owner and the report, never the content, and can end the access of all others.
- The admin page lists all reports, with filters and a status: New, In progress or Resolved.
- An admin can turn off a reported link.
- Our team gets an email about new reports.
- People who report something get an answer when they leave their email. The owner of a link gets an email when we turn it off.

### 10. Admin Panel

- Only one account can open it. It needs the password again, and a code from an app on the phone.
- For everybody else, the pages of the panel do not exist.
- The start page shows the numbers of the whole app: users, shared things, files, space, traffic and the database.
- The panel shows only numbers here, never the private content of a user.
- Visits: how many, from which kind of device and website, and which part of VeryPlace people saw first. One tab is one visit, and a refresh is not a new one.
- A button loads the newest numbers without loading the page again.
- A list shows all users, with filters (active, not confirmed, blocked, deleted) and a search by username, email or account ID.
- One page for each user shows the account, the open logins, the security history, numbers, and what people reported.
- The admin sees the photo and the text of a public profile. For a private one, only that it is private.
- The admin can log out a user, send a link for a new password or to confirm the email, give a user more or less space, turn off a public profile, block an account, take away a bad username, delete or restore an account, and remove a deleted one for good.
- A blocked user gets an email with the reason. All links of this user stop until the admin ends the block.
- A history shows everything that the admin did, with who, what, when and why. Nobody can change it.
- Charts show how the app grows: new users, new shared things, opens, traffic and space, for 30 days, 90 days or one year.
- The admin sees if each background job works, and can start it. Failed emails show only their kind, never the address or the text.
- The admin sees the size of the database and of each table, but cannot change anything there.
- The admin can turn off new accounts, sharing without an account and new files for a time, and show one message to everybody.
- The admin can ban a username before somebody takes it, and allow it again.
- Charts also show the visits, the active users, and the new collections, notes, files, tasks and bookmarks. All numbers can be saved as a CSV file.

## Quality Needs

| Area | What we want |
|---|---|
| Security | Users can see only their own data. Passwords are never saved as plain text |
| Privacy | We collect only what we need, and we tell the user |
| Speed | Pages open quickly, even on a slow mobile connection |
| Accessibility | The app works with a keyboard and a screen reader, and text is easy to read |
| Devices | Mobile, tablet and desktop |
| Safety | Limits, reports and a way to turn off bad links are ready before public sharing opens |

## Collections and Access

Everything in this part works.

### 11. One Way to Share

- Share a note or a bookmark too, not only files, links and texts. A shared bookmark is a short link to its website.
- One share box for everything. It always answers the question: who can see this?
- A shared note always shows the latest text.

### 12. Collections

This part works. A collection holds everything about one topic: notes, files, bookmarks, tasks, short links and texts.

- Give it a name and a short description, and choose the order of the things.
- Make a new thing right inside, or add one from any list. One thing can be in several collections.
- Share the whole collection with one link, with the same controls as every other link. The link always shows what is in it now.
- A thing can stay private inside a shared collection. Then only the owner sees it, and nothing tells visitors that something is missing.
- Visitors read notes, download files, open websites and see tasks with their text, due date and "done". They never see tags or priorities. The name of the owner is visible only when the owner switches it on.
- One visit counts as one open, and asks for the password one time, for up to 24 hours. "Only me" ends all visits at once.
- A program or a dangerous website is hidden from visitors, and the owner reads why.
- Before something becomes visible to others, the page says so.
- Taking a thing out never deletes it, and deleting a collection never deletes its things. A deleted collection can be restored for 30 days.
- A secret cannot be in a collection, because it opens only one time.
- One box takes everything: paste a website, type a text or drop a file, and VeryPlace saves it as the right kind of thing.
- Put headings between the things, such as "Day 1". The owner can turn a collection into steps. Then each person ticks off what is done, and nobody else sees it. Without an account, the browser remembers it.
- The search and the dashboard show collections too.

### 13. People and Access

The owner chooses who can open a thing:

| Choice | Who | Login |
|---|---|---|
| Only me | nobody else. Everything new starts like this | |
| People I add | people by username or email | needed |
| Anyone with the link | everybody who has the link | needed only to edit |

And what they can do:

| | Can view | Can edit | Owner |
|---|---|---|---|
| Open, read, download | yes | yes | yes |
| Add, change and take out things | | yes | yes |
| Delete for good, give access to others | | | yes |

- It works for a collection and for a single note. A single file can only be viewed and downloaded.
- Somebody without an account gets one email. After the sign-up with this email, the thing is there. I never learn if an email has an account.
- "Anyone with the link can edit" works only with a login. I see everybody who came this way, and can remove them.
- "Shared with me" shows what other people share with me. "Shared by me" shows everything that others can see, and I can close each one there, and open it again.
- Everything in a collection belongs to its owner, also what other people add. So nothing disappears when somebody leaves. Each thing says who added it.
- When somebody adds an own thing, a copy goes into the collection. The original stays private.
- The owner can bring back an older version of a note, up to 30 days old.
- When two people change the same note, nobody loses a text.
- Other people see my name, my username and my photo, never my email.
- I can remove a thing that somebody shared with me, and block this person.

**The owner is the admin of a collection.** One page has everything:

- Add and remove people, and change what they can do.
- Turn the link on and off, and choose if people can vote, take work or add things without an account.
- Accept or refuse things that others want to add.
- Close the collection for all others with one switch, and open it again later.
- See a short history of who added, changed or took out what.
- Hand over the collection to another person. So the group keeps it when the owner leaves.

VeryPlace is for creators and their communities, for teams, classes, families and group projects. Up to 50 people can work in one collection, and everybody with the link can look at it. It is no tool to run a company.

### 14. Save a Copy

- Save an own copy of a shared collection, note, file or website. The copy is private, and later changes do not come over.
- The answer says which things did not come along, such as a file without enough space or a text with a password.
- The owner can turn it off for each thing.
- Without an account, the browser remembers the wish until the person is logged in.
- Start with one of eight examples: my work, a guide, a course, a group project, an event, a trip, a sign-up list or a wish list. The user sees what is in it first, and can change or delete everything after.

### 15. Public Profile

- One page at `/u/username` with my name, my photo, a short text and up to 10 links, such as GitHub, LinkedIn, Codeforces, my own website or an email address.
- Show chosen collections, notes, files, short links and texts on it. Only things with an open link can be there. Collections that I made public on Discover come there by themselves.
- It looks like a page in a social network: a round photo, the numbers of public collections, followers and followed people, and a grid of covers.
- Choose what comes first, and if things show as a list or as cards. A preview shows what visitors see.
- A QR code for a business card or a poster.
- It is private until I make it public. My email is never there, except when I add it myself. Search engines do not list the page.
- Everybody can report a profile. Then the admin looks at it, and can turn it off or take away a bad photo.

### 16. Collect from Others

- A link where other people can add files, websites and notes to a collection.
- When the owner switches it on, this also works without an account: a few things in one day, and smaller files. The owner accepts each thing first.
- Looking and adding are the only things that work without an account. To vote, to take work or to change something, people log in.
- Everybody sees only what they sent, and can take it back until the owner keeps it.
- More than one link for the same thing, such as an open one for everybody and one with a password for a client. Each has a label, its own rules and its own numbers.

### 17. Decide and Work Together

**Votes and questions**

- Vote on the things of a collection, such as three designs, or ask a question with own answers, such as "Which topic is next?".
- Three ways: hearts, choose one or more, or yes, maybe and no.
- The owner decides until when, and when people see the result. One vote for each account, and everybody can change it until the end.
- The owner can allow votes without names. Then nobody sees who chose what, also not the owner. When the vote ends, we keep only the numbers.
- The owner marks one answer as chosen, and can make a task out of it.

**Sharing the work**

- "I'll take this": take an open thing from a shared collection, and give it back when it does not work.
- The owner or an editor can also give a thing to a person, with a day and a short sentence. This person can say "I can't".
- A thing is open, taken or done. The owner can look at finished work first.
- One view shows who does what, what is open and what is late. My own task list shows everything that others gave me, with reminders.
- More than one person can take the same thing, such as "3 drivers, 1 is missing".

**Lists and surprises**

- Sign-up lists, such as "Who brings what".
- Wish lists: a present that somebody takes is gone for the others, and the owner does not learn who takes what.
- A link that opens only on a date. For the start of a product, a new lesson, or a surprise that others fill in secret.

All of this needs an account. Somebody without one who taps on "Vote" can sign up, and then the vote is made at once. This is no tool for large projects: no hours, no reports and no comparison of people.

### 18. Fill It Faster

- Pictures in notes.
- Save the open website into a collection with one click.
- Save from other apps on the phone with the "Share" button, where the phone allows it for websites.
- Bring in bookmarks and notes from other apps.

### 19. Links That People Come Back To

- See what is new since my last visit. Follow a collection, and get at most one short email each day.
- A cover picture, and a choice between list and gallery.
- The whole collection as one page to print or to save as a PDF.

### 20. Developer Mode

- A hidden part for people who build software. 7 taps on the version in the settings open it, like on an Android phone.
- A public page says that it exists, and gives a hint where.
- It has a guide to our whole API, all parts of our design, the state of the server, how everything works together, and an X-ray that shows the requests of a page.
- It shows nothing private and gives no more rights. The admin always has it.

### 21. Discover and People

- Put a collection on the page "Discover" with one switch. It needs a public profile and a link that opens at once. Everything stays private until then.
- Find public collections of everybody by their words or by a username, also without a login. See the newest ones, the popular ones, and the ones of people who I follow.
- Follow a person. Everybody sees the numbers, and only the followed person sees who it is, and can remove a follower.
- Say thank you for a public collection with one tap. The owner sees how many people did it and how many saved a copy, and never who.
- Write comments below a collection: only for the owner and the people in the list. Visitors with a link never see them.

### 22. VeryPlace as an App

- A page "Download" with one button that fits the device. Chrome, Edge and other browsers on Android install the app with it. On an iPhone, an iPad and in Safari on a Mac it shows the steps, because Apple allows no such button.
- The installed app has its own icon and window. It needs the internet.
- While it starts, the leaves of the logo close and open.

## Later

These are small, and fit to the rest. They come when users ask for them: repeating tasks and read later.

## Not Now

Each of these is a large product of its own, and none of them makes collections or sharing better. We look again when many people use VeryPlace.

| Feature | Why not now |
|---|---|
| Calendar and Google Calendar | People already have a calendar |
| Connected apps, and notifications from other apps | Much work for each app, and some of them do not allow it |
| Password vault | Needs very strong security, and most browsers have one |
| Smart assistant | Costs money for each question |
| Browser extension, mobile and desktop app | The website works on every device |
| Automation, and tools for developers | Too early without many users |

## Risks

| Risk | What we do |
|---|---|
| People use our links for spam or phishing | Rate limits, reports and fast removal from day one |
| Too many features make the app confusing | A new feature must make collections or sharing better. We release in small steps |
| People share more than they want | Everything starts private. The page says who can see something, before it is visible |
| Somebody with access destroys a text | Older versions of a note, and only the owner can delete for good |
| People use invitations for spam | Limits, no own text in the email, and a way to block a person |
| Free storage has limits | 20 MB for each file, and an easy move to Cloudflare R2 |

## How We Will Know It Works

We will measure these after launch, and set target numbers when we have real data:

- How many new users save or share something on their first day
- How many users come back in the next week
- How many shared links are opened
- How fast we handle reports

The admin panel shows all four under "Over time", without a tracking tool.

Later, we also want to know (**Planned**):

- How many users make a collection with three or more things
- How many collections are shared, and how many of these are opened
- How many visitors save a copy and stay
- How many people sign up because they want to vote or take something

## Open Questions

1. Who is the first group of users we should talk to?
2. How much storage and how many links does a free account get?
3. What is the final domain name?
