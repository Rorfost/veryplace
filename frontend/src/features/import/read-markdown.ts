import { isSafeAddress } from "@/features/notes/editor/link-address";
import type { NoteContent } from "@/features/notes/editor/note-content";

/**
 * Turns Markdown into the text of a note. It knows the parts that a note can have. Everything else
 * stays as normal words, so nothing is lost. A picture leaves only its description.
 */
export function readMarkdown(text: string): NoteContent {
    const lines = text
        .replace(/\r\n?/g, "\n")
        .replace(/\t/g, "    ")
        .split("\n");
    const blocks = readBlocks(lines);

    return {
        type: "doc",
        content: blocks.length > 0 ? blocks : [{ type: "paragraph" }],
    };
}

const FENCE = /^ {0,3}(```+|~~~+)/;
const HEADING = /^ {0,3}(#{1,6})\s+(.*?)\s*#*$/;
const LINE = /^ {0,3}([-*_])( *\1){2,} *$/;
const QUOTE = /^ {0,3}> ?/;
const ITEM = /^( *)([-*+]|\d{1,9}[.)])\s+(.*)$/;
const TASK = /^\[([ xX])\]\s+(.*)$/;

function readBlocks(lines: string[]): NoteContent[] {
    const blocks: NoteContent[] = [];
    let index = 0;

    /** Takes lines as long as they belong to the block. */
    function takeWhile(belongs: (line: string) => boolean) {
        const start = index;

        while (index < lines.length && belongs(lines[index])) {
            index++;
        }

        return lines.slice(start, index);
    }

    while (index < lines.length) {
        const line = lines[index];
        const heading = HEADING.exec(line);
        const fence = FENCE.exec(line);

        if (!line.trim()) {
            index++;
        } else if (fence) {
            index++;
            const code = takeWhile((next) => !next.trim().startsWith(fence[1]));
            index++;
            blocks.push({ type: "codeBlock", ...withText(code.join("\n")) });
        } else if (heading) {
            index++;
            blocks.push({
                type: "heading",
                attrs: { level: Math.min(3, heading[1].length) },
                ...withWords(heading[2]),
            });
        } else if (LINE.test(line)) {
            index++;
            blocks.push({ type: "horizontalRule" });
        } else if (QUOTE.test(line)) {
            const quote = takeWhile((next) => QUOTE.test(next));
            const inside = readBlocks(
                quote.map((next) => next.replace(QUOTE, "")),
            );
            blocks.push({
                type: "blockquote",
                content: inside.length > 0 ? inside : [{ type: "paragraph" }],
            });
        } else if (ITEM.test(line)) {
            const indent = ITEM.exec(line)![1].length;
            const list = takeWhile(
                (next) =>
                    !next.trim() ||
                    ITEM.test(next) ||
                    next.search(/\S/) > indent,
            );
            blocks.push(...readLists(list, indent));
        } else {
            const words = takeWhile(
                (next) =>
                    next.trim() !== "" &&
                    ![FENCE, HEADING, LINE, QUOTE, ITEM].some((other) =>
                        other.test(next),
                    ),
            );
            blocks.push(toParagraph(words));
        }
    }

    return blocks;
}

type Item = { kind: string; checked: boolean; start: number; lines: string[] };

/** Items of one level. What stands further to the right belongs to the item above it. */
function readLists(lines: string[], indent: number): NoteContent[] {
    const items: Item[] = [];

    for (const line of lines) {
        const item = ITEM.exec(line);

        if (!item || (item[1].length > indent + 1 && items.length > 0)) {
            items.at(-1)?.lines.push(line);
            continue;
        }

        const task = TASK.exec(item[3]);
        const isNumbered = /^\d/.test(item[2]);

        items.push({
            kind: task ? "taskList" : isNumbered ? "orderedList" : "bulletList",
            checked: task?.[1].toLowerCase() === "x",
            start: parseInt(item[2], 10) || 1,
            lines: [task ? task[2] : item[3]],
        });
    }

    const lists: NoteContent[] = [];

    for (const { kind, checked, start, lines } of items) {
        const [first, ...others] = lines;
        const content = [
            toParagraph([first]),
            ...readBlocks(withoutIndent(others)),
        ];
        const item: NoteContent =
            kind === "taskList"
                ? { type: "taskItem", attrs: { checked }, content }
                : { type: "listItem", content };
        const last = lists.at(-1);

        if (last?.type === kind) {
            last.content!.push(item);
        } else {
            lists.push({
                type: kind,
                ...(kind === "orderedList" && { attrs: { start } }),
                content: [item],
            });
        }
    }

    return lists;
}

function withoutIndent(lines: string[]) {
    const indents = lines
        .filter((line) => line.trim())
        .map((line) => line.search(/\S/));
    const least = Math.min(...indents, Infinity);

    return lines.map((line) => line.slice(least === Infinity ? 0 : least));
}

/** Every line stays a line, because most people write their notes like that. */
function toParagraph(lines: string[]): NoteContent {
    const content = lines.flatMap((line, index) => [
        ...(index > 0 ? [{ type: "hardBreak" }] : []),
        ...readWords(line.trim()),
    ]);

    return { type: "paragraph", ...(content.length > 0 && { content }) };
}

const withWords = (text: string) => {
    const content = readWords(text);

    return content.length > 0 ? { content } : {};
};

const withText = (text: string) =>
    text ? { content: [{ type: "text", text }] } : {};

type Mark = NonNullable<NoteContent["marks"]>[number];

/** Such as **bold**. The first one that fits counts, and its words can have more inside. */
const FORMATS: [RegExp, string][] = [
    [/\*\*(?=\S)(.+?)(?<=\S)\*\*(?!\*)/, "bold"],
    [/(?<![\p{L}\d_])__(?=\S)(.+?)(?<=\S)__(?![\p{L}\d_])/u, "bold"],
    [/~~(?=\S)(.+?)(?<=\S)~~/, "strike"],
    [/\*(?=[^\s*])(.+?)(?<=[^\s*])\*/, "italic"],
    [/(?<![\p{L}\d_])_(?=[^\s_])(.+?)(?<=[^\s_])_(?![\p{L}\d_])/u, "italic"],
];

const CODE = /(`+)(.+?)\1/;
const PICTURE = /!\[([^\]]*)\]\([^)]*\)/;
const LINK = /\[([^\]]+)\]\(<?([^\s)>]+)>?(?:\s+"[^"]*")?\)/;

