import {
    LaptopIcon,
    MonitorSmartphoneIcon,
    SmartphoneIcon,
    TabletIcon,
    type LucideIcon,
} from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { Button } from "@/components/ui/button";
import { toast } from "@/components/ui/toast";
import { timeAgo } from "@/lib/time-ago";
import { toDeviceName } from "../device-name";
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
    const name = toDeviceName(device);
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
            <IconBox
                icon={chooseIcon(device)}
                tone={device.current ? "strong" : "soft"}
                className="size-12"
            />

            <div className="min-w-0 flex-1">
                <p className="font-display text-lg leading-snug font-bold tracking-tight wrap-break-word">
                    {name}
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

function chooseIcon({ system }: Device) {
    if (system === null) {
        return MonitorSmartphoneIcon;
    }

    return SMALL_DEVICES[system] ?? LaptopIcon;
}
