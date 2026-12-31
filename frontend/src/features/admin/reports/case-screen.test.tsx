import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import { fakeBackend } from "@/test/fake-backend";
import { someUser } from "@/test/some-user";
import { CaseScreen } from "./case-screen";
import type { CaseDetails } from "./queries";

const now = new Date().toISOString();

const someCase: CaseDetails = {
    reportCase: {
        id: "case-1",
        status: "NEW",
        kind: "LINK",
        link: "/s/raj/my-trip",
        reasons: [{ reason: "PHISHING", reports: 2 }],
        lastReportAt: now,
    },
    owner: someUser,
    item: {
        path: "/s/k7m2xq9r",
        status: "ACTIVE",
        blockReason: null,
        hasPassword: false,
        website: "https://nice.example/now",
    },
    reportedWebsites: ["https://nice.example/now", "https://bad.example/login"],
    decisions: [],
    possibleDecisions: ["TURNED_OFF", "NOTHING_WRONG"],
};

const turnedOff: CaseDetails = {
    ...someCase,
    reportCase: { ...someCase.reportCase, status: "RESOLVED" },
    item: { ...someCase.item!, status: "BLOCKED", blockReason: "PHISHING" },
    decisions: [{ decision: "TURNED_OFF", reason: "PHISHING", decidedAt: now }],
    possibleDecisions: ["TURNED_ON"],
};

/** Somebody with access reported a note that has no public link. */
const aboutNote: CaseDetails = {
    ...someCase,
    reportCase: { ...someCase.reportCase, kind: "NOTE", link: null },
    item: {
        ...someCase.item!,
        path: null,
        status: "TURNED_OFF",
        website: null,
    },
    reportedWebsites: [],
};

const someReport = {
    id: "report-1",
    reason: "PHISHING",
    details: "It asks for my password.",
    link: "/s/raj/my-trip",
    email: null as string | null,
    sentAt: now,
};

const answer = (body: unknown, status = 200) => ({ status, body });

const reports = (...items: unknown[]) => answer({ items, nextCursor: null });

const changed = answer(
    { code: "REPORT_CASE_CHANGED", detail: "Something changed." },
    409,
);

async function openCase() {
    render(
        <>
            <CaseScreen caseId="case-1" />
            <Toaster />
        </>,
        { wrapper: QueryProvider },
    );
    await screen.findByRole("heading", { level: 1 });

    return userEvent.setup();
}

/** The value next to a name, such as "raj" for "Shared by". */
const fact = (name: string) =>
    screen.getByText(name, { selector: "dt" }).nextElementSibling;

const button = (name: string) => screen.getByRole("button", { name });

test("works without a link, and says that the content stays private", async () => {
    fakeBackend(answer(aboutNote), reports({ ...someReport, link: null }));
    await openCase();

    expect(
        screen.getByRole("heading", { name: "A note without a public link" }),
    ).toBeVisible();
    expect(screen.getByText("You cannot see the content")).toBeVisible();
    expect(fact("Now")).toHaveTextContent(
        "Only the people whom its owner chose can open it",
    );
    expect(screen.queryByRole("link", { name: /^Open/ })).toBeNull();
    expect(screen.queryByRole("button", { name: "Copy link" })).toBeNull();
});

test("shows no link that we made only to stop a note", async () => {
    fakeBackend(
        answer({
            ...aboutNote,
            item: { ...turnedOff.item!, website: null },
            possibleDecisions: ["TURNED_ON"],
        }),
        reports(),
    );
    await openCase();

    expect(fact("Now")).toHaveTextContent("Turned off by you");
    expect(screen.queryByRole("button", { name: "Copy link" })).toBeNull();
    expect(button("Turn on again")).toBeVisible();
});

