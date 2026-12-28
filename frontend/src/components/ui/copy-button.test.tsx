import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, expect, test, vi } from "vitest";
import { CopyButton } from "./copy-button";

const LINK = "https://veryplace.example/s/k7m2xq9r";

afterEach(() => vi.restoreAllMocks());

test("copies the text and says it", async () => {
    render(<CopyButton text={LINK} label="Copy link" />);
    const user = userEvent.setup();

    await user.click(screen.getByRole("button", { name: "Copy link" }));

    expect(await navigator.clipboard.readText()).toBe(LINK);
    expect(await screen.findByRole("status")).toHaveTextContent("Copied");
});

test("says when the browser does not allow it", async () => {
    render(<CopyButton text={LINK} label="Copy link" hasOnlyIcon />);
    const user = userEvent.setup();
    vi.spyOn(navigator.clipboard, "writeText").mockRejectedValue(new Error());

    await user.click(screen.getByRole("button", { name: "Copy link" }));

    expect(await screen.findByRole("status")).toHaveTextContent("Not copied");
});
