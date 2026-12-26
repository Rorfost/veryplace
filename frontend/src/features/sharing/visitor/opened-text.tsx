import { MainHeading } from "@/components/main-heading";
import type { OpenedItem } from "./open-shared-item";

type OpenedTextProps = {
    text: NonNullable<OpenedItem["text"]>;
};

/** A text that somebody shared. It is only text: nothing in it can become a part of our page. */
export function OpenedText({ text }: OpenedTextProps) {
    return (
        <article className="flex w-full max-w-3xl flex-col gap-6">
            <MainHeading takesFocus className="text-3xl wrap-anywhere">
                {text.title ?? "Shared text"}
            </MainHeading>

            {text.format === "CODE" ? (
                <Code>{text.content}</Code>
            ) : (
                // With "auto", a text in Arabic or Hebrew starts on the right.
                <p
                    dir="auto"
                    className="text-lg wrap-anywhere whitespace-pre-wrap"
                >
                    {text.content}
                </p>
            )}
        </article>
    );
}

/** Long lines stay whole, and the reader moves them sideways. This also works with the arrow keys. */
function Code({ children }: { children: string }) {
    return (
        <pre
            tabIndex={0}
            role="region"
            aria-label="Code"
            className="overflow-x-auto rounded-xl border bg-card p-4 font-mono text-sm leading-relaxed focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring sm:p-5"
        >
            <code>{children}</code>
        </pre>
    );
}
