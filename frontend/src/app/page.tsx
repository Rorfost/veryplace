import { BrandSymbolShapes } from "@/components/brand-symbol";
import { SiteHeader } from "@/components/site-header";

export default function Home() {
    return (
        <div className="relative isolate flex flex-1 flex-col overflow-hidden">
            <SiteHeader />

            <main className="mx-auto flex w-full max-w-6xl flex-1 flex-col px-5 pt-14 pb-64 sm:px-8 sm:pt-20 sm:pb-84 lg:justify-center lg:pt-0 lg:pb-32">
                <h1 className="max-w-[11ch] font-display text-4xl font-bold tracking-tight sm:text-5xl lg:text-6xl">
                    The very place for everything.
                </h1>

                <p className="mt-6 max-w-sm text-lg text-pretty text-muted-foreground lg:max-w-lg lg:text-xl">
                    We are building one place to save your things, find them
                    quickly and share them safely.
                </p>
            </main>

            {/* The brand symbol, cut off by the bottom edge. The ball comes down into its seat once. */}
            <svg
                aria-hidden="true"
                viewBox="0 0 85 72"
                className="absolute -right-6 -bottom-20 -z-10 w-90 overflow-visible fill-brand sm:-right-10 sm:-bottom-32 sm:w-130 lg:right-auto lg:-bottom-28 lg:left-[calc(50%+6rem)] 2xl:-bottom-36 2xl:w-160"
            >
                <BrandSymbolShapes ballClassName="animate-settle [transform-box:fill-box] motion-reduce:animate-none" />
            </svg>
        </div>
    );
}
