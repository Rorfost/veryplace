import { useId } from "react";

type SettingsSectionProps = {
    title: string;
    help: React.ReactNode;
    /** To give the focus to the heading when the button that had it is gone. */
    headingRef?: React.Ref<HTMLHeadingElement>;
    children: React.ReactNode;
};

/** One part of the settings, with its name and a short text. */
export function SettingsSection({
    title,
    help,
    headingRef,
    children,
}: SettingsSectionProps) {
    const id = useId();

    return (
        <section aria-labelledby={id} className="max-w-3xl">
            <h2
                ref={headingRef}
                id={id}
                tabIndex={headingRef ? -1 : undefined}
                className="w-fit rounded-sm font-display text-xl font-bold tracking-tight outline-offset-4 outline-ring focus-visible:outline-2"
            >
                {title}
            </h2>

            <p className="mt-1 max-w-prose text-pretty text-muted-foreground">
                {help}
            </p>

            <div className="mt-5">{children}</div>
        </section>
    );
}
