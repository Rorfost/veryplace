import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { someText } from "@/test/some-text";
import type { TextPreview } from "./queries";
import { TextsScreen } from "./texts-screen";

const { content, ...commonParts } = someText;

const text = (changes: Partial<TextPreview> = {}): TextPreview => ({
    ...commonParts,
    preview: content,
    ...changes,
});

const page = (items: TextPreview[], nextCursor: string | null = null) => ({
    status: 200,
    body: { items, nextCursor },
});

function openTexts() {
    render(<TextsScreen />, { wrapper: QueryProvider });

    return userEvent.setup();
}

test("each row has the title, or else the first line of the text", async () => {
    fakeBackend(
        page([
            text({ id: "1", openCount: 2 }),
            text({ id: "2", title: null, preview: "\n\nHello Asha,\nhow…" }),
            text({ id: "3", title: null, preview: "\n\n" }),
        ]),
    );
    openTexts();

    const [first, second, third] = await screen.findAllByRole("listitem");

    expect(
        within(first).getByRole("link", { name: "Packing list" }),
    ).toHaveAttribute("href", "/texts/1");
    expect(first).toHaveTextContent("veryplace.example/s/t3xt9abc");
    expect(first).toHaveTextContent("2 opens");
    expect(
        within(second).getByRole("link", { name: "Hello Asha," }),
    ).toBeVisible();
    expect(
        within(third).getByRole("link", { name: "Text without a title" }),
    ).toBeVisible();
});

test("without texts, there is one button for the first one", async () => {
    fakeBackend(page([]));
    openTexts();

    expect(
        await screen.findByRole("link", { name: "New text" }),
    ).toHaveAttribute("href", "/texts/new");
    expect(screen.queryByRole("list")).toBeNull();
});

test("loads older texts", async () => {
    const requests = fakeBackend(
        page([text({ id: "1" })], "next"),
        page([text({ id: "2" })]),
    );
    const user = openTexts();

    await user.click(await screen.findByRole("button", { name: "Show older" }));

    await waitFor(() =>
        expect(screen.getByText("That is everything.")).toHaveFocus(),
    );
    expect(screen.getAllByRole("listitem")).toHaveLength(2);
    expect(requests[1].path).toBe("/texts?cursor=next");
});

test("can try again when the texts do not load", async () => {
    fakeBackend(
        { status: 400, body: { code: "BAD_REQUEST", detail: "No." } },
        page([text()]),
    );
    const user = openTexts();

    expect(
        await screen.findByText("We could not load your texts"),
    ).toBeVisible();
    await user.click(screen.getByRole("button", { name: "Try again" }));

    expect(await screen.findByRole("listitem")).toBeVisible();
});
