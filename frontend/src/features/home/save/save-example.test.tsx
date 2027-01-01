import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { SaveExample } from "./save-example";

const getPlace = (name: string) =>
    screen.getByRole("heading", { name }).closest("li")!;

test("a saved thing goes to its place, and the next kind is ready", async () => {
    const user = userEvent.setup();
    render(<SaveExample>Save</SaveExample>);

    await user.click(screen.getByRole("button", { name: "Save" }));

    expect(
        within(getPlace("Tasks")).getByText("Record the podcast"),
    ).toBeVisible();
    expect(screen.getByText("Task saved")).toBeVisible();
    expect(screen.getByRole("radio", { name: "Bookmark" })).toBeChecked();

    await user.click(screen.getByRole("button", { name: "Save" }));

    expect(
        within(getPlace("Bookmarks")).getByText(
            "The best dosa batter, step by step",
        ),
    ).toBeVisible();
});

test("an empty input saves nothing", async () => {
    const user = userEvent.setup();
    render(<SaveExample>Save</SaveExample>);

    await user.clear(screen.getByRole("textbox"));
    await user.click(screen.getByRole("button", { name: "Save" }));

    expect(screen.queryByText("Task saved")).not.toBeInTheDocument();
    expect(screen.getByRole("radio", { name: "Task" })).toBeChecked();
});
