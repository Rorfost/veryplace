import { cache } from "react";
import type { Metadata } from "next";
import { headers } from "next/headers";
import { notFound } from "next/navigation";
import { FreshVisit } from "@/components/fresh-visit";
import { Message } from "@/components/message";
import { getLoginState } from "@/features/account/session/login-state";
import { findProfile } from "@/features/public-profile/page/find-profile";
import { PublicProfileScreen } from "@/features/public-profile/page/public-profile-screen";

type Props = PageProps<"/u/[username]">;

/**
 * The page may wait, because visitors come from other websites. The proxy already sent away everybody
 * with an old username or an unknown one.
 */
export const instant = false;

/** The title and the page both need the answer, and one visit asks only once. */
const findForVisit = cache(async (username: string) =>
    findProfile(username, await headers()),
);

export async function generateMetadata({ params }: Props): Promise<Metadata> {
    const profile = await findForVisit((await params).username);

    if (typeof profile === "string") {
        return { title: "Profile" };
    }

    return {
        title: `${profile.name} (@${profile.username})`,
        description: profile.about ?? `The page of ${profile.name}.`,
    };
}

export default async function PublicProfilePage({ params }: Props) {
    const profile = await findForVisit((await params).username);

    if (profile === "nobody") {
        notFound();
    }

    if (typeof profile === "string") {
        return (
            <Message
                isBroken
                title="This page does not open now"
                text={
                    profile === "too many"
                        ? "Too many pages were opened from your network. Wait a few minutes, and load this page again."
                        : "Something went wrong on our side. Load this page again in a moment."
                }
            >
                {null}
            </Message>
        );
    }

    const { status } = await getLoginState();

    return (
        <FreshVisit>
            <PublicProfileScreen
                profile={profile}
                isLoggedIn={status === "logged in"}
            />
        </FreshVisit>
    );
}
