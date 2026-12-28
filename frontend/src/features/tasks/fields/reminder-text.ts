import { inSentence, nameOfMoment } from "@/lib/calendar-day";
import type { Due, Task } from "../queries";

type Reminder = NonNullable<Task["reminder"]>;

/** The backend reminds at this time when a task has only a day. */
const MORNING = "09:00";

type ReminderChoice = {
    kind: Exclude<Reminder["kind"], "CUSTOM">;
    name: string;
    /** The time of the email. */
    hint?: string;
};

/** The choices that a due date makes possible. */
export function reminderChoices({ time }: Due): ReminderChoice[] {
    if (!time) {
        return [
            { kind: "AT_DUE_TIME", name: "In the morning", hint: MORNING },
            { kind: "DAY_BEFORE", name: "The day before", hint: MORNING },
        ];
    }

    return [
        { kind: "AT_DUE_TIME", name: "When it is due", hint: time },
        { kind: "HOUR_BEFORE", name: "1 hour before" },
        { kind: "DAY_BEFORE", name: "1 day before" },
    ];
}

/** Such as "1 hour before", or "Tomorrow at 18:30" for a time that the user picked. */
export function nameOfReminder(
    { kind, at }: Reminder,
    due: Due | null,
    today: string,
) {
    if (kind === "CUSTOM") {
        const [date, time] = at!.split("T");

        return nameOfMoment({ date, time }, today);
    }

    const choice =
        due && reminderChoices(due).find((choice) => choice.kind === kind);

    // It is still there when the user takes the time away from the due date.
    return choice?.name ?? "At 08:00 that day";
}

/** Such as "We send you an email tomorrow at 18:30." */
export const reminderPromise = (
    moment: { date: string; time: string },
    today: string,
) => `We send you an email ${inSentence(nameOfMoment(moment, today))}.`;
