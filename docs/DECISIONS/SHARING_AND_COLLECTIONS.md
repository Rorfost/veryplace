# Decisions: Sharing and Collections

Links, collections, access for other people, votes, public profiles and shared pages. The list of all decisions is in [README.md](README.md).

## 45. One set of rules for everything that is shared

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

## 46. Short random codes for links

- **What:** Everything that a user shares gets a random code, such as `k7m2xq9r`. The public link is `/s/` and this code. A short link has 8 characters.
- **Why:** People send these links in chats, print them and read them aloud, so they must be short. But nobody should find the links of other people by trying codes in order.
- **How:** Each character comes from a secure random generator. We use 28 characters: small letters and numbers without 0, 1 and l, because they look like other characters, and without vowels, so a code almost never spells a word. This gives about 378 billion codes. With one million links, about one of 378,000 guesses finds a link.
- **Never the same code twice:** We look first and try another code if it is taken. The database also refuses a used code, so a new link can never replace an old one.
- **The code never changes:** It also works when the link gets an own name later.
- **Limits:** A code is not a password. A short link can be found by luck, so a user with private content needs a password too. Each new kind chooses its own length, and secrets and files must use longer codes.
- **Only websites:** The database saves only addresses that start with `http://` or `https://`, up to 2,048 characters. So a link can never run code with something like `javascript:`.
- **Other options:** Numbers that count up (short, but everybody can read all links and see how many we have). A hash of the address (two users with the same page would share one link and its rules). Capital letters too (one character less, but hard to read aloud and easy to type wrong).

## 47. Which addresses a short link accepts

- **What:** A short link opens only public websites: `http://` or `https://`, and a domain with a name. We add `https://` when it is missing.
- **Refused:** Everything that is not a website, such as `javascript:`. Addresses with a user name, because `https://google.com@evil.com` looks like Google and opens `evil.com`. Names that work only at home or in an office, such as `localhost` or `nas.local`. Addresses that are only numbers, such as `http://192.168.1.1`, because they often lead to a router or to a fake page.
- **Our own website:** Refused too. Otherwise a short link could open another short link, or itself, in a circle.
- **How:** `TargetUrls` allows only one strict form. We save the domain that we checked, and never a strange spelling that a browser could read in another way. Everything after the domain stays the same, except characters that a web address cannot have, such as a space.
- **The same address twice:** This gives two links. Each one has its own rules and its own count.
- **Limit:** The same as for everything that a user shares (No. 49).
- **Limits of this check:** It does not know if a website is dangerous. For this, there is the check of No. 57. A public name can also lead to a private network, and we do not look this up.
- **Other options:** The address parser of Spring (it changes the order of the parts after `?`, and this breaks signed links, such as downloads). Open the page once to see if it works (slow, and our server would visit every address that a stranger types).

## 48. Own names for links

- **What:** A user can give a name to everything that they share. The link is then `/s/raj/my-guide`: the username and the name. A name has 1 to 50 letters, numbers, `-` or `_`. Capital letters become small ones.
- **Why:** People remember a name, and see who shared it. The username comes first, so two users can both have `my-guide`.
- **Everything shared starts with `/s/`:** So a link can never look like a page of ours, and `/u/raj` is only for the profile.
- **After a new username:** Old links keep working, because an old username stays with its owner forever (No. 37). The same link also works with the new username.
- **How:** `shared_items` holds the name together with the account, and the database refuses the same name twice for one account. This is true for links, texts, secrets and files together, because they share one address.
- **The code still works:** Every item also has its code, such as `/s/k7m2xq9r`.
- **No blocked words:** `/s/raj/login` clearly belongs to `raj`. The names that nobody can take are only for usernames.
- **Limits:** A name is easy to guess, so a user with private content needs a password too.
- **Other options:** One list of names for all users (only one person could ever have `my-guide`). `/u/raj/my-guide` (mixes links with the profile). Save the username in the link (then the link would not work with the new username).

## 49. Stop spam and harmful links

