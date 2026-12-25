import { cn } from "cn";
import { WithFullStop } from "@/components/full-stop";
import { LogoSymbol } from "@/components/logo";
import { UserTile } from "@/components/user-tile";
import type { Theme } from "@/lib/theme";

/**
 * A small picture of the app in one theme, with the name of the user. The class "light" or "dark"
 * gives this part its own colors, whatever theme the page has.
 */
export function ThemePicture({
    theme,
    userName,
}: {
    theme: Theme;
    userName: string;
}) {
    return (
        <span
            aria-hidden="true"
            className={cn(
                theme,
                "@container block overflow-hidden rounded-lg border bg-background text-foreground transition-colors select-none group-hover:border-input-hover motion-reduce:transition-none",
            )}
        >
            <span className="flex aspect-[4/3] font-display leading-none font-bold tracking-tight">
                <span className="shrink-0 border-r px-[4cqw] py-[5cqw] text-[3.8cqw]">
                    <LogoSymbol className="w-[8cqw]" />

                    {/* Nobody could read these words in the picture on a phone. */}
                    <span className="mt-[6cqw] hidden w-[22cqw] flex-col items-start gap-[3.4cqw] text-muted-foreground @3xs:flex">
                        <span className="text-foreground">
                            <WithFullStop>Dashboard</WithFullStop>
                        </span>
                        <span>Notes</span>
                        <span>Tasks</span>
                        <span>Files</span>
                    </span>
                </span>

                <span className="flex min-w-0 flex-1 flex-col pt-[5cqw] pl-[6cqw]">
                    <span className="truncate pb-[1cqw] text-[8cqw]">
                        {userName}
                    </span>
                    <span className="mt-[4cqw] h-[7cqw] w-[36cqw] rounded-[1.4cqw] border border-input bg-card" />
                    <span className="mt-[3cqw] h-[7cqw] w-[20cqw] rounded-[1.4cqw] bg-primary" />

                    <UserTile
                        name={userName}
                        className="mt-auto size-[30cqw] self-end overflow-hidden text-[20cqw] leading-none"
                    />
                </span>
            </span>
        </span>
    );
}
