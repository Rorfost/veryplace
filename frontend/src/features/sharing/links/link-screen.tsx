"use client";

import { useRouter } from "next/navigation";
import { ExternalLinkIcon } from "lucide-react";
import { MainHeading } from "@/components/main-heading";
import { PageSection } from "@/components/page-section";
import { LoadingIndicator } from "@/components/ui/spinner";
import { ThingCollections } from "@/features/collections/add-to-collection-button";
import { BackToList } from "@/features/collections/back-to-collection";
import { toast } from "@/components/ui/toast";
import { ProfileSwitch } from "@/features/public-profile/profile-switch";
import { withIds } from "@/lib/api-path";
import { withoutScheme } from "@/lib/short-address";
import { OpensSection } from "../analytics/opens-section";
import { ShareBox } from "../box/share-box";
import { DeleteSection } from "../owner/delete-section";
import { ItemProblem } from "../owner/item-problem";
import { EditLinkForm } from "./edit-link-form";
import { useDeleteLink, useUpdateLink } from "./mutations";
import { type Link, linkKey, toShare, useLink } from "./queries";

/** Everything about one short link. */
export function LinkScreen({ linkId }: { linkId: string }) {
    const link = useLink(linkId);

    return (
        <>
            <BackToList href="/links">Links</BackToList>

            {link.isPending && (
                <LoadingIndicator>Loading your link…</LoadingIndicator>
            )}

            {link.isLoadingError && (
                <ItemProblem
                    kind="link"
                    error={link.error}
                    loading={link.isFetching}
                    onTryAgain={() => link.refetch()}
                    listHref="/links"
                />
            )}

            {link.data && <LinkDetails link={link.data} />}
        </>
    );
}

function LinkDetails({ link }: { link: Link }) {
    const router = useRouter();
    const update = useUpdateLink(link.id);
    const remove = useDeleteLink(link.id);
    const isBlocked = link.status === "BLOCKED";

    async function deleteLink() {
        await remove.mutateAsync();

        toast.add({ type: "success", title: "Link deleted" });
        router.replace("/links");
    }

    return (
        <div className="flex flex-col gap-10">
            <div className="flex max-w-3xl flex-col gap-2">
                <MainHeading className="text-2xl wrap-anywhere md:text-3xl">
                    {withoutScheme(link.shortUrl)}
                </MainHeading>

                <TargetAddress link={link} isBlocked={isBlocked} />
                {!isBlocked && (
                    <ThingCollections
                        thing={{ kind: "LINK", id: link.id }}
                        className="-ml-2.5 self-start"
                    />
                )}
            </div>

            <PageSection title="Share" help="Who can open this link, and how.">
                <ShareBox
                    kind="link"
                    share={toShare(link)}
                    actions={{
                        change: async (changes) =>
                            toShare(await update.mutateAsync(changes)),
                    }}
                    qrCodePath={withIds("/links/{linkId}/qr-code", {
                        linkId: link.id,
                    })}
                    hidesAddress
                    forEverybody={
                        <ProfileSwitch
                            kind="LINK"
                            thingId={link.id}
                            share={toShare(link)}
                        />
                    }
                />
            </PageSection>

            <OpensSection
                kind="link"
                item={link}
                itemKey={linkKey(link.id)}
                path={withIds("/links/{linkId}/analytics", { linkId: link.id })}
            />

            {!isBlocked && (
                <>
                    <PageSection
                        title="Where it goes"
                        help="Change the website that the link opens."
                    >
                        <EditLinkForm link={link} />
                    </PageSection>

                    <DeleteSection kind="link" deleteItem={deleteLink} />
                </>
            )}
        </div>
    );
}

/** Where the link goes. A blocked address may be dangerous, so nobody can click it. */
function TargetAddress({
    link,
    isBlocked,
}: {
    link: Link;
    isBlocked: boolean;
}) {
    const address = withoutScheme(link.targetUrl);

    if (isBlocked) {
        return (
            <p className="text-lg wrap-anywhere text-muted-foreground">
                Address: {address}
            </p>
        );
    }

    return (
        <p className="text-lg text-muted-foreground">
            Opens{" "}
            <a
                href={link.targetUrl}
                target="_blank"
                rel="noreferrer"
                className="rounded-sm text-link underline decoration-1 underline-offset-4 wrap-anywhere hover:decoration-2 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
            >
                {address}
                <ExternalLinkIcon
                    aria-label="(new tab)"
                    className="ml-1.5 inline size-4 align-[-0.125em]"
                />
            </a>
        </p>
    );
}