test("shows what the admin needs for a decision", async () => {
    const requests = fakeBackend(
        answer(someCase),
        reports(
            { ...someReport, email: "a&b?cc=x@example.com" },
            { ...someReport, id: "report-2", link: "/s/raj/old-name" },
        ),
    );
    await openCase();

    expect(
        screen.getByRole("heading", { name: "/s/raj/my-trip" }),
    ).toBeVisible();
    expect(fact("Status")).toHaveTextContent("New");
    expect(fact("Reasons")).toHaveTextContent("Phishing (2)");
    expect(fact("Kind")).toHaveTextContent("Short link");
    expect(fact("Shared by")).toHaveTextContent("asha");
    expect(fact("Now")).toHaveTextContent("People can open it");
    expect(fact("Website now")).toHaveTextContent("https://nice.example/now");
    // Only the one that is not the website of today.
    expect(fact("Website in the reports")).toHaveTextContent(
        /^https:\/\/bad\.example\/login$/,
    );

    const written = await screen.findAllByText("It asks for my password.");
    expect(written).toHaveLength(2);
    expect(screen.getByText("The link was /s/raj/old-name")).toBeVisible();

    // The address of a stranger cannot add another person to the email.
    expect(
        screen.getByRole("link", { name: "a&b?cc=x@example.com" }),
    ).toHaveAttribute(
        "href",
        "mailto:a%26b%3Fcc%3Dx@example.com?subject=Your%20report%20to%20VeryPlace",
    );

    expect(requests.map(({ path }) => path)).toEqual([
        "/admin/report-cases/case-1",
        "/admin/report-cases/case-1/reports",
    ]);
});

test("nothing on the page opens a reported website", async () => {
    fakeBackend(answer(someCase), reports(someReport));
    await openCase();
    await screen.findByText("It asks for my password.");

    const addresses = screen
        .getAllByRole("link")
        .map((link) => link.getAttribute("href"));
    expect(addresses).toEqual(["/admin/reports", "/admin/users/user-1"]);
    expect(button("Copy link")).toBeVisible();
});

test.each([
    ["TEXT", "Open the text"],
    ["FILE", "Open the file"],
] as const)("the admin sees a %s like every visitor", async (kind, name) => {
    fakeBackend(
        answer({
            ...someCase,
            reportCase: { ...someCase.reportCase, kind },
            item: { ...someCase.item, website: null },
            reportedWebsites: [],
        }),
        reports(),
    );
    await openCase();

    const link = screen.getByRole("link", { name: new RegExp(name) });
    expect(link).toHaveAttribute("href", "/s/k7m2xq9r");
    expect(link).toHaveAttribute("target", "_blank");
    expect(screen.queryByText("Website now")).toBeNull();
});

test.each([
    ["a secret", "SECRET", { hasPassword: false }],
    ["a text with a password", "TEXT", { hasPassword: true }],
    ["a text that nobody can open", "TEXT", { status: "EXPIRED" }],
])("there is no button to open %s", async (_, kind, changes) => {
    fakeBackend(
        answer({
            ...someCase,
            reportCase: { ...someCase.reportCase, kind },
            item: { ...someCase.item, website: null, ...changes },
        }),
        reports(),
    );
    await openCase();

    expect(screen.queryByRole("link", { name: /^Open/ })).toBeNull();
});

test("turns a link off, but only with a reason", async () => {
    const requests = fakeBackend(
        answer(someCase),
        reports(someReport),
        answer(turnedOff, 201),
    );
    const user = await openCase();

    await user.click(button("Turn off"));
    const dialog = within(await screen.findByRole("dialog"));
    // "Something else" would tell the owner nothing.
    expect(dialog.getAllByRole("radio")).toHaveLength(3);

    await user.click(dialog.getByRole("button", { name: "Turn off" }));
    expect(await dialog.findByText("Choose a reason.")).toBeVisible();
    expect(requests).toHaveLength(2);

    await user.click(dialog.getByRole("radio", { name: "Phishing" }));
    await user.click(dialog.getByRole("button", { name: "Turn off" }));

    expect(await screen.findByText("Turned off: Phishing")).toBeVisible();
    expect(screen.getByText("The link is turned off")).toBeVisible();
    expect(
        screen.queryByRole("dialog", { name: "Turn off this link?" }),
    ).toBeNull();
    expect(fact("Status")).toHaveTextContent("Resolved");
    expect(fact("Now")).toHaveTextContent("Turned off by you");
    expect(screen.queryByRole("button", { name: "Turn off" })).toBeNull();
    await waitFor(() =>
        expect(screen.getByRole("heading", { name: "Decision" })).toHaveFocus(),
    );
    expect(requests[2]).toEqual({
        path: "/admin/report-cases/case-1/decisions",
        body: { decision: "TURNED_OFF", reason: "PHISHING" },
    });
});

