# Decisions: Accounts and Safety

Login, the data of a person, the admin, reports, and privacy. The list of all decisions is in [README.md](README.md).

## 7. Login with secure cookies

- **What:** Users log in with email and password, or with Google. The session is kept in a secure cookie.
- **Why:** JavaScript in the page cannot read the cookie, and we can end a session at any time.
- **How:** Spring Security handles login.

## 8. Feedback and reports inside our own app

- **What:** Users can send bugs, feedback and ideas. Anyone can report a bad link, even without an account.
- **Why:** Everything is in one place. We can turn off a bad link directly from its report.
- **How:** Reports are saved in our database. An admin page shows them as New, In progress or Resolved. New reports also send us an email (No. 74).
- **Other options:** Email only (hard to track) and an outside tool (user data leaves our app).

## 21. Sign-up and password rules

- **What:** Sign-up gives the same answer for a new email and a used one. A password needs at least 6 characters, and we refuse passwords that were leaked from other websites.
- **Why:** Nobody can use sign-up to find out who has an account. Short passwords are easier for users, and the leak check stops the most common ones. We do not ask for capitals, numbers or symbols, because people then choose easy patterns such as `Password1!`.
- **How:** We save only a bcrypt hash. For the leak check we send the first 5 characters of another hash (SHA-1) to Have I Been Pwned, never the password. If that service does not answer in 2 seconds, sign-up continues without the check.
- **Other options:** Say "this email is already used" (easier for users, but anyone can test emails). A minimum of 8 characters or more (safer, but less comfortable).

## 23. Confirm the email with a link and the password

- **What:** After sign-up we send a link. The user opens it and types the password from the sign-up. Only then is the email confirmed.
- **Why:** Anyone can sign up with another person's email. With only a link, that person could open it by mistake and confirm an account that has a stranger's password.
- **How:** A link works once, for 24 hours. The database holds only a hash of its code. A new link stops the old one, and each account gets at most one link per minute. Until the email is confirmed, a new sign-up replaces the name and the password.
- **Other options:** Only a link (one step less, but has the problem above). A 6-digit code (easy to type on a phone, but easier to guess).

## 28. Login rules

- **What:** A wrong email and a wrong password get the same answer. Deleted accounts and accounts that only use Google get it too. Only a user with the right password sees that the email is not confirmed yet. We slow down wrong tries, but we never lock an account.
- **Why:** Nobody can use login to find out who has an account. If we locked accounts, a stranger could lock out the owner by typing wrong passwords.
- **How:** The password check always runs, also when there is no account, so the answer takes about the same time. One email can be tried 10 times in 15 minutes from one network (IP) address, and one address can try 100 times per hour. Correct logins count too. Every login gets a new session and a new CSRF token.
- **Limits:** Someone with many network addresses gets more tries. A bot check or a second login step would help against that.
- **Other options:** Say which part is wrong (easier for users, but anyone can test emails). Lock the account after some wrong tries (has the problem above).
- **Changed on 2026-12-25:** Someone with the right password of a deleted account now learns that it was deleted, and gets a link to restore it. With a wrong password, the answer is still the same as always. See No. 43.

## 29. Forgotten passwords

- **What:** A user who forgot the password gets a link by email and chooses a new one. This logs them out on all devices, and then they log in with the new password. We also send an email that the password was changed.
- **Why:** Someone who knew the old password loses access at once. The second email warns the owner if it was not them.
- **How:** A link works once, for 1 hour. The database holds only a hash of its code. A new link stops the old one. Each account gets at most 1 link per minute and 10 per day. Each network (IP) address can ask 30 times and try 60 links per hour.
- **Who gets the link:** Only the email that is saved in the account, and the link works only for this account. For an address without an account, we send nothing, and the page says that there is no account (since 2026-12-29).
- **In the settings (since 2026-12-29):** Someone who is logged in never types an address. "Forgot password?" sends the link to the own email, and `/forgot-password` opens the settings.
- **Limits:** This page shows if an address has an account. Before, it gave the same answer for every address, but then people waited for an email that never came. One network can ask only 30 times per hour, so nobody can check a long list. The login (No. 28) and the sign-up still do not show it. For a blocked account the page says that we sent a link, because the block is private.
- **Also:** The link proves that the email belongs to the user, so it confirms an email that was not confirmed yet. Someone who only uses Google can choose a first password this way.
- **Other options:** Log the user in right after the reset (one step less, but then a login starts in one more place, which is easier to get wrong). A 6-digit code (easier to guess). Security questions (the answers are often easy to find).

