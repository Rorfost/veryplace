import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { ColorExamples } from "./color-examples";

test("a click copies a color in the chosen format", async () => {
    const user = userEvent.setup();
    render(<ColorExamples />);

    await user.click(screen.getByRole("radio", { name: "Class" }));
    // The light theme comes first.
    await user.click(screen.getAllByTitle("Copy bg-primary")[0]);

    expect(await navigator.clipboard.readText()).toBe("bg-primary");
});
