# Code Rules

These rules keep the code easy to read today and easy to change later.

## Main Rules

- Write simple, clean code. Choose the clear way over the clever way.
- Change only what the task needs.
- Look for existing code before you write new code. Do not write the same logic twice.
- Use what the language and framework already give you before you add a package.
- Build only what we need now. Leave room to grow, but do not add code for "maybe later".
- Never leave fake or half-finished code without saying so.
- Keep files small, with one clear job each.

## Formatting

- Use **4 spaces** in every file. Do not use tabs or 2 spaces.
- Put the opening `{` on the same line.
- Put a space around operators such as `=`, `<` and `+`.
- Generated files such as `pnpm-lock.yaml` and `mvnw` keep their own format.

```java
for (int i = 0; i < n; i++) {
    if (items[i].isDone()) {
        count++;
    }
}
```

Do not format by hand. Run `make format` and the tools do it for you:

- **Spotless** formats Java code, in the Palantir Java style.
- **Prettier** formats frontend code.
- [.editorconfig](../.editorconfig) sets the basics in your editor.

GitHub checks the format too, so badly formatted code does not pass.

### Blank Lines

The tools do not add blank lines, so we do. Write code in small steps, and put one blank line:

- between steps, such as get the data, change it, return the result
- before the last `return`, when there are other lines above it
- before and after a statement that takes more than one line
- after a method header that takes more than one line
- between the cases of a `switch`, when some of them are long or have comments

Keep lines together when they do one step. Do not put a blank line after every line.

```java
// Bad: everything is in one block
Note note = notes.findById(id).orElseThrow(NoteNotFoundException::new);
note.rename(title);
log.info("Note renamed, id={}", id);
return toResponse(note);

// Good: each step is easy to see
Note note = notes.findById(id).orElseThrow(NoteNotFoundException::new);

note.rename(title);
log.info("Note renamed, id={}", id);

return toResponse(note);
```

If a method is still hard to read, split it into smaller methods with clear names.

## Names

| What | Style | Example |
|---|---|---|
| Java class | `PascalCase` | `NoteService` |
| Java method or variable | `camelCase` | `findByOwner` |
| Java package | lowercase | `com.veryplace.notes` |
| React component | `PascalCase` | `NoteCard` |
| Frontend file | `kebab-case` | `note-card.tsx` |
| Database table or column | `snake_case` | `created_at` |
| API address | lowercase, with `-` between words | `/api/v1/auth/verify-email` |

The end of a Java class name shows its job:

| Ending | Job | Folder in a small module |
|---|---|---|
| `Controller` | handles API requests | `internal/web/` |
| `Request`, `Response` | data in and out of the API | `internal/web/` |
| `Service` | business rules | `internal/service/`, or the module root when other modules use it |
| `Entity` | one row in a table | `internal/persistence/` |
| `Repository` | reads and writes the database | `internal/persistence/` |
| `Tests` | tests | the same folder as the code it tests |

