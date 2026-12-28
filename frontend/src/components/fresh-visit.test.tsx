import { Activity } from "react";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { FreshVisit } from "./fresh-visit";

test("what the user typed is gone after leaving the page", async () => {
    const user = userEvent.setup();

    // This is how Next.js hides a page and shows it again.
    const page = (mode: "visible" | "hidden") => (
        <Activity mode={mode}>
            <FreshVisit>
                <input aria-label="Password" />
            </FreshVisit>
        </Activity>
    );

    const { rerender } = render(page("visible"));
    await user.type(screen.getByLabelText("Password"), "blue river");

    rerender(page("hidden"));

    // Already now, and not only when the user comes back.
    await waitFor(() =>
        expect(screen.getByLabelText("Password")).toHaveValue(""),
    );

    rerender(page("visible"));
    expect(screen.getByLabelText("Password")).toHaveValue("");
});
