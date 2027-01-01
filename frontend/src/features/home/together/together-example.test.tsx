import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { TogetherExample } from "./together-example";

test("others do not see what stays private", async () => {
    const user = userEvent.setup();
    render(<TogetherExample />);

    // Once in the own collection, and once more only when others see it.
    expect(screen.getAllByText("next-lesson.pdf")).toHaveLength(1);
    expect(screen.getAllByText("Your first photo")).toHaveLength(2);

    await user.click(
        screen.getByRole("button", { name: "Private: next-lesson.pdf" }),
    );
    expect(screen.getAllByText("next-lesson.pdf")).toHaveLength(2);

    await user.click(
        screen.getByRole("button", { name: "Visible: Your first photo" }),
    );
    expect(screen.getAllByText("Your first photo")).toHaveLength(1);
});
