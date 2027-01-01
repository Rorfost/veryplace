import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { AppWindow } from "./app-window";

function openPage() {
    render(<AppWindow />);

    const user = userEvent.setup();
    const app = within(screen.getByRole("group"));

    return {
        user,
        app,
        /** The menu at the side and the one for phones are both in the page. */
        openView: (name: string) =>
            user.click(app.getAllByRole("button", { name })[0]),
    };
}

test("the menu of the app opens another part", async () => {
    const { app, openView } = openPage();
    expect(
        app.getByText("veryplace.example/s/raj/photo-course"),
    ).toBeInTheDocument();

    await openView("Home");

    expect(app.getByText("Good morning, Raj")).toBeInTheDocument();

    await openView("Files");

    expect(app.getByText("podcast-cover.png")).toBeInTheDocument();
    expect(app.queryByText("Good morning, Raj")).not.toBeInTheDocument();

    await openView("Notes");

    for (const button of app.getAllByRole("button", { name: "Notes" })) {
        expect(button).toHaveAttribute("aria-pressed", "true");
    }

    expect(app.getByRole("textbox")).toHaveTextContent("Your first photo");
});

test("a task that is done in one view is done in the others", async () => {
    const { user, app, openView } = openPage();

    await user.click(app.getByRole("button", { name: /Take ten photos/ }));
    await openView("Tasks");

    expect(app.getByText("4 left")).toBeInTheDocument();
    expect(
        app.getByRole("button", { name: /Take ten photos/ }),
    ).toHaveAttribute("aria-pressed", "true");

    await user.type(app.getByRole("textbox"), "Water the plants{Enter}");

    expect(app.getByText("5 left")).toBeInTheDocument();
    expect(
        app.getByRole("button", { name: /Water the plants/ }),
    ).toBeInTheDocument();
});
