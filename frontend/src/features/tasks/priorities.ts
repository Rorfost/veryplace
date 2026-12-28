import type { Priority } from "./queries";

/** The most important one first. */
export const priorities: {
    priority: Priority;
    name: string;
    /** The color of its flag. The name is always next to it. */
    look: string;
}[] = [
    { priority: "HIGH", name: "High", look: "fill-current text-error" },
    { priority: "MEDIUM", name: "Medium", look: "fill-current text-warning" },
    { priority: "LOW", name: "Low", look: "fill-current text-info" },
    { priority: "NONE", name: "No priority", look: "text-muted-foreground" },
];

export const findPriority = (wanted: Priority) =>
    priorities.find(({ priority }) => priority === wanted)!;

export const isPriority = (text?: string): text is Priority =>
    priorities.some(({ priority }) => priority === text);
