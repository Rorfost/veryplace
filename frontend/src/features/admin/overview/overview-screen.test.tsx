import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { OverviewScreen } from "./overview-screen";
import type { Overview } from "./queries";

vi.mock("next/navigation", () => ({ usePathname: () => "/admin" }));

const GB = 1024 ** 3;

const kind = (name: Overview["sharing"]["kinds"][number]["kind"]) => ({
    kind: name,
    items: 0,
    newItems: 0,
    blockedItems: 0,
    opens: 0,
});

const overview: Overview = {
    accounts: {
        users: 1280,
        newUsers: 12,
        loggedIn: 300,
        waiting: 4,
        blocked: 6,
        deleted: 2,
        activeToday: 41,
        activeInSevenDays: 190,
        activeInThirtyDays: 520,
    },
    visits: { today: 75, lastSevenDays: 600, lastThirtyDays: 2100, all: 9800 },
    sharing: {
        kinds: [
            {
                kind: "LINK",
                items: 40,
                newItems: 7,
                blockedItems: 1,
                opens: 2500,
            },
            kind("TEXT"),
            kind("SECRET"),
            { ...kind("FILE"), items: 5 },
            kind("NOTE"),
            kind("COLLECTION"),
        ],
        itemsOfGuests: 9,
        newOpens: 61,
    },
    files: {
        files: 15,
        filesInTheTrash: 3,
        bytesInTheTrash: 2 * 1024 * 1024,
        storage: { usedBytes: GB, maxBytes: 4 * GB },
        traffic: { usedBytes: 0, maxBytes: 20 * GB },
        database: { usedBytes: 0.9 * GB, maxBytes: GB },
    },
    collections: 88,
    notes: 340,
    tasks: 512,
    bookmarks: 730,
    feedback: {
        newCases: 3,
        casesInProgress: 1,
        newMessages: 8,
        messagesInProgress: 0,
    },
    jobsWithProblems: 0,
    logsAddress: null,
};

async function openOverview(changes?: Partial<Overview>) {
    fakeBackend({ status: 200, body: { ...overview, ...changes } });
    render(<OverviewScreen />, { wrapper: QueryProvider });

    await screen.findByRole("heading", { name: "Users" });
}

/** The number above a name, such as "1,280" for "Users". */
const numberOf = (name: string) =>
    screen.getByText(name, { selector: "dt" }).nextElementSibling;

test("it shows how much work waits for the admin, and leads to it", async () => {
    await openOverview();

    expect(numberOf("Reported links")).toHaveTextContent("41 in progress");
    expect(numberOf("Messages from users")).toHaveTextContent(/^8$/);
    expect(
        screen.getByRole("link", { name: "Show the reports" }),
    ).toHaveAttribute("href", "/admin/reports");
    expect(
        screen.getByRole("link", { name: "Show the feedback" }),
    ).toHaveAttribute("href", "/admin/reports/feedback");
});

test("it shows the numbers of all users together", async () => {
    await openOverview();

    expect(numberOf("Users")).toHaveTextContent("1,280");
    expect(numberOf("New users")).toHaveTextContent("12");
    expect(numberOf("Logged in now")).toHaveTextContent("300");
    expect(numberOf("Email not confirmed")).toHaveTextContent("4");
    expect(numberOf("Blocked accounts")).toHaveTextContent("6");
    expect(numberOf("Deleted accounts")).toHaveTextContent("2");
    expect(numberOf("Files in the trash")).toHaveTextContent("32 MB");
    expect(numberOf("Notes")).toHaveTextContent("340");
    expect(numberOf("Tasks")).toHaveTextContent("512");
    expect(numberOf("Bookmarks")).toHaveTextContent("730");
});

test("it shows what people share, in total and by kind", async () => {
    await openOverview();

    expect(numberOf("Shared things")).toHaveTextContent("45");
    expect(numberOf("New opens")).toHaveTextContent("61");
    expect(numberOf("From people without an account")).toHaveTextContent("9");

    const links = screen.getByRole("row", { name: /^Links/ });
    expect(
        within(links)
            .getAllByRole("cell")
            .map((cell) => cell.textContent),
    ).toEqual(["40", "7", "1", "2,500"]);
});

test("it shows how much space and traffic is left", async () => {
    await openOverview();

    const meter = (name: string) => screen.getByRole("meter", { name });

    expect(meter("Files and photos")).toHaveAttribute(
        "aria-valuetext",
        "1 GB of 4 GB, 25%",
    );
    expect(meter("Uploads and downloads in 30 days")).toHaveAttribute(
        "aria-valuetext",
        "0 KB of 20 GB, 0%",
    );
    expect(meter("Database")).toHaveTextContent("Almost full");
});

test("it warns only when a background job has a problem", async () => {
    await openOverview();
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
});

test.each([
    [1, "1 background job has a problem"],
    [2, "2 background jobs have a problem"],
])("with %i broken jobs, it leads to them", async (jobs, text) => {
    await openOverview({ jobsWithProblems: jobs });

    const warning = within(screen.getByRole("alert"));
    expect(warning.getByText(text)).toBeVisible();
    expect(
        warning.getByRole("link", { name: "Show the background jobs" }),
    ).toHaveAttribute("href", "/admin/system");
});

test("it links to the logs only when there is an address", async () => {
    await openOverview();
    expect(screen.queryByText("Open the logs")).not.toBeInTheDocument();
});

test("the logs open in a new tab", async () => {
    await openOverview({ logsAddress: "https://logs.example.com" });

    const link = screen.getByRole("link", { name: "Open the logs" });
    expect(link).toHaveAttribute("href", "https://logs.example.com");
    expect(link).toHaveAttribute("target", "_blank");
});

test("after a problem, the admin can try again", async () => {
    const detail = "Something went wrong on our side.";
    fakeBackend(
        ...Array(3).fill({
            status: 400,
            body: { code: "BAD_REQUEST", detail },
        }),
    );
    const user = userEvent.setup();
    render(<OverviewScreen />, { wrapper: QueryProvider });
    expect(await screen.findByText(detail)).toBeVisible();

    fakeBackend({ status: 200, body: overview });
    await user.click(screen.getByRole("button", { name: "Try again" }));

    expect(await screen.findByRole("heading", { name: "Users" })).toBeVisible();
});
