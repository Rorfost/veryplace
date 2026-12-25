import { useRef } from "react";
import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { LoadingIndicator } from "@/components/ui/spinner";
import { toast } from "@/components/ui/toast";
import { useLogOutOtherDevices } from "../mutations";
import { useDevices } from "../queries";
import { DeviceRow } from "./device-row";
import { SettingsSection } from "./settings-section";

/** Where the user is logged in, and a way to end each login. */
export function DeviceSection() {
    const devices = useDevices();
    const logOutOthers = useLogOutOtherDevices();
    const heading = useRef<HTMLHeadingElement>(null);

    // The button that was pressed is gone, so the focus needs a new place.
    const focusHeading = () => heading.current?.focus();

    async function logOutAll() {
        await logOutOthers.mutateAsync();

        toast.add({
            type: "success",
            title: "All other devices are logged out",
        });
        focusHeading();
    }

    return (
        <SettingsSection
            id="devices"
            title="Devices"
            help="These devices are logged in to your account. If you do not know one, log it out and change your password."
            headingRef={heading}
        >
            {devices.isPending && (
                <LoadingIndicator>Loading your devices…</LoadingIndicator>
            )}

            {devices.isLoadingError && (
                <div className="flex max-w-md flex-col items-start gap-5">
                    <Alert variant="error">
                        <AlertTitle>We could not load your devices</AlertTitle>
                        <AlertDescription>
                            {devices.error.message}
                        </AlertDescription>
                    </Alert>

                    <Button
                        variant="outline"
                        loading={devices.isFetching}
                        onClick={() => devices.refetch()}
                    >
                        Try again
                    </Button>
                </div>
            )}

            {devices.data && (
                <ul className="flex flex-col gap-6">
                    {devices.data.map((device) => (
                        <DeviceRow
                            key={device.id}
                            device={device}
                            now={devices.dataUpdatedAt}
                            onLoggedOut={focusHeading}
                        />
                    ))}
                </ul>
            )}

            {devices.data && devices.data.length > 2 && (
                <ConfirmDialog
                    trigger={
                        <Button variant="outline" className="mt-8">
                            Log out all other devices
                        </Button>
                    }
                    title="Log out all other devices?"
                    description="Only this device stays logged in. On the others, you need to log in again."
                    confirmLabel="Log out all"
                    onConfirm={logOutAll}
                />
            )}
        </SettingsSection>
    );
}
