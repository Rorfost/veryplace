import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { TasksExample } from "./tasks-example";

test("it counts the tasks that are left", async () => {
    const user = userEvent.setup();
    render(<TasksExample />);

    expect(screen.getByText("3 left")).toBeVisible();

    for (const task of screen.getAllByRole("button")) {
        await user.click(task);
    }

    expect(screen.getByText("All done")).toBeVisible();

    await user.click(screen.getByRole("button", { name: /Pay the rent/ }));

    expect(screen.getByText("1 left")).toBeVisible();
});
