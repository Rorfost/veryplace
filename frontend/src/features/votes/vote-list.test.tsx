import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { useWantedTap } from "@/features/wanted-tap/use-wanted-tap";
import { nobodyWorks } from "@/test/no-access";
import type { Vote } from "./queries";
import { VoteList } from "./vote-list";

const place = { visitKey: "key" };

const dinner: Vote = {
    id: "v1",
    about: "ANSWERS",
    sectionId: null,
    question: "Where do we eat?",
    way: "CHOOSE",
    maxChoices: 1,
    endsAt: null,
    isEnded: false,
    showsNames: true,
    showsResult: "ALWAYS",
    visitorsSeeResult: true,
    onlyPeople: false,
    peopleAddAnswers: false,
    startedByMe: false,
    canManage: false,
    cannotVote: null,
    voters: 2,
    answers: ["Pizza", "Curry"].map((text) => ({
        id: text,
        text,
        day: null,
        mine: null,
        result: { yes: 1, maybe: 0, no: 0, people: [] },
    })),
    hidden: null,
    chosenId: null,
    missing: null,
    canRemind: false,
};

let vote: Vote;
let sent: { path: string; body: unknown }[];

beforeEach(() => {
    vote = dinner;
    sent = [];
    document.cookie = "XSRF-TOKEN=token; path=/";
    window.history.replaceState(null, "", "/s/k7m2xq9r");

    vi.stubGlobal(
        "fetch",
        vi.fn(async (address: string, options: RequestInit) => {
            const path = address.replace("/api/v1", "");

            if (options.body) {
                sent.push({ path, body: JSON.parse(String(options.body)) });
            }

            if (path === "/shared-collection/my-vote") {
                vote = {
                    ...vote,
                    voters: 3,
                    answers: vote.answers.map((answer) =>
                        answer.id === "Curry"
                            ? {
                                  ...answer,
                                  mine: "YES",
                                  result: { ...answer.result!, yes: 2 },
                              }
                            : answer,
                    ),
                };

                return Response.json(vote);
            }

            return path.endsWith("/work")
                ? Response.json(nobodyWorks)
                : Response.json({ votes: [vote] });
        }),
    );
});

afterEach(() => {
    localStorage.clear();
    window.history.replaceState(null, "", "/");
});

function Page({ isLoggedIn }: { isLoggedIn: boolean }) {
    useWantedTap(place.visitKey, isLoggedIn);

    return <VoteList place={place} />;
}

const open = (isLoggedIn: boolean) =>
    render(
        <QueryProvider>
            <Page isLoggedIn={isLoggedIn} />
        </QueryProvider>,
    );

const curry = (votes: string) =>
    screen.findByRole("button", { name: `Curry, ${votes}` });

const theVote = {
    path: "/shared-collection/my-vote",
    body: {
        voteId: "v1",
        vote: { choices: [{ answerId: "Curry", choice: "YES" }] },
    },
};

test("one tap is the vote", async () => {
    open(true);

    await userEvent.click(await curry("1 vote"));

    expect(await curry("2 votes")).toHaveAttribute("aria-pressed", "true");
    expect(sent).toEqual([theVote]);
});

test("without a login, the browser keeps the tap and sends it after the login", async () => {
    vote = { ...dinner, cannotVote: "LOG_IN" };
    const page = open(false);

    await userEvent.click(await curry("1 vote"));

    expect(
        await screen.findByRole("dialog", {
            name: "Log in, so nobody votes twice",
        }),
    ).toBeVisible();
    expect(screen.getByRole("link", { name: "Log in" })).toHaveAttribute(
        "href",
        "/login?next=%2Fs%2Fk7m2xq9r",
    );
    expect(sent).toEqual([]);

    page.unmount();
    vote = dinner;
    open(true);

    await waitFor(() => expect(sent).toEqual([theVote]));
    expect(await curry("2 votes")).toHaveAttribute("aria-pressed", "true");
});

test("a hidden result says why, and shows no number", async () => {
    vote = {
        ...dinner,
        showsNames: false,
        hidden: "TOO_FEW",
        answers: dinner.answers.map((answer) => ({ ...answer, result: null })),
    };
    open(true);

    expect(await screen.findByText(/when 3 people voted/)).toBeVisible();
    expect(screen.getByRole("button", { name: "Curry" })).toBeEnabled();
});
