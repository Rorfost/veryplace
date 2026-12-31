import { SwitchRow } from "@/components/switch-row";
import { showProblem } from "@/components/show-problem";
import { Alert } from "@/components/ui/alert";
import { ChoiceGroup } from "@/components/ui/choice-group";
import {
    Dialog,
    DialogContent,
    DialogDescription,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import { LoadingIndicator } from "@/components/ui/spinner";
import { type Taking, useManageWork, useWork, type Work } from "./queries";

type WorkRulesDialogProps = {
    collectionId: string;
    isOpen: boolean;
    onClose: () => void;
};

type Kind = "OFF" | "OPEN" | "SECRET";

const kinds: { value: Kind; label: string; description: string }[] = [
    {
        value: "OFF",
        label: "Nobody takes something",
        description: "You can still give things to people.",
    },
    {
        value: "OPEN",
        label: "Everybody can take something",
        description: "Such as who brings what. Everybody sees who takes what.",
    },
    {
        value: "SECRET",
        label: "Wish list",
        description:
            "Such as a birthday. Your guests see what is taken, and you do not.",
    },
];

/** Lets people take things of a collection. Every change counts at once. */
export function WorkRulesDialog({
    collectionId,
    isOpen,
    onClose,
}: WorkRulesDialogProps) {
    return (
        <Dialog open={isOpen} onOpenChange={(open) => !open && onClose()}>
            <DialogContent className="max-w-lg">
                <DialogHeader>
                    <DialogTitle>Let people take things</DialogTitle>
                    <DialogDescription>
                        A tap on “I’ll take this” is enough. It needs a login,
                        so everybody knows who it is.
                    </DialogDescription>
                </DialogHeader>
                <Rules collectionId={collectionId} />
            </DialogContent>
        </Dialog>
    );
}

function Rules({ collectionId }: { collectionId: string }) {
    const work = useWork({ collectionId });
    const { changeRules } = useManageWork(collectionId);

    if (!work.data) {
        return work.isError ? (
            <Alert variant="error">{work.error.message}</Alert>
        ) : (
            <LoadingIndicator>Loading…</LoadingIndicator>
        );
    }

    const { taking, checksWork, tellsDone } = work.data;
    const change = (
        part: Partial<Pick<Work, "checksWork" | "tellsDone">> & {
            taking?: Taking;
        },
    ) =>
        changeRules.mutate(
            { taking, checksWork, tellsDone, ...part },
            { onError: showProblem },
        );
    const isSecret = taking === "SECRET" || taking === "SECRET_COUNT";

    return (
        <div className="flex flex-col gap-6">
            <ChoiceGroup
                aria-label="Who can take something"
                options={kinds}
                value={taking === "SECRET_COUNT" ? "SECRET" : taking}
                onValueChange={(taking) => change({ taking })}
                className="flex-col"
            />

            {isSecret ? (
                <>
                    <SwitchRow
                        title="Show me how many are taken"
                        text="Only the number for each thing, and never who."
                        isOn={taking === "SECRET_COUNT"}
                        onChange={(isOn) =>
                            change({ taking: isOn ? "SECRET_COUNT" : "SECRET" })
                        }
                    />
                    <p className="text-sm text-pretty text-muted-foreground">
                        We never show or email you what is taken. Somebody who
                        opens the link with a second account can still look, so
                        it is a surprise only as long as you want one. When you
                        end the wish list, everything is free again.
                    </p>
                </>
            ) : (
                <>
                    <SwitchRow
                        title="I check it first"
                        text="What somebody finished waits until you say that it is fine."
                        isOn={checksWork}
                        onChange={(checksWork) => change({ checksWork })}
                    />
                    <SwitchRow
                        title="Tell me what is done"
                        text="At most one email each day."
                        isOn={tellsDone}
                        onChange={(tellsDone) => change({ tellsDone })}
                    />
                </>
            )}
        </div>
    );
}
