import { PageSection } from "@/components/page-section";
import { toDeviceName } from "@/features/account/device-name";
import { DeviceLine } from "@/features/account/settings/device-line";
import { timeAgo } from "@/lib/time-ago";
import { ActionButton } from "./action-button";
import type { UserDetails } from "./queries";
import { useDoneMessage } from "./use-done-message";

type DeviceSectionProps = {
    details: UserDetails;
    /** When the page arrived, in milliseconds. */
    now: number;
};

/** Where this user is logged in, and a way to end each login. */
export function DeviceSection({ details, now }: DeviceSectionProps) {
    const { heading, showDone } = useDoneMessage();
    const { devices, possibleActions } = details;

    return (
        <PageSection
            title="Devices"
            help="Where this user is logged in now."
            headingRef={heading}
        >
            {devices.length === 0 ? (
                <p>This user is not logged in anywhere.</p>
            ) : (
                <ul className="flex flex-col gap-6">
                    {devices.map((device) => {
                        const lastUsed = `Last used ${timeAgo(device.lastUsedAt, now)}`;

                        return (
                            <DeviceLine
                                key={device.id}
                                device={device}
                                note={lastUsed}
                            >
                                {possibleActions.includes("LOG_OUT_DEVICE") && (
                                    <ActionButton
                                        action="LOG_OUT_DEVICE"
                                        details={details}
                                        device={{
                                            id: device.id,
                                            // Two devices can have the same name.
                                            name: `${toDeviceName(device)}, ${lastUsed.toLowerCase()}`,
                                        }}
                                        onDone={showDone}
                                    />
                                )}
                            </DeviceLine>
                        );
                    })}
                </ul>
            )}

            {devices.length > 1 &&
                possibleActions.includes("LOG_OUT_EVERYWHERE") && (
                    <div className="mt-6">
                        <ActionButton
                            action="LOG_OUT_EVERYWHERE"
                            details={details}
                            onDone={showDone}
                        />
                    </div>
                )}
        </PageSection>
    );
}
