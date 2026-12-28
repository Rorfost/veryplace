import {
    LaptopIcon,
    type LucideIcon,
    MonitorSmartphoneIcon,
    SmartphoneIcon,
    TabletIcon,
} from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { toDeviceName } from "../device-name";
import type { Device } from "../queries";

/** Every other system that we know runs on a computer. */
const SMALL_DEVICES: Partial<Record<string, LucideIcon>> = {
    iPhone: SmartphoneIcon,
    Android: SmartphoneIcon,
    iPad: TabletIcon,
};

type DeviceLineProps = {
    device: Pick<Device, "browser" | "system">;
    /** The one that the user looks at right now. */
    isThisOne?: boolean;
    /** One line below the name, such as "Last used 2 hours ago". */
    note: string;
    /** The button that logs it out. */
    children?: React.ReactNode;
};

/** One device in a list of logins. */
export function DeviceLine({
    device,
    isThisOne = false,
    note,
    children,
}: DeviceLineProps) {
    return (
        <li className="flex items-center gap-4">
            <IconBox
                icon={chooseIcon(device)}
                tone={isThisOne ? "strong" : "soft"}
                className="size-12"
            />

            <div className="min-w-0 flex-1">
                <p className="font-display text-lg leading-snug font-bold tracking-tight wrap-break-word">
                    {toDeviceName(device)}
                </p>
                <p className="text-muted-foreground">{note}</p>
            </div>

            {children}
        </li>
    );
}

function chooseIcon({ system }: DeviceLineProps["device"]) {
    if (system === null) {
        return MonitorSmartphoneIcon;
    }

    return SMALL_DEVICES[system] ?? LaptopIcon;
}