- **What:** VeryPlace can block everything that a user shares. A block has a time and a reason: spam, phishing (a page that tries to steal information) or harmful. There are also limits for how much one user can share.
- **Why:** People use free links to hide bad websites. If we do not stop this fast, browsers and email services may start to warn about all of our links, also the good ones.
- **A block is not "turned off":** "Turned off" belongs to the owner, and a block belongs to us. So the owner cannot undo a block. After a mistake, we remove the block, and the rules of the owner are still the same.
- **What visitors see:** "VeryPlace turned off this link because it may be harmful." They do not see the exact reason.
- **Limits:** An account can share 20 things in its first 24 hours, because people who send spam often use new accounts. After that, it is 100 in one hour and 500 in one day. Links, texts, secrets and files count together. We chose these numbers ourselves, and they are easy to change.
- **What counts:** For new accounts, only what is really saved, so a typing mistake costs nothing. For the other two limits, every try counts, because they also protect the server.
- **How:** `SharingService` has `block`, `unblock` and `checkLimits`. For a new account, the requests of one user wait for each other, so many requests at the same moment cannot pass the limit.
- **Limits of this decision:** We block something only after somebody finds it. People can report a link (No. 73), and the admin decides about it (No. 74). The check against a list of bad websites (No. 57) has no key yet. The first real site starts without it (see No. 57 and No. 58).
- **Other options:** Delete a bad item (nobody could undo a mistake, and the proof would be gone). Block the whole account at once (one mistake would stop all links of a good user). A limit for each kind (one user could share four times as much).

## 50. How a shared link opens

- **What:** A link without a password and without a limit goes to the website at once, if somebody with an account made it (No. 58). Every other link first shows a page of ours, with a button or a field for the password.
- **Why:** Most people only want to see the website, so an extra page would be in their way. But an open that uses something up needs a click, because chat apps open links by themselves to show a preview.
- **A temporary redirect (307), never a permanent one:** Browsers remember a permanent redirect and do not ask us again. Then a link that is turned off, expired or blocked would still open for some people.
- **The page says nothing about the website or the owner:** The address of the website is the content that the password protects. The preview in a chat app says only "Shared link". Search engines do not list these pages.
- **How:** The proxy of the frontend asks the backend before the page starts. So the redirect is fast and works without JavaScript.
- **Guessing links:** After 100 links that do not exist in 10 minutes, one network address must wait. Links that exist do not count. The number is high because many people can share one address, for example in a college.
- **Limits:** The page of a closed link has the status 200 and not 410, because Next.js starts to send a page before it knows more. When someone guesses a lot, the other people in the same network must wait too.
- **Other options:** Always show a page with the address of the website first (safer, but one more click for every link). The backend sends the redirect itself (then the pages for passwords and errors would live in two places).

## 51. What owners can change later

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

## 52. Count opens, and nothing about the visitors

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

## 53. Shared texts are only text

- **What:** A user can share a text with up to 100,000 characters and a title. It is normal text or code. It has the same rules as a link: an own name, a password, an end date, a limit, numbers, and a way to turn it off.
- **Why:** People want to send a long message, a list or a piece of code without a file, also to someone without an account.
- **Only text, no HTML and no Markdown:** Our page shows every character as it is. So nobody can hide a script, a picture or a fake login form in a text on our website. Code gets letters with the same width, and long lines stay whole.
- **A longer code in the link:** 22 characters and not 8. A text shows its content at once, so nobody may find one by trying codes. Nobody reads a link to a text aloud, so it can be long.
- **How:** The page asks for the text only when it opens. So the first answer, and the preview in a chat app, never have a part of it. A text without a password and a limit opens by itself, without a click.
- **Lists show only the start:** The owner sees the first 200 characters of each text, so a page with 20 long texts stays fast.
- **What we change in a text:** Only characters that the database cannot save. Spaces and empty lines stay, because they matter in code.
- **Limits:** There is no limit for all texts of one account together. The limits of No. 49 are the only ones, so one account could save up to 50 million characters in a day. We can add a limit later.
- **Other options:** Markdown (nicer, but links with other words can hide a bad website, and everybody would need to learn it). Colors for code (needs one more package, so the design of the page decides). Save a text as a file (needs the file storage, and a text can then not be changed so easily).

## 54. Secrets open one time, and we cannot read them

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

## 55. QR codes in our own look

- **What:** The owner of a link or a text can get a QR code for it, as SVG for printing or as PNG with 1024 x 1024 pixels. It has our colors, soft shapes and our app icon in the middle.
- **Why:** People put a QR code on a poster, a table or a slide. With our look, everyone sees that it is from VeryPlace.
- **It always has the link with the code:** The link with an own name stops when the user changes the name. The link with the code works as long as the item, so a printed QR code does too.
- **Easy to read first:** The highest error correction (H) lets a reader lose about 30% of the code, and the icon hides less than 10%. We compared our look with plain QR codes on small, turned, noisy and tilted pictures, with two different readers. Gaps between the squares, thin lines and folded corners in the eyes were harder to read, so we do not use them. Tests read our codes again after every change.
- **How:** The library ZXing finds the squares, and we draw them ourselves. We make the picture for each request and do not save it, because it is always the same.
- **Not for secrets:** A secret needs the key at the end of its link, and only the browser of the owner has it (No. 54). So our server cannot make a QR code that works.
- **Limits:** The QR code has the address of our website in it. If we move to another domain, the old address must still work. We cannot count scans on their own: they count as opens from an unknown website.
- **Other options:** A library that also draws the look (one more package that we would have to trust, and we need only one look). Let users choose colors and a logo (nice, but many colors make a code hard to read. We can add it later).

