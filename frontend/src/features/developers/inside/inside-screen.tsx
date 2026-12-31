import { PageHeading } from "@/components/page-heading";
import { textLink } from "@/features/account/form-parts";
import { operations } from "../api/contract";
import { SOURCE_CODE } from "../start/hint-page";

/** The way of one click, such as saving a note. */
const steps: [name: string, text: string][] = [
    [
        "The browser",
        "A page of React shows the change at once and sends a request to our own website. It adds a token that only our pages can read.",
    ],
    [
        "The website, Next.js",
        "It makes the pages on the server, and passes every request that starts with /api on to the backend. So the browser talks to only one address.",
    ],
    [
        "The backend, Spring Boot",
        "It checks who you are, if the thing is yours, and if you are not too fast. Then a service runs the rules, and a repository saves.",
    ],
    [
        "The database, PostgreSQL",
        "It holds the data, the logins, the limits and the work that waits. It also does the search.",
    ],
    [
        "After the answer",
        "Slow work, such as an email, waits in the database as an event. When it fails, a job tries it again.",
    ],
];

const modules: [name: string, text: string][] = [
    ["account", "Sign-up, login, profile and settings"],
    ["collections", "Things of all kinds that belong together"],
    ["notes, tasks, bookmarks, files", "One module for each kind of thing"],
    ["tags", "Words for every kind of thing"],
    ["sharing", "Links, texts, secrets, and the rules of each link"],
    ["access", "Which person can view or change what"],
    ["votes", "Questions in a collection, and their results"],
    ["profiles", "The public page of a user"],
    ["search, dashboard, trash", "One view over the things of all modules"],
    ["export", "All data of a user in one file"],
    ["notification, email", "Reminders, and one way to send emails"],
    ["storage", "Keeps the content of files"],
    ["visits, controls", "Counts visits, and turns parts of the app off"],
    ["admin, health", "The admin area, and how the server is doing"],
];

/** Solutions that are nice to read, and where they are. */
const solutions: { title: string; text: string; path: string }[] = [
    {
        title: "Only our own scripts can run",
        text: "Each visit gets a new random code, and only our scripts have it. A script that somebody hides in a note does not run.",
        path: "frontend/src/proxy.ts",
    },
    {
        title: "Limits that all servers share",
        text: "Who tries too often must wait. The numbers are in the database as a hash, without the address of the person.",
        path: "backend/src/main/java/com/veryplace/common/internal",
    },
    {
        title: "Modules with real borders",
        text: "A test fails when one module looks into the inside of another one. So one app stays as tidy as many small services.",
        path: "backend/src/test/java/com/veryplace/ModuleBorderTests.java",
    },
    {
        title: "A guide that is never old",
        text: "A test makes the API contract from the code and compares it. The types of the website and this guide come from it.",
        path: "backend/src/test/java/com/veryplace/ApiContractTests.java",
    },
    {
        title: "Nobody opens the things of somebody else",
        text: "One test walks through every address with the login of another user, and expects 404 each time.",
        path: "backend/src/test/java/com/veryplace/ownership",
    },
    {
        title: "Colors with a test",
        text: "A test measures the contrast of every pair of colors, in both themes.",
        path: "frontend/src/styles/tokens.test.ts",
    },
];

const safety: string[] = [
    "Passwords are saved only as a hash, and we refuse passwords that were in a known leak.",
    "The login is a cookie that JavaScript cannot read.",
    "Every request asks first if the thing is yours. If not, the answer is the same as for something that does not exist.",
    "A secret opens one time, and then its text is gone.",
    "The logs have only IDs, never an email, a name or your words.",
    "The visit counter saves three words and a number. It does not know who came.",
];

/** How VeryPlace works, for people who want to learn from it. */
export function InsideScreen() {
    return (
        <>
            <PageHeading>Inside VeryPlace</PageHeading>
            <p className="mt-3 max-w-prose text-lg text-pretty text-muted-foreground">
                One website, one backend and one database. Small enough to
                understand in an evening, with {operations.length} addresses in
                the API.
            </p>

            <Part title="The way of one click">
                <ol className="max-w-3xl">
                    {steps.map(([name, text], index) => (
                        <li key={name} className="flex gap-4 pb-6 last:pb-0">
                            <span
                                aria-hidden="true"
                                className="grid size-8 shrink-0 place-items-center rounded-lg bg-soft font-semibold text-soft-foreground tabular-nums"
                            >
                                {index + 1}
                            </span>
                            <span>
                                <span className="block pt-0.5 font-semibold">
                                    {name}
                                </span>
                                <span className="block max-w-prose text-pretty text-muted-foreground">
                                    {text}
                                </span>
                            </span>
                        </li>
                    ))}
                </ol>
            </Part>

            <Part title="The modules of the backend">
                <dl className="grid gap-x-10 border-t @3xl:grid-cols-2">
                    {modules.map(([name, text]) => (
                        <div key={name} className="border-b py-3">
                            <dt
                                translate="no"
                                className="font-mono text-sm font-semibold"
                            >
                                {name}
                            </dt>
                            <dd className="text-muted-foreground">{text}</dd>
                        </div>
                    ))}
                </dl>
            </Part>

            <Part title="Solutions that are nice to read">
                <ul className="grid gap-x-10 gap-y-6 @3xl:grid-cols-2">
                    {solutions.map(({ title, text, path }) => (
                        <li key={path}>
                            <p className="font-semibold">{title}</p>
                            <p className="text-pretty text-muted-foreground">
                                {text}
                            </p>
                            <a
                                href={`${SOURCE_CODE}/tree/main/${path}`}
                                target="_blank"
                                rel="noreferrer"
                                className={`${textLink} inline-flex min-h-9 items-center`}
                            >
                                Read the code
                                <span className="sr-only">: {title}</span>
                            </a>
                        </li>
                    ))}
                </ul>
            </Part>

            <Part title="How we keep data safe">
                <ul className="max-w-prose list-disc pl-5">
                    {safety.map((text) => (
                        <li key={text} className="py-1 text-pretty">
                            {text}
                        </li>
                    ))}
                </ul>
            </Part>
        </>
    );
}

function Part({
    title,
    children,
}: {
    title: string;
    children: React.ReactNode;
}) {
    return (
        <section aria-label={title} className="mt-10 border-t pt-8">
            <h2 className="mb-5 font-display text-xl font-bold tracking-tight">
                {title}
            </h2>
            {children}
        </section>
    );
}
