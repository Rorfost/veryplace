import { useCallback } from "react";
import { useQueryClient } from "@tanstack/react-query";
import { ArrowLeftIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { PrintScreen } from "@/features/collections/print/print-screen";
import { type SharedCollection, sharedNoteQuery } from "./queries";

type VisitorPrintScreenProps = {
    visitKey: string;
    collection: SharedCollection;
    onBack: () => void;
};

/** It belongs to the visit that is open, so it does not count as one more open. */
export function VisitorPrintScreen({
    visitKey,
    collection,
    onBack,
}: VisitorPrintScreenProps) {
    const queryClient = useQueryClient();
    const loadNote = useCallback(
        (noteId: string) =>
            // A note that the visitor read already is still here.
            queryClient.fetchQuery({
                ...sharedNoteQuery(visitKey, noteId),
                staleTime: Infinity,
            }),
        [queryClient, visitKey],
    );

    return (
        <PrintScreen
            collection={collection}
            owner={collection.owner?.name}
            link={{
                url: window.location.origin + window.location.pathname,
                qrCode: `${collection.picturesAddress}qr-code`,
            }}
            loadNote={loadNote}
            back={
                <Button
                    variant="ghost"
                    onClick={onBack}
                    className="mb-2 -ml-4 text-muted-foreground"
                >
                    <ArrowLeftIcon aria-hidden="true" />
                    Back to the collection
                </Button>
            }
        />
    );
}
