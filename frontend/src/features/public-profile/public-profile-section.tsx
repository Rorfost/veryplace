"use client";

import { useId } from "react";
import { showProblem } from "@/components/show-problem";
import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { ButtonLink } from "@/components/ui/button-link";
import { ChoiceGroup } from "@/components/ui/choice-group";
import { useAccount } from "@/features/account/session/login-watcher";
import { useChangeProfile } from "./mutations";
import { useMyProfile } from "./queries";

const choices = [
    {
        value: "PRIVATE",
        label: "Private",
        description:
            "Only people who share something with you see your name and photo.",
    },
    {
        value: "PUBLIC",
        label: "Public",
        description:
            "Everybody can open your page with your name, username and photo.",
    },
] as const;

/** In the profile: who can see the user. The page itself has its own editor. */
export function PublicProfileSection() {
    const headingId = useId();
    const { username } = useAccount();
    const profile = useMyProfile().data;
    const change = useChangeProfile();

    const isOn = change.isPending ? change.variables.isOn : profile?.isOn;
    const isStopped = profile !== undefined && profile.blockReason !== null;

    return (
        <section
            aria-labelledby={headingId}
            className="flex flex-col gap-4 rounded-xl border bg-card p-5 sm:p-6"
        >
            <h2 id={headingId} className="text-lg font-semibold">
                Who can see your profile?
            </h2>

            <ChoiceGroup
                aria-label="Who can see your profile?"
                options={choices}
                value={isOn === undefined ? null : isOn ? "PUBLIC" : "PRIVATE"}
                onValueChange={(value) =>
                    change.mutate(
                        { isOn: value === "PUBLIC" },
                        { onError: showProblem },
                    )
                }
                className="grid gap-3 sm:grid-cols-2"
            />

            {isStopped && (
                <Alert variant="warning">
                    <AlertTitle>Our team stopped your public page</AlertTitle>
                    <AlertDescription>
                        Nobody can open it now. Your page says why.
                    </AlertDescription>
                </Alert>
            )}

            <div className="flex flex-wrap gap-2">
                {isOn && !isStopped && (
                    <ButtonLink href={`/u/${username}`} prefetch={false}>
                        Open your page
                    </ButtonLink>
                )}
                <ButtonLink href="/profile/public" variant="outline">
                    {isOn ? "Edit your page" : "Set up your page"}
                </ButtonLink>
                <ButtonLink href="/profile/followers" variant="ghost">
                    Followers
                </ButtonLink>
            </div>
        </section>
    );
}