test.each([
    ["NOTHING_WRONG", "Nothing is wrong"],
    ["TURNED_ON", "Turn on again"],
    ["ITEM_GONE", "Mark as resolved"],
] as const)("asks before the decision %s", async (decision, name) => {
    const requests = fakeBackend(
        answer({ ...someCase, possibleDecisions: [decision] }),
        reports(),
        answer(turnedOff, 201),
    );
    const user = await openCase();

    await user.click(button(name));
    const dialog = within(await screen.findByRole("alertdialog"));
    expect(requests).toHaveLength(2);
    await user.click(dialog.getByRole("button", { name }));

    await waitFor(() => expect(fact("Status")).toHaveTextContent("Resolved"));
    expect(requests[2].body).toEqual({ decision });
});

test("when something changed in the meantime, the page shows it", async () => {
    fakeBackend(
        answer(someCase),
        reports(),
        changed,
        answer(turnedOff),
        reports(),
    );
    const user = await openCase();

    await user.click(button("Nothing is wrong"));
    const dialog = within(await screen.findByRole("alertdialog"));
    await user.click(dialog.getByRole("button", { name: "Nothing is wrong" }));

    // The button is gone together with the dialog, so the message is somewhere else too.
    expect(await screen.findByText("Turned off: Phishing")).toBeVisible();
    expect(screen.getAllByText("Something changed.")[0]).toBeInTheDocument();
});

test("says that the admin works on it, and takes it back", async () => {
    const inProgress = {
        ...someCase,
        reportCase: { ...someCase.reportCase, status: "IN_PROGRESS" },
    };
    const requests = fakeBackend(
        answer(someCase),
        reports(),
        answer(inProgress),
        answer(someCase),
    );
    const user = await openCase();

    await user.click(button("Mark as in progress"));
    await user.click(
        await screen.findByRole("button", { name: "Mark as new" }),
    );
    await screen.findByRole("button", { name: "Mark as in progress" });

    expect(requests.slice(2).map(({ body }) => body)).toEqual([
        { inProgress: true },
        { inProgress: false },
    ]);
});

test.each<[string, Partial<CaseDetails>, string, string]>([
    ["somebody without an account", { owner: null }, "Shared by", "without an"],
    [
        "a deleted account",
        {
            owner: { ...someUser, status: "DELETED" },
            item: { ...someCase.item!, status: "TURNED_OFF" },
        },
        "Now",
        "the account of its owner is deleted",
    ],
    [
        "a blocked account",
        {
            owner: { ...someUser, status: "BLOCKED" },
            item: { ...someCase.item!, status: "TURNED_OFF" },
        },
        "Now",
        "you blocked its owner",
    ],
    [
        "a link that its owner turned off",
        { item: { ...someCase.item!, status: "TURNED_OFF" } },
        "Now",
        "Turned off by its owner",
    ],
    [
        "an owner without a username",
        { owner: { ...someUser, username: null } },
        "Shared by",
        "Asha Rao",
    ],
    ["a deleted link", { item: null }, "Now", "Deleted by its owner"],
    [
        "the automatic check",
        {
            item: {
                ...someCase.item!,
                status: "BLOCKED",
                blockReason: "DANGEROUS_WEBSITE",
            },
        },
        "Now",
        "Google warns",
    ],
])("explains %s", async (_, changes, name, text) => {
    fakeBackend(answer({ ...someCase, ...changes }), reports());
    await openCase();

    expect(fact(name)).toHaveTextContent(text);
});

test("an address that does not exist leads back to the list", async () => {
    fakeBackend(
        answer({ code: "REPORT_CASE_NOT_FOUND", detail: "Gone." }, 404),
    );
    await openCase();

    expect(
        screen.getByRole("heading", { name: "This report is not here" }),
    ).toBeVisible();
    expect(
        screen.getByRole("link", { name: "Back to the list" }),
    ).toHaveAttribute("href", "/admin/reports");
});
