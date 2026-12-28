import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { CropArea } from "./crop-area";

test("the keyboard can change the zoom, and its value has a name", async () => {
    const user = userEvent.setup();
    render(<CropArea picture="blob:goa" onChange={() => {}} />);

    const zoom = screen.getByRole("slider", { name: "Zoom" });
    expect(zoom).toHaveAttribute("aria-valuetext", "100%");

    await user.tab();
    expect(zoom).toHaveFocus();
    await user.keyboard("{ArrowRight}");
    expect(zoom).toHaveAttribute("aria-valuetext", "105%");
    await user.keyboard("{End}");
    expect(zoom).toHaveAttribute("aria-valuetext", "300%");
});
