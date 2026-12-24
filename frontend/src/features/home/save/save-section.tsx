import { cn } from "cn";
import type { BlockColor } from "@/components/tile";
import { ChapterHeading } from "../chapter-heading";
import { Reveal } from "../reveal";
import { revealDelay } from "../reveal-delay";
import { NoteExample } from "./note-example";
import { TasksExample } from "./tasks-example";

export function SaveSection() {
    return (
        <section
            id="save"
            className="scroll-mt-15 pt-[clamp(5.5rem,11cqw,10.625rem)] sm:scroll-mt-16.5"
        >
            <ChapterHeading title="Save">
                A thought, a due date, a page you want to read, a ticket you
                will need on Friday. Each one takes a few seconds, and each one
                has a place.
            </ChapterHeading>

            <Reveal className="grid grid-cols-1 sm:grid-cols-2 lg:auto-rows-[8.333cqw] lg:grid-cols-12">
                <Block
                    title="Notes"
                    text="Write it down. It saves while you type."
                    color="sky"
                    index={0}
                    className="sm:col-span-2 lg:col-span-6 lg:row-span-6"
                >
                    <NoteExample />
                </Block>

                <Block
                    title="Tasks"
                    text="Set a date, and we email you before it is due."
                    color="ink"
                    index={1}
                    className="sm:col-span-2 lg:col-span-6 lg:row-span-3"
                >
                    <TasksExample />
                </Block>

                <Block
                    title="Bookmarks"
                    text="Paste a link. The title fills itself in."
                    color="peach"
                    index={2}
                    className="lg:col-span-3 lg:row-span-3"
                >
                    <BookmarkExample />
                </Block>

                <Block
                    title="Files"
                    text="Up to 20 MB each."
                    color="cobalt"
                    index={3}
                    className="group/files lg:col-span-3 lg:row-span-3"
                >
                    <FilesExample />
                </Block>
            </Reveal>
        </section>
    );
}

type BlockProps = {
    title: string;
    text: string;
    color: BlockColor;
    index: number;
    className: string;
    children: React.ReactNode;
};

function Block({ title, text, color, index, className, children }: BlockProps) {
    return (
        <div
            data-block={color}
            style={revealDelay(index)}
            className={cn(
                "reveal-unfold relative flex min-w-0 flex-col p-[clamp(1.375rem,2.6cqw,2.75rem)]",
                className,
            )}
        >
            <h3 className="font-display text-[clamp(1.625rem,2.5cqw,2.625rem)] leading-[1.05] font-bold tracking-[-0.03em]">
                {title}
            </h3>
            <p className="mt-2 max-w-[24em] text-[clamp(1rem,1.2cqw,1.1875rem)] text-balance text-current/80">
                {text}
            </p>
            {children}
        </div>
    );
}

/** A pasted link, and what we make of it. */
function BookmarkExample() {
    return (
        <div className="mt-auto pt-8 text-[clamp(0.875rem,1.08cqw,1.125rem)]">
            <p className="truncate rounded-lg bg-card px-[0.9em] py-[0.75em] text-foreground">
                kitchen.example/dosa-batter
            </p>

            <div
                className="reveal-fade mt-[0.9em] flex items-center gap-[0.8em] leading-tight"
                style={revealDelay(8)}
            >
                <span
                    aria-hidden="true"
                    data-block="ink"
                    className="grid size-[2.6em] shrink-0 place-items-center rounded-lg font-bold"
                >
                    K
                </span>
                <p className="font-semibold">
                    The best dosa batter, step by step
                    <span className="block font-normal text-current/80">
                        Food
                    </span>
                </p>
            </div>
        </div>
    );
}

const papers = [
    {
        type: "pdf",
        className:
            "bg-(--vp-sky) text-(--vp-on-sky) translate-x-[4%] -rotate-7 group-hover/files:-translate-y-[6%] group-hover/files:-rotate-11",
    },
    {
        type: "jpg",
        className:
            "bg-highlight text-highlight-foreground translate-x-[56%] -rotate-1 group-hover/files:-translate-y-[9%] group-hover/files:rotate-0",
    },
    {
        type: "zip",
        className:
            "bg-(--vp-cloud) text-(--vp-midnight) translate-x-[108%] rotate-6 group-hover/files:-translate-y-[6%] group-hover/files:rotate-10",
    },
];

/** Three papers in a fan, which opens when the user points at it. */
function FilesExample() {
    return (
        <div
            aria-hidden="true"
            className="relative mx-4 mt-9 aspect-5/3 lg:mx-0 lg:mt-auto lg:aspect-auto lg:h-[52%]"
        >
            {papers.map(({ type, className }) => (
                <span
                    key={type}
                    className={cn(
                        "absolute bottom-0 left-0 flex h-full w-[47%] origin-[50%_120%] items-end rounded-lg p-[0.7em] font-display text-[clamp(1.25rem,1.9cqw,2.125rem)] leading-none font-bold tracking-[-0.03em] shadow-overlay transition-[translate,rotate] duration-500 ease-settle motion-reduce:transition-none",
                        className,
                    )}
                >
                    {type}
                </span>
            ))}
        </div>
    );
}
