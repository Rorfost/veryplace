import { WithFullStop } from "@/components/full-stop";
import { Reveal } from "./reveal";

type ChapterHeadingProps = {
    /** One word. It is the largest thing on the screen. */
    title: string;
    children: React.ReactNode;
};

export function ChapterHeading({ title, children }: ChapterHeadingProps) {
    return (
        <Reveal className="grid items-end justify-between gap-x-15 gap-y-6 px-5 pb-[clamp(2rem,3.6cqw,3.5rem)] sm:px-6 lg:grid-cols-[auto_minmax(0,27em)] lg:px-10">
            {/* The word comes up from behind the lower edge. The padding keeps its lowest parts visible. */}
            <h2 className="-mb-[0.12em] overflow-clip pt-[0.06em] pr-[0.04em] pb-[0.19em] font-display text-[clamp(min(6.5rem,26.5cqw),18.5cqw,22.5rem)] leading-[0.8] font-bold tracking-[-0.045em]">
                <span className="reveal-rise inline-block">
                    <WithFullStop ballClassName="reveal-drop">
                        {title}
                    </WithFullStop>
                </span>
            </h2>

            <p className="reveal-fade pb-[0.4em] text-[clamp(1.125rem,1.5cqw,1.4375rem)] leading-[1.45] text-pretty text-muted-foreground in-data-block:text-current/85">
                {children}
            </p>
        </Reveal>
    );
}
