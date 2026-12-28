import { screen, waitFor, within } from "@testing-library/react";
import { expect, test, vi } from "vitest";
import {
    backend,
    changesOf,
    installTasksApp,
    openTasks,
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
