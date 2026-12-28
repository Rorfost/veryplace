import { cn } from "cn";
import { LogoSymbol } from "@/components/logo";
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
                "@container block overflow-hidden rounded-xl border bg-background text-foreground transition-colors select-none group-hover:border-input-hover motion-reduce:transition-none",
            )}
        >
            <span className="flex aspect-[4/3]">
                <span
                    data-field="brand"
                    className="flex w-[28cqw] shrink-0 flex-col gap-[3.5cqw] p-[5cqw]"
                >
                    <LogoSymbol className="mb-[3cqw] w-[11cqw]" />
                    <span className="-mx-[2cqw] rounded-[1.6cqw] bg-leaf-4 p-[2cqw]">
                        <span className="block h-[2.4cqw] w-4/5 rounded-full bg-leaf-4-foreground" />
                    </span>
                    <span className="h-[2.4cqw] w-3/4 rounded-full bg-secondary-hover" />
                    <span className="h-[2.4cqw] w-4/5 rounded-full bg-secondary-hover" />
                    <span className="h-[2.4cqw] w-3/5 rounded-full bg-secondary-hover" />
                </span>

                <span className="flex min-w-0 flex-1 flex-col gap-[4cqw] px-[6cqw] py-[6cqw]">
                    <span className="truncate font-display text-[8cqw] leading-tight font-bold tracking-tight">
                        {userName}
                    </span>
                    <span className="flex flex-1 flex-col gap-[4cqw] rounded-[2.4cqw] border bg-card p-[4cqw]">
                        <span className="h-[2.4cqw] w-4/5 rounded-full bg-secondary-hover" />
                        <span className="h-[2.4cqw] w-3/5 rounded-full bg-secondary-hover" />
                        <span className="mt-auto h-[7cqw] w-[20cqw] rounded-[2cqw] bg-primary" />
                    </span>
                </span>
            </span>
        </span>
    );
}
