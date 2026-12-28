import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import type { SaveState } from "../saving/note-saver";

type NoteProblemProps = {
    state: SaveState;
    onUseNewest: () => void;
    onKeepBoth: () => void;
    onBringBack: () => void;
    isBringingBack: boolean;
};

/** Says why a text is not saved, and what the user can do. When all is fine, it shows nothing. */
export function NoteProblem({
    state,
    onUseNewest,
    onKeepBoth,
    onBringBack,
    isBringingBack,
}: NoteProblemProps) {
    switch (state.status) {
        case "waiting":
            return (
                <Problem
                    title={
                        state.needsLogin
                            ? "Log in again to save this text"
                            : "We cannot reach VeryPlace right now"
                    }
                >
                    {state.isKept
                        ? "Your text is safe in this browser, and we save it as soon as we can."
                        : "We save your text as soon as we can. Keep this page open until then."}
                </Problem>
            );

        case "refused":
            return (
                <Problem title="We could not save this text">
                    {state.message}
                </Problem>
            );

        case "changed":
            return (
                <Problem
                    title="This note changed on another device"
                    actions={
                        <>
                            <Button size="sm" onClick={onKeepBoth}>
                                Keep both
                            </Button>
                            <Button
                                size="sm"
                                variant="outline"
                                onClick={onUseNewest}
                            >
                                Use the other text
                            </Button>
                        </>
                    }
                >
                    Keep both makes a second note with the text that you see
                    here. The other text takes its place, and then this one is
                    gone.
                </Problem>
            );

        case "deleted":
            return (
                <Problem
                    title="This note was deleted"
                    actions={
                        <Button
                            size="sm"
                            loading={isBringingBack}
                            onClick={onBringBack}
                        >
                            Bring it back
                        </Button>
                    }
                >
                    Somebody deleted it on another device or in another tab.
                </Problem>
            );
    }
}

type ProblemProps = {
    title: string;
    actions?: React.ReactNode;
    children: React.ReactNode;
};

function Problem({ title, actions, children }: ProblemProps) {
    return (
        <Alert variant="warning" className="mb-6 motion-safe:animate-appear">
            <AlertTitle>{title}</AlertTitle>
            <AlertDescription>{children}</AlertDescription>

            {actions && (
                <div className="mt-2 flex flex-wrap gap-3">{actions}</div>
            )}
        </Alert>
    );
}
