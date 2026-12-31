import { screen, waitFor, within } from "@testing-library/react";
import { beforeEach, expect, test, vi } from "vitest";
import { installCollectionsApp, openPage } from "@/test/collections-app";
import type { WaitingThing } from "./queries";
import { WaitingScreen } from "./waiting-screen";

installCollectionsApp();

const waitingOf = (
    id: string,
    details: Partial<WaitingThing>,
): WaitingThing => ({
    id,
    kind: "NOTE",
    title: null,
    text: null,
    url: null,
    file: null,
    person: null,
    personName: "Mia",
    addedAt: "2027-01-01T10:00:00Z",
    ...details,
});

let things: WaitingThing[];
let decisions: { path: string; ids: string[] }[];

beforeEach(() => {
    decisions = [];
    things = [
        waitingOf("w1", { text: "Bring a hat" }),
        waitingOf("w2", {
            kind: "FILE",
            file: {
                id: "f9",
                name: "Beach.jpg",
                contentType: "image/jpeg",
                sizeBytes: 2048,
            },
            person: { name: "Leo", username: "leo", photoUrl: null },
            personName: null,
        }),
        waitingOf("w3", { kind: "BOOKMARK", url: "https://hotel.example/" }),
    ];

    const others = fetch;
    vi.stubGlobal(
        "fetch",
        vi.fn(async (address: string, options: RequestInit) => {
            if (!address.includes("/waiting-things")) {
                return others(address, options);
            }

            if (options.method === "POST") {
                const { ids } = JSON.parse(String(options.body));
                decisions.push({ path: address.split("/").at(-1)!, ids });
                things = things.filter(({ id }) => !ids.includes(id));

                return new Response(null, { status: 204 });
            }

            return Response.json({ things });
        }),
    );
});

test("the owner sees who sent what, and keeps several things together", async () => {
    const user = openPage(<WaitingScreen collectionId="goa" />);

    const note = (await screen.findByText("Bring a hat")).closest("li")!;
    expect(within(note).getByText(/From Mia \(no account\)/)).toBeVisible();
    expect(screen.getByText(/From Leo,/)).toBeVisible();

    await user.click(screen.getByRole("checkbox", { name: "Choose all" }));
    await user.click(
        screen.getByRole("checkbox", { name: "Choose Beach.jpg" }),
    );
    await user.click(screen.getByRole("button", { name: "Keep 2" }));

    await waitFor(() =>
        expect(screen.queryByText("Bring a hat")).not.toBeInTheDocument(),
    );
    await user.click(screen.getByRole("button", { name: "Delete: Beach.jpg" }));

    expect(await screen.findByText(/Nothing waits for you now/)).toBeVisible();
    expect(decisions).toEqual([
        { path: "keep", ids: ["w1", "w3"] },
        { path: "delete", ids: ["w2"] },
    ]);
});
