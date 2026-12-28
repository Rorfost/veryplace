# Running the Real Site

This guide is for the person who runs VeryPlace for real users. To run it on your own computer, read [SETUP.md](SETUP.md). Why we chose these services is in No. 91 of [DECISIONS.md](DECISIONS.md).

## Backups

Every night, a job at GitHub copies the database, locks the copy, and deletes it after 30 days. The job is in a **second, private repo**, because everybody can read this one.

**What is in a copy:** everything in the database except logins, rate limits, and the content of secrets. Somebody who opened a secret can be sure that it never comes back.

**What is not in a copy:** the files of the users. They are only at ImageKit, and there is no second copy of them.

### Set It Up

1. Make a pair of keys. The first one locks a copy, and the second one opens it:

    ```bash
    docker run --rm alpine:3.23 sh -c 'apk add --quiet age && age-keygen'
    ```

2. Save the whole answer in your password manager **and** on paper or on a USB stick at home. Without the key that starts with `AGE-SECRET-KEY`, nobody can open a copy, also not we.
3. Create a private repo, such as `veryplace-backup`. Copy [backup/nightly-backup.yml](../backup/nightly-backup.yml) into it as `.github/workflows/nightly-backup.yml`.
4. In that repo, under "Settings" → "Secrets and variables" → "Actions", add:

    | Secret | Value |
    |---|---|
    | `DATABASE_ADDRESS` | `postgresql://user:password@host:port/database`. Remove `?sslmode=require` at the end, because the job checks more than that |
    | `DATABASE_CERTIFICATE` | everything in the file `ca.pem` |
    | `BACKUP_PUBLIC_KEY` | the key that starts with `age1` |

5. Under "Actions", start "Nightly backup" one time by hand. The run must be green and have a file.

GitHub writes you an email when a night fails. Free private repos have 500 MB for all copies together. When a copy has more than 15 MB, choose another place for them.

### Bring the Data Back

The script only writes into an **empty** database, so it can never destroy data. Try it on your computer first:

```bash
docker run -d --rm --name restored -p 5499:5432 -e POSTGRES_PASSWORD=test postgres:18-alpine
bash backup/restore.sh veryplace.dump.age key.txt "postgresql://postgres:test@localhost:5499/postgres"
docker stop restored
```

`veryplace.dump.age` is in the ZIP file of the run at GitHub, and `key.txt` has the key that starts with `AGE-SECRET-KEY`. On Windows, use Git Bash. Delete both files after the test.

For the real site:

1. Stop the backend: Render → "Settings" → "Suspend". Now nothing changes any more.
2. If the old database still answers, make one more copy. Start the job at GitHub by hand.
3. Create a new, empty database, and run the script with its address.
4. Change the `POSTGRES_` settings and the certificate at Render, and the two secrets in the backup repo. Start the backend again.
5. Look at "System" in the admin area. In the first minutes, the jobs delete everything that is too old by now. This keeps our promise to users who deleted something.

What users notice:

- Everything since the copy is lost, at most one day. Tell them.
- Everybody must log in again.
- Something that was deleted after the copy is back. The user must delete it again.
- Links to secrets do not work any more.
- A file that was uploaded after the copy is not in the list. A file that was deleted after the copy is in the list, but it cannot be opened.
