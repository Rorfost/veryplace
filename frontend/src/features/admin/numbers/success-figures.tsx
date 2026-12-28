import { countOf } from "@/lib/count-of";
import { Figures } from "../overview/figures";
import type { DailyNumbers, DayNumbers } from "./queries";

/** If people like VeryPlace enough to stay, and if we help them fast. See "How We Will Know It Works" in docs/PRD.md. */
export function SuccessFigures({ numbers }: { numbers: DailyNumbers }) {
    const { days, reports } = numbers;

    return (
        <section aria-label="Does VeryPlace work for people?">
            <Figures
                figures={[
                    {
                        name: "New users who saved or shared something on their first day",
                        ...shareOfNewUsers(days, (day) => day.startedUsers),
                    },
                    {
                        name: "New users who came back in the next 7 days",
                        ...shareOfNewUsers(days, (day) => day.returnedUsers),
                    },
                    {
                        name: "Typical time until we decide about a report",
                        value:
                            reports.typicalMinutes === null
                                ? "–"
                                : toDuration(reports.typicalMinutes),
                        detail: countOf(reports.decisions, "decision"),
                    },
                ]}
            />
        </section>
    );
}

/** Leaves out the last days, because nobody knows yet what their new users will do. */
function shareOfNewUsers(
    days: DayNumbers[],
    countIn: (day: DayNumbers) => number | null,
) {
    let newUsers = 0;
    let counted = 0;

    for (const day of days) {
        const count = countIn(day);

        if (count !== null && day.newUsers !== null) {
            newUsers += day.newUsers;
            counted += count;
        }
    }

    if (newUsers === 0) {
        return { value: "–", detail: "no new users yet" };
    }

    return {
        value: `${Math.round((counted / newUsers) * 100)}%`,
        detail: `${counted.toLocaleString("en")} of ${newUsers.toLocaleString("en")}`,
    };
}

function toDuration(minutes: number) {
    if (minutes < 60) {
        return countOf(minutes, "minute");
    }

    const hours = Math.round(minutes / 60);

    return hours < 48
        ? countOf(hours, "hour")
        : countOf(Math.round(hours / 24), "day");
}
