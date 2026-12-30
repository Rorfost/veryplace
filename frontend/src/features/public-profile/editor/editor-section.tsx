type EditorSectionProps = {
    title: string;
    help: string;
    children: React.ReactNode;
};

/** One part of the editor, with its name and a short text. */
export function EditorSection({ title, help, children }: EditorSectionProps) {
    return (
        <section className="border-t pt-8">
            <h2 className="font-display text-xl font-bold tracking-tight">
                {title}
            </h2>
            <p className="mt-1.5 mb-5 text-pretty text-muted-foreground">
                {help}
            </p>
            {children}
        </section>
    );
}
