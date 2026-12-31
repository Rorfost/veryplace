// Copies the real database into "local/db-backup" on this computer. Git ignores this folder.
// See "Make a Copy by Hand" in docs/OPERATIONS.md.
//
// usage: make backup
//
// Needs Docker, and BACKUP_DATABASE_ADDRESS in backend/.env.
import { spawnSync } from "node:child_process";
import {
    closeSync,
    existsSync,
    mkdirSync,
    openSync,
    readdirSync,
    readFileSync,
    renameSync,
    rmSync,
    statSync,
} from "node:fs";
import { join } from "node:path";
import { fileURLToPath } from "node:url";
import { parseEnv } from "node:util";

const ROOT = fileURLToPath(new URL("..", import.meta.url));
const SETTINGS = join(ROOT, "backend", ".env");
const FOLDER = join(ROOT, "local", "db-backup");

const POSTGRES = "postgres:18-alpine";

/** Our privacy policy says that a copy ends after 30 days. */
const DAYS_TO_KEEP = 30;

/** The same as in the nightly copy: old logins help nobody, and an opened secret must never come back. */
const LEFT_OUT = [
    "spring_session",
    "spring_session_attributes",
    "rate_limits",
    "shared_secrets",
];

function stop(problem) {
    console.error(`\n${problem}`);
    process.exit(1);
}

function readAddress() {
    const settings = existsSync(SETTINGS)
        ? parseEnv(readFileSync(SETTINGS, "utf8"))
        : {};
    const address =
        process.env.BACKUP_DATABASE_ADDRESS || settings.BACKUP_DATABASE_ADDRESS;

    if (!address) {
        stop(
            'BACKUP_DATABASE_ADDRESS in backend/.env is empty. Copy the "Service URI" of the database from Aiven into it.',
        );
    }

    if (!/^postgres(ql)?:\/\//.test(address)) {
        stop("BACKUP_DATABASE_ADDRESS must start with postgres://");
    }

    return address;
}

/** The address goes in as a variable, so the password is in no command that others can see. */
function runPostgres(command, { address, input = "ignore", output }) {
    const { status, error } = spawnSync(
        "docker",
        [
            "run",
            "--rm",
            "--interactive",
            "--env=PGSSLMODE=require",
            "--env=PGCONNECT_TIMEOUT=20",
            "--env=DATABASE_ADDRESS",
            POSTGRES,
            "sh",
            "-c",
            command,
        ],
        {
            env: { ...process.env, DATABASE_ADDRESS: address },
            stdio: [input, output, "inherit"],
        },
    );

    if (error) {
        stop("Docker did not start. Install it, or add it to your PATH.");
    }

    return status === 0;
}

function copyDatabase(address, file) {
    const output = openSync(file, "wx");
    const leftOut = LEFT_OUT.map((table) => `--exclude-table-data=${table}`);

    try {
        return runPostgres(
            `pg_dump "$DATABASE_ADDRESS" --format=custom --compress=9 --no-owner --no-privileges ${leftOut.join(" ")}`,
            { address, output },
        );
    } finally {
        closeSync(output);
    }
}

/** Reads the whole copy, and counts the accounts in it. Without the table, it is the wrong database. */
const CHECK = String.raw`
    cat > /tmp/copy
    pg_restore --file=/dev/null /tmp/copy || exit 1

    if ! pg_restore --list /tmp/copy | grep -q "TABLE DATA public accounts "; then
        echo "This database has no accounts table. Is the address right?" >&2
        exit 1
    fi

    pg_restore --data-only --table=accounts --file=- /tmp/copy \
        | awk '/^COPY /{isRow=1; next} /^\\\./{isRow=0} isRow{rows++} END{print "The copy can be read. Accounts in it: " rows + 0}'
`;

/** A broken copy is worse than none, because somebody trusts it. */
function isGood(file) {
    const input = openSync(file, "r");

    try {
        return runPostgres(CHECK, { input, output: "inherit" });
    } finally {
        closeSync(input);
    }
}

function showOldCopies() {
    const oldest = Date.now() - DAYS_TO_KEEP * 24 * 60 * 60 * 1000;
    const old = readdirSync(FOLDER).filter(
        (name) =>
            name.endsWith(".dump") &&
            statSync(join(FOLDER, name)).mtimeMs < oldest,
    );

    if (old.length > 0) {
        console.log(
            `\nOlder than ${DAYS_TO_KEEP} days. Delete them, because our privacy policy promises it:\n  ${old.join("\n  ")}`,
        );
    }
}

const address = readAddress();
const time = new Date()
    .toLocaleString("sv-SE")
    .replace(" ", "-")
    .replaceAll(":", "");
const file = join(FOLDER, `veryplace-${time}.dump`);
const unfinished = `${file}.part`;

mkdirSync(FOLDER, { recursive: true });
console.log("Copying the database. This can take some minutes.");

if (!copyDatabase(address, unfinished) || !isGood(unfinished)) {
    rmSync(unfinished, { force: true });
    stop("No copy was made. The reason is above.");
}

renameSync(unfinished, file);
console.log(`Saved ${Math.ceil(statSync(file).size / 1024)} KB in ${file}`);
showOldCopies();
