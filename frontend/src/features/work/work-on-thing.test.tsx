import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { nobodyWorks } from "@/test/no-access";
import { useWork, type Work, type Worker, type WorkPlace } from "./queries";
import { WorkOnThing } from "./work-on-thing";
import { WorkSummary } from "./work-summary";

const place = { collectionId: "c1" };
const today = "2027-01-10";

const thing: WorkPlace = {
    placeId: "p1",
    places: 1,
    untilDay: null,
    taken: 0,
    isDone: false,
    workers: [],
};

const me: Worker = {
    id: "w1",
    isMe: true,
    person: null,
    state: "TAKEN",
    note: null,
    answer: null,
    takenAt: "2027-01-10T10:00:00Z",
    doneAt: null,
};

let work: Work;

beforeEach(() => {
    work = {
        ...nobodyWorks,
        taking: "OPEN",
        canTake: true,
        places: [thing],
    };
    document.cookie = "XSRF-TOKEN=token; path=/";

    vi.stubGlobal(
        "fetch",
        vi.fn(async (address: string) => {
            if (address.endsWith("/things/p1/take")) {
                work = {
                    ...work,
                    places: [{ ...thing, taken: 1, workers: [me] }],
                };
            }

            return address.endsWith("/collections")
                ? Response.json({ items: [] })
                : Response.json(work);
        }),
    );
});

function Page() {
    const { data } = useWork(place);

    return (
        data && (
            <>
                <WorkSummary
                    place={place}
                    work={data}
                    nameOf={() => "Salad"}
                    today={today}
                    isOwner
                />
                <WorkOnThing
                    place={place}
                    work={data}
                    placeId="p1"
                    name="Salad"
                    today={today}
                />
            </>
        )
    );
}

const open = () =>
    render(
        <QueryProvider>
            <Page />
        </QueryProvider>,
    );

test("one tap takes a thing, and then the person can finish it or give it back", async () => {
    open();

    await userEvent.click(
        await screen.findByRole("button", { name: "I’ll take this: Salad" }),
    );

    expect(
        await screen.findByRole("button", { name: "Done: Salad" }),
    ).toBeVisible();
    expect(
        screen.queryByRole("button", { name: "I’ll take this: Salad" }),
    ).not.toBeInTheDocument();

    await userEvent.click(
        screen.getByRole("button", { name: "More for your part of Salad" }),
    );
    expect(
        await screen.findByRole("menuitem", { name: "I can’t do it" }),
    ).toBeVisible();
});

test("the line above the things counts what is done and what is late", async () => {
    work.places = [
        { ...thing, isDone: true },
        { ...thing, placeId: "p2", untilDay: "2027-01-09" },
        { ...thing, placeId: "p3", untilDay: today },
    ];
    open();

    expect(await screen.findByText("1 of 3 done, 1 is late")).toBeVisible();
});

test("the owner of a wish list sees nothing about what is taken", async () => {
    work = {
        ...work,
        taking: "SECRET",
        canTake: false,
        canManage: true,
        places: [{ ...thing, taken: null }],
    };
    open();

    expect(await screen.findByText(/you do not\.$/)).toBeVisible();
    expect(screen.queryByText("Already taken")).not.toBeInTheDocument();
    expect(screen.queryByRole("button")).not.toBeInTheDocument();
});
