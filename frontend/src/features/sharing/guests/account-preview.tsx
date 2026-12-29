import {
    CalendarClockIcon,
    KeyRoundIcon,
    QrCodeIcon,
    SignatureIcon,
} from "lucide-react";
import { cn } from "cn";
import { itemIcons } from "@/components/item-kinds";

const rows = [
    {
        start: "A free account adds",
        things: [
            { icon: KeyRoundIcon, name: "a password" },
            { icon: SignatureIcon, name: "your own name" },
            { icon: CalendarClockIcon, name: "an end date" },
            { icon: QrCodeIcon, name: "a QR code" },
        ],
    },
    {
        start: "and has room for",
        things: [
            { icon: itemIcons.note, name: "notes" },
            { icon: itemIcons.task, name: "tasks" },
            { icon: itemIcons.bookmark, name: "bookmarks" },
            { icon: itemIcons.file, name: "files" },
        ],
    },
];

/** Below the form for guests on the home page: what is waiting in an account, in one sentence. */
export function AccountPreview({ className }: { className?: string }) {
    return (
        <div
            className={cn(
                "grid gap-x-5 gap-y-2 sm:grid-cols-[auto_1fr]",
                className,
            )}
        >
            {rows.map(({ start, things }) => (
                <div key={start} className="contents">
                    <p className="font-semibold">{start}</p>

                    <ul className="flex flex-wrap gap-x-5 gap-y-1.5 text-muted-foreground max-sm:mb-2">
                        {things.map(({ icon: Icon, name }) => (
                            <li
                                key={name}
                                className="flex items-center gap-1.5"
                            >
                                <Icon aria-hidden="true" className="size-4.5" />
                                {name}
                            </li>
                        ))}
                    </ul>
                </div>
            ))}
        </div>
    );
}
