import { Button } from "@/components/ui/button";

type NothingHereProps = { text: string; action: string; onAction: () => void };

/** In place of a list when a filter or a search leaves nothing. */
export function NothingHere({ text, action, onAction }: NothingHereProps) {
    return (
        <div className="flex flex-col items-start gap-4 px-3">
            <p
                role="status"
                className="max-w-full text-pretty wrap-anywhere text-muted-foreground"
            >
                {text}
            </p>
            <Button variant="outline" size="sm" onClick={onAction}>
                {action}
            </Button>
        </div>
    );
}
