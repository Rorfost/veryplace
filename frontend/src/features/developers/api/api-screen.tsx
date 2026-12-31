import { Suspense } from "react";
import Link from "next/link";
import { PageHeading } from "@/components/page-heading";
import { textLink } from "@/features/account/form-parts";
import { countOf } from "@/lib/count-of";
import { CodeBox } from "./code-box";
import { operations, operationsOf, parts } from "./contract";
import { OperationSearch } from "./operation-search";

const CONTRACT =
    "https://github.com/Rorfost/veryplace/blob/main/backend/openapi.json";

const firstRequests = `curl -c cookies.txt http://localhost:8080/api/v1/csrf-token
TOKEN=$(awk '/XSRF-TOKEN/ {print $7}' cookies.txt)
curl -b cookies.txt -c cookies.txt http://localhost:8080/api/v1/auth/login \\
  -H "Content-Type: application/json" -H "X-XSRF-TOKEN: $TOKEN" \\
  -d '{"email": "you@example.com", "password": "your password"}'
curl -b cookies.txt http://localhost:8080/api/v1/accounts/me`;

/** All addresses of the API: a search, the chapters, and what counts everywhere. */
export function ApiScreen() {
    const shortOperations = operations.map(
        ({ id, chapter, method, path, summary }) => ({
            id,
            chapter,
            method,
            path,
            summary,
        }),
    );

    return (
        <>
            <PageHeading>API</PageHeading>
            <p className="mt-3 mb-6 max-w-prose text-lg text-pretty text-muted-foreground">
                Everything that the website can do goes through these addresses.
                This guide comes from the code, so it is never old.
            </p>

            <Suspense>
                <OperationSearch operations={shortOperations}>
                    <Chapters />
                    <Basics />
                </OperationSearch>
            </Suspense>
        </>
    );
}

function Chapters() {
    return (
        <div className="mt-8 flex flex-col gap-10">
            {parts.map(({ name, chapters }) => (
                <section key={name} aria-label={name}>
                    <h2 className="mb-2 font-display text-xl font-bold tracking-tight">
                        {name}
                    </h2>
                    <ul className="grid gap-x-10 border-t @3xl:grid-cols-2">
                        {chapters.map((chapter) => (
                            <li key={chapter.slug} className="border-b">
                                <Link
                                    href={`/developers/api/${chapter.slug}`}
                                    className="block h-full rounded-sm py-3.5 hover:bg-muted focus-visible:outline-2 focus-visible:outline-ring"
                                >
                                    <span className="flex justify-between gap-4">
                                        <span className="font-semibold">
                                            {chapter.name}
                                        </span>
                                        <span className="text-muted-foreground tabular-nums">
                                            {countOf(
                                                operationsOf(chapter.slug)
                                                    .length,
                                                "address",
                                                "addresses",
                                            )}
                                        </span>
                                    </span>
                                    <span className="mt-0.5 block text-pretty text-muted-foreground">
                                        {chapter.description}
                                    </span>
                                </Link>
                            </li>
                        ))}
                    </ul>
                </section>
            ))}
        </div>
    );
}

const rules: [name: string, text: string][] = [
    [
        "Login",
        "A cookie that JavaScript cannot read. It works for 24 hours, or for 30 days with “Keep me logged in”.",
    ],
    [
        "CSRF token",
        "Every request that changes something needs the header X-XSRF-TOKEN. So another website cannot change something for our user. Ask for a new one after the login.",
    ],
    ["404", "It also means “not yours”. So nobody can find out what exists."],
    [
        "Errors",
        "Every error has a code, such as NOTE_NOT_FOUND. Check the code, because the text can change.",
    ],
    [
        "Long lists",
        "They come in pages. Send the nextCursor of an answer as ?cursor= to get the next page. It is empty on the last one.",
    ],
    [
        "Too many requests",
        "The status is 429, and the header Retry-After says how many seconds to wait.",
    ],
    [
        "Other programs",
        "The API is made for our own website and has no keys. The backend of the real site answers only to it. Run VeryPlace on your own computer to try the commands.",
    ],
];

function Basics() {
    return (
        <section aria-labelledby="basics" className="mt-12 border-t pt-8">
            <h2
                id="basics"
                className="font-display text-xl font-bold tracking-tight"
            >
                Good to know before you start
            </h2>

            <dl className="mt-3 max-w-3xl">
                {rules.map(([name, text]) => (
                    <div
                        key={name}
                        className="gap-6 py-3 not-last:border-b sm:grid sm:grid-cols-[11rem_minmax(0,1fr)]"
                    >
                        <dt className="font-semibold">{name}</dt>
                        <dd className="text-pretty text-muted-foreground">
                            {text}
                        </dd>
                    </div>
                ))}
            </dl>

            <h3 className="mt-6 mb-3 font-semibold">Your first requests</h3>
            <CodeBox
                code={firstRequests}
                label="Copy the commands"
                className="max-w-3xl"
            />
            <p className="mt-4">
                The same as a file for other tools:{" "}
                <a
                    href={CONTRACT}
                    target="_blank"
                    rel="noreferrer"
                    className={textLink}
                >
                    openapi.json
                </a>
            </p>
        </section>
    );
}
