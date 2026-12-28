import { fireEvent, screen, waitFor, within } from "@testing-library/react";
import { expect, test, vi } from "vitest";
import {
    backend,
    changesOf,
    installTasksApp,
    openTasks,
    setTasks,
    taskOf,
    taskRow,
    TODAY,
} from "@/test/tasks-app";

vi.mock("next/navigation", () => import("@/test/next-address"));
vi.mock("next/link", () => import("@/test/next-link"));

installTasksApp();

const dueOn = (date: string, time: string | null = null) => ({
    due: { date, time },
});

const button = (name: string | RegExp) => screen.findByRole("button", { name });
const newTask = () => screen.getByRole("textbox", { name: "Add a task" });

test("sorts the open tasks by day, in the time zone of the user", async () => {
    setTasks(
        taskOf("1", "Pay the rent", dueOn("2027-01-06")),
        taskOf("2", "Call Mum", dueOn(TODAY, "18:30")),
        taskOf("3", "Go to the dentist", dueOn("2027-01-08", "09:00")),
        taskOf("4", "Visit Goa", dueOn("2027-02-12")),
        taskOf("5", "Learn to swim"),
    );
    openTasks("/tasks");

    expect(await taskRow(/Pay the rent/)).toHaveTextContent("Yesterday");
    expect(await taskRow(/Call Mum/)).toHaveTextContent(/Due\s?18:30/);
    expect(await taskRow(/dentist/)).toHaveTextContent("Tomorrow at 09:00");
    expect(await taskRow(/Visit Goa/)).toHaveTextContent("Fri 12 February");
    expect(
        screen.getAllByRole("heading", { level: 2 }).map((h) => h.textContent),
    ).toEqual(["Overdue", "Today", "Upcoming", "No date"]);
});

test("shows no headings when no task has a date", async () => {
    openTasks("/tasks");
    await taskRow(/Buy milk/);

    expect(screen.queryByRole("heading", { level: 2 })).toBeNull();
});

test("a new task gets the day of the view", async () => {
    const user = openTasks("/tasks?view=upcoming");
    await screen.findByText("Nothing is due after today.");

    await user.type(newTask(), "Pack the bags{Enter}");

    expect(await taskRow(/Pack the bags/)).toHaveTextContent("Tomorrow");
    expect([...backend.tasks.values()].at(-1)).toMatchObject(
        dueOn("2027-01-08"),
    );
});

test("adds a task with a day and a priority, and then starts again without them", async () => {
    const user = openTasks("/tasks");
    await taskRow(/Buy milk/);

    await user.type(newTask(), "Call the plumber");
    await user.click(await button("Add a due date"));
    await user.click(await button(/^Next week/));
    await user.click(await button("Priority: No priority"));
    await user.click(
        await screen.findByRole("menuitemcheckbox", { name: "High" }),
    );
    await user.click(await button("Add task"));

    const row = await taskRow(/Call the plumber/);
    expect(row).toHaveTextContent("Monday");
    expect(row).toHaveTextContent("High");
    expect(await button("Add a due date")).toBeVisible();
    expect(await button("Priority: No priority")).toBeVisible();
});

test("says where a task is that does not fit to the list", async () => {
    const user = openTasks("/tasks?view=today");
    await screen.findByText("Nothing is due today.");

    await user.type(newTask(), "Pack the bags");
    await user.click(await button("Due: Today"));
    await user.click(await button(/^Tomorrow/));
    await user.click(await button("Add task"));

    expect(await screen.findByText("It is due tomorrow.")).toBeVisible();
});

test("nobody adds a task to the late ones", async () => {
    openTasks("/tasks?view=overdue");

    expect(
        await screen.findByText("Nothing is late. Well done!"),
    ).toBeVisible();
    expect(screen.queryByRole("textbox", { name: "Add a task" })).toBeNull();
});

