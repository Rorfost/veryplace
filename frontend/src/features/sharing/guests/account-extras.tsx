import {
    CalendarClockIcon,
    ChartColumnIcon,
    KeyRoundIcon,
    LockOpenIcon,
    PencilIcon,
    QrCodeIcon,
    SignatureIcon,
} from "lucide-react";
import { itemIcons } from "@/components/item-kinds";
import { ButtonLink } from "@/components/ui/button-link";

/** Only what works today. */
const extras = [
    {
        icon: CalendarClockIcon,
        title: "Your own end date",
        text: "Or no end at all",
    },
    {
        icon: KeyRoundIcon,
        title: "A password",
        text: "Only people who know it get in",
    },
    {
        icon: SignatureIcon,
        title: "Every name you like",
        text: "Such as /s/asha/my-trip",
    },
    {
        icon: PencilIcon,
        title: "Changes at any time",
        text: "The link stays the same",
    },
    {
        icon: ChartColumnIcon,
        title: "Numbers",
        text: "See how often it was opened",
    },
    {
        icon: QrCodeIcon,
        title: "QR codes",
        text: "For a poster, a card or a slide",
    },
    {
        icon: itemIcons.file,
        title: "Files",
        text: "Up to 20 MB each, for you or to share",
    },
    {
        icon: itemIcons.secret,
        title: "Secrets",
        text: "They open once and are gone",
    },
];

/** Next to the form for guests: what they cannot use without an account. */
export function AccountExtras() {
    return (
        <aside
            data-field="brand"
            aria-labelledby="account-extras"
            className="rounded-xl p-6 sm:p-8"
        >
            <h2
                id="account-extras"
                className="flex items-center gap-3 font-display text-2xl font-bold tracking-tight"
            >
                <LockOpenIcon aria-hidden="true" className="size-6 text-mark" />
                An account unlocks
            </h2>

            <ul className="mt-6 grid gap-x-10 gap-y-5 sm:max-lg:grid-cols-2">
                {extras.map(({ icon: Icon, title, text }) => (
                    <li key={title} className="flex gap-4">
                        <Icon
                            aria-hidden="true"
                            className="mt-0.5 size-5 shrink-0 text-muted-foreground"
                        />
                        <div>
                            <h3 className="font-semibold">{title}</h3>
                            <p className="text-pretty text-muted-foreground">
                                {text}
                            </p>
                        </div>
                    </li>
                ))}
            </ul>

            <ButtonLink href="/signup" size="lg" className="mt-8 w-full">
                Create a free account
            </ButtonLink>
        </aside>
    );
}
