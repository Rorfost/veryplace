import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { SharedItemScreen } from "./shared-item-screen";

const item = {
    kind: "NOTE",
    needsPassword: false,
    hasOpenLimit: false,
    collects: false,
    website: null,
    targetUrl: null,
    opensAt: null,
    preview: null,
    file: null,
} as const;

const text = (text: string, ...marks: object[]) => ({
    type: "text",
    text,
    marks,
});
const paragraph = (...content: object[]) => ({ type: "paragraph", content });
const linkTo = (href: string) => ({ type: "link", attrs: { href } });

async function openNote(content: object[], title: string | null = "Goa trip") {
    fakeBackend({
        status: 200,
        body: {
            targetUrl: null,
            text: null,
            encryptedText: null,
            file: null,
            note: {
                title,
                content: { type: "doc", content },
                changedAt: "2027-01-03T10:00:00Z",
                picturesAddress:
                    "/api/v1/shared-pictures/key/notes/n1/pictures/",
            },
        },
    });
    render(<SharedItemScreen link={{ code: "k7m2xq9r" }} item={item} />, {
        wrapper: QueryProvider,
    });
    await screen.findByRole("heading", { level: 1 });

    return userEvent.setup();
}

test("shows the note with its format", async () => {
    const user = await openNote([
        { type: "heading", attrs: { level: 2 }, content: [text("Packing")] },
        paragraph(text("Take "), text("sunscreen", { type: "bold" })),
        {
            type: "taskList",
            content: [
                {
                    type: "taskItem",
                    attrs: { checked: true },
                    content: [paragraph(text("Passport"))],
                },
                {
                    type: "taskItem",
                    attrs: { checked: false },
                    content: [paragraph(text("Hat"))],
                },
            ],
        },
        {
            type: "orderedList",
            attrs: { start: 3 },
            content: [
                { type: "listItem", content: [paragraph(text("Beach"))] },
            ],
        },
        { type: "codeBlock", content: [text("PNR 4711")] },
    ]);

    expect(screen.getByRole("heading", { name: "Goa trip" })).toHaveFocus();
    // It is below the title of the page.
    expect(
        screen.getByRole("heading", { name: "Packing", level: 3 }),
    ).toBeVisible();
    expect(screen.getByText("sunscreen").closest("strong")).toBeVisible();
    expect(screen.getByRole("checkbox", { name: "Done" })).toBeChecked();
    expect(screen.getByRole("checkbox", { name: "Not done" })).toBeDisabled();
    expect(screen.getByText("Beach").closest("ol")).toHaveAttribute(
        "start",
        "3",
    );
    expect(
        within(screen.getByRole("region", { name: "Code" })).getByText(
            "PNR 4711",
        ),
    ).toBeVisible();
    expect(screen.getByText("Last changed on 3 January 2027")).toBeVisible();

    await user.click(screen.getByRole("button", { name: "Copy text" }));
    expect(await navigator.clipboard.readText()).toBe(
        "Packing\nTake sunscreen\nPassport\nHat\nBeach\nPNR 4711",
    );
});

test("a link says where it goes when its words hide it", async () => {
    const hidden = linkTo("https://www.evil.example/login");
    await openNote([
        paragraph(
            text("your ", hidden),
            text("bank", hidden, { type: "bold" }),
            text(" and "),
            text("goa.example/rooms", linkTo("https://goa.example/rooms")),
        ),
    ]);

    const link = screen.getByRole("link", { name: /^your bank/ });
    expect(link).toHaveAttribute("href", "https://www.evil.example/login");
    expect(link).toHaveAttribute("rel", "noopener noreferrer nofollow");
    expect(screen.getByText("(evil.example)")).toBeVisible();
    expect(screen.queryByText("(goa.example)")).toBeNull();
});

test("nothing in the note can become a part of our page", async () => {
    await openNote([
        paragraph(
            text("<img src=x onerror=alert(1)>"),
            text("click", linkTo("javascript:alert(1)")),
        ),
        { type: "iframe", attrs: { src: "https://evil.example" } },
    ]);

    expect(screen.getByText("<img src=x onerror=alert(1)>")).toBeVisible();
    expect(screen.getByText("click")).toBeVisible();
    expect(screen.queryByRole("link", { name: /click/ })).toBeNull();
    expect(document.querySelector("iframe, img[src=x]")).toBeNull();
});

test("an empty note without a title says so", async () => {
    await openNote([{ type: "paragraph" }], null);

    expect(screen.getByRole("heading", { name: "Shared note" })).toBeVisible();
    expect(screen.getByText("This note is empty.")).toBeVisible();
});

test("shows a picture with the address of this visit", async () => {
    await openNote([
        {
            type: "picture",
            attrs: {
                pictureId: "p1",
                width: 800,
                height: 600,
                alt: "The beach",
            },
        },
    ]);

    expect(screen.getByRole("img", { name: "The beach" })).toHaveAttribute(
        "src",
        "/api/v1/shared-pictures/key/notes/n1/pictures/p1",
    );
});
