import { ChapterHeading } from "./chapter-heading";
import { Reveal } from "./reveal";
import { revealDelay } from "./reveal-delay";

const promises = [
    {
        title: "Only you see what you save.",
        text: "Nothing is public until you share it yourself.",
    },
    {
        title: "We never sell your data.",
        text: "We collect only what we need, and we tell you what it is.",
    },
    {
        title: "Deleted the wrong thing?",
        text: "It waits in the trash for 30 days, so you can put it back.",
    },
    {
        title: "Leave whenever you like.",
        text: "Download your data or delete your account. Nobody has to help you with it.",
    },
];

export function PrivacySection() {
    return (
        <section
            id="yours"
            data-block="ink"
            className="mt-[clamp(5.5rem,10cqw,10rem)] scroll-mt-15 pt-[clamp(4rem,7cqw,7.5rem)] pb-[clamp(4rem,7cqw,7.5rem)] sm:scroll-mt-16.5"
        >
            <ChapterHeading title="Yours">
                You are putting real life in here. So the rules are short, and
                they are on your side.
            </ChapterHeading>

            <Reveal className="px-5 sm:px-6 lg:px-10">
                <ul>
                    {promises.map(({ title, text }, index) => (
                        <li
                            key={title}
                            style={revealDelay(index)}
                            className="reveal-fade grid items-baseline gap-x-12 gap-y-3 border-t border-current/25 py-[clamp(1.25rem,2.3cqw,2.375rem)] sm:grid-cols-[1.5fr_1fr]"
                        >
                            <h3 className="font-display text-[clamp(1.875rem,4cqw,4.5rem)] leading-[1.04] font-bold tracking-[-0.03em] text-balance">
                                {title}
                            </h3>
                            <p className="text-[clamp(1rem,1.35cqw,1.3125rem)] text-pretty text-current/85">
                                {text}
                            </p>
                        </li>
                    ))}
                </ul>
            </Reveal>
        </section>
    );
}
