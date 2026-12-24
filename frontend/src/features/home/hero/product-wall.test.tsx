import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { ProductWall } from "./product-wall";

test("a tile opens its part of the app", async () => {
    const user = userEvent.setup();
    render(<ProductWall />);

    const app = within(screen.getByRole("group"));
    const [tile] = screen
        .getAllByRole("button", { name: "Files" })
        .filter((button) => button.dataset.block);

    expect(app.getByText("Good morning, Asha")).toBeInTheDocument();

    await user.click(tile);

    expect(tile).toHaveAttribute("aria-pressed", "true");
    expect(app.getByText("passport-scan.jpg")).toBeInTheDocument();
    expect(app.queryByText("Good morning, Asha")).not.toBeInTheDocument();
});