## 57. Check links with Google Web Risk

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

## 58. Share without an account

- **What:** Everyone can make a short link or share a text without an account. It works for 30 days. Everything else needs an account: a password, an own end date, a limit, changes, numbers, a QR code, secrets and files.
- **Why:** People see in a few seconds what VeryPlace does. They have a good reason to sign up later, and nothing that they made before is lost.
- **Names:** A guest can choose a name too: `/s/my-guide`. It must be free in all of VeryPlace. With an account, the link has the username (`/s/raj/my-guide`), so a name is only taken by the own links.
- **Names that no guest gets:** A username that somebody has or had, words such as `login` or `support`, everything with `veryplace`, and everything that looks like one of our codes.
- **The key:** The browser gets a secret key for each item, and we save only its hash. With the key, a guest can delete the item, or keep it after a sign-up or login. Then the link stays the same and has no end.
- **After the end:** The name stays taken for 30 more days. Otherwise a stranger could take it at once, and send the people who still have the old link to another website. When a guest deletes an item, the name is free at once, because this is how a typing mistake is fixed.
- **A page before the website:** A link of a guest first says "This link goes to example.com", and opens after a click. Nobody knows who made it, so the visitor must be able to decide. After the item moves into an account, it opens at once.
- **Against spam:** One network can share 20 things in one hour and 50 in one day. Texts have at most 10,000 characters. Websites are checked like all others (No. 57), and an admin can block everything.
- **It can be turned off:** With one setting (`GUEST_SHARING_ENABLED`), nobody can share something new without an account.
- **Changed on 2026-12-28:** It is on at the real site from the start, also without the check of websites (No. 57). People should be able to try VeryPlace at once, and there are only a few users at the beginning. Three things still protect visitors: the page before the website, the limits for each network, and the reports. When somebody misuses it, we turn it off with the setting.
- **Limits:** Whoever clears the data of the browser, or uses another one, cannot delete or keep the items any more. They end by themselves. Someone could take many names, but only 50 in one day and for 60 days. Someone can later choose a username that is already the name of a guest. Then `/s/raj` is not a link of `raj`.
- **Other options:** One key for the whole browser (simpler, but we could see everything that one guest shared together). A test against bots (it needs a script of another company on our pages. We can add it if spam comes). An account for everything (safer, but people cannot try it first).

## 62. How people share a file

- **What:** A file is private until its owner makes a link for it. One file has one link, with the same rules as a link or a text: name, end date, password, limit for downloads, turning it off, numbers and a QR code.
- **What visitors see:** The name and the size, and then a button. With a password, they see the name only after the password, because a name such as "salary-raj.pdf" can already say too much. A download never starts by itself.
- **How the download works:** The click counts one open and gives this browser a secret address for the file. It works for 10 minutes, so a broken download can start again without using up another open. When the owner turns the link off, deletes it or moves the file to the trash, the address stops at once too.
- **Limits:** One network can open 300 shared files in one hour, which is enough for a college. One address works for 10 downloads, so nobody can use it as a free server for a file. Making links counts together with links, texts and secrets.
- **In the trash:** Visitors see that the link is turned off. After a restore, it works again with the same rules (No. 59).
- **A blocked link:** The owner keeps the private file, but cannot delete the link or make a new one for this file. Otherwise a block would end after two clicks. When the file is deleted for good, the blocked link stays, without the file.
- **Other options:** A download that starts with the first click on the link (a chat app that makes a preview would use up a download). Many links for one file (more to explain, and turning one off would not stop the others). The address of the storage service (it cannot stop at once, see No. 60).

## 66. Sharing on the page of a file

- **What:** The owner shares a file on its own page, with one button. End date, password, name and download limit are behind "Options". After that, the page shows the link, the QR code, the numbers and the options.
- **Why on the page of the file:** One file has one link (No. 62), so a second list for shared files would only repeat the first one. The list of files says in every row who can get the file: "Only you can see it", "Shared, 3 of 10 downloads" or "Link turned off".
- **Why the options are hidden at first:** Most people only want a link. The link has a long code that nobody can guess, so it is safe without any option.
- **Downloads, not opens:** For files, the numbers and the limit are called downloads. Looking at the page of a file counts nothing, and only the button "Download file" does (No. 62).
- **Deleting:** "Delete link" and "Delete file" are two different parts of the page, and each question says what stays.
- **A program:** The user can press "Create link", and then reads why a program cannot have one (No. 63). The rule is only in the backend, so there is no second list of programs that could get old.
- **A blocked link:** The owner sees why, and can still download and delete the file.
- **Other options:** A dialog on top of the list (too small for the numbers and all options, and it has no own address). Choose the options during the upload (one more step for everybody, also for files that nobody shares).

