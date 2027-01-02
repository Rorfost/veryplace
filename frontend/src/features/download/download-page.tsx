import { cn } from "cn";
import {
    AppWindowIcon,
    type LucideIcon,
    RefreshCwIcon,
    Share2Icon,
    WifiIcon,
} from "lucide-react";
import { PublicHeader } from "@/components/public-header";
import { SkipLink } from "@/components/skip-link";
import { pageWidth } from "@/features/home/page-width";
import { AppPicture } from "./app-picture";
import type { Device } from "./device";
import { InstallArea } from "./install-area";
import { guides, InstallSteps } from "./install-steps";
import { PhoneCode } from "./phone-code";

type Fact = { icon: LucideIcon; title: string; text: string };

const facts: Fact[] = [
    {
        icon: AppWindowIcon,
        title: "Its own window",
        text: "One tap on the icon, and your things are there. No tabs around them.",
    },
    {
        icon: Share2Icon,
        title: "Save from other apps",
        text: "On Android, VeryPlace is in the Share menu of every app.",
    },
    {
        icon: RefreshCwIcon,
        title: "Always new",
        text: "You never have to update it. Every start opens the newest version.",
    },
    {
        icon: WifiIcon,
        title: "It needs the internet",
        text: "Your things are safe on our server, and not on the device.",
    },
];

const allDevices: Device[] = ["computer", "android", "iphone", "mac-safari"];

/** How to get VeryPlace as an app. @param device what the browser says about itself */
export function DownloadPage({ device }: { device: Device }) {
    return (
        <>
            <SkipLink />

            {/* SkipLink moves the focus to <main>. */}
            <div data-roomy className="flex-1">
                <div className="overflow-hidden bg-sky">
                    <div className="mx-auto max-w-360">
                        <PublicHeader />
                    </div>

                    <main
                        id="page"
                        tabIndex={-1}
                        className={cn(
                            pageWidth,
                            "grid items-center gap-x-16 gap-y-14 pt-8 pb-16 outline-none lg:grid-cols-2 lg:pt-14 lg:pb-24",
                        )}
                    >
                        <div>
                            <h1 className="font-display text-6xl font-bold tracking-tight text-balance">
                                VeryPlace, one tap away.
                            </h1>
                            <p className="mt-6 max-w-[32em] text-lg text-pretty text-muted-foreground">
                                Install it on your computer and your phone. It
                                has its own icon and opens like every other app.
                            </p>

                            <InstallArea device={device} />
                        </div>

                        <AppPicture className="mx-auto w-full max-w-xl" />
                    </main>
                </div>

                <section
                    aria-labelledby="devices"
                    className={cn(pageWidth, "py-16 lg:py-24")}
                >
                    <div className="flex flex-wrap items-center justify-between gap-x-16 gap-y-8">
                        <h2
                            id="devices"
                            className="max-w-[12em] font-display text-4xl font-bold tracking-tight text-balance"
                        >
                            On every device you have
                        </h2>
                        <PhoneCode />
                    </div>

                    <div className="mt-12 grid gap-x-12 gap-y-12 sm:grid-cols-2 xl:grid-cols-4">
                        {allDevices.map((each) => (
                            <div key={each} className="border-t pt-6">
                                <h3 className="mb-5 text-xl font-semibold">
                                    {guides[each].title}
                                </h3>
                                <InstallSteps device={each} />
                            </div>
                        ))}
                    </div>
                </section>

                <section aria-labelledby="facts" className="bg-muted">
                    <div className={cn(pageWidth, "py-16 lg:py-24")}>
                        <h2
                            id="facts"
                            className="font-display text-4xl font-bold tracking-tight text-balance"
                        >
                            Good to know
                        </h2>

                        <ul className="mt-12 grid gap-x-12 gap-y-10 sm:grid-cols-2 xl:grid-cols-4">
                            {facts.map(({ icon: Icon, title, text }) => (
                                <li key={title}>
                                    <Icon
                                        aria-hidden="true"
                                        className="size-7 text-primary"
                                    />
                                    <h3 className="mt-4 text-xl font-semibold">
                                        {title}
                                    </h3>
                                    <p className="mt-1.5 text-pretty text-muted-foreground">
                                        {text}
                                    </p>
                                </li>
                            ))}
                        </ul>
                    </div>
                </section>
            </div>
        </>
    );
}
