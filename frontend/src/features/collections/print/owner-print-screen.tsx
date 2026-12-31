"use client";

import { BackLink } from "@/components/back-link";
import { LoadingIndicator } from "@/components/ui/spinner";
import { isMine } from "@/features/access/own-thing";
import { picturesAddressOf } from "@/features/notes/editor/pictures/note-picture";
import { loadNote } from "@/features/notes/queries";
import { ItemProblem } from "@/features/sharing/owner/item-problem";
import { withIds } from "@/lib/api-path";
import { type Collection, useCollection } from "../queries";
import { hasOpenLink } from "../share/share-collection";
import { PrintScreen } from "./print-screen";

/** For the owner, and for people in the list. */
export function OwnerPrintScreen({ collectionId }: { collectionId: string }) {
    const { data, error, isFetching, refetch } = useCollection(collectionId);

    if (data) {
        return (
            <PrintScreen
                collection={{
                    ...data,
                    // Somebody else will read this paper.
                    things: data.things.filter(({ isPrivate }) => !isPrivate),
                }}
                owner={
                    isMine(data.access) ? undefined : data.access.owner?.name
                }
                link={linkOf(data)}
                loadNote={loadFullNote}
                back={
                    <BackLink href={`/collections/${collectionId}`}>
                        {data.name}
                    </BackLink>
                }
            />
        );
    }

    return error ? (
        <ItemProblem
            kind="collection"
            error={error}
            loading={isFetching}
            onTryAgain={() => refetch()}
            listHref="/collections"
        />
    ) : (
        <LoadingIndicator>Loading the collection…</LoadingIndicator>
    );
}

/** A closed link on paper would only confuse people. */
const linkOf = (collection: Collection) =>
    hasOpenLink(collection)
        ? {
              url: collection.share!.url,
              qrCode: `/api/v1${withIds("/collections/{collectionId}/qr-code", { collectionId: collection.id })}?format=SVG`,
          }
        : undefined;

async function loadFullNote(noteId: string) {
    const { content } = await loadNote(noteId);

    return { content, picturesAddress: picturesAddressOf(noteId) };
}
