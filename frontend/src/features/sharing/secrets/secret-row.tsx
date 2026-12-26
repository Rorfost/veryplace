import { Trash2Icon } from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { itemIcons } from "@/components/item-kinds";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { toast } from "@/components/ui/toast";
import { toDayAndTime, toEndInSentence } from "@/lib/day-name";
import { useDeleteSecret } from "./mutations";
import type { Secret } from "./queries";

type SecretRowProps = {
    secret: Secret;
    /** When the list arrived, in milliseconds. */
    now: number;
    onDeleted: () => void;
};

/** One line in the list of secrets. It has no page and no link, because only the reader has the key. */
export function SecretRow({ secret, now, onDeleted }: SecretRowProps) {
    const remove = useDeleteSecret(secret.id);
    const name = secret.label ?? "Secret without a label";
    const isWaiting = secret.status === "ACTIVE";

    async function deleteSecret() {
        await remove.mutateAsync();

        toast.add({ type: "success", title: "Secret deleted" });
        onDeleted();
    }

    return (
        <li className="flex items-start gap-4 border-b py-4 last:border-0">
            <IconBox
                icon={itemIcons.secret}
                tone={isWaiting ? "soft" : "quiet"}
            />

            <div className="min-w-0 flex-1">
                <p className="line-clamp-2 font-semibold wrap-anywhere">
                    {name}
                </p>
                <p className="text-pretty text-muted-foreground">
                    {describeSecret(secret, now)}
                </p>
            </div>

            {secret.status !== "BLOCKED" && (
                <ConfirmDialog
                    trigger={
                        <Button
                            variant="ghost"
                            size="icon"
                            aria-label={`Delete ${name}`}
                            className="-my-0.5"
                        >
                            <Trash2Icon aria-hidden="true" />
                        </Button>
                    }
                    title="Delete this secret?"
                    description={
                        isWaiting
                            ? "Nobody has opened it yet, and then nobody can. You cannot undo this."
                            : "Nobody can open it anymore. This only takes it out of your list."
                    }
                    confirmLabel="Delete secret"
                    destructive
                    onConfirm={deleteSecret}
                    errorMessage="We could not delete this secret. Please try again."
                />
            )}
        </li>
    );
}

function describeSecret(secret: Secret, now: number) {
    if (secret.openedAt) {
        return `Opened ${toDayAndTime(secret.openedAt, now)}`;
    }

    switch (secret.status) {
        case "ACTIVE":
            return `Not opened yet. Works until ${toEndInSentence(secret.expiresAt, now)}.`;

        case "BLOCKED":
            return "Blocked by VeryPlace";

        default:
            return "Expired. Nobody opened it.";
    }
}
