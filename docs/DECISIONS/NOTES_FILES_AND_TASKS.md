# Decisions: Notes, Files and Tasks

The things that people save: notes, files, tasks, bookmarks, the search and the trash. The list of all decisions is in [README.md](README.md).

## 17. Trash, and how long we keep deleted data

- **What:** Users can restore deleted items for 30 days. Trash and restore is added to the first release in No. 16.
- **Why:** People delete things by mistake. After that, we should not keep data that nobody needs.
- **How:** Stored files are removed on day 30. All other data is removed from the database by day 60, counted from the day of deletion. This also applies when a user deletes their account: they can log in again within 30 days to restore it, and their email stays reserved until the account is removed. One-time secrets are removed as soon as they are seen.
- **Changed on 2026-12-25:** A login alone does not restore a deleted account anymore. The owner opens a link in an email. See No. 43.
- **Changed on 2026-12-26:** We do not wait until day 60. Everything is deleted right after day 30. Day 60 is only the last day for copies that our host makes for safety. See No. 59.

## 59. How the trash works

- **What:** Deleted notes, tasks, files and bookmarks go to the trash. For 30 days, the user can restore them, delete them forever, or empty the trash. Right after day 30, we delete them for good.
- **Why not on day 60:** Nobody can use an item after day 30, so we have no reason to keep it. Our host also makes copies of the database for safety. These copies must end after at most 30 days. Then everything is really gone by day 60, as No. 17 promises.
- **In the trash:** The user cannot find, change or share the item, and gets no reminders for it. A file still takes up space until it is gone.
- **Shared links:** They stop as soon as the item is in the trash. After a restore, they work again with the same rules, as after the restore of an account (No. 43). "Delete forever" also deletes the links.
- **Files:** First the file leaves the storage, then its row leaves the database. When the storage does not answer, we try again later (No. 67). Until then, nobody can open the file.
- **What has no trash:** Short links, texts and secrets. Deleting them is final, and the page says so before. To stop a link or a text only for some time, the owner can turn it off.
- **How:** Each table has the time of the deletion, and every module looks after its own items. See [Trash](../ARCHITECTURE.md#trash).
- **Other options:** One table for all deleted things (we would have to copy each item there and back, and a mistake could lose it). Links stay off after a restore (safer for someone who deleted the item because of the link, but then a deletion by mistake breaks every link that people already have). Keep the row until day 60 (more private data for longer, and no use for the user).

## 60. One module for all stored files

- **What:** A module `storage` saves, opens and deletes files for every other module. Uploads and downloads both go through our own backend. Nobody ever sees an address of the storage service.
- **Why its own module:** Shared files, profile photos and pictures in feedback all need it. If the code were a part of `files`, `account` would have to use `files`, and `files` also needs `account`. That would be a circle.
- **Why uploads go through us:** We check the size and the type of a file before anybody keeps it. We know at once if the file arrived.
- **Why downloads go through us too:** Every file keeps its right name. A straight link to ImageKit gives some files a wrong one (No. 6). A deleted or turned off file stops at once, because there is no second link that still works. The browser needs no other address, and nothing changes there when we change the service.
- **How:** Without a storage service, files are switched off, like the login with Google without its keys. Tests do not need a real service.
- **The price:** Each upload and each download uses the traffic of our own server. The free plan of ImageKit stops at 20 GB in one month, so it stays small. When it is too much, a service like R2 can give the files straight to the browser with the right name.
- **Other options:** Links that go straight to the storage service (less traffic for us, but the wrong names above, and a link still works for some minutes after the file is deleted). Upload straight from the browser (files without an owner when the browser stops halfway). Storage code inside `files` (one module less, but the circle above).

## 61. What people can upload

- **What:** Every type of file, up to 20 MB, except a web page (HTML). A web page must be in a ZIP file, and the error says so. One user can upload 200 MB in one day.
- **Why no web pages:** ImageKit saves them but never gives them back (No. 6). It is better to say it at the upload than at the download.
- **Why all other types:** A list of allowed types always misses something that people need. We never open or run a file, and the browser saves it and does not show it.
- **Why a limit for each day:** The free plan of ImageKit has 3 GB of space for all users and 20 GB of traffic in one month. Without a limit, one person could use all of it. A limit for the whole space of one user comes later.
- **How:** ImageKit tells us the real type of a file after the upload, so another name does not help. Files that the user deleted on the same day count too.
- **Programs:** People can keep a program such as `.exe` for themselves, but cannot share it (No. 63).

## 63. Harmful files

- **What:** People can keep every program for themselves, but a program such as `.exe`, `.apk` or `.js` cannot have a link. A shared file also cannot get such a name later. Visitors read that the file comes from another person before they download it.
- **Why:** A link to a program is a common way to attack people, and such links would give our whole address a bad name in browsers. A device decides by the ending of the name what it does with a file, so we look at the ending too. The list starts with the types that Gmail refuses.
- **After a block:** When VeryPlace blocks a link to a file, nobody can share a file with exactly the same content, from any account. When the block was a mistake, unblocking the link is enough.
- **Reports:** People can report a file (No. 73). When the admin turns it off (No. 74), its link and every prepared download stop at once.
- **Virus scanner:** The backend can ask ClamAV about every new file. ClamAV is free and runs on our own server, so no file goes to another company. It needs about 1 GB of memory, and free hosts do not have this. So it is off until we have a larger server, like Web Risk without its key. When it is on but does not answer, we refuse the upload, because an unchecked file is worse than a second try.
- **What stays possible:** A program inside a ZIP file, and a harmful document. Only the scanner can find these. Files from before we turn it on are not checked.
- **Other options:** No programs at all (people could not keep their own installers). A service such as VirusTotal (its free version is not for products, and files would go to another company). A separate address for downloads, as Google has (safer when a browser shows files, but ours only saves them).

## 64. Space and traffic for files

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

## 65. How uploads work in the browser

- **What:** The user chooses files with a button, or drops them anywhere on the page "Files". They go up one after the other, with the progress of the current one. The user can open other pages of VeryPlace while they run.
- **Why one after the other:** On a slow connection, five uploads at once all take very long, and all of them break together. Our server also has less to do at the same time.
- **Why it goes on over all pages:** A large file can need some minutes. A small message says when everything is done, on every page.
- **When something fails:** Each file says why. One wrong file does not stop the others. When there is no space or no internet, the rest waits for "Try again", because every file would fail.
- **Who can see a file:** Every row says "Only you can see it", so nobody has to guess if an upload is public.
- **The menu on a phone:** The bar has place for 4 pages. Files is one of them now, and Secrets moved into "Menu".
- **A new name:** The user can change every part of the name, also the ending. The page warns when the ending is gone, because the device then does not know how to open the file.
- **Other options:** Start again in the middle after a broken connection (needs much more code, and 20 MB are quick to send again). A preview of pictures (every view would use our small traffic, see No. 64). A library for uploads (our queue is one small file).

## 68. What we delete by ourselves, and when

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

## 77. The text editor for notes, and a safe format

- **What:** Notes have a text editor made with Tiptap 3: headings, bold, italic, underline, strike, code, lists, checklists, quotes, lines and links. We use only its free parts (MIT license).
- **Why:** A text editor in a browser is hard to build, above all on phones and for languages such as Hindi. Tiptap is built on ProseMirror, which many products have used for years. It has no look of its own, so it fits to our design.
- **Never HTML:** The browser sends the text as JSON, with a name for each part. The server builds a clean copy out of the parts that it knows, and refuses everything else. So a note can never hold a script, also when somebody sends it without our website.
- **Links only to `http`, `https`, `mailto` and `tel`:** Other addresses, such as `javascript:`, can run code.
- **The website and the server have the same list of parts.** A new part must be added in `note-extensions.ts` and in `NoteReader`.
- **Size:** One note has up to 100,000 characters, about 40 pages. A longer one would make typing slow.
- **Not now:** Pictures in a note, and old versions of a note. Both are planned for later.
- **Other options:** Markdown (small and simple, but many people do not know the signs). Lexical (also good, but we would have to build more parts by ourselves). Saving HTML (the usual way to get a security hole).

## 78. Notes save by themselves, and never overwrite another text

- **What:** There is no button to save. A note saves about one second after the last letter, and at least every 10 seconds for somebody who writes without a break. The user always sees if everything is saved.
- **Two devices:** Each saved text has a version. When another device saved a newer one, we do not overwrite it. The user chooses: take the new version, or keep the own text as a second note. So no text is lost, and nobody has to compare long texts word by word.
- **No connection:** A text that is not saved yet stays in this browser, and goes to VeryPlace as soon as it can. It also survives closing the tab. After saving it is deleted here, and after a logout too, because other people may use the same computer. The logout first saves what it can, and asks when a text is still not saved.
- **The browser chooses the ID of a new note.** So the first letter never waits for the server, and the same note cannot arrive two times.
- **Deleting has "Undo":** A deleted note goes to the trash (No. 59). Right after it, one click brings it back, so we do not need to ask before.
- **Other options:** Putting two texts together by a program (needed when people write together, but too much for one person, and the result can be wrong). The last text wins (simple, but it loses work without a word). Locking a note that is open somewhere else (a forgotten tab would lock it for ever).

## 79. Folders and tags for notes

**The folders became collections (No. 99). What this says about tags is still true.**

- **What:** A note is in one folder or in none, and can have up to 20 tags. There are no folders inside folders.
- **Why:** With folders in folders, people forget where they put something. One level is easy on a phone too.
- **Deleting a folder never deletes a note.** Its notes stay, without a folder. A note from the trash goes back to its folder when it still exists.
- **Names:** A user has each name only once, and capital letters do not matter. "Travel" and "travel" would look like a mistake.
- **One list of tags for the whole account:** Bookmarks will use the same tags. So `photo` finds everything about a course, and nobody has to write the same tag again for each kind of item.
- **Limits:** 200 folders and 500 tags for one user. Nobody needs more, and the whole list loads at once.
- **Other options:** Folders in folders (for thousands of notes. The search helps more). A note in many folders (then a folder is the same as a tag).

## 80. How the search in notes works

- **What:** The search finds notes that have all typed words, in the title or in the text. The beginning of a word is enough, so `mum` finds "Mumbai". Notes with all words in the title come first, and then the ones that changed last.
- **Why:** This is what people know from other apps. It needs no new service, because PostgreSQL can do it (No. 5).
- **All languages work the same way.** We use the setting `simple`, which keeps every word as it is. The settings for English also find "run" for "running", but they do nothing for Hindi and Gujarati.
- **It does not correct typing mistakes.** Results for a word that nobody typed confuse more than they help, as long as people have a few hundred notes.
- **Never in the trash**, and never in the notes of another user.
- **The words are private too.** Our app never logs them, and they are not in the address of the page, because the history of a browser keeps addresses.
- **Other options:** `LIKE` (also finds the middle of a word, but has no order and slows down with long notes). A search service such as Elasticsearch or Meilisearch (corrects mistakes, but it is one more server with a copy of all private notes).

## 81. One list of tasks with views

- **What:** All tasks of a user are in one list. The user looks at it with views: open, today, upcoming, overdue and done. Tags and four priorities (none, low, medium, high) make a long list shorter.
- **Why:** Most people have some dozens of tasks. One list needs no work before the first task, and nobody has to remember in which list something is.
- **The tags are the same as for notes** (No. 79), so everything about "Travel" has one tag.
- **A new task has no priority.** Most people do not want to choose one each time, and then the few important ones are easy to see.
- **A done task is not deleted.** It moves to the view "done", and can open again.
- **The description is plain text** of up to 5,000 characters. For more, there are notes.
- **Other options:** Several lists or projects (good for teams, but more to manage for one person). A board with columns (nice to look at, but hard to use on a phone).

## 82. Due dates, reminders and time zones

- **What:** A task can have a day, and a time only when the user wants one. It can have one reminder: when it is due, 1 hour before, 1 day before, or at a time that the user picks. A new task has none.
- **The due date is saved as the user wrote it**, without a time zone. So "9:00" stays 9:00 on a journey. Only the moment of the reminder is an exact time.
- **The account has one time zone.** The first browser sends its own, and the user can change it in the settings. After a change, all reminders move with it. We do not change it by ourselves when somebody travels, because reminders would then come at surprising times.
- **"Overdue" starts the next day.** A task for today at 9:00 is still in "today" at 10:00, because most people do it later on the same day.
- **Without a time, a reminder counts from 9:00 in the morning.** Midnight would be correct, but it helps nobody.
- **Other options:** Save every due date as an exact moment (simple, but a task for Friday becomes a task for Thursday after a flight to the west). A time zone for each task (needed for meetings with other people, but not for tasks).

## 83. Reminders come by email

- **What:** A reminder is an email with the title of the task and a button that opens it. All tasks with the same moment are in one email.
- **Why:** Everybody already has email, and it works on every device without an app. A message inside VeryPlace can follow later (it is **Planned**), and uses the same module `notification`.
- **Only the title is in the email, never the description.** Emails stay in mailboxes for years, and our email account keeps a copy of each one.
- **Limits for each day:** 20 emails for one user, and 300 for all users together. Our Gmail account may send about 500 emails for each day (No. 22), so there is always room for a login or a new password. When we have more users, a real email service comes first, and then higher limits.
- **A reminder can come up to 12 hours late**, for example when the email service has a problem. After that it helps nobody, so it does not come anymore. The task shows as overdue.
- **We remember what we sent for 90 days**, only with the ID and the moment. So nobody gets the same reminder two times, also after a crash.
- **A job looks every minute**, so the server must always run. A free plan that sleeps without visitors cannot send reminders.
- **Other options:** Push messages from the browser (faster, but the user must allow them on each device, and iPhones need an installed app). SMS (costs money for each message).

## 84. The title of a bookmark comes from the website

- **What:** The user only pastes an address. We save it at once, and our server opens the website in the background to read its title and its description. When the website does not answer, we show the address, such as `bbc.com/news`.
- **Why:** Most people do not want to write a title, and a list of addresses is hard to read.
- **The words of the user always win.** A title or description of the user is never replaced. With an own title, we do not open the website at all.
- **Every website only once:** Who saves the same address again sees the bookmark that is there already. Two equal ones help nobody.
- **How we open websites safely:** Only public websites, never a computer inside our own network. At most 10 seconds and 1 MB. We read only the text and never run the code of the website. The rules are in [ARCHITECTURE.md](../ARCHITECTURE.md#bookmarks).
- **Two libraries for it:** Apache HttpClient, because we can tell it which computers it may reach, and the client in Java cannot do this. jsoup, because it reads broken pages like a browser does. Reading HTML with our own code would be full of mistakes. Both are free, old and used by very many projects.
- **What can go wrong:** A link that works only once, such as for a new password, is used up by our visit. Nearly nobody saves such a link as a bookmark, and an own title prevents the visit.
- **No small pictures of websites for now.** Loading them in the browser would tell each website, or a service such as the one of Google, what our users save.
- **Other options:** The browser of the user reads the title (websites do not allow this). A service for previews (costs money, and it would see every address that our users save).

## 85. Folders and tags for bookmarks

**The folders became collections (No. 99). What this says about tags is still true.**

- **What:** Both work exactly like for notes (No. 79): one folder or none, up to 20 tags, and no folders inside folders. Deleting a folder never deletes a bookmark.
- **Why:** Who knows it from the notes has nothing new to learn.
- **Bookmarks have their own folders.** "Recipes" with 40 websites and "Recipes" with 3 notes are different lists, and each page shows only the folders that it can use.
- **The tags are the same everywhere.** `photo` finds the notes, the tasks and the bookmarks about it.
- **Other options:** The same folders for everything (then a folder on the notes page often looks empty, because it has only bookmarks).

## 86. What the trash shows, and "Delete forever"

- **What:** One list has the deleted notes, tasks, bookmarks and files together, the last deleted first. It shows only the name of each item, and how long the user can still restore it.
- **Why only the name:** The trash is for getting something back. To read or change an item, the user restores it first. So there is no second way to the content that we must protect.
- **Restore:** An item comes back with its tags, and to its place in every collection that still exists. A bookmark does not come back when the user saved the same website again, because every website is there only once (No. 84). The page says so.
- **"Delete forever" is final.** Nobody can undo it, also not our team. The website asks before.
- **Space for files:** A file in the trash still uses space. "Delete forever" gives the space back to the user at once. The content leaves the storage within about one hour, and until then nobody can open it.
- **The 200 MB of one day (No. 61) do not come back.** Otherwise somebody could upload and delete all day long, and use up our storage service.
- **A blocked file stays blocked** (No. 68). Its link does not work after a restore, and nobody can share the same content again after "Delete forever".
- **Other options:** A trash on each page (the user must remember where the item was). Show the whole item in the trash (more pages, and more ways to the content). Delete the content of a file while the user waits (slow, and an error of the storage service would be a problem of the user).

## 87. One search for everything

- **What:** One box finds notes, tasks, bookmarks, files, links, texts and secrets. The rules are the same as in notes (No. 80): all words must be there, the beginning of a word is enough, and mistakes are not corrected. Items with all words in their name come first, and then the newest.
- **Each module searches its own items.** The module `search` only puts the results in one order. So no module reads the tables of another one, and a new kind of item joins with one small class.
- **What it looks in:** the title and the text of a note, a task, a bookmark and a shared text, and the address of a bookmark and a link.
- **Files only by their name.** Reading the text inside a PDF or a picture needs a new service, and most people remember the name.
- **Secrets only by their label.** The browser locks the secret itself, so we cannot read it (No. 54).
- **Never in the trash**, and never the items of another user.
- **The words stay private.** They are not in the address of the page and not in our logs. They also go to the backend inside the request and not in its address, because many servers write every address into a log.
- **Other options:** A search service (see No. 80). One table with a copy of the words of all items (faster for a million items, but every module must keep the copy right, and a mistake would show deleted things).

## 110. Old versions of a note

- **What:** While somebody writes, we keep about one text for each 10 minutes, for 30 days, up to 50 for each note. The owner can read them, bring one back, and delete them.
- **Why:** Other people can change a note now. The owner must be able to bring a text back.
- **Not every save:** A note saves itself every few seconds. All of these texts would fill the free database, and nobody finds the right one in them.
- **A large loss is kept at once**, also after one minute, because this is when people look for an old text.
- **A text that somebody else replaced is thrown away last.**
- **Only the owner sees them.** An old text can hold words that were deleted before the note was shared. The window says this too.
- **Other options:** Only the changes between two texts (less space, but one mistake breaks all later texts). Versions for ever (more space, and people do not expect that deleted words stay).
- **Date:** 2026-12-30

## 130. Pictures in notes belong to the note

- **What:** A note can have pictures. The user chooses, drops or pastes them. A picture has no link and no rights of its own: who can read the note sees it, and who can edit the note can add one.
- **Our own copy.** The browser makes a large photo smaller, and the server draws it again as a JPEG. So the place where a photo was taken is gone, and we never keep the file of the user.
- **The space** of the owner of the note pays for it, like for a file. A picture is not in the list of files, because it is a part of the note.
- **A visitor** sees pictures with a key that opens only the pictures of this visit. The key is in the address, because a browser sends no header for a picture. It works for 24 hours and ends when the link is turned off.
- **A picture that no text has** goes away after one day. Old versions of a note keep theirs.
- **Pictures of other websites stay out.** They would tell that website who reads the note.
- **Other options:** A file with its own link for each picture (one more thing that the user has to manage). The picture as text inside of the note (every save would send it again).
- **Date:** 2026-12-30

## 131. Save from any website and any app without an extension

- **What:** On a computer, a button in the bookmarks bar opens a small window with the address, the title and the marked words. On Android, VeryPlace is in the Share menu when somebody installs the website. One click saves it, and the window remembers the last collection.
- **Why no extension:** Each browser wants its own extension with a review for each version, and it can read every page. Our button reads only the page where somebody clicks it.
- **What comes goes behind the "#" of the address.** A browser does not send this part, so no title and no text is in a log. The Share menu sends it to our server, which only passes it on.
- **Without a login,** the browser keeps it for 30 minutes and brings it back after the login.
- **iPhone:** Apple does not let websites into its Share menu. The page says so, and shows the shortest way.
- **Other options:** An app (later, when many people use VeryPlace). A key for other programs (one more secret that can get lost, and nobody asked for it).
- **Date:** 2026-12-30

## 132. The browser reads the files of an import

- **What:** Bookmarks come from the file that every browser can export. Notes come from Markdown, text and HTML files, one by one or as a whole folder. Every folder becomes a collection, and the user can leave folders out.
- **The file stays on the device.** We get only what the user chose. So a large export costs us no traffic and no memory.
- **Nothing comes twice.** A bookmark that exists stays as it is. A note gets its ID from its content, so the same file cannot make a second note.
- **Limits:** 60 requests with 200 bookmarks and 1000 new notes in one hour. After a stop, the same files go on where they stopped.
- **What stays behind:** pictures, programs and the look of a page. The page says it before.
- **Other options:** Reading a ZIP file on the server (a small ZIP can unpack to a very large one). A connection to each other app (much work for each one).
- **Date:** 2026-12-30
