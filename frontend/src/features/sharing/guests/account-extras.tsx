import Link from "next/link";
import {
    CalendarClockIcon,
    ChartColumnIcon,
    KeyRoundIcon,
    type LucideIcon,
    PencilIcon,
    QrCodeIcon,
    SearchIcon,
    SignatureIcon,
} from "lucide-react";
import { itemIcons } from "@/components/item-kinds";
import { ButtonLink } from "@/components/ui/button-link";
import { HundredLeaves } from "./hundred-leaves";

type Extra = { icon: LucideIcon; text: string };

/* Only what works today. */

const wholePlace: Extra[] = [
    { icon: itemIcons.note, text: "Notes for every thought" },
    { icon: itemIcons.task, text: "Tasks with a due date" },
    { icon: itemIcons.bookmark, text: "Bookmarks for good pages" },
    { icon: itemIcons.file, text: "Files, up to 20 MB each" },
    { icon: SearchIcon, text: "One search for all of it" },
];

const moreSharing: Extra[] = [
    { icon: CalendarClockIcon, text: "Your own end date, or none" },
    { icon: KeyRoundIcon, text: "A password on your link" },
    { icon: SignatureIcon, text: "Names such as /s/asha/my-trip" },
    { icon: PencilIcon, text: "Changes, and the link stays" },
    { icon: ChartColumnIcon, text: "How often it was opened" },
    { icon: QrCodeIcon, text: "QR codes" },
    { icon: itemIcons.secret, text: "Secrets that open only once" },
];

/** Next to the form for guests, because they see only a very small part of VeryPlace. */
export function AccountExtras() {
    return (
        <aside
            data-field="brand"
            aria-labelledby="account-extras"
            className="group rounded-xl p-6 sm:p-8"
        >
            <h2
                id="account-extras"
                className="font-display text-3xl font-bold tracking-tight text-balance"
            >
                This is just 1% of VeryPlace.
            </h2>

            <HundredLeaves className="mt-6 max-w-md" />

            <ButtonLink
                href="/signup"
                size="lg"
                data-opens-all
                className="mt-6 w-full"
            >
                Create a free account
            </ButtonLink>

            <div className="mt-8 grid gap-x-10 gap-y-7 sm:max-lg:grid-cols-2">
                <Extras title="Your account also has" extras={wholePlace} />
                <Extras
                    title="And your links can do more"
                    extras={moreSharing}
                />
            </div>

            <Link
                href="/#overview"
                className="mt-5 flex min-h-11 w-fit items-center rounded-sm font-medium text-link underline decoration-1 underline-offset-4 hover:decoration-2 focus-visible:outline-2 focus-visible:outline-ring"
            >
                See the whole place first
            </Link>
        </aside>
    );
}

function Extras({ title, extras }: { title: string; extras: Extra[] }) {
    return (
        <div>
            <h3 className="font-semibold">{title}</h3>

            <ul className="mt-3 grid gap-2.5">
                {extras.map(({ icon: Icon, text }) => (
                    <li key={text} className="flex gap-3">
                        <Icon
                            aria-hidden="true"
                            className="mt-0.5 size-5 shrink-0 text-mark"
                        />
                        <span className="text-muted-foreground">{text}</span>
                    </li>
                ))}
            </ul>
        </div>
    );
}
