import { screen, waitFor, within } from "@testing-library/react";
import { expect, test, vi } from "vitest";
import { fromMia } from "@/test/access-app";
import {
    backend,
    changesOf,
    installTasksApp,
    openTasks,
    taskOf,
    taskRow,
} from "@/test/tasks-app";

vi.mock("next/navigation", () => import("@/test/next-address"));
vi.mock("next/link", () => import("@/test/next-link"));

installTasksApp();

const title = () => screen.findByRole("textbox", { name: "Title" });
const details = () => screen.findByRole("textbox", { name: "Details" });

test("saves the title and the details by themselves", async () => {
    const user = openTasks("/tasks/t1");

    await user.clear(await title());
    await user.type(await title(), "Buy oat milk{Enter}Two bottles");

    expect(await details()).toHaveFocus();
    expect(screen.getByText("Saving…")).toBeVisible();
    await waitFor(
        () =>
            expect(backend.tasks.get("t1")).toMatchObject({
                title: "Buy oat milk",
                description: "Two bottles",
            }),
        { timeout: 3000 },
    );
    expect(await screen.findByText("Saved")).toBeVisible();
    expect(await taskRow(/Buy oat milk/)).toBeVisible();
});

test("saves at once when the user leaves the text", async () => {
    const user = openTasks("/tasks/t1");

    await user.type(await details(), "Two bottles ");
    await user.tab();

    await waitFor(() =>
        expect(changesOf("t1")).toEqual([{ description: "Two bottles" }]),
    );
    await waitFor(async () =>
        expect(await details()).toHaveValue("Two bottles"),
    );
});

test("saves the last words when another task opens", async () => {
    const user = openTasks("/tasks/t1");
    await user.type(await details(), "Two bottles");

    await user.click(await taskRow("Call the bank"));

    await waitFor(async () =>
        expect(await title()).toHaveValue("Call the bank"),
    );
    expect(backend.tasks.get("t1")?.description).toBe("Two bottles");
    expect(changesOf("t2")).toEqual([]);
});

test("a task always keeps a title", async () => {
    const user = openTasks("/tasks/t1");

    await user.clear(await title());
    await user.tab();

    expect(await title()).toHaveValue("Buy milk");
    expect(changesOf("t1")).toEqual([]);
});

test("keeps the text when it cannot be saved, and tries again", async () => {
    const user = openTasks("/tasks/t1");
    await user.type(await details(), "Two bottles");
    backend.isBroken = true;

    await user.tab();

    expect(await screen.findByText("Not saved")).toBeVisible();
    expect(await details()).toHaveValue("Two bottles");

    backend.isBroken = false;
    await user.type(await details(), "!");
    await user.tab();

    await waitFor(() =>
        expect(backend.tasks.get("t1")?.description).toBe("Two bottles!"),
    );
});

test("removes a tag", async () => {
    const user = openTasks("/tasks/t1");

    await user.click(
        await screen.findByRole("combobox", { name: "Tags: Home" }),
    );
    await user.click(await screen.findByRole("option", { name: "Home" }));

    await waitFor(() => expect(changesOf("t1")).toEqual([{ tagIds: [] }]));
    expect(await taskRow(/Buy milk/)).not.toHaveTextContent("Home");
});

test("deletes a task, and brings it back", async () => {
    const user = openTasks("/tasks/t1");
    await user.type(await details(), "Two bottles");

    await user.click(screen.getByRole("button", { name: "More" }));
    await user.click(
        await screen.findByRole("menuitem", { name: "Delete task" }),
    );

    const message = await screen.findByText("Task deleted");
    expect(window.location.pathname).toBe("/tasks");
    expect(screen.queryByRole("link", { name: /Buy milk/ })).toBeNull();

    await user.click(
        within(message.closest("[data-slot]")!.parentElement!).getByRole(
            "button",
            { name: "Undo" },
        ),
    );

    expect(await taskRow(/Buy milk/)).toBeVisible();
    expect(backend.tasks.get("t1")?.description).toBe("Two bottles");
    await waitFor(() =>
        expect(screen.queryByText("Task deleted")).not.toBeInTheDocument(),
    );
});

// A task in a collection of somebody else

test("shows a task to a person who can only view it", async () => {
    backend.tasks.set(
        "m1",
        taskOf("m1", "Buy balloons", {
            access: fromMia("VIEW"),
            description: "Red ones",
            priority: "HIGH",
            due: { date: "2027-01-08", time: null },
        }),
    );
    openTasks("/tasks/m1");

    expect(
        await screen.findByRole("heading", { name: "Buy balloons" }),
    ).toBeVisible();
    expect(screen.getByText("Red ones")).toBeVisible();
    expect(screen.getByText(/High priority/)).toBeVisible();
    expect(screen.getByText(/^Shared by Mia/)).toBeVisible();
    expect(screen.queryByRole("textbox", { name: "Title" })).toBeNull();
});

test("lets an editor change a task, without the reminders of the owner", async () => {
    backend.tasks.set(
        "m1",
        taskOf("m1", "Buy balloons", { access: fromMia("EDIT") }),
    );
    const user = openTasks("/tasks/m1");

    await user.type(await details(), "Red ones");
    await user.tab();

    await waitFor(() =>
        expect(changesOf("m1")).toEqual([{ description: "Red ones" }]),
    );
    expect(screen.queryByRole("button", { name: /remind/i })).toBeNull();
    expect(screen.queryByRole("button", { name: /tag/i })).toBeNull();
    expect(screen.queryByRole("button", { name: /delete/i })).toBeNull();
});
