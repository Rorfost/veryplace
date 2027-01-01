"use client";

import Link from "next/link";
import { showProblem } from "@/components/show-problem";
import { SwitchRow } from "@/components/switch-row";
import type { ShareInBox } from "@/features/sharing/box/share";
import { type ThingOnProfile, useShowOnProfile } from "./mutations";
import { useMyProfile } from "./queries";

type ProfileSwitchProps = ThingOnProfile & {
    /** Null when it has no link. */
    share: ShareInBox | null;
};

/** In the box of everything with a link: puts it on the public profile. */
export function ProfileSwitch({ kind, thingId, share }: ProfileSwitchProps) {
    const profile = useMyProfile().data;
    const show = useShowOnProfile();

    if (!profile || share?.status !== "ACTIVE") {
        return null;
    }

    const isOnProfile = profile.things.some(({ id }) => id === thingId);
    const isProtected =
        share.hasPassword ||
        share.expiresAt !== null ||
        share.maxOpens !== null;
    const isOff = !profile.isOn || profile.blockReason !== null;

    return (
        <div>
            <SwitchRow
                title="On my public profile"
                text={describe()}
                isOn={show.isPending ? show.variables.isShown : isOnProfile}
                isDisabled={isProtected && !isOnProfile}
                onChange={(isShown) =>
                    show.mutate(
                        { kind, thingId, isShown },
                        { onError: showProblem },
                    )
                }
            />

            {isOnProfile && isOff && (
                <Link
                    href="/profile/public"
                    className="inline-flex min-h-control items-center rounded-sm font-medium text-link underline underline-offset-4 focus-visible:outline-2 focus-visible:outline-ring"
                >
                    Open your public profile
                </Link>
            )}
        </div>
    );

    function describe() {
        if (isProtected) {
            return isOnProfile
                ? "Hidden there now, because the link has a password, an end date or a limit."
                : "Only for a link without a password, an end date and a limit.";
        }

        return isOnProfile && isOff
            ? "Your public profile is off, so nobody sees it there yet."
            : "Everybody who opens your profile finds it there.";
    }
}
