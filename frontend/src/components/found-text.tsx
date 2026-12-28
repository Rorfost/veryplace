/** Finds the beginning of a word, also in Hindi and Gujarati, where a vowel can be a sign of its own. */
const WORD_START = "(?<![\\p{L}\\p{M}\\p{N}])";

/** The words of a search. The backend leaves out the same signs. */
export const toWords = (search: string) =>
    search.split(/[\p{P}\p{S}\s]+/u).filter((word) => word !== "");

type FoundTextProps = {
    text: string;
    /** What the user looks for. */
    words: string[];
};

/** A text with the found words in our color for one thing. */
export function FoundText({ text, words }: FoundTextProps) {
    if (words.length === 0) {
        return text;
    }

    // With "sea" and "seaside", the longer one must be tried first.
    const longestFirst = words.toSorted((one, two) => two.length - one.length);
    const parts = text.split(
        new RegExp(`${WORD_START}(${longestFirst.join("|")})`, "giu"),
    );

    // The found words are between the other parts, so every second one.
    return parts.map((part, index) =>
        index % 2 === 1 ? (
            <mark
                key={index}
                className="rounded-[3px] bg-mark text-mark-foreground"
            >
                {part}
            </mark>
        ) : (
            part
        ),
    );
}
