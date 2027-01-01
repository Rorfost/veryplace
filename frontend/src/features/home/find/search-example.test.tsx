import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, expect, test } from "vitest";
import { installVisibleArea } from "@/test/visible-area";
import { SearchExample } from "./search-example";

let scrollTo: (target: Element) => void;

beforeEach(() => {
    scrollTo = installVisibleArea();
});

function openPage() {
    render(<SearchExample />);

    return screen.getByRole("textbox");
}

test("the search looks through all kinds of things", async () => {
    const user = userEvent.setup();
    const input = openPage();

    await user.type(input, " RENT ");

    expect(screen.getByText("4 results")).toBeVisible();
    expect(screen.getByRole("list")).toHaveTextContent("rent-agreement.pdf");
    expect(screen.getByRole("list")).toHaveTextContent("Pay the rent");
});

test("a word that is nowhere shows a hint", async () => {
    const user = userEvent.setup();
    const input = openPage();

    await user.type(input, "zebra");

    expect(
        screen.getByText("Nothing found. Try a shorter word."),
    ).toBeVisible();
});

test("a word below the input is searched with one click", async () => {
    const user = userEvent.setup();
    const input = openPage();

    await user.click(screen.getByRole("button", { name: "podcast" }));

    expect(input).toHaveValue("podcast");
    expect(screen.getByText("3 results")).toBeVisible();
});

test("it types the first word by itself when the user sees it", async () => {
    const input = openPage();

    scrollTo(input.closest("label")!);

    await waitFor(() => expect(input).toHaveValue("photo"), { timeout: 3000 });
});

test("it never types into the text of the user", async () => {
    const user = userEvent.setup();
    const input = openPage();

    scrollTo(input.closest("label")!);
    await user.type(input, "mum");
    await new Promise((resolve) => setTimeout(resolve, 1200));

    expect(input).toHaveValue("mum");
});