## 99. Collections connect everything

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

## 100. Who can open a thing, and what they can do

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

## 101. Everything in a collection belongs to its owner

- **What:** When other people make something in a collection, it belongs to the owner of the collection and uses the space of the owner. When they add a thing that they already have, a copy goes in, and their own stays private.
- **Why:** Nothing disappears when somebody leaves or deletes the account. Every thing has exactly one owner, so the rules for access, the trash, the download of all data (No. 88) and the end of an account (No. 89) stay simple.
- **The page says it before** somebody adds the first thing, and shows "added by" next to it.
- **Limits:** Other people can use up the space of the owner. So the owner sees who added what, and can stop it at any time.
- **Other options:** Each thing stays with the person who made it, as in Google Drive (a collection gets holes when somebody leaves). Two owners (nobody knows who can delete it).
- **Date:** 2026-12-29

## 103. Voting and sharing the work in a collection

- **What:** People can vote on the things of a shared collection, answer a question, take a thing ("I'll take this"), and get work from the owner. A thing is open, taken or done, and the owner can check finished work first.
- **Why:** A group decides in a chat today, and 50 messages later nobody knows the result. The things are already in the collection, so the decision and the work belong there too. A short link or a file folder cannot do this.
- **No new right:** Who can open a thing and has a login can also take part, or only the people in the list. The owner chooses it. A fourth right next to view, add and edit (No. 100) would make every share box harder to understand.
- **Voting and work need an account.** So one person has one vote, and we can remind people of their work. Somebody without an account can look, and a tap on "Vote" leads through the sign-up to the vote.
- **Votes without names,** when the owner allows it: Nobody sees who chose what, also not the owner. The result appears only when 3 people have voted, because with 2 votes everybody knows it. We must know who voted, so nobody votes twice. When the vote ends, we delete this and keep only the numbers.
- **Wish lists keep their secret:** The server never tells the owner who takes a present: not on the page, not in the numbers, not in an email and not in the download of all data.
- **It stays small:** For groups, classes, families and communities, not for companies. No hours, no reports, no points and no comparison of people.
- **Other options:** Only hearts (not enough to find a day). A vote with only a name (easier for friends, but one person can vote again in every browser). Work only for tasks (a wish list has websites, and a trip has files to bring).
- **Date:** 2026-12-29

## 104. The owner is the admin of a collection

- **What:** The owner decides everything about a collection: the people and what they can do, the links, what others may add, votes, work, and what is deleted. One page has all of it.
- **Why:** In a small group, one person has to be able to say how it works. With several admins, people must learn who may do what.
- **Closed for the owner too:** Votes without names, who takes a present from a wish list, the email of a person who was added by username, and private things of other people.
- **Removing somebody:** The access ends at once. Open work is open again, and the things that this person added stay. The owner can delete them together. When a link is open, the page says that this person can still use it.
- **Close for all:** One switch stops all access, and nothing is lost. This is better than deleting everything and starting again.
- **Handing over:** Everything in a collection belongs to its owner (No. 101). So a group would lose it when the owner deletes the account. The owner can give the collection to another person, who has to accept it. Private things stay with the old owner. A wish list cannot be handed over, because the old owner would learn its secret.
- **Up to 50 people** in one collection.
- **Other options:** Several admins (we look again when groups ask for it). The oldest member becomes the owner by itself (somebody would get things and use space without a yes).
- **Date:** 2026-12-29

## 105. Sharing notes and bookmarks

- **What:** A note can have a link, with the same rules as a text. A bookmark gets a normal short link to its website.
- **A shared note always shows the latest text.** People share a plan or a list and then go on writing. The page of the note says clearly that it is shared. A fixed copy would need a new link after each change.
- **A visitor sees only the title, the text and the time of the last change.** The folder, the tags and the pin stay private. In the trash, the link is closed. After a restore, it works again.
- **"Only me" turns the link off and does not delete it.** When the user shares again, the old link works again, also a printed QR code. "Delete link" is separate.
- **A bookmark does not know its link.** "Share" looks for a link of the user to the same address, and makes one if there is none. The link works on its own, so it stays when the bookmark is deleted.
- **How:** `shared_items.content_id` is the ID of the note. `sharing` reads the note through the interface `SharedNotes`, as it does for files.
- **Other options:** A copy of the note at the time of sharing (people would see an old text and not know it). The link in a column of the note, as for files (then a note could never have two links without a big change).
- **Date:** 2026-12-29

