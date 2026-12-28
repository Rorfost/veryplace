import { Button } from "@/components/ui/button";
import { toast } from "@/components/ui/toast";
import { timeAgo } from "@/lib/time-ago";
import { toDeviceName } from "../device-name";
import { useLogOutDevice } from "../mutations";
import type { Device } from "../queries";
import { DeviceLine } from "./device-line";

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
        <DeviceLine
            device={device}
            isThisOne={device.current}
            note={device.current ? "This device" : lastUsed}
        >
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
        </DeviceLine>
    );
}
