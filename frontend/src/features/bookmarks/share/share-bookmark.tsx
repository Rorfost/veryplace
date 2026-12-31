import NextLink from "next/link";
import { LoadingProblem } from "@/components/loading-problem";
import { LoadingIndicator } from "@/components/ui/spinner";
import { ShareBox } from "@/features/sharing/box/share-box";
import { ShareWindow } from "@/features/sharing/box/share-window";
import { toShare } from "@/features/sharing/links/queries";
import { withIds } from "@/lib/api-path";
import { useWebsiteLink } from "./use-website-link";

type ShareBookmarkProps = {
    /** The website of the bookmark. */
    url: string;
    name: string;
    isOpen: boolean;
    onOpenChange: (isOpen: boolean) => void;
};

/**
 * Shares the website of a bookmark with a normal short link. The bookmark itself stays private. When
 * the user already has a link to this website, it shows that one.
 */
export function ShareBookmark({ url, ...window }: ShareBookmarkProps) {
    return (
        <ShareWindow {...window}>
            <WebsiteShareBox url={url} />
        </ShareWindow>
    );
}

function WebsiteShareBox({ url }: { url: string }) {
    const { found, create, change } = useWebsiteLink(url);

    if (found.isPending) {
        return <LoadingIndicator>Looking for your link…</LoadingIndicator>;
    }

    if (found.isLoadingError) {
        return (
            <LoadingProblem
                title="We could not load the link"
                message={found.error.message}
                loading={found.isFetching}
                onTryAgain={() => found.refetch()}
            />
        );
    }

    const link = found.data ?? null;

    return (
        <ShareBox
            kind="link"
            share={link && toShare(link)}
            actions={{
                create: create.mutateAsync,
                change: async (changes) =>
                    toShare(
                        await change.mutateAsync({ linkId: link!.id, changes }),
                    ),
            }}
            qrCodePath={
                link
                    ? withIds("/links/{linkId}/qr-code", { linkId: link.id })
                    : undefined
            }
        >
            {link && (
                <p className="mt-2 text-pretty text-muted-foreground">
                    This is a normal short link, so it stays when you delete the
                    bookmark. You find its numbers{" "}
                    <NextLink
                        href={`/links/${link.id}`}
                        className="rounded-sm text-link underline decoration-1 underline-offset-4 hover:decoration-2 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
                    >
                        in your links
                    </NextLink>
                    .
                </p>
            )}
        </ShareBox>
    );
}
