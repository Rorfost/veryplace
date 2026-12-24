/** Shows a text with the part that the user searched for in Coral. */
export function MarkedText({ text, search }: { text: string; search: string }) {
    const words = search.trim();
    const start = text.toLowerCase().indexOf(words.toLowerCase());

    if (words === "" || start === -1) {
        return text;
    }

    const end = start + words.length;

    return (
        <>
            {text.slice(0, start)}
            <mark className="rounded-[0.12em] bg-highlight px-[0.08em] text-highlight-foreground">
                {text.slice(start, end)}
            </mark>
            {text.slice(end)}
        </>
    );
}
