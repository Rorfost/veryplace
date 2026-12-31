import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { TogetherExample } from "./together-example";

test("friends do not see what stays private", async () => {
    const user = userEvent.setup();
    render(<TogetherExample />);

    // Once in the own collection, and once more only when friends see it.
    expect(screen.getAllByText("goa-tickets.pdf")).toHaveLength(1);
    expect(screen.getAllByText("Goa trip plan")).toHaveLength(2);

    await user.click(
        screen.getByRole("button", { name: "Private: goa-tickets.pdf" }),
    );
    expect(screen.getAllByText("goa-tickets.pdf")).toHaveLength(2);

    await user.click(
        screen.getByRole("button", { name: "Visible: Goa trip plan" }),
    );
    expect(screen.getAllByText("Goa trip plan")).toHaveLength(1);
});
