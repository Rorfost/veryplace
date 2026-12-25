import { cn } from "cn";
import { DownloadIcon, EyeOffIcon, HandIcon, Trash2Icon } from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { Chapter, ChapterHeading } from "./chapter-heading";
import { pageWidth } from "./page-width";

const promises = [
    {
        icon: EyeOffIcon,
        title: "Only you see what you save",
        text: "Nothing is public until you share it yourself.",
    },
    {
        icon: HandIcon,
        title: "We never sell your data",
        text: "We collect only what we need, and we tell you what it is.",
    },
    {
        icon: Trash2Icon,
        title: "Deleted the wrong thing?",
        text: "It waits in the trash for 30 days, so you can put it back.",
    },
    {
        icon: DownloadIcon,
        title: "Leave whenever you like",
        text: "Download your data or delete your account. Nobody has to help you with it.",
    },
];

export function PrivacySection() {
    return (
        <Chapter id="privacy">
            <div className={pageWidth}>
                <ChapterHeading title="Your things stay yours">
                    You are putting real life in here. So the rules are short,
                    and they are on your side.
                </ChapterHeading>

                <ul className="mt-14 grid gap-x-16 sm:grid-cols-2 lg:mt-18">
                    {promises.map(({ icon, title, text }, index) => (
                        <li
                            key={title}
                            className={cn(
                                "flex gap-5 border-t py-8",
                                index % 2 === 0 ? "lg:pr-10" : "",
                            )}
                        >
                            <IconBox icon={icon} className="size-12" />
                            <div>
                                <h3 className="font-display text-2xl font-bold tracking-tight text-balance">
                                    {title}
                                </h3>
                                <p className="mt-2 max-w-[30em] text-lg text-pretty text-muted-foreground">
                                    {text}
                                </p>
                            </div>
                        </li>
                    ))}
                </ul>
            </div>
        </Chapter>
    );
}
