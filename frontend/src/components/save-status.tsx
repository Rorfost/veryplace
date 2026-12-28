import { CheckIcon, CloudOffIcon } from "lucide-react";

type SaveStatusProps = { status: "saved" | "saving" | "not saved" };

/** For a text that saves by itself. */
export function SaveStatus({ status }: SaveStatusProps) {
    return (
        <p className="flex h-9 shrink-0 items-center gap-1.5 px-2 text-sm text-muted-foreground">
            {status === "saving" && "Saving…"}

            {status === "saved" && (
                <>
                    <CheckIcon aria-hidden="true" className="size-4" />
                    Saved
                </>
            )}

            {status === "not saved" && (
                <>
                    <CloudOffIcon
                        aria-hidden="true"
                        className="size-4 text-warning"
                    />
                    Not saved
                </>
            )}
        </p>
    );
}
