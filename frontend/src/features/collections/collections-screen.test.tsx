import { screen, waitFor } from "@testing-library/react";
import { beforeEach, expect, test, vi } from "vitest";
import {
    backend,
    installCollectionsApp,
    openPage,
} from "@/test/collections-app";
import { CollectionsScreen } from "./collections-screen";

const push = vi.fn();

vi.mock("next/navigation", async () => ({
    ...(await import("@/test/next-address")),
    useRouter: () => ({ push }),
}));

beforeEach(() => void push.mockReset());

installCollectionsApp();

test("shows every collection and what is in it", async () => {
    openPage(<CollectionsScreen />);

    const goa = await screen.findByRole("link", { name: "Goa" });
    expect(goa).toHaveAttribute("href", "/collections/goa");
    expect(goa.closest("li")).toHaveTextContent("1 note, 1 file, 1 bookmark");
    expect(
        screen.getByRole("link", { name: "Home" }).closest("li"),
    ).toHaveTextContent("Empty");
});

test("explains what a collection is good for", async () => {
    backend.collections = [];
    openPage(<CollectionsScreen />);

    expect(
        await screen.findByText(/^Put everything about one topic together/),
    ).toBeVisible();
});

test("creates a collection, and opens it", async () => {
    const user = openPage(<CollectionsScreen />);

    await user.click(screen.getByRole("button", { name: "New collection" }));
    await user.type(
        await screen.findByRole("textbox", { name: "Name" }),
        " Course ",
    );
    await user.click(screen.getByRole("button", { name: "Create collection" }));

    await waitFor(() =>
        expect(push).toHaveBeenCalledWith("/collections/new-Course"),
    );
});

test("says next to the name what is wrong with it", async () => {
    const user = openPage(<CollectionsScreen />);

    await user.click(screen.getByRole("button", { name: "New collection" }));
    const name = await screen.findByRole("textbox", { name: "Name" });
    const create = screen.getByRole("button", { name: "Create collection" });

    await user.click(create);
    expect(
        await screen.findByText("Enter a name for the collection."),
    ).toBeVisible();

    await user.type(name, "Goa");
    await user.click(create);

    await waitFor(() =>
        expect(name).toHaveAccessibleDescription(
            "Problem: COLLECTION_NAME_TAKEN",
        ),
    );
    expect(push).not.toHaveBeenCalled();
});

test("shows what is in an example before it makes a collection", async () => {
    backend.collections = [];
    const user = openPage(<CollectionsScreen />);

    await user.click(await screen.findByRole("button", { name: /^Trip/ }));

    expect(await screen.findByText("Book the tickets")).toBeVisible();
    expect(screen.getByRole("heading", { name: "Before we go" })).toBeVisible();
    expect(push).not.toHaveBeenCalled();

    await user.click(screen.getByRole("button", { name: "Use this" }));
    await waitFor(() =>
        expect(push).toHaveBeenCalledWith("/collections/new-trip"),
    );
});
