"use client";

import { useRouter } from "next/navigation";
import { ExternalLinkIcon } from "lucide-react";
import { BackLink } from "@/components/back-link";
import { MainHeading } from "@/components/main-heading";
import { PageSection } from "@/components/page-section";
import { CopyButton } from "@/components/ui/copy-button";
import { LoadingIndicator } from "@/components/ui/spinner";
import { toast } from "@/components/ui/toast";
import { withIds } from "@/lib/api-path";
import { withoutScheme } from "@/lib/short-address";
import { OpensSection } from "../analytics/opens-section";
import { ItemNotice } from "../owner/item-notice";
import { ItemProblem } from "../owner/item-problem";
import { StopSection } from "../owner/stop-section";
import { EditLinkForm } from "./edit-link-form";
import { LinkQrCode } from "./link-qr-code";
import { useDeleteLink, useUpdateLink } from "./mutations";
import { type Link, linkKey, useLink } from "./queries";

/** Everything about one short link. */
export function LinkScreen({ linkId }: { linkId: string }) {
    const link = useLink(linkId);

    return (
        <>
            <BackLink href="/links">Links</BackLink>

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
            <div className="flex max-w-3xl flex-col gap-5">
                <div className="flex flex-col gap-2">
                    <MainHeading className="text-2xl wrap-anywhere md:text-3xl">
                        {withoutScheme(link.shortUrl)}
                    </MainHeading>

                    <TargetAddress link={link} isBlocked={isBlocked} />
                </div>

                <ItemNotice item={link} kind="link" />

                {!isBlocked && (
                    <div className="flex flex-wrap gap-3">
                        <CopyButton text={link.shortUrl} label="Copy link" />
                        <LinkQrCode link={link} />
                    </div>
                )}
            </div>

            <OpensSection
                kind="link"
                item={link}
                itemKey={linkKey(link.id)}
                path={withIds("/links/{linkId}/analytics", { linkId: link.id })}
            />

            {!isBlocked && (
                <>
                    <PageSection
                        title="Address and options"
                        help="Change where the link goes and who can open it."
                    >
                        <EditLinkForm link={link} />
                    </PageSection>

                    <StopSection
                        kind="link"
                        isTurnedOff={link.status === "TURNED_OFF"}
                        turnOff={(turnedOff) =>
                            update.mutateAsync({ turnedOff })
                        }
                        deleteItem={deleteLink}
                    />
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
