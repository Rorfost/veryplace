import { MainHeading } from "@/components/main-heading";
import { CopyButton } from "@/components/ui/copy-button";

type OpenedSheetProps = {
    title: string;
    /** What the button copies. */
    content: string;
    copyLabel: string;
    /** Below the title, when the visitor has to know it first. */
    warning?: string;
    /** Before the button that copies. */
    action?: React.ReactNode;
    /** The content in its own look. */
    children: React.ReactNode;
};

/** Something that opened on this page, such as a text. It takes the place of the button or the form. */
export function OpenedSheet({
    title,
    content,
    copyLabel,
    warning,
    action,
    children,
}: OpenedSheetProps) {
    return (
        <article className="flex w-full max-w-3xl flex-col gap-6">
            <div className="flex flex-col gap-3">
                <div className="flex flex-wrap items-center justify-between gap-x-6 gap-y-4">
                    <MainHeading
                        takesFocus
                        className="min-w-0 flex-[1_1_16rem] text-3xl wrap-anywhere sm:text-4xl"
                    >
                        {title}
                    </MainHeading>

                    <div className="flex flex-wrap gap-3">
                        {action}
                        <CopyButton text={content} label={copyLabel} />
                    </div>
                </div>

                {warning && (
                    <p className="max-w-prose text-lg text-pretty text-muted-foreground">
                        {warning}
                    </p>
                )}
            </div>

            {children}

            <WrittenBySomeone />
        </article>
    );
}

/** Below everything from a stranger, so nobody thinks that it comes from us. */
export function WrittenBySomeone() {
    return (
        <p className="max-w-prose text-pretty text-muted-foreground">
            Someone shared this with VeryPlace. We did not write or check it.
        </p>
    );
}

type SheetTextProps = {
    /** For something that must stay exactly as it is, because browsers can translate a page. */
    isExact?: boolean;
    children: string;
};

/** Normal words on their sheet. With "auto", a text in Arabic or Hebrew starts on the right. */
export function SheetText({ isExact, children }: SheetTextProps) {
    return (
        <p
            dir="auto"
            translate={isExact ? "no" : undefined}
            className="rounded-xl border bg-card p-5 text-lg wrap-anywhere whitespace-pre-wrap sm:p-7"
        >
            {children}
        </p>
    );
}
