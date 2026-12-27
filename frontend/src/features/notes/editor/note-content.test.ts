import { expect, test } from "vitest";
import { isSameContent } from "./compare-content";
import { emptyContent, type NoteContent, plainTextOf } from "./note-content";

const paragraph = (text: string, ...marks: NoteContent["marks"] & object) => ({
    type: "paragraph",
    content: [{ type: "text", text, ...(marks.length > 0 && { marks }) }],
});

const doc = (...content: NoteContent[]) => ({ type: "doc", content });

test("the plain text has each paragraph on its own line", () => {
    const content = doc(
        { ...paragraph("Trip"), type: "heading", attrs: { level: 1 } },
        {
            type: "taskList",
            content: [
                {
                    type: "taskItem",
                    attrs: { checked: true },
                    content: [paragraph("Passport")],
                },
                { type: "taskItem", content: [paragraph("Tickets")] },
            ],
        },
        { type: "horizontalRule" },
        {
            type: "paragraph",
            content: [
                { type: "text", text: "Meet " },
                { type: "text", text: "at 9", marks: [{ type: "bold" }] },
                { type: "hardBreak" },
                { type: "text", text: "sharp" },
            ],
        },
    );

    expect(plainTextOf(content)).toBe(
        "Trip\nPassport\nTickets\nMeet at 9\nsharp",
    );
    expect(plainTextOf(emptyContent)).toBe("");
});

test("a text from the backend is the same, although it has fewer details", () => {
    const link = (attrs: object) => ({ type: "link", attrs });
    const fromEditor = link({
        href: "https://example.com",
        target: "_blank",
        rel: "noopener noreferrer nofollow",
        class: null,
        title: null,
    });
    const fromBackend = link({ href: "https://example.com" });

    expect(
        isSameContent(
            doc(paragraph("Goa", fromEditor)),
            doc(paragraph("Goa", fromBackend)),
        ),
    ).toBe(true);
    expect(
        isSameContent(doc(paragraph("Goa", fromEditor)), doc(paragraph("Goa"))),
    ).toBe(false);
    expect(isSameContent(doc(paragraph("a")), doc(paragraph("b")))).toBe(false);
});
