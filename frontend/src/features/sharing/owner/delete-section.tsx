import { PageSection } from "@/components/page-section";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";

type DeleteSectionProps = {
    /** Such as "link". */
    kind: string;
    deleteItem: () => Promise<unknown>;
};

/** Deletes a link or a text for good. */
export function DeleteSection({ kind, deleteItem }: DeleteSectionProps) {
    return (
        <PageSection
            title="Delete"
            help={`The ${kind} and its numbers are then gone for good.`}
        >
            <ConfirmDialog
                trigger={
                    <Button variant="outline" className="text-error">
                        Delete {kind}
                    </Button>
                }
                title={`Delete this ${kind} for good?`}
                description="Nobody can open it anymore, and its numbers are gone too. You cannot undo this. To stop it only for some time, choose “Only me”."
                confirmLabel={`Delete ${kind}`}
                destructive
                onConfirm={async () => void (await deleteItem())}
                errorMessage={`We could not delete this ${kind}. Please try again.`}
            />
        </PageSection>
    );
}
