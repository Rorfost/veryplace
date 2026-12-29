import { cn } from "cn";
import { type ItemKind, itemIcons } from "@/components/item-kinds";
import { leafColors, leafLeans } from "@/components/leaf";
import { Chapter, ChapterHeading } from "./chapter-heading";
import { pageWidth } from "./page-width";
import { Reveal } from "./reveal";
import { revealDelay } from "./reveal-delay";

/** What VeryPlace has, and where people keep the same thing without it. */
const things: { kind: ItemKind; name: string; before: string }[] = [
    { kind: "note", name: "Notes", before: "a notes app" },
    { kind: "task", name: "Tasks", before: "a to-do app" },
    { kind: "bookmark", name: "Bookmarks", before: "40 open tabs" },
    { kind: "file", name: "Files", before: "emails to yourself" },
    { kind: "link", name: "Short links", before: "a link shortener" },
    { kind: "text", name: "Texts", before: "a paste website" },
    { kind: "secret", name: "Secrets", before: "passwords in a chat" },
];

/** For visitors who do not read: one look at it says what VeryPlace is. */
export function OverviewSection() {
    return (
        <Chapter id="overview" className="lg:pb-16">
            <div className={pageWidth}>
                <ChapterHeading title="One VeryPlace instead of every place">
                    One login and one search for all of it. It is free, and
                    there is no advertising.
                </ChapterHeading>

                <Reveal className="mt-10 md:mt-8">
                    <ul className="leaf-row grid md:grid-cols-7">
                        {things.map((thing, index) => (
                            <Thing key={thing.kind} index={index} {...thing} />
                        ))}
                    </ul>
                </Reveal>
            </div>
        </Chapter>
    );
}

type ThingProps = (typeof things)[number] & { index: number };

/** On a phone each thing stands on its own line. With more space, all seven stand on one. */
function Thing({ kind, name, before, index }: ThingProps) {
    const Icon = itemIcons[kind];

    return (
        <li className="flex items-end gap-5 border-b-2 md:flex-col md:items-stretch md:gap-0 md:border-0">
            <div
                aria-hidden="true"
                className="h-18 shrink-0 overflow-y-clip pr-2 md:h-44 md:pr-0 md:border-b-3 md:border-foreground lg:h-52"
            >
                <div style={revealDelay(index)} className="reveal-leaf h-full">
                    <span
                        className={cn(
                            "row-leaf folded mt-3 flex h-full w-14 origin-bottom-left justify-center rounded-t-[0.875rem] pt-5 [--fold:0.875rem] md:mt-11 md:w-[72%] md:pt-9 md:[--fold:1.25rem]",
                            leafColors[index % leafColors.length],
                            leafLeans[index % leafLeans.length],
                        )}
                    >
                        <Icon className="size-6 md:size-8 lg:size-10" />
                    </span>
                </div>
            </div>

            <div className="pb-2.5 md:pt-4 md:pr-3 md:pb-0">
                <h3 className="font-display text-xl font-bold tracking-tight md:text-lg lg:text-2xl">
                    {name}
                </h3>
                <p className="text-pretty text-muted-foreground">
                    <span className="sr-only">instead of </span>
                    <s className="decoration-primary/55 decoration-2">
                        {before}
                    </s>
                </p>
            </div>
        </li>
    );
}