## 106. One visit to a shared collection

- **What:** Somebody who opens a shared collection can look at everything in it for up to 24 hours. This counts as one open, and the password is asked one time.
- **Why:** A collection has many parts. Without this, one person who reads five notes would count five times, use up the open limit, and type the password again and again.
- **How:** The browser gets a random key for this visit, and we save only its hash. The key says nothing about the person. For each part, the server checks again that the link is still open.
- **It ends at once** with "Only me", when the link or the collection is deleted, when VeryPlace blocks it, and when the owner changes the password.
- **Other options:** A cookie (visitors would need a new entry in the cookie list, and two collections would get in each other's way). Everything in one answer (slow for 500 things, and a file cannot be in it).
- **Date:** 2026-12-29

## 107. What visitors of a collection see

- **What:** Everything that is not private, with only what they need: the text of a note, the name and size of a file, the address of a website, and the title, text, due date and "done" of a task. Never tags, priorities, or in which other collections a thing is.
- **New things are visible at once** in a shared collection. The page says this before the owner adds something, and "Keep private" is one click away. The other way, new things would be missing for the visitors, and the owner would not know it.
- **The name of the owner is hidden** until the owner switches it on for this collection. So nobody shows a name by accident.
- **A short link inside keeps its own password and end date.** Otherwise a collection would be a way around them.
- **Bad things stay hidden:** programs, blocked links, and websites that Google warns about. The owner reads why, and visitors do not learn that something is missing.
- **Date:** 2026-12-29

## 108. Steps, and the words of the website

- **Steps:** The owner can turn a collection into steps. Each person ticks off the own ones, and nobody else sees it, also not the owner. Without an account, only the browser remembers it. This is not the same as "done" of a task, which everybody sees.
- **The main sentence** of the website is "Put anything together. Share it with one link.", because it says in a few words what people can do here. The tagline "The very place for everything." stays.
- **"Home" in the menu:** The first page after the login was called "Dashboard". "Home" is easier to understand, and this page has the one box now.
- **Date:** 2026-12-29

## 109. One place decides what a person can do

- **What:** A person can view or edit a collection or a note of somebody else, and view a file. The module `access` works out the right, and all other modules ask it.
- **An editor can change** notes, tasks and bookmarks, and the order and headings of a collection. The name, the switches and the link of a collection stay with the owner.
- **Files, texts and short links can only be viewed.** A new content would come from another person, but the link still has the name of the owner.
- **For the owner only:** tags, reminders, the pin, the link, the trash, and in which other collections a thing is. Other people do not see them.
- **"Can add" is ready in the database**, and nobody can choose it yet. It comes together with things that are added without an account.
- **Why one place:** A rule in every module is easy to forget once, and then strangers read private notes. Now one test tries every address of the API with every right.
- **Other options:** The right as a column of each thing (a thing in three collections would need three answers). A permission service from outside (one more server, for a few simple rules).
- **Date:** 2026-12-30

## 111. Invitations by username and email

- **What:** The owner adds people by username or by email. A person with an account sees the thing on the page "Shared" at once. Everybody else gets one email, and can open the thing after a login with exactly this email.
- **The owner never learns if an email has an account here.** The list, the answer and the email are the same in both cases. The name appears after the person opened the thing.
- **An invitation by email waits 30 days.** Then we delete the address. Nobody gets a second email from the same person in this time, also not for another thing.
- **The email has no words of the owner:** no message, no name of the thing, and the username in place of the name. Otherwise people could send advertising with our emails.
- **Limits for each day:** 20 emails for each user, 5 in the first week of an account, 3 for each inbox, and 100 for all users together. Our email service sends 300 a day, and reminders and new passwords need them too. For somebody with a username, a missing email is no problem, because the thing is on their page.
- **A person can remove a thing from the own list, and block the owner.** From then on, nothing of this owner arrives, and the owner does not learn it.
- **Other options:** A list of contacts (people would see who uses VeryPlace). A yes from the person before a thing appears (one more step for friends, and blocking already helps against strangers).
- **Date:** 2026-12-30

## 112. A link that lets people edit

- **What:** The owner of a note or a collection can switch on "People with the link can edit". It is never on by itself.
- **Only with a login.** After "Edit", the person is in the list of the owner, with the words "came with the link". So the owner always knows who can change something.
- **Removed is removed.** Somebody whom the owner removed cannot come back with the same link.
- **When the owner switches it off,** people who came in this way still have access. The owner sees them in the list and can remove them there.
- **How:** The shared page gives the browser a key for this visit. The browser sends it once after the login, in a header and never in an address.
- **Other options:** Edit without an account (nobody would know who deleted something). A second link only for editing (two links are easy to mix up, and then the wrong one is in a group chat).
- **Date:** 2026-12-30

## 113. "Shared by me" shows everything that is open

- **What:** One page shows every collection, note and file that somebody else can open, and how: through people, through a link, or both. "Close" ends it for everybody with one click.
- **Closing deletes nothing.** The people and the link stay, and "Open again" brings back exactly what was open before.
- **Short links and texts** are only a number there. They are public from the start and have own pages.
- **Why:** People forget what they shared one year ago. Nobody should have to open every thing to find out.
- **Date:** 2026-12-30

## 114. Several people in one collection

- **What:** Everything new in a shared collection belongs to the owner of the collection, and says who added it. The page says this below the box, before somebody adds the first thing.
- **An own thing goes in as a copy.** The original stays private, and later changes of one do not change the other. There are copies of notes, tasks, bookmarks and files. A short link or a text has an address with the name of its owner, so nobody else can add one.
- **Whose space:** A new file uses the space of the owner. One other person can use at most a quarter of it, over all collections of this owner together. So nobody can fill the space of a friend.
- **An editor can take a thing out, but not delete it.** "Undo" brings back the own click, also for an editor.
- **Two people in one note** are like two devices (No. 78): nobody overwrites the other one, and the second person chooses. The note says who it was.
- **When somebody leaves,** the things stay. After the account is gone, "Added by" says "somebody who left".
- **Other options:** Things that belong to the person who adds them (they disappear when this person leaves). Writing together live, as in Google Docs (a very large change, and a server that is always connected to every reader).
- **Date:** 2026-12-30

## 115. A short history of a collection

- **What:** The owner sees who added, changed or took out something, and when, for 90 days. "Put back" brings a thing back to its old place.
- **Never the words.** The history has only the person, the kind and the ID of the thing. The name comes from the thing itself, so a deleted thing has no name there.
- **Not every save:** The changes of one person in one thing are one line for each hour.
- **Only the owner sees it.** Between friends, a list of everything that a person did feels like control.
- **Why:** The first question after a mistake is "who took this out, and how does it come back?".
- **Other options:** A history of every word (old versions already do this for notes). A list for everybody in the collection.
- **Date:** 2026-12-30

## 116. One page for the owner of a collection

- **What:** "People and history" has the people, the link, a switch that closes the collection for everybody else, and the history. People who can edit see only a list of who is there.
- **Removing somebody asks only when there is something to choose:** delete what this person added, and turn off the link. A removed person could still use an open link like everybody else, so the question says it.
- **"Also delete" means the trash of the owner,** so also this can be undone for 30 days.
- **No empty switches.** Votes, work and adding without an account come with their own tasks, and get their switch there.
- **Other options:** Everything in the share window (too long for a phone). A role "admin" for other people (harder to understand, and groups of friends do not need it).
- **Date:** 2026-12-30

## 118. Save a copy: what comes along, and one content for all copies of a file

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

## 119. A few examples to start with

- **What:** My work, guide, course, group project, event, trip, sign-up list and wish list. Each one makes a normal, private collection with a few notes and tasks. The user can change or delete everything.
- **Why:** An empty page is hard to begin with, and an example shows better than words what a collection is for.
- **They live in the code** (`ReadyStart`), and the server makes the things. So a new example is one more entry, with a test for it by itself, and the admin needs no editor.
- **A look before it starts:** The page first shows everything that is in an example. Without this, somebody who only looks would have notes and tasks to clean up.
- **At most eight,** and for everybody. A long list is again something that people have to read. First there were six. The sign-up list and the wish list came later (No. 126), because they show something that no other example has: people take things.
- **Changed on 2026-12-31:** "My work" and "Guide" took the places of recipes and new home, and are the first two. Creators and teachers share what they make, and before, the examples were mostly about private plans.
- **Other options:** Collections of other users as examples (somebody has to check them). Examples in the database (an editor and more tables for six short texts).
- **Date:** 2026-12-30

## 120. The public profile: the address, and who sees it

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

## 121. Only open links come on a public profile

- **What:** Collections, notes, files, short links and texts can be on the profile, up to 24. Each one needs a link that is on, without a password, an end date or a limit.
- **Why a link:** The thing already has one page for visitors, with all its rules. The profile only leads there, so it can never show more than the link does.
- **Why without a password and a limit:** The page is for everybody. A row that asks strangers for a password does not help anybody, and strangers would use up a limit.
- **Nothing comes by itself.** Making a link does not put a thing on the profile. The user does it with a switch next to the link, or in the editor. Only a collection that the user puts on Discover comes there too (No. 140).
- **When the link changes, the thing hides.** The editor says why, and it comes back when the link is open again. After the link is deleted, a new one does not bring the thing back, because the user made the new link for other people.
- **Secrets never come there.** They open one time, for one person.
- **Other options:** Show things without a link (a second way to open private things, with own rules). Refuse a password for things on the profile (the profile would change how a link works).
- **Date:** 2026-12-30

## 123. Collect from others: things wait for a yes of the owner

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

## 124. Several links to the same thing

- **What:** A collection, a note and a file can have up to 10 links. Each one has a label that only the owner sees, its own rules, its own numbers and its own "Turn off". "Turn off all links" stops all of them with one click.
- **Why:** One link for the family and one with a password for a client. When one goes to the wrong person, only this one stops.
- **The share box still shows one link.** "New link" is a small button below it, because most people never need a second one. When the first link is deleted, the oldest other one takes its place.
- **A block counts for the thing.** When VeryPlace blocks one link, all links to the same thing are blocked, and there is no new one.
- **"Close for others"** closes all links, and opens the same ones again.
- **Short links and texts have one link.** They are their link, and a second one is a second short link.
- **Other options:** One link with several passwords (nobody can see which one is used). Links with rights for single things (that is what a second collection is for).
- **Date:** 2026-12-30

## 125. Votes live in a collection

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

## 126. Taking things, and what the owner of a wish list never learns

- **What:** The owner chooses for a collection: nobody takes something, everybody can, or it is a wish list. The owner and the editors can also give things to people, with one sentence. One thing can have several places and a day.
- **It belongs to the place in the collection,** not to the thing. So a website or a file can be taken too. A task keeps its own date and its own "done", and both change together.
- **"I can't" is one click** and gives the thing back. When somebody loses the access, the open things are free again, and finished ones stay finished.
- **A wish list keeps its secret on the server.** The owner gets no names, no numbers, no email and no error that says something is taken. A visitor without a login gets no numbers either, or the owner could look with a private window. The owner can choose to see the numbers.
- **We say what we cannot stop:** Somebody with a second account can look into the own wish list. The page says so.
- **When a wish list becomes a normal list,** everything that people took is free again, because they took it as a secret.
- **Two new examples** (No. 119): a sign-up list and a wish list.
- **Other options:** A new kind of task that belongs to two people (every place with tasks would have to know it). A hidden list with only a promise in the text (one mistake in one address, and the secret is gone).
- **Date:** 2026-12-30

## 127. A tap before the login is not lost

- **What:** Everybody with the link sees the buttons to vote and to take something. A tap without a login says why it needs one. The browser remembers the tap for one hour, and after the login or the sign-up it counts and the person is back on the page.
- **Why:** An empty page with "Please log in" stops people. A button that they already used brings them back.
- **How:** The tap is only in the browser, together with the address of the page. The server knows nothing about it, and refuses every vote without a login.
- **Other options:** Votes without an account that become real later (somebody could vote again in every browser). The tap in the address of the login page (it would be in the history and in our logs).
- **Date:** 2026-12-30

## 128. Emails about groups, and one switch for each kind

- **What:** There are few emails: somebody got something to do, an own reminder, a reminder to vote, the end of an own vote, what waits for a yes, and a surprise that opens soon. In the settings, there is one switch for work, one for votes and one for collected things.
- **Things that somebody gives come in one email.** The server waits 10 minutes, so ten clicks are not ten emails.
- **No words of other people.** An email has the number and a link, and never a title or a sentence. So nobody can send bad words through us.
- **Finished work** comes only when the owner switched it on, and at most one time a day.
- **Emails about the account** cannot be switched off.
- **Other options:** One switch for everything (somebody who does not want votes would miss own reminders). A bell with a list on the website (one more place to look at, and nobody comes back for it).
- **Date:** 2026-12-30

## 129. A link that opens on a day, and surprises

- **What:** Every link can have a day when it opens. Before it, a visitor sees only "Something is waiting for you" and the day in the own time zone: no name, no kind and no person.
- **A surprise uses what is there:** the link to collect (No. 123), and the normal link with an opening day. The share box makes both with one click, and says for each one who gets it.
- **People in the list can look earlier,** because they work on it. The page says so.
- **Two days before,** the owner gets one email to look at what still waits.
- **The fan of our logo opens** when a surprise opens, one time and for less than two seconds. Somebody who does not want movement sees everything at once.
- **Other options:** A clock that counts the seconds (nice for a minute, and noisy for a week). Hiding only the content and showing the name (the name is the surprise).
- **Date:** 2026-12-30

## 133. Covers, a gallery, and one small copy of each picture

- **What:** A collection can have a cover and looks like a list or like a gallery. The cover is an own picture, or one of six patterns with the leaves of our fan. There are no own colors, fonts or HTML, so every page still looks like VeryPlace.
- **One small copy.** The server makes a copy of 720 pixels when somebody looks at a picture the first time, and keeps it. A page never loads the large file for a preview. This saves the traffic of the free plan (No. 64 and 91).
- **The space** of the owner does not count these copies, because the user did not make them. An own cover does count.
- **JPEG and PNG** get a small copy. Other pictures are normal cards with a download, because Java cannot read them.
- **In a chat,** a link shows the name and the cover, but only when it opens at once. With a password, a limit or an opening day, the chat shows only VeryPlace.
- **Other options:** Let the storage make the small pictures (it counts each new size, and the free plan has few of them). Pictures of other websites as a cover (they would learn who opens the page).
- **Date:** 2026-12-30

## 134. Follow a collection with one email a day

- **What:** Somebody with a login can follow a collection. When something new is in it, one email comes, at most one time a day. It has the number of new things and the link, and no words of the owner.
- **Each email has "Stop following".** It works with one click and without a login.
- **The owner sees how many people follow,** and never who.
- **No access, no email.** When the link is off and the person is not in the list, nothing comes.
- **These emails wait.** After 200 emails in one day, they come on the next day, because a login code or a reminder is more important.
- **"New" marks** show what came since the last visit. Only the browser remembers the visit, for the last 100 collections. So the owner never sees who came back.
- **Other options:** An email at once for each change (too many emails). Following without a login (then we must check each email address first).
- **Date:** 2026-12-30

## 135. The browser prints a collection

- **What:** Every collection has a clean page for paper. The user can leave out sections, and prints it or saves it as a PDF with the browser.
- **What is on it:** complete notes, the address of each website, an empty box for each open task and the name of each file. A small QR code leads back to the link.
- **Only what this person can see.** Private things of other people are never on it. For a visitor, it belongs to the same visit, so it does not count as one more open.
- **Always light,** because paper is white.
- **Other options:** The server makes the PDF (it needs a library, much memory and time, and every browser can do it already).
- **Date:** 2026-12-30

## 140. Public collections and the page "Discover"

- **What:** The owner can put a collection on the page "Discover". Everybody finds it there with a search, also without a login, and it comes to the public profile by itself.
- **One switch for each collection.** "Anyone with the link" does not mean "everybody can find it", so a shared collection is never public by itself.
- **It needs a public profile and an open link.** People should see who made it, and nothing may ask for a password after a tap.
- **New, Popular and Following** are the three lists. Popular counts thanks and saved copies. There is no secret order, and nothing is there because somebody paid.
- **Search engines** do not list these pages for now, like the public profiles (No. 120).
- **Other options:** A feed with single notes and pictures (that is another product). All shared collections on Discover (people would be surprised).
- **Date:** 2027-01-01

## 141. Followers and thanks

- **What:** A user can follow another one, and say thank you for a public collection.
- **Everybody sees the numbers. Only the followed person sees the names,** and can remove a follower. A list of names for everybody would show who knows whom.
- **Nobody sees who said thank you or saved a copy.** The number is enough, and people tap it without thinking about it.
- **The old button "Follow" of a collection is now "Get updates",** because it sends emails (No. 134). Following a person sends none.
- **Other options:** Asking before somebody may follow (a public profile is open for everybody already). Numbers that only the owner sees (then nobody knows what others liked).
- **Date:** 2027-01-01

## 142. Comments are only for the people of a collection

- **What:** The owner and the people in the list write comments below a collection. A visitor with the link does not see them, also not on Discover.
- **Why:** People who work together know each other. Comments of strangers need somebody who reads all of them every day, and we cannot do that.
- **The writer and the owner can delete a comment.** It is gone for good, with no trash.
- **No emails for now.** The number below the collection shows that somebody wrote.
- **Other options:** Comments on each single thing (many places to look at, and hard to follow). Comments for everybody (spam and bullying).
- **Date:** 2027-01-01

## 143. A public profile looks like a page in a social network

- **What:** A round photo, the name, three numbers, the text and short links are at the top. Below is a grid with the covers of the collections.
- **All profiles start with the grid,** also old ones. Before, the cards had no pictures, so the old choice was about something else. Everybody can choose the list again.
- **A user sees public pages inside the app,** with the menu. A visitor sees them with a simple bar at the top.
- **Other options:** A wide picture behind the photo (one more thing to make, and most people leave it empty).
- **Date:** 2027-01-01
