import {
    DownloadIcon,
    EllipsisVerticalIcon,
    type LucideIcon,
    MonitorDownIcon,
    PlusIcon,
    ShareIcon,
    SquarePlusIcon,
} from "lucide-react";
import type { Device } from "./device";

type Step = { icon: LucideIcon; text: React.ReactNode };

type Guide = { title: string; steps: Step[]; hint?: string };

export const guides: Record<Device, Guide> = {
    computer: {
        title: "Windows, Mac or Linux",
        steps: [
            {
                icon: MonitorDownIcon,
                text: (
                    <>
                        In Chrome or Edge, find the <b>install icon</b> at the
                        right end of the address bar.
                    </>
                ),
            },
            {
                icon: DownloadIcon,
                text: (
                    <>
                        Choose <b>Install</b>.
                    </>
                ),
            },
        ],
        hint: "No icon there? Look for “Install” in the menu of the browser. If VeryPlace is installed already, it is with your other apps. Firefox cannot install it on every computer.",
    },
    android: {
        title: "Android",
        steps: [
            {
                icon: EllipsisVerticalIcon,
                text: (
                    <>
                        In Chrome, open the <b>menu</b> with the three dots.
                    </>
                ),
            },
            {
                icon: DownloadIcon,
                text: (
                    <>
                        Tap <b>Install app</b> or <b>Add to Home screen</b>.
                    </>
                ),
            },
            {
                icon: PlusIcon,
                text: (
                    <>
                        Tap <b>Install</b>.
                    </>
                ),
            },
        ],
        hint: "After that, VeryPlace is also in the Share menu of your other apps.",
    },
    iphone: {
        title: "iPhone or iPad",
        steps: [
            {
                icon: ShareIcon,
                text: (
                    <>
                        In Safari, tap the <b>Share</b> button. It can be behind
                        the three dots.
                    </>
                ),
            },
            {
                icon: SquarePlusIcon,
                text: (
                    <>
                        Scroll down and tap <b>Add to Home Screen</b>.
                    </>
                ),
            },
            {
                icon: PlusIcon,
                text: (
                    <>
                        Tap <b>Add</b>.
                    </>
                ),
            },
        ],
        hint: "Apple lets you do this only by hand, so a button cannot do it for you.",
    },
    "mac-safari": {
        title: "Mac with Safari",
        steps: [
            {
                icon: ShareIcon,
                text: (
                    <>
                        Open <b>File</b> in the bar at the top of the screen.
                    </>
                ),
            },
            {
                icon: SquarePlusIcon,
                text: (
                    <>
                        Choose <b>Add to Dock</b>.
                    </>
                ),
            },
            {
                icon: PlusIcon,
                text: (
                    <>
                        Click <b>Add</b>.
                    </>
                ),
            },
        ],
        hint: "It needs macOS Sonoma or newer.",
    },
};

/** What to tap, one after the other. Each step has the icon that the visitor has to look for. */
export function InstallSteps({ device }: { device: Device }) {
    const { steps, hint } = guides[device];

    return (
        <div>
            <ol className="flex flex-col gap-4">
                {steps.map(({ icon: Icon, text }, index) => (
                    <li key={index} className="flex items-center gap-4">
                        <span className="grid size-11 shrink-0 place-items-center rounded-lg bg-accent text-accent-foreground">
                            <Icon aria-hidden="true" className="size-5" />
                        </span>
                        <span className="text-pretty [&_b]:font-semibold">
                            {text}
                        </span>
                    </li>
                ))}
            </ol>

            {hint && (
                <p className="mt-5 text-pretty text-muted-foreground">{hint}</p>
            )}
        </div>
    );
}
