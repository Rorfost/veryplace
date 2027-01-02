import { cn } from "cn";
import { Fan } from "@/components/fan";
import { LogoSymbol } from "@/components/logo";

/** VeryPlace in its own window, and on the first screen of a phone. It is a picture only. */
export function AppPicture({ className }: { className?: string }) {
    return (
        <div aria-hidden="true" className={cn("relative pb-10", className)}>
            <div className="mr-10 overflow-hidden rounded-xl border bg-card shadow-overlay sm:mr-16">
                <div className="flex h-11 items-center gap-2.5 border-b px-4 text-sm font-semibold">
                    <LogoSymbol className="h-4.5 w-auto" />
                    VeryPlace
                    <span className="ml-auto flex gap-1.5">
                        <WindowButton />
                        <WindowButton />
                        <WindowButton />
                    </span>
                </div>

                <div className="grid h-64 place-items-center overflow-hidden bg-muted sm:h-84">
                    <Fan className="mt-6 [--leaf:3.5rem] sm:[--leaf:5rem]" />
                </div>
            </div>

            <div className="absolute right-0 bottom-0 w-34 rounded-[1.75rem] border-5 border-(--vp-ink) bg-sky p-3 pt-7 shadow-overlay sm:w-44 sm:p-4 sm:pt-9 dark:border-(--vp-field)">
                <div className="grid grid-cols-3 gap-2.5 sm:gap-3">
                    {Array.from({ length: 12 }, (_, index) =>
                        index === 7 ? (
                            <AppIcon key={index} />
                        ) : (
                            <span
                                key={index}
                                className="aspect-square rounded-[28%] bg-foreground/10"
                            />
                        ),
                    )}
                </div>
                <div className="mx-auto mt-6 h-1 w-1/3 rounded-full bg-foreground/25 sm:mt-9" />
            </div>
        </div>
    );
}

function WindowButton() {
    return <span className="size-2.5 rounded-full bg-foreground/15" />;
}

/** Like the real icon, which always has the colors of the dark theme. */
function AppIcon() {
    return (
        <span className="dark grid aspect-square scale-125 place-items-center rounded-[28%] bg-(--vp-navy)">
            <LogoSymbol className="w-3/5" />
        </span>
    );
}