A module with several features, such as `account`, has one folder for each feature. The controller, the requests and the service of a feature are together in it. See [ARCHITECTURE.md](ARCHITECTURE.md#backend).

When a service is an interface, the class behind it starts with `Default`, such as `DefaultAccountService`.

Use names that explain themselves. Write `expiresAt`, not `ex`.

## Comments

Write a comment to explain **why**, not what. Good code already shows what it does.

```java
// Bad: adds one to the count
openCount++;

// Good: count before we send the file, so two people cannot both use the last open
openCount++;
```

## Backend

- Each feature is one module, such as `notes` or `files`.
- Other modules may use only the public service of a module, never its `internal/` folder.
- **Controller:** reads the request and returns the response. No business rules here.
- **Service:** holds the business rules and the database transaction.
- **Repository:** reads and writes the database. Nothing else.
- Pass dependencies through the constructor. Make the fields `private final` and let `@RequiredArgsConstructor` write it.
- Never return a database entity from the API. Copy its data into a record first.
- Check all input with Bean Validation.
- Do slow work, such as sending email, in a background job.

### Record or Class

Use a **record** for data that does not change after it is created. Use a **class** for things that change or do work.

| What | Use | Example |
|---|---|---|
| Data that comes in from the API | record | `CreateNoteRequest` |
| Data that goes out from the API | record | `NoteResponse` |
| Data for another module | record | `Account` |
| Event | record | `AccountDeleted` |
| Settings from `application.yaml` | record | `StorageProperties` |
| Database entity (one row in a table) | class | `NoteEntity` |
| Controller or service | class | `NoteService` |
| Repository | interface | `NoteRepository` |
| Fixed list of choices | enum | `TaskPriority` |

A database entity cannot be a record, because Hibernate must create it empty and change it later. Do not add a setter for every field. Give the entity methods that say what happens, such as `rename(...)`.

### Lombok

Lombok writes repeated code for us, such as getters and constructors. Use only these parts:

| Use | Where |
|---|---|
| `@RequiredArgsConstructor` | controllers, services and other classes that Spring creates |
| `@Getter` | entities |
| `@NoArgsConstructor(access = AccessLevel.PROTECTED)` | entities, because Hibernate needs an empty constructor |
| `@Slf4j` | classes that write logs |

Do not use these:

| Do not use | Why |
|---|---|
| `@Setter` | any code could change any field and skip our rules |
| `@ToString` on entities | can put private data, such as the password hash, in the logs |
| `@EqualsAndHashCode` on entities | uses fields that change, so lists and sets can lose the object |
| `@Data` | adds all three above |

Records do not need Lombok. Write a constructor by hand when it does more than set the fields, as in `AccountEntity`.

## API

- Start every address with `/api/v1`. This lets us make a `v2` later without breaking old apps.
- Name data as a thing, in the plural: `/notes`, `/notes/{noteId}`. The method says what happens, so never write `/create-note`.
- Login and sign-up are actions, not data. They are under `/auth`, and each name says what the user does: `/auth/login`, `/auth/reset-password`. They use `POST`. Only the two pages for Google use `GET`, because the browser opens them.
- Use `me` for the user who is logged in: `/accounts/me`. Never ask the browser for the ID of the user.
- Put at most one thing inside another. Never use the name of a Java package or class.
- Every new address needs a login by default. To make one public, add the full address to `SecurityConfiguration`, never a pattern such as `/auth/**`.
- Use the correct HTTP method: `GET` reads, `POST` creates, `PATCH` changes, `DELETE` deletes.
- Describe every address with `@Operation`, and list its own errors in `@ApiErrors`. The API contract gets the rest from the code.
- In a `PATCH` request, a missing field stays the same. When the user can also remove the value, use `Optional` and `@Schema(nullable = true)`: a missing field is `null` in Java, and `null` in the request is an empty `Optional`. `UpdateLinkRequest` is the example.
- When a field of an answer can be empty, add `@Schema(nullable = true)` to it. Then TypeScript makes the frontend check for it.
- Give every address a tag from `ApiContractGroups`, a short summary and a description. Two methods in controllers never have the same name, because the name is the ID of the address in the contract.
- After every change to the API, run `make api` and read the difference in `backend/openapi.json`. The other checks fail until you do.
- Return errors in one format. See [Errors](#errors).
- Split a list that can grow into pages. Send 20 things in `items`, and the ID of the last one in `nextCursor`. The browser sends it back as `?cursor=` to get the next page. An empty `nextCursor` means that this was the last page. `SecurityHistoryService` is the example.
- Show a long list with `useInfiniteQuery` and a button "Show older". Do not load more when the user only scrolls.
- Send dates in UTC, in ISO 8601 format: `2026-12-23T10:30:00Z`.

### Errors

Every error uses the standard "Problem Details" format (RFC 9457). `ApiExceptionHandler` in the `common` module creates it, so controllers do not catch errors themselves.

```json
{
    "title": "Bad Request",
    "status": 400,
    "detail": "Some fields are not correct. Check them and try again.",
    "instance": "/api/v1/notes",
    "code": "VALIDATION_FAILED",
    "errors": [
        { "field": "title", "message": "must not be blank" }
    ]
}
```

| Field | Use |
|---|---|
| `detail` | the message for the user. It says what to do next |
| `code` | a fixed name for the error. The frontend checks this, never the text. Do not change a code after it is used |
| `errors` | only when input is wrong. `field` is missing when the error is about the whole request. A value of the wrong type, such as a theme that does not exist, gives "is not valid" |
| `errorId` | only for our own mistakes (5xx). The full error is in the logs with the same ID |

| Status | When |
|---|---|
| 400 | the input is wrong |
| 401 | the user is not logged in |
| 403 | the user may not do this, for example because the email is not confirmed |
| 404 | the item does not exist, **or it belongs to another user** |
| 409 | the request clashes with something, such as a name that is already used |
| 410 | a shared link that worked before, but has ended |
| 413 | the request is too large |
| 429 | too many requests |
| 500 | our mistake |

Another user's item gives 404, not 403, so nobody can find out which items exist.

For an error of your own module, extend `ApiException`:

```java
class NameTakenException extends ApiException {

    NameTakenException() {
        super(HttpStatus.CONFLICT, "NAME_TAKEN", "This name is already used. Choose another one.");
    }
}
```

Never put private data, the wrong value or internal details in an error message.

## Database

- Change the database only with a Flyway migration file, such as `V2__create_accounts.sql`.
- Never edit a migration after it is shared. Add a new one.
- Each module owns its tables. Other modules must ask its service for the data.
- Use a UUID version 7 for the ID of every row.
- Use the `timestamptz` type for dates with a time.
- Add an index when a common query needs it.
- Add rules in the database too, such as `NOT NULL`, `UNIQUE` and foreign keys.

## Frontend

- Keep pages in `src/app/` thin. Put feature code in `src/features/<feature>/`.
- Put a component in `src/components/` only when more than one feature uses it. Basic parts, such as buttons and inputs, are in `src/components/ui/`.
- Use the parts in `src/components/ui/` before you make a new one. Open `/developers/design` to see them all. It needs [developer mode](ARCHITECTURE.md#developer-mode).
- To add a new basic part, start from shadcn/ui (`pnpm dlx shadcn add <name>`). Then give it our look and add it to `design-reference.tsx`.
- Use Server Components by default. Add `"use client"` only when the browser must run the code.
- Do not use `any`. Give data a real type.
- Send every request with `api` from `src/lib/api-client.ts`, inside `useQuery` or `useMutation`. Do not call `fetch` yourself.
- Put an ID into an address with `withIds` from `src/lib/api-path.ts`, such as `withIds("/sessions/{sessionId}", { sessionId })`.
- Put every page that needs a login in `src/app/(app)/`. That folder checks the login. Also add the new folder to `PRIVATE_PAGES` in `src/features/account/session/page-redirect.ts`. A test fails when you forget it.
- Add a page to the menu with one line in `src/features/shell/menu-pages.ts`, but only when the page works.
- Do not write `<main>` in a page of `src/app/(app)/`, because the layout already has it. To reach the edge of the page, use `--page-x` and `--page-bottom` (see `AppShell`).
- When a whole page cannot be shown, use `Message` from `src/components/message.tsx`. Say what happened and what the user can do now.
- Get the user who is logged in with `useAccount()`. Do not load the account again.
- Load private data in the browser, never in a page on the server.
- Use `openFreshPage` when a user logs in or out, so the browser forgets the data of the last user.
- Build forms with React Hook Form and Zod, and with `Form` from `src/components/ui/form.tsx`. It keeps passwords out of the address on a slow connection. Put the rules in `schemas.ts` of the feature, and show errors of the backend with `showServerError`.
- Show the `message` of an `ApiError` to the user. To react to one error, check its `code`.
- When a page needs something from another website, such as an image, add only that address to the policy in `src/proxy.ts`. Never allow inline scripts.
- Use the color names from `src/app/globals.css`, such as `bg-primary` or `text-muted-foreground`. Do not write color codes inside components, and do not use `dark:` for colors. The names already change with the theme.
- Check every screen in the light and the dark theme.
- Follow the [brand guide](../branding/README.md). It also says how a new page, list, empty page or chart must look.
- For a large tinted area, such as a menu, use `data-field="brand"`. Everything inside gets the right colors by itself.
- Take the icon of a note, task or another thing from `src/components/item-kinds.ts`, and show it in a list with `IconBox`.
- Change the theme only with `chooseTheme` from `src/lib/theme.ts`. It works without a login, and it is saved in the account after one.
- Use `PageHeading` for the title of a page after the login. Only the dashboard has its own large title. Put each part of a long page, such as the settings, into a `PageSection`.
- Use the heights `control` (inputs and rows) and `button`, such as `h-control` and `h-button`, and never a number. They are 36 px for a mouse. For a finger, an input has 44 px, and a button looks 40 px high and reacts on 44 px.
- Handle every state: loading, empty, error, success and disabled.
- For a short wait, use `LoadingIndicator` or the loading state of a button. When a task can take more than a few seconds and we know how much is done, such as an upload, use `Progress` with the percentage. Never show a made-up percentage.
- Use `PasswordInput` for every password, so the user can show it. Put a page or form with a password inside `FreshVisit`, because Next.js keeps what the user typed after they leave.
- Use `ButtonLink` to open a page and `Button` to do something.
- To copy something, use `CopyButton`. To let the user choose one of a few short options, use `ChoiceGroup`.
- For a page about one thing, put a `BackLink` to its list above the title. Show a problem with `LoadingProblem`, and end a long list with `ListEnd`.
- Make every screen work on mobile, tablet and desktop.
- Make every screen work with a keyboard and a screen reader. Never put `outline-none` next to `focus-visible:outline-2`, because it hides the focus.
- Use small animations only when they help the user. Respect the "reduced motion" setting.

## Security

- Check on the server that the user is allowed to do each action. Hiding a button is not enough.
- Every new API address needs a login by default. To make one public, add it to `PUBLIC_POST_ADDRESSES` or `PUBLIC_ADDRESSES` in `SecurityConfiguration` and to the list in `OwnershipTests`, and add a test for it.
- An address that is only for the admin starts with `/api/v1/admin/`. Then it is protected by itself, and the controller needs no check of its own.
- Every query for private data must filter by the owner, or ask `AccessService` when other people can have access. A controller gets the ID of the logged-in account with `@AuthenticationPrincipal UUID accountId`. Never take it from the request.
- Start and end every login with `LoginSessions`. After every new password, end all logins of the account in the same transaction. Only a user who knew the old password may stay logged in on this device, with a new session (`renew`).
- The session ID in the cookie is a secret. Never put it in an answer or a log. `LoginSession` has a second ID that opens nothing.
- Never put passwords, keys or tokens in the code, in logs or in Git.
- Add every new setting to `backend/.env.example` or `frontend/.env.example`, with the value for development and for production.
- Save passwords only as a hash (a one-way code that cannot be turned back), with the `PasswordEncoder` of Spring.
- Show something that a user shared only through `SharingService.open`, and read the content in the code that you give it. Never check one of its rules yourself.
- The addresses under `/shared-items` are for visitors without a login. Never show anything about the owner there.
- When the server of the frontend calls the backend, use `askBackend`, because it adds the secret of our website. For a visitor, also pass on the header `X-Forwarded-For`, so the limits count the visitor and not our own server.
- Check every new password with `@ValidPassword`. For the password of an account, also use `NewPasswords`, which looks for leaked passwords.
- Before a change that could lock the owner out, such as a new email, ask for the current password and check it with `CurrentPasswords`. All these changes share one limit for wrong tries.
- A new password stops all links that wait: delete the email change and the password reset of the account in the same transaction.
- A deleted or blocked account stays in the table. Find accounts with `findUsableById`, or check `isUsable()` after you lock one.
- Save every change that matters for the security of an account with `SecurityHistory`, in the same transaction as the change. Do not save what a stranger can do without a login, because it would fill the history of someone else.
- Check every email address with `@ValidEmail`, together with `@NotNull` when the user must type one. Check every name of a user with `@ValidName`.
- A record prints all its fields. If it holds a password or another secret, write a `toString()` that leaves it out.
- Do not trust any input: text, links, file names or file types.
- Add rate limits to login, sharing and public pages. A rate limit stops one person from sending too many requests. Use `RateLimiter`, and check the limit before slow work.
- Many people can share one network (IP) address, for example in a college. Keep limits for an address high enough for them.

## Tests

- Add tests for every new business rule.
- When you fix a bug, first write a test that shows the bug.
- Test what the code does, not how it does it.
- Test a rule in one place. When the API refuses a title that is too long, no second test for the database is needed. Test the database only for rules that the code cannot keep alone, such as "only one row".
- A backend test that needs the whole app has only the annotation `@AppTest`. All these classes share one app and one database, so make new users in each test, and never count all rows of a table. Own beans or settings in a test class start one more app, which takes about 6 seconds. So first look if `@AppTest` or `@ServerTest` (a real server, with cookies and network addresses) already has what you need.
- To test a limit, use up its tries with `TestLimits`. Hundreds of requests in a loop are slow.
- Two or three good examples are enough for a rule. Use long lists only for security, such as dangerous addresses, and only in a test that needs no app.
- Always test the "not allowed" cases, such as opening another user's note or an expired link.
- `OwnershipTests` checks every address of the API by itself, so a new one cannot forget the login or the CSRF token.
- For every new kind of private data, such as notes, write a `PrivateItem` and add it to `OwnershipTests`. It then tries every address of the item as another user. The build fails when you forget it.
- When other people can open the thing too, write a `SharedPrivateItem`. It says which right each address needs, and `OwnershipTests` tries all of them.
- `OwnershipTests` cannot see an ID inside a request, such as the file for a new note. Test yourself that it may not belong to someone else.
- To send a test request as a user who is logged in, use `TestUsers`: `mvc.perform(get("/api/v1/notes").with(asha))`.

| Test type | Tool | Used for |
|---|---|---|
| Backend unit | JUnit, Mockito | business rules |
| Backend integration | Testcontainers | code that uses the database |
| Frontend unit | Vitest, Testing Library | components and helper code |
| Full user flow | Playwright | for example: sign up, then create a note |

## Commit Messages

Use this format: `type(part): short message`

```
feat(notes): add note search
fix(sharing): stop expired links from opening
docs: explain local setup
```

| Type | Use it for |
|---|---|
| `feat` | a new feature |
| `fix` | a bug fix |
| `refactor` | cleaner code, same behavior |
| `style` | format only, such as blank lines |
| `test` | tests only |
| `docs` | documents only |
| `ci` | automatic checks |
| `chore` | other small work |

Keep one commit about one thing.