function readWords(text: string, marks: Mark[] = []): NoteContent[] {
    if (!text) {
        return [];
    }

    type Found = { match: RegExpExecArray; make: () => NoteContent[] };
    const found: Found[] = [];

    function look(
        pattern: RegExp,
        make: (match: RegExpExecArray) => NoteContent[],
    ) {
        const match = pattern.exec(text);

        if (match) {
            found.push({ match, make: () => make(match) });
        }
    }

    // In code, nothing else counts. The editor allows no other format there.
    look(CODE, ([, , code]) => toText(code.trim() || code, [{ type: "code" }]));
    look(PICTURE, ([, description]) => toText(description, marks));
    look(LINK, ([whole, words, href]) =>
        isSafeAddress(href)
            ? readWords(words, [...marks, { type: "link", attrs: { href } }])
            : toText(whole, marks),
    );

    for (const [pattern, type] of FORMATS) {
        look(pattern, ([, words]) => readWords(words, [...marks, { type }]));
    }

    const first = found.sort(
        (one, other) => one.match.index - other.match.index,
    )[0];

    if (!first) {
        return toText(text, marks);
    }

    const { index, 0: whole } = first.match;

    return [
        ...toText(text.slice(0, index), marks),
        ...first.make(),
        ...readWords(text.slice(index + whole.length), marks),
    ];
}

/** A line before a letter such as * says that it is only this letter. */
const toText = (text: string, marks: Mark[]): NoteContent[] =>
    text
        ? [
              {
                  type: "text",
                  text: text.replace(/\\([\\`*_{}[\]()#+\-.!~>])/g, "$1"),
                  ...(marks.length > 0 && { marks }),
              },
          ]
        : [];
