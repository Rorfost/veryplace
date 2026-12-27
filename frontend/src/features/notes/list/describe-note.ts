import { toDayName } from "@/lib/day-name";
import type { NotePreview } from "../queries";

/** What the list shows. Without a title, the first line of the text takes its place. */
export function describeNote({
    title,
    preview,
}: Pick<NotePreview, "title" | "preview">) {
    const lines = preview
        .split("\n")
        .map((line) => line.trim())
        .filter((line) => line !== "");

    const name = title ?? lines.shift() ?? "Empty note";

    return { name, text: lines.join(" ") };
}

/** Such as "14:05" for today, and "Yesterday" or "23 January" before. */
export function toShortMoment(date: string, now: number) {
    const day = toDayName(date, now);

    return day === "Today"
        ? new Date(date).toLocaleTimeString("en-GB", { timeStyle: "short" })
        : day;
}
