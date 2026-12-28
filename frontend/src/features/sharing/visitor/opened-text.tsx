import type { OpenedItem } from "./open-shared-item";
import { OpenedSheet, SheetText } from "./opened-sheet";

type OpenedTextProps = {
    text: NonNullable<OpenedItem["text"]>;
};

/** A text that somebody shared. It is only text: nothing in it can become a part of our page. */
export function OpenedText({ text }: OpenedTextProps) {
    const isCode = text.format === "CODE";

    return (
        <OpenedSheet
            title={text.title ?? "Shared text"}
            content={text.content}
            copyLabel={isCode ? "Copy code" : "Copy text"}
        >
            {isCode ? (
                <Code>{text.content}</Code>
            ) : (
                <SheetText>{text.content}</SheetText>
            )}
        </OpenedSheet>
    );
}

/** Long lines stay whole, and the reader moves them sideways. This also works with the arrow keys. */
function Code({ children }: { children: string }) {
    return (
        <pre
            tabIndex={0}
            role="region"
            aria-label="Code"
            translate="no"
            className="overflow-x-auto rounded-xl border bg-card p-5 font-mono text-sm leading-relaxed [tab-size:4] focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring sm:p-7"
        >
            <code>{children}</code>
        </pre>
    );
}
