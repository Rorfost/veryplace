import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, expect, test } from "vitest";
import { installVisibleArea } from "@/test/visible-area";
import { ShareExample } from "./share-example";

beforeEach(() => {
    installVisibleArea();
});

function openPage() {
    render(<ShareExample />);

    return userEvent.setup();
}

test("the name of the link only keeps letters, numbers and hyphens", async () => {
    const user = openPage();
    const input = screen.getByRole("textbox", {
        name: "Name of the example link",
    });

    await user.clear(input);
    await user.type(input, "My Wi-Fi!");

    expect(input).toHaveValue("my-wi-fi-");
    expect(
        screen.getByText("veryplace.example/s/asha/my-wi-fi-"),
    ).toBeVisible();
});

test("the other person sees what each rule does", async () => {
    const user = openPage();

    await user.click(screen.getByRole("button", { name: "Show it" }));
    expect(screen.getByText("mango-lassi-42")).toBeVisible();

    await user.click(
        screen.getByRole("switch", { name: /Ask for a password/ }),
    );
    expect(screen.queryByText("mango-lassi-42")).not.toBeInTheDocument();
    expect(screen.getByText("This secret needs a password")).toBeVisible();

    await user.click(screen.getByRole("switch", { name: /Link is on/ }));
    expect(screen.getByText("This link is turned off")).toBeVisible();
});
