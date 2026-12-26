import { useState } from "react";
import { PageSection } from "@/components/page-section";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { FormError } from "@/components/ui/form";
import { toast } from "@/components/ui/toast";
import type { ApiError } from "@/lib/api-client";

type StopSectionProps = {
    /** Such as "link". */
    kind: string;
    isTurnedOff: boolean;
    turnOff: (turnedOff: boolean) => Promise<unknown>;
    deleteItem: () => Promise<unknown>;
};

/** Stops an item for now, or for good. */
export function StopSection({
    kind,
    isTurnedOff,
    turnOff,
    deleteItem,
}: StopSectionProps) {
    const [isWorking, setIsWorking] = useState(false);
    const [problem, setProblem] = useState<string>();

    async function switchOnOrOff() {
        setIsWorking(true);
        setProblem(undefined);

        try {
            await turnOff(!isTurnedOff);
            toast.add({
                type: "success",
                title: `This ${kind} is turned ${isTurnedOff ? "on" : "off"}`,
            });
        } catch (error) {
            setProblem((error as ApiError).message);
        } finally {
            setIsWorking(false);
        }
    }

    return (
        <PageSection
            title="Turn off or delete"
            help={`When it is turned off, nobody can open the ${kind}, but everything stays here. Deleting is for good.`}
        >
            <div className="flex flex-col gap-5">
                <FormError>{problem}</FormError>

                <div className="flex flex-wrap gap-3">
                    <Button
                        variant="outline"
                        loading={isWorking}
                        onClick={switchOnOrOff}
                    >
                        {isTurnedOff ? "Turn on" : "Turn off"}
                    </Button>

                    <ConfirmDialog
                        trigger={
                            <Button variant="outline" className="text-error">
                                Delete {kind}
                            </Button>
                        }
                        title={`Delete this ${kind} for good?`}
                        description={`Nobody can open it anymore, and its numbers are gone too. You cannot undo this. To stop it only for some time, turn it off.`}
                        confirmLabel={`Delete ${kind}`}
                        destructive
                        onConfirm={async () => void (await deleteItem())}
                        errorMessage={`We could not delete this ${kind}. Please try again.`}
                    />
                </div>
            </div>
        </PageSection>
    );
}
