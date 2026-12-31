import { isSafeAddress } from "@/features/notes/editor/link-address";
import type { NoteContent } from "@/features/notes/editor/note-content";
import { NotePicture } from "@/features/notes/editor/pictures/note-picture";

type NoteReaderProps = {
    content: NoteContent;
    /** Where the pictures are. Their ID comes behind it. */
    picturesAddress: string;
};

/**
 * Shows the text of a note without the editor, so the page of a visitor stays small. It knows only
 * the parts below. Everything else, such as HTML in the text, stays normal words.
 */
export function NoteReader({ content, picturesAddress }: NoteReaderProps) {
    return (
        <div className="note-text">
            <Blocks of={content} picturesAddress={picturesAddress} />
        </div>
    );
}

type BlocksProps = { of: NoteContent; picturesAddress: string };

const Blocks = ({ of, picturesAddress }: BlocksProps) =>
    of.content?.map((block, index) => (
        <Block key={index} block={block} picturesAddress={picturesAddress} />
    ));

type BlockProps = { block: NoteContent; picturesAddress: string };

function Block({ block, picturesAddress }: BlockProps) {
    const inside = <Blocks of={block} picturesAddress={picturesAddress} />;

    switch (block.type) {
        case "paragraph":
            // An empty line needs something inside, or it has no height.
            return (
                <p dir="auto">
                    {block.content ? <Words of={block} /> : <br />}
                </p>
            );

        case "heading":
            return <Heading block={block} />;

        case "bulletList":
            return <ul>{inside}</ul>;

        case "orderedList":
            return <ol start={block.attrs?.start ?? 1}>{inside}</ol>;

        case "listItem":
            return <li>{inside}</li>;

        case "taskList":
            return <ul data-type="taskList">{inside}</ul>;

        case "taskItem":
            return <TaskItem block={block}>{inside}</TaskItem>;

        case "blockquote":
            return <blockquote>{inside}</blockquote>;

        case "codeBlock":
            return (
                // The reader moves long lines sideways, also with the arrow keys.
                <pre
                    tabIndex={0}
                    role="region"
                    aria-label="Code"
                    translate="no"
                >
                    <code>
                        <Words of={block} />
                    </code>
                </pre>
            );

        case "horizontalRule":
            return <hr />;

        case "picture":
            return (
                <NotePicture block={block} picturesAddress={picturesAddress} />
            );

        default:
            return null;
    }
}

/** The title of the note is the first heading of the page, so the ones inside come below it. */
function Heading({ block }: { block: NoteContent }) {
    const level = block.attrs?.level ?? 1;
    const Tag = `h${level}` as "h1" | "h2" | "h3";

    return (
        <Tag dir="auto" aria-level={level + 1}>
            <Words of={block} />
        </Tag>
    );
}

type TaskItemProps = { block: NoteContent; children: React.ReactNode };

function TaskItem({ block, children }: TaskItemProps) {
    const isDone = block.attrs?.checked === true;

    return (
        <li data-checked={isDone}>
            <label>
                <input
                    type="checkbox"
                    aria-label={isDone ? "Done" : "Not done"}
                    checked={isDone}
                    disabled
                    readOnly
                />
            </label>
            <div>{children}</div>
        </li>
    );
}

function Words({ of }: { of: NoteContent }) {
    return toRuns(of.content ?? []).map(({ address, parts }, index) => {
        const words = parts.map((part, index) => (
            <Part key={index} part={part} />
        ));

        return address ? (
            <SafeLink
                key={index}
                address={address}
                text={parts.map(({ text }) => text).join("")}
            >
                {words}
            </SafeLink>
        ) : (
            <span key={index}>{words}</span>
        );
    });
}

type Run = { address?: string; parts: NoteContent[] };

/** Puts the words of one link together, because one bold word cuts a link into pieces. */
function toRuns(parts: NoteContent[]) {
    const runs: Run[] = [];

    for (const part of parts) {
        const address = part.marks?.find(({ type }) => type === "link")?.attrs
            ?.href;
        const last = runs.at(-1);

        if (last && last.address === address) {
            last.parts.push(part);
        } else {
            runs.push({ address, parts: [part] });
        }
    }

    return runs;
}

function Part({ part }: { part: NoteContent }) {
    if (part.type === "hardBreak") {
        return <br />;
    }

    return (part.marks ?? []).reduce<React.ReactNode>(
        (words, { type }) => withMark(type, words),
        part.text,
    );
}

function withMark(mark: string, words: React.ReactNode) {
    switch (mark) {
        case "bold":
            return <strong>{words}</strong>;

        case "italic":
            return <em>{words}</em>;

        case "underline":
            return <u>{words}</u>;

        case "strike":
            return <s>{words}</s>;

        case "code":
            return <code>{words}</code>;

        default:
            return words;
    }
}

type SafeLinkProps = {
    address: string;
    text: string;
    children: React.ReactNode;
};

/** A stranger wrote the note, so the words of a link can hide where it goes. Then the page says it. */
function SafeLink({ address, text, children }: SafeLinkProps) {
    if (!isSafeAddress(address)) {
        return children;
    }

    const website = /^https?:/i.test(address) ? hostOf(address) : undefined;
    const isHidden = website && !text.toLowerCase().includes(website);

    return (
        <>
            <a
                href={address}
                target="_blank"
                rel="noopener noreferrer nofollow"
            >
                {children}
                <span className="sr-only"> (new tab)</span>
            </a>
            {isHidden && (
                <span className="text-muted-foreground"> ({website})</span>
            )}
        </>
    );
}

function hostOf(address: string) {
    try {
        return new URL(address).host.replace(/^www\./, "");
    } catch {
        return undefined;
    }
}