## 30. Login with Google

- **What:** A user can log in with a Google account. At the first login we create an account without a password. We recognize the user by the ID that Google gives, not by the email, because an email can change.
- **Why:** It is quick, and the user needs no new password.
- **How:** Spring Security talks to Google and checks every answer. The login starts at `/api/v1/auth/google`, and Google sends the user back to `/api/v1/auth/google/callback`. After that it is a normal login of ours. We ask Google only for the basic profile: the ID, the name, the email and the address of the photo. We keep none of Google's tokens, and we copy the photo only when the user wants it (No. 69). One network (IP) address can start 100 logins and come back 100 times per hour.
- **The same email in an older account:**
    - We connect Google only when Google runs the mailbox (Gmail or Google Workspace), and we tell the owner by email. For other addresses, Google cannot be sure who owns them today, so the user logs in with the password.
    - If the email was not confirmed yet, the owner gets the account, and the name and the password from the sign-up are removed. A stranger could have chosen them.
    - A deleted account, or an account with another Google ID, is never opened this way.
- **Limits:** For a new account we trust that Google checked the email, also when it is not a Gmail address.
- **Other options:** Google's own button script (our pages would have to load code from another website, see No. 27). A login service such as Auth0 (one more company that has our users' data).

## 37. Usernames

- **What:** Every account has one unique username. The user chooses it after the first login, also with Google. It has 3 to 30 letters, numbers or `_`, and starts with a letter. Capital letters become small ones.
- **Why:** People need a name for each other that is easy to type and that nobody else has. Names are not unique, and an email is private.
- **Login:** Still with the email. Sign-up does not ask for a username, because a name that stays free would show that the email already has an account.
- **Suggestion:** We make it from the name, such as `rajpatel`, and add a number when it is taken. We never use the email, because everyone can see a username.
- **Changes:** The user can choose a new username once every 30 days. The first choice does not count. An old one stays with its owner forever, so nobody can take it and act as the old owner. The owner can take the last one back at any time, and every older one with the next change.
- **Deleted accounts:** For 30 days, nobody can take the usernames of a deleted account, because the owner can still restore it (No. 43). After that, we remove the account with its links and everything else, and its usernames are free again.
- **Where:** A user without a username sees the step to choose one in place of every page, so nobody can skip it. The suggestion is already filled in, so most users need one click. Later changes are in the profile.
- **Names that no user can take:** For example `admin`, `support`, and every name with `veryplace` in it, such as `team_veryplace`. `_` does not help, so `ad_min` is blocked too. Also `raj` (since 2026-12-29), because the website shows `/s/raj/photo-course` as an example, and that link must not belong to a stranger. Someone called Raj gets a suggestion with a number, such as `raj42`.
- **Our own accounts can take them (since 2026-12-29):** An account with the confirmed email from `TEAM_EMAIL` or `SUPPORT_EMAIL` can choose a name such as `admin_veryplace`. So people can see that it is really us. Only the private settings decide this, so nobody can get it inside the app.
- **How:** The table `usernames` holds the current and the old names together, so the database makes sure that each name has only one owner. Other tables use the ID of the account, never the username. A check shows only if a name is free, never why, and one user can do 100 checks in 10 minutes.
- **Limits:** A user who is logged in can find out which usernames exist. This is normal for public names. One user can keep about 12 new names in a year.
- **Changed on 2026-12-25:** Before, an old username was free for everyone after 30 days. Then an old link, such as `/s/raj/my-guide`, could open something of a stranger. See No. 48.
- **Other options:** The part of the email before "@" (shows most of the email). A username at sign-up (one more field, and it shows who has an account). A column in `accounts` (the database cannot compare it with the old names).

