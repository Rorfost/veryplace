import { IconBox } from "@/components/icon-box";
import { toDeviceName } from "../device-name";
import type { SecurityEvent } from "../queries";
import { lookOf } from "./security-event-looks";

const SEVEN_DAYS = 7 * 24 * 60 * 60 * 1000;

type SecurityEventRowProps = {
    event: SecurityEvent;
    /** When the list arrived, in milliseconds. */
    now: number;
};

export function SecurityEventRow({ event, now }: SecurityEventRowProps) {
    const { text, icon, tone, byTeam } = lookOf(event);

    const canTakeBack =
        event.kind === "EMAIL_CHANGED" &&
        now - Date.parse(event.createdAt) < SEVEN_DAYS;

    return (
        <li className="flex gap-4">
            <IconBox icon={icon} tone={tone} className="mt-3" />

            <div className="flex min-w-0 flex-1 items-baseline gap-4 py-2.5">
                <div className="min-w-0 flex-1">
                    <p className="font-semibold text-pretty">{text}</p>
                    {!byTeam && (
                        <p className="text-muted-foreground">
                            {toDeviceName(event)}
                        </p>
                    )}

                    {canTakeBack && (
                        <p className="mt-1 max-w-prose text-pretty">
                            Not you? Open the email that we sent to your old
                            address, and take your account back. This works for
                            7 days after the change.
                        </p>
                    )}
                </div>

                <time
                    dateTime={event.createdAt}
                    className="shrink-0 text-muted-foreground tabular-nums"
                >
                    {new Date(event.createdAt).toLocaleTimeString("en-GB", {
                        timeStyle: "short",
                    })}
                </time>
            </div>
        </li>
    );
}
