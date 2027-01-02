import { act, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, expect, test, vi } from "vitest";
import { INSTALL_CHANGE, type InstallOffer } from "@/lib/early-install";
import { InstallArea } from "./install-area";

afterEach(() => {
    vi.restoreAllMocks();
    delete window.installOffer;
});

/** What the script in the <head> does when the browser sends its offer. */
function offerInstall() {
    const prompt = vi.fn(async () => {});

    window.installOffer = Object.assign(new Event("beforeinstallprompt"), {
        prompt,
    }) satisfies InstallOffer;
    act(() => void window.dispatchEvent(new Event(INSTALL_CHANGE)));

    return prompt;
}

const press = (name: string) =>
    userEvent.click(screen.getByRole("button", { name }));

test("the button opens the window of the browser, and then says that it worked", async () => {
    render(<InstallArea device="computer" />);
    const prompt = offerInstall();

    await press("Install VeryPlace");

    expect(prompt).toHaveBeenCalledOnce();
    expect(screen.queryByRole("dialog")).toBeNull();

    act(() => void window.dispatchEvent(new Event("appinstalled")));
    expect(screen.getByRole("status")).toHaveTextContent(
        "VeryPlace is installed",
    );
});

test("without an offer of the browser, the same button shows the steps", async () => {
    render(<InstallArea device="computer" />);

    await press("Install VeryPlace");

    expect(screen.getByRole("dialog")).toHaveTextContent("address bar");
});

test("on an iPhone, the button only promises to show how", async () => {
    vi.spyOn(navigator, "userAgent", "get").mockReturnValue("iPhone");
    render(<InstallArea device="iphone" />);

    await press("Show me how to install it");

    expect(screen.getByRole("dialog")).toHaveTextContent("Add to Home Screen");
});
