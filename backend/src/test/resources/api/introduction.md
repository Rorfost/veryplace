VeryPlace keeps notes, files, tasks, bookmarks and links together in one collection, and shares it with one link. This is the API behind the website [veryplace](https://github.com/Rorfost/veryplace). Everything that the website can do goes through these addresses.

## Before You Start

- Every address starts with `/api/v1`, and every answer is JSON, except files and pictures.
- The API is made for our own website. It has no keys for other programs, and other websites cannot call it from a browser.
- You can run everything on your own computer. The guide is in the file `docs/SETUP.md` of the repo.

## Your First Requests

1. Get a CSRF token: `GET /api/v1/csrf-token`. It arrives in the cookie `XSRF-TOKEN`.
2. Log in: `POST /api/v1/auth/login` with your email and password. Send the token in the header `X-XSRF-TOKEN`.
3. Ask for your account: `GET /api/v1/accounts/me`. The cookie of the login goes with every request.

With curl, one file can keep the cookies:

```bash
curl -c cookies.txt http://localhost:8080/api/v1/csrf-token
curl -b cookies.txt -c cookies.txt http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -H "X-XSRF-TOKEN: the value from cookies.txt" \
  -d '{"email": "raj@example.com", "password": "your password"}'
curl -b cookies.txt http://localhost:8080/api/v1/accounts/me
```

## Login and Safety

- **Login:** a cookie that JavaScript cannot read. It works for 24 hours, or for 30 days with "Keep me logged in".
- **CSRF token:** every request that changes something needs the header `X-XSRF-TOKEN`. So another website cannot change something for our user. Ask for a new token after the login.
- **404 also means "not yours".** So nobody can find out what exists.
- **Admin:** these addresses answer 404 to everybody else.

## Errors

Every error has the same form. Check the `code`, because the text can change.

```json
{
    "title": "Not Found",
    "status": 404,
    "detail": "This note does not exist.",
    "instance": "/api/v1/notes/0190c6e2-5b7a-7c11-9d3e-2f1a4b5c6d7e",
    "code": "NOTE_NOT_FOUND"
}
```

| Status | Meaning |
|---|---|
| 400 | Something in the request is not correct. With `VALIDATION_FAILED`, the list `errors` says which field |
| 401 | Log in first |
| 403 | The CSRF token is missing or old, or you may not do this |
| 404 | It does not exist, or it is not yours |
| 409 | It does not fit to what is saved now, such as a name that is taken |
| 413 | Too large |
| 429 | Too many requests. The header `Retry-After` says how many seconds to wait |
| 500 | Our mistake. Send us the `errorId` |

## Good to Know

- **Long lists** come in pages. The answer has a `nextCursor`. Send it as `?cursor=` to get the next page. It is empty on the last page.
- **`PATCH` changes only the fields that you send.** A field with `null` is empty after it.
- **Dates** are in UTC, such as `2026-12-23T10:30:00Z`. A day is `2026-12-23`.
- **IDs** are UUIDs. The code in a short link is not an ID.
- **New fields** can come at any time, so ignore what you do not know.
