import { cn } from "cn";
import {
    BellIcon,
    BookmarkIcon,
    LayersIcon,
    LockIcon,
    type LucideIcon,
    SearchIcon,
} from "lucide-react";
import { leafColors } from "@/components/leaf";
import { Chapter, ChapterHeading } from "./chapter-heading";
import { pageWidth } from "./page-width";
import { Reveal } from "./reveal";
import { revealDelay } from "./reveal-delay";

type Moment = { time: string; icon: LucideIcon; title: string; text: string };

const moments: Moment[] = [
    {
        time: "8:10",
        icon: BookmarkIcon,
        title: "Half an article on the bus",
        text: "Save the link and get off at your stop. It waits until you have time for the other half.",
    },
    {
        time: "11:30",
        icon: SearchIcon,
        title: "“What did that camera cost?”",
        text: "You wrote it down in March. One word in the search, and you have the answer.",
    },
    {
        time: "13:00",
        icon: LockIcon,
        // The special hyphen keeps "Wi-Fi" on one line
        title: "A guest needs the Wi\u2011Fi password",
        text: "Send a link that opens only once. After that, the password is deleted.",
    },
    {
        time: "17:45",
        icon: BellIcon,
        title: "The rent is due today",
        text: "The email came this morning, so you paid it before you left work.",
    },
    {
        time: "21:20",
        icon: LayersIcon,
        title: "Everybody asks how you made it",
        text: "Your notes, the files and the websites that helped you are in one collection. You post one link, and everybody has all of it.",
    },
];

/** What people do with it on a normal day, from the morning to the evening. */
export function DaySection() {
    return (
        <Chapter id="day" className="bg-muted">
            <div
                className={cn(
                    pageWidth,
                    "grid gap-x-16 gap-y-14 lg:grid-cols-[5fr_7fr]",
                )}
            >
                <ChapterHeading
                    title="One normal day"
                    className="lg:sticky lg:top-34 lg:self-start"
                >
                    Nothing here is a big project. It is the small things that
                    you would lose, forget or look for later.
                </ChapterHeading>

                <Reveal>
                    <ol>
                        {moments.map((moment, index) => (
                            <MomentRow
                                key={moment.time}
                                moment={moment}
                                index={index}
                            />
                        ))}
                    </ol>
                </Reveal>
            </div>
        </Chapter>
    );
}

function MomentRow({ moment, index }: { moment: Moment; index: number }) {
    const { time, icon: Icon, title, text } = moment;

    return (
        <li className="flex gap-5 sm:gap-8">
            {/* The leaves of a notebook, from the morning to the evening. */}
            <div
                aria-hidden="true"
                className="shrink-0 overflow-hidden border-l-3 border-foreground pt-7"
            >
                <span
                    style={revealDelay(index)}
                    className={cn(
                        "reveal-tab flex h-14 w-20 items-center justify-end rounded-r-[0.875rem] pr-4",
                        leafColors[index % leafColors.length],
                    )}
                >
                    <Icon className="size-6" />
                </span>
            </div>

            <div className="pt-6 pb-10">
                <p className="text-muted-foreground tabular-nums">{time}</p>
                <h3 className="mt-0.5 font-display text-2xl font-bold tracking-tight text-balance">
                    {title}
                </h3>
                <p className="mt-2 max-w-[32em] text-lg text-pretty text-muted-foreground">
                    {text}
                </p>
            </div>
        </li>
    );
}
