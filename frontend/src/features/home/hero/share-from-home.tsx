import { use } from "react";
import { GuestComposer } from "@/features/sharing/guests/guest-composer";
import type { GuestKind } from "@/features/sharing/guests/schemas";

type ShareFromHomeProps = {
    isLoggedIn: Promise<boolean>;
    isGuestSharingOn: Promise<boolean>;
    onKindChange: (kind: GuestKind | null) => void;
};

/** One small part of VeryPlace that works at once. Users have the same with more options inside. */
export function ShareFromHome({
    isLoggedIn,
    isGuestSharingOn,
    onKindChange,
}: ShareFromHomeProps) {
    if (use(isLoggedIn) || !use(isGuestSharingOn)) {
        return null;
    }

    return (
        <div className="mt-9 max-w-2xl">
            <GuestComposer
                label="Something to share right now? No account needed."
                linksToList
                onKindChange={onKindChange}
            />
        </div>
    );
}
