import { toDayName } from "@/lib/day-name";
import type { NotePreview } from "../queries";

/**
 * What the list shows. Without a title, the first line of the text takes its place. After a search,
 * it shows the place of the found word, unless that is at the start of the text.
 */
export function describeNote({
    title,
    preview,
    found,
}: Pick<NotePreview, "title" | "preview"> & { found?: string | null }) {
    const lines = toLines(preview);
    const name = title ?? lines.shift() ?? "Empty note";
    const isFoundLater = found?.startsWith("…");

    return { name, text: (isFoundLater ? toLines(found!) : lines).join(" ") };
}

const toLines = (text: string) =>
    text
        .split("\n")
        .map((line) => line.trim())
        .filter((line) => line !== "");

/** Such as "14:05" for today, and "Yesterday" or "23 January" before. */
export function toShortMoment(date: string, now: number) {
    const day = toDayName(date, now);

    return day === "Today"
        ? new Date(date).toLocaleTimeString("en-GB", { timeStyle: "short" })
        : day;
}