## 38. Settings belong to the account

- **What:** The account saves what the user chose in the settings. The first setting is the theme.
- **Why:** A user who logs in on a new phone should find the app as they left it on the laptop. So there is one theme for all devices, not one for each device.
- **How:** The table `account_settings` has one row for each account and one column for each setting. The database refuses a value that we do not know. An empty column means that the user has not chosen yet, and then the page follows the device. The row goes away with the account.
- **Both copies:** The browser still keeps its own copy of the theme (see No. 25), so the page has the right colors before the first paint. The last choice of the user counts, also one from before the login. The details are in [ARCHITECTURE.md](../ARCHITECTURE.md#the-theme).
- **Limits:** On a new device, the first page after the login starts in the theme of the device and changes a moment later.
- **Other options:** One JSON column for all settings (the database cannot check the values). Columns in `accounts` (login and every other feature would load them too). Only in the browser (each device starts from zero).

## 39. Change the password and see the devices

- **What:** In the settings, a user can change the password, see where they are logged in, and log out one device or all others.
- **Password:** The user types the current password first. After the change, this device stays logged in with a new session, and all others are logged out. We also send an email. The link for a forgotten password (see No. 29) still logs out every device, because there we do not know who has the old password.
- **Only Google:** A user without a password gets a link by email to choose the first one. Without it, anyone at an open laptop could add a password and come back later.
- **Devices:** We save only three things: the name of the browser, the name of the system and the last use. We do not save the network (IP) address or a place, because a place from an IP address is often wrong, and we do not want to keep private data without a good reason.
- **How:** The two names are in the session itself, so they go away with it and need no new table. The session ID in the cookie is a secret, so the list uses a second ID that opens nothing. A user can try to change the password 10 times in 15 minutes.
- **Limits:** A login from before this change shows as "Unknown device" until the next login. Safari on an iPad often says that it is a Mac.
- **Other options:** Log out this device too (safe, but annoying, and the user just typed the current password). A library that knows every browser (much more than we need). Show the IP address (most people cannot use it).

## 40. Change the email address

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

## 41. A security history for each account

- **What:** We remember what happened with the login and the security of an account: logins, logouts, a new password, email or username, and a new Google login. The user can see it in the settings.
- **Why:** The owner can see when someone else was in the account, and what this person changed.
- **What we save:** What happened, when, and the names of the browser and the system, such as "Chrome" and "Windows". Never a password, a code or an email address.
- **No IP address:** We do not save the network (IP) address, for the same reasons as in No. 39. It is private data, most people cannot use it, and a place from it is often wrong.
- **No wrong logins:** A stranger can type a wrong password for any email, and could fill the history of someone else. The rate limits already stop someone who guesses (see No. 28). For the same reason, we do not save that someone asked for a link to choose a new password.
- **How:** The table `security_events` has one row for each entry. `SecurityHistory` saves it in the same transaction as the change, so there is never a change without its entry. A login is the only exception: the entry comes first and the login after it. We delete an entry after 90 days, or together with the account.
- **Limits:** Someone with the same browser and system as the owner looks like the owner in the list. Only the time helps then. We can add more later, but only for new entries.
- **Other options:** MongoDB (one more database to run, and an entry could not be saved together with the change). A column with extra details as JSON (no entry needs it today, and we can add it later). The logs of the app (users cannot see them, and they must not hold data about people).

## 43. Delete and restore an account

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

## 69. Profile photos

- **What:** A user can have a photo. The user moves and zooms it inside a square, and we keep only a new JPEG with at most 512 x 512 pixels. People see it when they share something with this user, and everybody sees it on the public profile, if the user shows it there (No. 120).
- **Why a new picture:** The file from a phone can hold the place where the photo was taken, and it can be 10 MB large. A new picture has only what everybody can see, and it usually has less than 100 KB.
- **The browser does the first part:** It cuts out the square, so the user sees exactly what will be saved. It also turns every kind of picture into a JPEG. So our server only needs to open JPEG and PNG, and never the harder kinds such as SVG or HEIC. The server still checks everything, because a browser can send anything.
- **The library `react-easy-crop`:** It moves the picture with the mouse, one finger, two fingers and the keyboard. It is small, and doing this well by ourselves would be a lot of code.
- **The photo of the Google account:** At the first login, the step for the username offers this photo. It is already chosen, and the user can take it away. We save it only when the user continues. On the profile, the user can take it later too. A login never replaces a photo by itself.
- **Limits:** One user can save 20 photos in one hour. Photos count for the space of the whole app, but a full storage does not stop them, because 1,000 of them need less than 100 MB. Their traffic is not counted, because each browser loads a photo only once. Google may send a picture with a letter for people who have no photo, and we cannot see the difference for sure. A picture that this browser cannot open does not work, for example a HEIC photo in Chrome on Windows. Safari on an iPhone can open it.
- **Other options:** Put the photo in the file library (it is not a file that the user wants to see there, and it would count for the user's own space). Show the photo directly from Google (Google would see when our users open a page). Let the storage service make it small (then the original with its hidden data would stay there). Gravatar (one more company that would learn about our users).

## 70. Who the admin is, and how the admin area opens

- **What:** One account is the admin: the one with the confirmed email from the setting `ADMIN_EMAIL`. The admin area asks for the password again, and for a code from an app on the phone. It is open only in this browser. It locks after 30 minutes without use, and after 8 hours at the latest.
- **Why a setting and not a field in the database:** A mistake in our code, or a change in the database, can then never make somebody an admin. Only a person who can change the settings of the server can do that. The email must be confirmed, so nobody becomes the admin by signing up with that address.
- **Why a second lock:** A normal login can last 30 days. Somebody who finds an open laptop, or who steals a login, still does not get in. The password alone is not enough either, because people can guess it or trick us.
- **Codes from an app (TOTP):** They work without internet, cost nothing, and no other company takes part. The key is in the setting `ADMIN_CODE_KEY`. Each code works only once, and 20 wrong tries in one day are the limit.
- **For everybody else, the area does not exist:** The pages and all addresses below `/api/v1/admin/` give the same 404 as an address that nobody has made. One rule in front of all of them checks this, so a new address cannot forget it. A test opens every address as a visitor, as a user, and as an admin whose area is locked.
- **After opening:** The login of the browser gets a new ID. If somebody has stolen the old one, it stops working. Every opening is in the security history of the admin.
- **Limits:** There is one admin. If the phone is lost, the way back is a new key in the settings. Somebody who can read the settings of the server can also read the key, but they could read the database anyway.
- **Other options:** A role in the database (a mistake could give it away, and we need only one admin). A code by email (whoever gets into the inbox can also reset the password). A passkey (a good choice, and we can add it later, but it is much more code today). A separate website only for the admin (one more app to build, host and protect).

## 71. The admin panel is a part of our website

- **What:** The admin has an own panel at `/admin`, with its own menu. Its start page shows the numbers of the whole app: users, what people share, files, space, traffic and the database. It is part of the first release.
- **Why our own panel:** The numbers are already in our database, and only our app knows what they mean. A ready-made tool would need its own login and its own access to the database, so there would be one more door to protect.
- **An own menu:** The panel looks like VeryPlace, but it has other pages. So the admin always sees where they are, and nothing for the admin comes into the pages of the users.
- **Only numbers on the start page:** It counts all users together. It shows no names, no emails and no content.
- **The numbers of now are counted when the page opens:** There are no saved totals that could be wrong. This is fast enough for the size of our first release. If it gets slow, we can keep the result for some minutes.
- **The numbers over time are saved:** Once a day, we save one small row with the totals of the day before: new users, new shared things, opens, traffic, and the size of the files and of the database. Nobody can count the space of an old day later, and users delete things. The row has nothing about one person, so it stays forever. A day starts at midnight in UTC.
- **The admin sees the size of the database and of each table, but cannot change anything there:** There is no field for own SQL, and there will never be one. One mistake in it could destroy the data of everybody, and it would show private things.
- **Logs stay where they are:** The host keeps them. The panel only has a link to them, from the setting `ADMIN_LOGS_ADDRESS`. Showing them ourselves would mean to save them a second time, and logs can hold private details.
- **Other options:** Metabase, Grafana or a ready-made admin tool (good for charts, but one more service to run and to protect). Only looking into the database by hand (easy to break something, and hard on a phone).

## 72. What users can send us, and how long we keep it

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

## 73. How people report something that others share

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

## 74. How the admin decides about reports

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

## 75. What the admin can see about one user

- **What:** The admin has a list of all users, and one page for each user. It shows the account (name, username, email, status, how the user logs in, and the last login), the devices that are logged in, the security history, numbers about what the user shares and saves, and what people reported.
- **Why:** When somebody asks for help, or misuses the app, we must find the account and understand what happened. Looking into the database by hand is slow, and it shows much more than we need.
- **Only numbers, never content:** The admin sees that a user has 12 links and 3 texts, but not one title, address, file name or text. This keeps our promise from No. 71. A test saves private things in every feature and fails when one of them appears in an answer.
- **Search by username, email or account ID:** A part of the email or the name is enough. Old usernames find the user too, because a report can hold an old link.
- **The lists of the top 50** show who needs the most space, and whose links people open most. So we notice misuse and high costs early.
- **No login as another user:** Some panels have this button. The admin would see everything that is private, and nobody could tell later who did what.
- **Errors in the logs have the ID of the account:** So the admin can look for the problems of one user. The email and the username never go into the logs.
- **Other options:** Showing the titles of links and texts (easier to recognize something, but they are private). Only a search without a list (more private, but nobody would notice many new accounts of a spammer).

## 76. What the admin can do with an account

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

## 88. Download all my data as one ZIP file

- **What:** A user can download everything in one ZIP file: the account, the photo, the security history, notes, tasks, bookmarks, files, links, texts, the labels of secrets, and the messages to us with their pictures.
- **Why:** The data belongs to the user. People trust an app more when they can leave it, and the law asks for it in many countries. It also makes a good backup before somebody deletes the account.
- **Formats that other apps can open:** Notes are Markdown. A note can be in several collections, but it is in the ZIP only once: a line on top names its collections. Bookmarks are one HTML page that every browser can import, and each one is in the folder of its first collection. `collections.json` says what is in each collection, and in which order. Texts and files are normal files. The rest is JSON. A README in the ZIP explains all of it.
- **The trash is not in it.** A user can restore an item first. Secrets are only there with their label, because we cannot read them (No. 54).
- **We never save the ZIP.** We make it while the user downloads it. So there is no second copy that somebody could steal, and nothing to delete later. The price: the browser does not know the size, and a download that breaks starts again from the beginning.
- **The proof:** The user types the current password first, or the username when there is no password, like before a deletion (No. 43). So nobody can take everything from an open laptop. It counts for 10 minutes, only on this device, and the security history shows it.
- **Limits:** 5 times in one day. The files count for the traffic of the user (No. 64). When it is used up, the rest of the files is missing, and a text in the ZIP names them.
- **Other options:** Make the ZIP in the background and send an email with a link (we would keep a copy of everything, and the link would open it for everybody who has it). One JSON file for everything (a user cannot read it). An own download for each kind (many clicks, and people forget one).
- **Date:** 2026-12-28

## 89. Remove an account for good

- **What:** 30 days after a user deleted the account, a job removes it with everything in it. Nobody can bring it back. The job runs once an hour.
- **Everything at once:** All data and the username go in one step. So nobody can take the username while an old link with it still works. The files leave our storage a little later, and nobody can open them in this time.
- **A sign-up that nobody confirmed goes after 7 days.** Somebody may have typed a wrong email, and then its real owner could not sign up in a normal way. A new sign-up or a new link starts the 7 days again.
- **The admin can do it at once** with "Delete for good now", for example when somebody asks us by email. Only for an account that is deleted already, so it always needs two steps. The admin types the own password and says why.
- **What stays, and why:** Reports and our decisions about them, and the history of the admin, for one year (No. 74 and No. 76). Banned usernames, and the checksums of blocked files, so harmful content cannot come back. How much a user uploaded and downloaded, for one day and 30 days. All of this has only the ID of the account, and no name or email.
- **Blocked links go away too.** Nobody can open them, and without the account there is nothing left to unblock.
- **No last email:** We told the user the day when the account was deleted. After that day, we have no reason to use the address again.
- **Other options:** One step for each kind of data (after an error, a half of the account would stay). Keep the empty account and only remove the name and the email (easier, but it is not what we promise). Ask the admin before each one (nobody would do it for years).
- **Date:** 2026-12-28

## 90. The pages to leave

- **What:** The settings have "Download my data" and "Delete my account". The deletion has its own page. It says what happens, offers the download, and asks for the password only at the end.
- **Why an own page:** It is a large step, so people need the time and the space to read. A small window over the settings would hide the download behind it.
- **After the deletion:** All tabs of the browser are logged out, and a page says that the email with the way back is on its way. It has no name and no date, because nobody is logged in anymore.
- **Date:** 2026-12-28

## 92. How we see if VeryPlace works for people

- **What:** The admin panel shows how many new users save or share something on their first day, how many come back in the next 7 days, how often people open shared links, and how fast we decide about reports.
- **Why:** The number of sign-ups alone says little. Many people try an app one time and never come back.
- **What we save for it:** Only one new thing: the last day on which a user opened VeryPlace. No time, no page and no list of days. Each new day replaces the one before. The user finds it in the download of all data.
- **How:** A job counts the users of each day, and saves only the two totals. The admin never sees the day of one user.
- **What it cannot say:** Our days are in UTC. Somebody who signs up shortly before midnight in UTC and stays a little longer counts as "came back".
- **Other options:** A tool such as Google Analytics (it would see every page of our users, and needs a cookie banner). Counting only users who save something new (people who only read their notes come back too). The times of the logins (most people stay logged in for weeks).
- **Date:** 2026-12-28

## 93. The privacy policy and the terms

- **What:** Two public pages, `/privacy` and `/terms`, in easy English and written by us. Each one starts with the most important points. The footer, the sign-up, the login with Google, sharing without an account and the settings link to them.
- **At least 18 years old:** Younger people need the checked permission of a parent in some countries, for example in India. The user agrees with the sign-up. There is no field for the birthday, because it would be one more private thing to save.
- **No question about cookies:** We have only the two cookies that the login needs, and no tracking.
- **We are honest about notes:** Only secrets are locked in the browser. The policy says that everything else is not locked in this way, and that the team opens something only in special cases: the user asks for help, we must repair a serious problem or stop serious harm, or the law asks for it.
- **Who runs VeryPlace:** The name, the country and the email are settings of the website (`OPERATOR_NAME`, `OPERATOR_COUNTRY` and `CONTACT_EMAIL`), because this repo is public and other people can run the code too. Vercel does not build the real site without them.
- **One text, one place:** The times in the policy are the same as in [What We Keep, and How Long](../ARCHITECTURE.md#what-we-keep-and-how-long). Whoever changes what we save also changes the policy.
- **Complaints:** The terms name the person who takes care of complaints. They promise an answer within 24 hours and a solution within 7 days, because the law of India asks for this.
- **Not checked by a lawyer:** A person who knows the law should read both texts before many people use VeryPlace.
- **Other options:** A text from a generator (long, hard to read, and it says things that are not true for us). A box to tick at the sign-up (one more step, and the sentence next to the button says the same).
- **Date:** 2026-12-28

## 117. Reports about things that only some people can open

- **What:** Everybody who can open a collection, a note or a file of somebody else can report it, also when it has no link. The admin sees who the owner is, the kind, and the words of the reports. Never the name or the content.
- **Why:** An invitation can be spam or harmful, and there may be no public link to report. But the admin must never see private content (No. 74).
- **How:** The report needs details, because the admin has nothing else. "Turn off" ends the access of everybody except the owner. The owner keeps the thing and gets an email with its name and the reason.
- **We never save who reported it,** and tell nobody. The page says it before the person sends the report.
- **The security history** of the owner has a line when access is given, changed or taken away. It never says who got it, or to which thing.
- **Before an account is deleted,** the page says how many other people lose something. Giving a collection to another owner comes later.
- **Other options:** The admin may open the thing for a short time (breaks our promise). The reporter sends a copy of the content (then we would keep private words of other people).
- **Date:** 2026-12-30

## 122. How we stop a bad profile or a bad photo

- **What:** Everybody can report a profile, without an account. The admin sees the page, and can turn it off with a reason. The owner gets an email, and cannot turn the page on again. Only the admin can.
- **Only the page stops.** The account and its links go on, because a bad text is no reason to take away the files of somebody. For everything else, there is the block of the account.
- **A bad photo** can be anywhere, not only on a profile. So the admin takes it away from the account, and the user can choose another one.
- **Names that look official:** "veryplace" cannot be in a username. When it is in the name of a person, the profile shows the username in its place. The page also says that VeryPlace did not check who this person is.
- **Other options:** Check every page before it is public (nobody has the time, and honest people wait). Real names only (we would have to ask for papers).
- **Date:** 2026-12-30

## 136. We count visits, and nobody who visits

- **What:** The admin sees how many visits a day had, from which kind of device, from where, and which part of VeryPlace people saw first. Also how many users came on each day.
- **What a visit is:** One tab. A refresh and the next pages do not count. When somebody closes the tab and comes back, it counts again.
- **What we save:** Only totals of a day. No address, no ID, no time and no page. So we cannot say who came, and it needs no cookie banner. The privacy policy says it.
- **The page stays in the browser:** The address of a shared page can be a secret, so the browser sends only a word such as "shared".
- **What it cannot say:** How many different people came. For this, we would have to recognize a browser again.
- **Bots:** We leave out those that say who they are. Some do not, so the number is never exact.
- **Other options:** Google Analytics (it follows people, and needs a banner). Counting in the backend by network address (many people share one, and we would keep addresses).
- **Date:** 2026-12-30

## 137. More control for the admin, but no private content

- **What:** The admin can turn off new accounts, sharing without an account and new files for a time, show one message to everybody, ban a username, give one user another limit for space, send a new link to confirm an email, and turn off a public profile. The admin also sees the photo and the text of a public profile.
- **Why:** During an attack, a switch works in one second. Changing a setting at the host takes minutes and restarts everything.
- **The border stays:** The admin does not see private notes, files or their names, does not log in as another user, and does not change a password or an email address (No. 71, 75 and 76). The privacy policy promises this to everybody.
- **A private profile stays private:** The admin sees only that it is private. The photo of the account is there only when the profile is public and shows it.
- **Everything is in the history,** also the switches and the message. Nobody can change the history.
- **Other options:** Full access with a warning (one stolen login would open the data of everybody).
- **Date:** 2026-12-30

## 138. A developer mode that people find by themselves

- **What:** 7 taps on the version in the settings open hidden pages: a guide to our API, all parts of the design, the state of the server, how everything works, and an X-ray that shows the requests of a page. The admin always has them.
- **Why:** Our code is public, but a repo is hard to read. People who build software can learn from a real product, and it is fun to find.
- **How people hear of it:** A page at `/developers`, a link on the home page, the console of the browser and the README say that it exists. They give a hint, and not the full answer.
- **Hidden is not secret:** The mode opens nothing private and gives no rights. Everything in it is in our public code. It is only a setting, because most users would not know what to do with it.
- **"Try it" only reads.** A wrong click must not change something in the account.
- **Changed:** The page `/design` existed only while we develop. Now it is at `/developers/design`, also on the real site.
- **Changed on 2027-01-01:** A click on the design page copies a color, an icon, a size or a class name, and there is a page with small tools. They work only in the browser, so no text of a developer comes to our server.
- **Other options:** Open pages for everybody (more words in the menu for people who do not need them). An own website for the documents (one more thing to run and to keep new).
- **Date:** 2026-12-30
