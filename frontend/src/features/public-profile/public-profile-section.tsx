"use client";

import { GlobeIcon, LockIcon } from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { ButtonLink } from "@/components/ui/button-link";
import { useMyProfile } from "./queries";

/** In the profile: says if everybody can see the public page, and leads to it. */
export function PublicProfileSection() {
    const profile = useMyProfile().data;
    const isOn = profile?.isOn && profile.blockReason === null;

    return (
        <section className="flex flex-col gap-4 rounded-xl border bg-card p-5 sm:flex-row sm:items-center sm:p-6">
            <div className="flex min-w-0 flex-1 items-start gap-3.5">
                <IconBox
                    icon={isOn ? GlobeIcon : LockIcon}
                    tone={isOn ? "strong" : "soft"}
                    className="mt-0.5"
                />
                <div className="min-w-0">
                    <h2 className="text-lg font-semibold">Public profile</h2>
                    <p className="text-pretty text-muted-foreground">
                        {isOn
                            ? "Everybody with the address can see it."
                            : "One page with your links and the things that you want to show."}
                    </p>
                </div>
            </div>
            <ButtonLink
                href="/profile/public"
                variant="outline"
                className="self-start sm:self-center"
            >
                {isOn ? "Edit page" : "Set up page"}
            </ButtonLink>
        </section>
    );
}
