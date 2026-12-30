import { expect, test } from "vitest";
import { plainTextOf } from "@/features/notes/editor/note-content";
import { isBookmarkFile, readBookmarks } from "./read-bookmarks";
import { readMarkdown } from "./read-markdown";
import { readNote } from "./read-notes";

/** Every browser gives a file this field, and this one here does not. */
function fileCalled(name: string) {
    return Object.assign(new File([], name), { webkitRelativePath: "" });
}

const CHROME = `<!DOCTYPE NETSCAPE-Bookmark-file-1>
<META HTTP-EQUIV="Content-Type" CONTENT="text/html; charset=UTF-8">
<TITLE>Bookmarks</TITLE>
<H1>Bookmarks</H1>
<DL><p>
    <DT><H3 ADD_DATE="1" PERSONAL_TOOLBAR_FOLDER="true">Bookmarks bar</H3>
    <DL><p>
        <DT><A HREF="https://news.example/" ADD_DATE="1">News &amp; more</A>
        <DT><H3 ADD_DATE="1">Goa trip</H3>
        <DL><p>
            <DT><A HREF="https://trains.example/goa">Trains</A>
            <DD>Every train to Goa
            <DT><A HREF="javascript:alert(1)">A program</A>
            <DT><H3>Food</H3>
            <DL><p>
                <DT><A HREF="https://food.example/">Best fish</A>
            </DL><p>
        </DL><p>
        <DT><A HREF="https://news.example/">The same again</A>
    </DL><p>
</DL><p>`;

test("every folder of a browser becomes a group, and its own folders do not", () => {
    expect(isBookmarkFile(CHROME)).toBe(true);
    expect(readBookmarks(CHROME)).toEqual([
        {
            name: "Goa trip",
            bookmarks: [
                {
                    url: "https://trains.example/goa",
                    title: "Trains",
                    description: "Every train to Goa",
                },
            ],
        },
        {
            name: "Food",
            bookmarks: [{ url: "https://food.example/", title: "Best fish" }],
        },
        {
            name: undefined,
            bookmarks: [{ url: "https://news.example/", title: "News & more" }],
        },
    ]);
});

test("reads the format of Markdown", () => {
    const { content } = readMarkdown(
        [
            "# Dal",
            "Cook it **very *slowly***,",
            "see [the video](https://food.example/dal) or [this](javascript:alert(1)).",
            "",
            "- [x] Lentils",
            "- [ ] Salt",
            "    - only a little",
            "",
            "3. Wash",
            "4. Cook",
            "",
            "> Best with rice",
            "",
            "```",
            "a *b*",
            "```",
            "---",
        ].join("\n"),
    );

    expect(content!.map(({ type }) => type)).toEqual([
        "heading",
        "paragraph",
        "taskList",
        "orderedList",
        "blockquote",
        "codeBlock",
        "horizontalRule",
    ]);

    const [, words, tasks, steps, , code] = content!;
    expect(words.content).toContainEqual({
        type: "text",
        text: "slowly",
        marks: [{ type: "bold" }, { type: "italic" }],
    });
    expect(words.content).toContainEqual({
        type: "text",
        text: "the video",
        marks: [{ type: "link", attrs: { href: "https://food.example/dal" } }],
    });
    // A dangerous address stays as words, so everybody sees it.
    expect(plainTextOf(words)).toContain("[this](javascript:alert(1))");
    expect(tasks.content!.map(({ attrs }) => attrs!.checked)).toEqual([
        true,
        false,
    ]);
    expect(tasks.content![1].content![1].type).toBe("bulletList");
    expect(steps.attrs).toEqual({ start: 3 });
    expect(plainTextOf(code)).toBe("a *b*");
});

test("names with a line below and strange endings stay as they are", () => {
    const text = "my_long_name and 2 * 3 * 4 and **open";

    expect(plainTextOf(readMarkdown(text))).toBe(text);
});

test("the same file always gets the same ID, so nobody has it twice", async () => {
    const file = fileCalled("Dal.md");
    const note = await readNote("asha", file, "# Dal\n\nLentils");

    expect(note).toMatchObject({ title: "Dal", folder: undefined });
    expect(plainTextOf(note!.content)).toBe("Lentils");
    expect(note!.id).toMatch(/^[\da-f]{8}-[\da-f]{4}-8[\da-f]{3}-[89ab]/);
    expect((await readNote("asha", file, "# Dal\n\nLentils"))!.id).toBe(
        note!.id,
    );
    expect((await readNote("ravi", file, "# Dal\n\nLentils"))!.id).not.toBe(
        note!.id,
    );
    expect(await readNote("asha", file, " \n ")).toBe(undefined);
});

test("a page keeps its format and loses its programs and pictures", async () => {
    const note = await readNote(
        "asha",
        fileCalled("Trip.html"),
        '<body><h2>Day 1</h2><script>steal()</script><p>By <b>train</b></p><img src="https://spy.example/a.png"></body>',
    );

    expect(JSON.stringify(note!.content)).not.toMatch(/steal|spy/);
    expect(note!.content.content!.map(({ type }) => type)).toEqual([
        "heading",
        "paragraph",
    ]);
});
