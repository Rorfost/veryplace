import { screen, waitFor, within } from "@testing-library/react";
import { expect, test, vi } from "vitest";
import {
    backend,
    changesOf,
    checkboxOf,
    installTasksApp,
    openTasks,
    setTasks,
    taskRow,
} from "@/test/tasks-app";

vi.mock("next/navigation", () => import("@/test/next-address"));
vi.mock("next/link", () => import("@/test/next-link"));

installTasksApp();

const list = () => screen.getByRole("region", { name: "Your tasks" });
const openTask = () => screen.findByRole("region", { name: "Task" });
const newTask = () => screen.getByRole("textbox", { name: "Add a task" });

test("shows the open tasks with their tags", async () => {
    openTasks("/tasks");

    expect(await taskRow(/Buy milk/)).toHaveTextContent("Home");
    expect(screen.getByText("Call the bank")).toBeVisible();
    expect(screen.queryByText("Book a hotel")).not.toBeInTheDocument();
    expect(screen.queryByRole("region", { name: "Task" })).toBeNull();
});

test("adds one task after the other with the keyboard", async () => {
    const user = openTasks("/tasks");
    await taskRow(/Buy milk/);

    await user.type(newTask(), "  Water the plants {Enter}Feed the cat{Enter}");

    expect(await taskRow("Water the plants")).toBeVisible();
    expect(await taskRow("Feed the cat")).toBeVisible();
    expect(newTask()).toHaveValue("");
    expect(newTask()).toHaveFocus();
});

test("adds nothing without a title", async () => {
    const user = openTasks("/tasks");
    await taskRow(/Buy milk/);

    await user.type(newTask(), "   {Enter}");

    expect(backend.requests.some(({ method }) => method === "POST")).toBe(
        false,
    );
});

test("gives the text back when a new task cannot be saved", async () => {
    const user = openTasks("/tasks");
    await taskRow(/Buy milk/);
    backend.isBroken = true;

    await user.type(newTask(), "Water the plants{Enter}");

    expect(await screen.findByText("That did not work")).toBeVisible();
    expect(newTask()).toHaveValue("Water the plants");
});

test("a new task gets the tag of the list", async () => {
    const user = openTasks("/tasks?tag=home");
    await taskRow(/Buy milk/);
    expect(screen.queryByText("Call the bank")).not.toBeInTheDocument();

    await user.type(newTask(), "Clean the kitchen{Enter}");

    expect(await taskRow(/Clean the kitchen/)).toHaveTextContent("Home");
});

test("a done task keeps its place, and is in the other list too", async () => {
    const user = openTasks("/tasks");

    await user.click(await checkboxOf("Buy milk"));

    expect(await checkboxOf("Buy milk")).toBeChecked();
    await waitFor(() => expect(changesOf("t1")).toEqual([{ done: true }]));
    expect(within(list()).getByText("Buy milk")).toBeVisible();

    await user.click(screen.getByRole("link", { name: "Done" }));

    expect(window.location.search).toBe("?view=done");
    expect(await taskRow(/Book a hotel/)).toBeVisible();
    expect(await checkboxOf("Buy milk")).toBeChecked();
    expect(screen.queryByRole("textbox", { name: "Add a task" })).toBeNull();
});

test("a task opens again after a click by mistake", async () => {
    const user = openTasks("/tasks");

    await user.click(await checkboxOf("Buy milk"));
    await user.click(await checkboxOf("Buy milk"));

    await waitFor(() =>
        expect(changesOf("t1")).toEqual([{ done: true }, { done: false }]),
    );
    expect(await checkboxOf("Buy milk")).not.toBeChecked();
});

test("a change that cannot be saved goes back", async () => {
    const user = openTasks("/tasks");
    await taskRow(/Buy milk/);
    backend.isBroken = true;

    await user.click(await checkboxOf("Buy milk"));

    expect(await screen.findByText("That did not work")).toBeVisible();
    expect(await checkboxOf("Buy milk")).not.toBeChecked();
});

test("opens a task next to the list, and closes it", async () => {
    const user = openTasks("/tasks?tag=home");

    await user.click(await taskRow(/Buy milk/));

    expect(window.location.pathname).toBe("/tasks/t1");
    expect(window.location.search).toBe("?tag=home");
    expect(
        within(await openTask()).getByRole("textbox", { name: "Title" }),
    ).toHaveValue("Buy milk");
    expect(await taskRow(/Buy milk/)).toHaveAttribute("aria-current", "page");

    await user.click(screen.getByRole("button", { name: "Close" }));

    expect(window.location.pathname).toBe("/tasks");
    expect(screen.queryByRole("region", { name: "Task" })).toBeNull();
});

test("says when a task does not exist anymore", async () => {
    openTasks("/tasks/gone");

    expect(await screen.findByText("This task does not exist")).toBeVisible();
});

test("explains an empty list", async () => {
    setTasks();
    openTasks("/tasks");

    expect(await screen.findByText(/^Your tasks will be here/)).toBeVisible();
});

test("an empty filter leads back to all tasks", async () => {
    setTasks();
    const user = openTasks("/tasks?tag=home");

    expect(
        await screen.findByText("No tasks here with this filter."),
    ).toBeVisible();

    await user.click(screen.getByRole("button", { name: "Remove the filter" }));

    expect(window.location.search).toBe("");
});
