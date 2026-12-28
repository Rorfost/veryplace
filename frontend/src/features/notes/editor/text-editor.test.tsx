import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import type { Editor } from "@tiptap/react";
import { useEffect, useState } from "react";
import { expect, test, vi } from "vitest";
import { installTextLayout } from "@/test/text-layout";
import { EditorText } from "./editor-text";
import { EditorTools } from "./editor-tools";
import { LinkBar } from "./link-bar";
import { LinkDialog } from "./link-dialog";
import { emptyContent, type NoteContent } from "./note-content";
import { useTextEditor } from "./use-text-editor";

installTextLayout();

const onChange = vi.fn<(content: NoteContent) => void>();
let editor: Editor;

function TestEditor({ content }: { content: NoteContent }) {
    const current = useTextEditor({ content, onChange });
    const [isLinkOpen, setIsLinkOpen] = useState(false);

    useEffect(() => {
        if (current) {
            editor = current;
        }
    }, [current]);

    if (!current) {
        return null;
    }

    const editLink = () => setIsLinkOpen(true);

    return (
        <>
            <EditorTools editor={current} onEditLink={editLink} />
            <LinkBar editor={current} onEditLink={editLink} />
            <EditorText
                editor={current}
                placeholder="Start writing"
                onEditLink={editLink}
            />
            <LinkDialog
                editor={current}
                isOpen={isLinkOpen}
                onClose={() => setIsLinkOpen(false)}
            />
        </>
    );
}

const words = (text: string, href?: string): NoteContent => ({
    type: "doc",
    content: [
        {
            type: "paragraph",
            content: [
                {
                    type: "text",
                    text,
                    ...(href && { marks: [{ type: "link", attrs: { href } }] }),
                },
            ],
        },
    ],
});

async function openEditor(content = emptyContent) {
    onChange.mockReset();
    render(<TestEditor content={content} />);
    await screen.findByRole("textbox", { name: "Text of the note" });

    return userEvent.setup();
}

const press = (name: string | RegExp) => screen.getByRole("button", { name });
const text = () => screen.getByRole("textbox", { name: "Text of the note" });

test("shows a hint until the note has a text", async () => {
    await openEditor();
    expect(screen.getByText("Start writing")).toBeVisible();
    expect(onChange).not.toHaveBeenCalled();

    editor.commands.insertContent("Trip");
    await waitFor(() =>
        expect(screen.queryByText("Start writing")).not.toBeInTheDocument(),
    );
    expect(onChange).toHaveBeenLastCalledWith(words("Trip"));
});

test("the buttons change the chosen words, and say what is on", async () => {
    const user = await openEditor(words("Trip to Goa"));
    editor.commands.setTextSelection({ from: 1, to: 5 });

    expect(press("Bold")).toHaveAttribute("aria-pressed", "false");
    await user.click(press("Bold"));

    expect(press("Bold")).toHaveAttribute("aria-pressed", "true");
    expect(text().querySelector("strong")).toHaveTextContent("Trip");

    await user.click(press("Checklist"));
    expect(press("Checklist")).toHaveAttribute("aria-pressed", "true");
    await user.click(screen.getByRole("checkbox", { name: "Trip to Goa" }));
    expect(onChange.mock.lastCall![0].content![0]).toMatchObject({
        type: "taskList",
        content: [{ type: "taskItem", attrs: { checked: true } }],
    });

    await user.click(press("Undo"));
    await user.click(press("Undo"));
    await user.click(press("Undo"));
    expect(text().querySelector("strong, input")).toBeNull();
    expect(press("Redo")).toBeEnabled();
});

test("the menus change the kind of a line", async () => {
    const user = await openEditor(words("Trip"));

    await user.click(press("Kind of text"));
    expect(
        await screen.findByRole("menuitemcheckbox", { name: "Normal text" }),
    ).toBeChecked();
    await user.click(screen.getByRole("menuitemcheckbox", { name: "Heading" }));
    expect(text().querySelector("h2")).toHaveTextContent("Trip");

    await user.click(press("More formats"));
    await user.click(
        await screen.findByRole("menuitemcheckbox", { name: "Code block" }),
    );
    expect(text().querySelector("pre code")).toHaveTextContent("Trip");
});

test("the arrow keys move between the buttons", async () => {
    const user = await openEditor();

    press("Bold").focus();
    await user.keyboard("{ArrowRight}");

    expect(press("Italic")).toHaveFocus();
});

test("adds, opens, changes and removes a link", async () => {
    const user = await openEditor(words("Trip to Goa"));
    editor.commands.setTextSelection({ from: 9, to: 12 });

    fireEvent.keyDown(text(), { key: "k", ctrlKey: true });
    const address = await screen.findByRole("textbox", { name: "Address" });

    await user.type(address, "javascript:alert(1)");
    await user.click(press("Save link"));
    expect(
        await screen.findByText("Enter an address, such as example.com."),
    ).toBeVisible();

    await user.clear(address);
    await user.type(address, "example.com/goa");
    await user.click(press("Save link"));

    const link = await waitFor(() => {
        const found = text().querySelector("a");
        expect(found).not.toBeNull();
        return found!;
    });
    expect(link).toHaveTextContent("Goa");
    expect(link).toHaveAttribute("href", "https://example.com/goa");

    const open = await screen.findByRole("link", { name: /^Open/ });
    expect(open).toHaveAttribute("href", "https://example.com/goa");
    expect(open).toHaveAttribute("rel", expect.stringContaining("noopener"));

    await user.click(press("Change the link"));
    expect(await screen.findByRole("textbox", { name: "Address" })).toHaveValue(
        "https://example.com/goa",
    );
    await user.click(press("Cancel"));

    await user.click(
        await screen.findByRole("button", { name: "Remove the link" }),
    );
    expect(text().querySelector("a")).toBeNull();
    expect(text()).toHaveTextContent("Trip to Goa");
});

test("without chosen words, the address becomes the text", async () => {
    const user = await openEditor();

    await user.click(press("Link"));
    await user.type(
        await screen.findByRole("textbox", { name: "Address" }),
        "example.com{Enter}",
    );

    await waitFor(() =>
        expect(text().querySelector("a")).toHaveAttribute(
            "href",
            "https://example.com",
        ),
    );
    expect(text()).toHaveTextContent("example.com");
});

test("a pasted page keeps its format, but nothing dangerous", async () => {
    await openEditor();

    editor.view.pasteHTML(
        `<h1 style="color:red" onclick="alert(1)">Trip</h1>
         <script>alert(1)</script><img src="x" onerror="alert(1)">
         <p>See <a href="javascript:alert(1)">this</a> and <a href="https://example.com" title="x">that</a></p>
         <h5>Small</h5>`,
        new Event("paste") as ClipboardEvent,
    );

    const json = JSON.stringify(editor.getJSON());
    expect(json).not.toMatch(/alert|script|img|style|color/);
    expect(text().querySelector("h1")).toHaveTextContent("Trip");
    expect(text().querySelectorAll("a")).toHaveLength(1);
    expect(text().querySelector("a")).toHaveTextContent("that");
});

test("a click below the last line starts a new line after a code block", async () => {
    await openEditor({
        type: "doc",
        content: [
            { type: "codeBlock", content: [{ type: "text", text: "ls" }] },
        ],
    });

    fireEvent.click(text().parentElement!.parentElement!);

    expect(editor.getJSON().content!.map(({ type }) => type)).toEqual([
        "codeBlock",
        "paragraph",
    ]);
});
