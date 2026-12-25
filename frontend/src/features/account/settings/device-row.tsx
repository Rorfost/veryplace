import {
    LaptopIcon,
    MonitorSmartphoneIcon,
    SmartphoneIcon,
    TabletIcon,
    type LucideIcon,
} from "lucide-react";
import { WithFullStop } from "@/components/full-stop";
import { Button } from "@/components/ui/button";
import { toast } from "@/components/ui/toast";
import { timeAgo } from "@/lib/time-ago";
import { useLogOutDevice } from "../mutations";
import type { Device } from "../queries";

/** Every other system that we know runs on a computer. */
const SMALL_DEVICES: Partial<Record<string, LucideIcon>> = {
    iPhone: SmartphoneIcon,
    Android: SmartphoneIcon,
    iPad: TabletIcon,
};

type DeviceRowProps = {
    device: Device;
    /** When the list arrived, in milliseconds. */
    now: number;
    onLoggedOut: () => void;
};

export function DeviceRow({ device, now, onLoggedOut }: DeviceRowProps) {
    const logOut = useLogOutDevice();
    const name = nameOf(device);
    const lastUsed = `Last used ${timeAgo(device.lastUsedAt, now)}`;

    function handleLogOut() {
        logOut.mutate(device.id, {
            onSettled: (_, error) => {
                // Someone was faster. The user wanted exactly this.
                if (error && error.code !== "SESSION_NOT_FOUND") {
                    toast.add({
                        type: "error",
                        title: `${name} is still logged in`,
                        description: error.message,
                    });
                    return;
                }

                toast.add({ type: "success", title: `${name} is logged out` });
                onLoggedOut();
            },
        });
    }

    return (
        <li className="flex items-center gap-4">
            <DeviceTile device={device} />

            <div className="min-w-0 flex-1">
                <p className="font-display text-lg leading-snug font-bold tracking-tight wrap-break-word">
                    {device.current ? (
                        <WithFullStop>{name}</WithFullStop>
                    ) : (
                        name
                    )}
                </p>
                <p className="text-muted-foreground">
                    {device.current ? "This device" : lastUsed}
                </p>
            </div>

            {!device.current && (
                <Button
                    variant="outline"
                    size="sm"
                    loading={logOut.isPending}
                    onClick={handleLogOut}
                >
                    Log out{" "}
                    {/* Two devices can have the same name, so the time belongs to it. */}
                    <span className="sr-only">
                        {name}, {lastUsed.toLowerCase()}
                    </span>
                </Button>
            )}
        </li>
    );
}

function DeviceTile({ device }: { device: Device }) {
    const Icon =
        device.system === null
            ? MonitorSmartphoneIcon
            : (SMALL_DEVICES[device.system] ?? LaptopIcon);

    return (
        <span
            aria-hidden="true"
            data-block={device.current ? "cobalt" : "sky"}
            className="grid size-14 shrink-0 place-items-center"
        >
            <Icon className="size-7" />
        </span>
    );
}

function nameOf({ browser, system }: Device) {
    if (browser && system) {
        return `${browser} on ${system}`;
    }

    return browser ?? system ?? "Unknown device";
}
