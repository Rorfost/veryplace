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
    expect(app.getByText("Good morning, Asha")).toBeInTheDocument();

    await openView("Files");

    expect(app.getByText("passport-scan.jpg")).toBeInTheDocument();
    expect(app.queryByText("Good morning, Asha")).not.toBeInTheDocument();

    await openView("Notes");

    for (const button of app.getAllByRole("button", { name: "Notes" })) {
        expect(button).toHaveAttribute("aria-pressed", "true");
    }

    expect(app.getByRole("textbox")).toHaveTextContent("Goa trip plan");
});

test("a task that is done in one view is done in the others", async () => {
    const { user, app, openView } = openPage();

    await user.click(app.getByRole("button", { name: /Pay the rent/ }));
    await openView("Tasks");

    expect(app.getByText("4 left")).toBeInTheDocument();
    expect(app.getByRole("button", { name: /Pay the rent/ })).toHaveAttribute(
        "aria-pressed",
        "true",
    );

    await user.type(app.getByRole("textbox"), "Water the plants{Enter}");

    expect(app.getByText("5 left")).toBeInTheDocument();
    expect(
        app.getByRole("button", { name: /Water the plants/ }),
    ).toBeInTheDocument();
});

test("the search of the app works", async () => {
    const { user, app, openView } = openPage();
    await openView("Search");

    const input = app.getByRole("textbox");
    await user.clear(input);
    await user.type(input, "zebra");

    expect(
        app.getByText("Nothing found. Try a shorter word."),
    ).toBeInTheDocument();
});