test("chooses a day with one click, and any time", async () => {
    const user = openTasks("/tasks/t1");

    await user.click(await button("Add a due date"));
    await user.click(await button(/^Today/));

    await user.click(await button("Due: Today"));
    fireEvent.change(await screen.findByLabelText("Time"), {
        target: { value: "18:30" },
    });

    expect(await button("Due: Today at 18:30")).toBeInTheDocument();
    await waitFor(() =>
        expect(changesOf("t1")).toEqual([dueOn(TODAY), dueOn(TODAY, "18:30")]),
    );

    await user.click(await button("No date"));

    expect(await button("Add a due date")).toBeVisible();
    await waitFor(() => expect(changesOf("t1").at(-1)).toEqual({ due: null }));
});

test("a window that opens again at once has the new day", async () => {
    // It is still there for a moment while it closes.
    HTMLElement.prototype.getAnimations = () => [
        { finished: new Promise(() => {}) } as unknown as Animation,
    ];
    const user = openTasks("/tasks/t1");

    await user.click(await button("Add a due date"));
    await user.click(await button(/^Tomorrow/));
    await user.click(await button("Due: Tomorrow"));
    fireEvent.change(await screen.findByLabelText("Time"), {
        target: { value: "18:30" },
    });

    await waitFor(() =>
        expect(changesOf("t1").at(-1)).toEqual(dueOn("2027-01-08", "18:30")),
    );
    Reflect.deleteProperty(HTMLElement.prototype, "getAnimations");
});

test("sends no date while somebody types the year", async () => {
    const user = openTasks("/tasks/t1");
    await user.click(await button("Add a due date"));
    const day = await screen.findByLabelText("Day");

    fireEvent.change(day, { target: { value: "0202-05-01" } });
    fireEvent.change(day, { target: { value: "2028-05-01" } });

    await waitFor(() => expect(changesOf("t1")).toEqual([dueOn("2028-05-01")]));
    expect(await button("Due: 1 May 2028")).toBeInTheDocument();
});

test("reminds before a due date, and says when the email comes", async () => {
    setTasks(taskOf("t1", "Call Mum", dueOn("2027-01-08", "18:30")));
    backend.comesAt = "2027-01-08T12:00:00Z";
    const user = openTasks("/tasks/t1");

    await user.click(await button("Add a reminder"));
    await user.click(await button("1 hour before"));

    expect(await button("Reminder: 1 hour before")).toBeVisible();
    expect(
        await screen.findByText("We send you an email tomorrow at 17:30."),
    ).toBeVisible();
    expect(changesOf("t1")).toEqual([
        { reminder: { kind: "HOUR_BEFORE", at: null } },
    ]);
    expect(
        within(await taskRow(/Call Mum/)).getByRole("img", {
            name: "With a reminder",
        }),
    ).toBeVisible();
});

test("a task with only a day gets its reminder in the morning", async () => {
    setTasks(taskOf("t1", "Call Mum", dueOn("2027-01-08")));
    const user = openTasks("/tasks/t1");

    await user.click(await button("Add a reminder"));

    expect(await button("In the morning 09:00")).toBeVisible();
    expect(await button("The day before 09:00")).toBeVisible();
    expect(screen.queryByRole("button", { name: "1 hour before" })).toBeNull();
});

test("says when a reminder is too late", async () => {
    const user = openTasks("/tasks/t1");

    await user.click(await button("Add a reminder"));
    fireEvent.change(await screen.findByLabelText("At another time"), {
        target: { value: "2027-01-06T10:00" },
    });

    expect(
        await screen.findByText(
            "This time has passed, so no more email comes.",
        ),
    ).toBeVisible();
    expect(changesOf("t1")).toEqual([
        { reminder: { kind: "CUSTOM", at: "2027-01-06T10:00" } },
    ]);
});

test("shows only one priority", async () => {
    setTasks(
        taskOf("1", "Pay the rent", { priority: "HIGH" }),
        taskOf("2", "Learn to swim", { priority: "LOW" }),
    );
    const user = openTasks("/tasks");
    await taskRow(/Learn to swim/);

    await user.click(await button("Show priority: All priorities"));
    await user.click(
        await screen.findByRole("menuitemcheckbox", { name: "High" }),
    );

    expect(window.location.search).toBe("?priority=high");
    await waitFor(() =>
        expect(screen.queryByText("Learn to swim")).not.toBeInTheDocument(),
    );
    expect(await taskRow(/Pay the rent/)).toBeVisible();
});
