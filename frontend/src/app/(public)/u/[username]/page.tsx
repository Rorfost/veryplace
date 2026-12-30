import { cache } from "react";
import type { Metadata } from "next";
import { headers } from "next/headers";
import { notFound } from "next/navigation";
import { FreshVisit } from "@/components/fresh-visit";
import { Message, MessagePage } from "@/components/message";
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
        return { title: "Profile", robots: { index: false } };
    }

    return {
        title: `${profile.name} (@${profile.username})`,
        description: profile.about ?? `The page of ${profile.name}.`,
        // The user shares the address with people, and not with search engines.
        robots: { index: false },
    };
}

export default async function PublicProfilePage({ params }: Props) {
    const profile = await findForVisit((await params).username);

    if (profile === "nobody") {
        notFound();
    }

    if (typeof profile === "string") {
        return (
            <MessagePage>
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
            </MessagePage>
        );
    }

    return (
        <FreshVisit>
            <MessagePage>
                <PublicProfileScreen profile={profile} />
            </MessagePage>
        </FreshVisit>
    );
}
