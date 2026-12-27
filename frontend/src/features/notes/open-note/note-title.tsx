import { cn } from "cn";

/** The same limit as in the backend. */
const MAX_LENGTH = 200;

type NoteTitleProps = {
    value: string;
    onChange: (title: string) => void;
    /** After Enter or the arrow down. */
    onContinue: () => void;
};

/** The title of a note. It is one line of text, and gets more lines on the screen when it is long. */
export function NoteTitle({ value, onChange, onContinue }: NoteTitleProps) {
    function handleKeyDown(event: React.KeyboardEvent<HTMLTextAreaElement>) {
        const { key, nativeEvent, currentTarget } = event;
        const isAtTheEnd = currentTarget.selectionStart === value.length;

        // Enter can also choose a word, for example while somebody writes in Hindi.
        if (nativeEvent.isComposing) {
            return;
        }

        if (key === "Enter" || (key === "ArrowDown" && isAtTheEnd)) {
            event.preventDefault();
            onContinue();
        }
    }

    return (
        <div className="grid">
            {/* It makes the place as high as the text, and the real one fills it. */}
            <span
                aria-hidden="true"
                className={cn(titleLook, "invisible whitespace-pre-wrap")}
            >
                {value || " "}
            </span>

            <textarea
                rows={1}
                dir="auto"
                aria-label="Title"
                placeholder="Title"
                autoComplete="off"
                maxLength={MAX_LENGTH}
                value={value}
                onChange={(event) =>
                    onChange(event.target.value.replace(/\s*\n\s*/g, " "))
                }
                onKeyDown={handleKeyDown}
                className={cn(
                    titleLook,
                    "resize-none overflow-hidden bg-transparent outline-none placeholder:text-muted-foreground/70",
                )}
            />
        </div>
    );
}

const titleLook =
    "col-start-1 row-start-1 min-w-0 font-display text-2xl font-bold tracking-tight wrap-anywhere md:text-3xl";
