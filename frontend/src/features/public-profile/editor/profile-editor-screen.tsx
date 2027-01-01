"use client";

import { useForm, useWatch } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { BackLink } from "@/components/back-link";
import { LoadingProblem } from "@/components/loading-problem";
import { PageHeading } from "@/components/page-heading";
import { LoadingIndicator } from "@/components/ui/spinner";
import { useAccount } from "@/features/account/session/login-watcher";
import { usePublicCollections } from "@/features/community/queries";
import { ProfileView } from "../profile-view";
import { type MyProfile, useMyProfile } from "../queries";
import { AboutSection } from "./about-section";
import { LinksSection } from "./links-section";
import { LookSection } from "./look-section";
import {
    aboutSchema,
    type AboutValues,
    linksSchema,
    type LinksValues,
    toFormLinks,
    toPreviewLinks,
} from "./schemas";
import { StatusCard } from "./status-card";
import { ThingsSection } from "./things-section";

/** Where the user makes the public page. Next to it is what visitors see. */
export function ProfileEditorScreen() {
    const profile = useMyProfile();

    return (
        <div className="@container">
            <BackLink href="/profile">Profile</BackLink>
            <PageHeading>Public profile</PageHeading>

            {profile.isPending && (
                <LoadingIndicator className="mt-8">
                    Loading your public profile…
                </LoadingIndicator>
            )}

            {profile.isLoadingError && (
                <div className="mt-8">
                    <LoadingProblem
                        title="We could not load your public profile"
                        message={profile.error.message}
                        loading={profile.isFetching}
                        onTryAgain={() => profile.refetch()}
                    />
                </div>
            )}

            {profile.data && <Editor profile={profile.data} />}
        </div>
    );
}

function Editor({ profile }: { profile: MyProfile }) {
    const { name, username, photoUrl } = useAccount();

    // Both forms live here, so the preview shows every letter that the user types.
    const aboutForm = useForm<AboutValues>({
        resolver: zodResolver(aboutSchema),
        defaultValues: { about: profile.about ?? "" },
    });
    const linksForm = useForm<LinksValues>({
        resolver: zodResolver(linksSchema),
        defaultValues: { links: toFormLinks(profile.links) },
    });
    const collections = usePublicCollections({
        tab: "NEWEST",
        author: username ?? "",
    });
    const about = useWatch({ control: aboutForm.control, name: "about" });
    const links = useWatch({ control: linksForm.control, name: "links" });

    return (
        <div className="mt-8 grid gap-x-12 gap-y-12 @min-[52rem]:grid-cols-[minmax(0,1fr)_21rem] @6xl:grid-cols-[minmax(0,1fr)_25rem]">
            <div className="flex max-w-xl min-w-0 flex-col gap-10">
                <StatusCard profile={profile} username={username ?? ""} />
                <AboutSection
                    form={aboutForm}
                    showsPhoto={profile.showsPhoto}
                    hasPhoto={photoUrl !== null}
                />
                <LinksSection form={linksForm} />
                <ThingsSection things={profile.things} />
                <LookSection profile={profile} />
            </div>

            <aside aria-label="Preview" className="min-w-0">
                <div className="max-w-xl @min-[52rem]:sticky @min-[52rem]:top-8">
                    <p className="mb-3 font-medium text-muted-foreground">
                        What visitors see
                    </p>
                    <div className="overflow-y-auto rounded-2xl border bg-card p-6 @min-[52rem]:max-h-[calc(100dvh-7rem)]">
                        <ProfileView
                            isPreview
                            published={collections.data?.pages.flatMap(
                                (page) => page.collections,
                            )}
                            profile={{
                                name,
                                username: username ?? "",
                                photoUrl: profile.showsPhoto ? photoUrl : null,
                                about: about.trim() || null,
                                layout: profile.layout,
                                thingsFirst: profile.thingsFirst,
                                links: toPreviewLinks(links),
                                things: profile.things.filter(
                                    ({ whyHidden }) => whyHidden === null,
                                ),
                            }}
                        />
                    </div>
                </div>
            </aside>
        </div>
    );
}
