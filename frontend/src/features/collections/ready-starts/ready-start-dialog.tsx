import { useRouter } from "next/navigation";
import { itemIcons, toItemKind } from "@/components/item-kinds";
import { Button } from "@/components/ui/button";
import {
    Dialog,
    DialogContent,
    DialogDescription,
    DialogFooter,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import { FormError } from "@/components/ui/form";
import { ReadyStartList } from "./ready-start-list";
import { type ReadyStart, useStart } from "./use-ready-starts";

type ReadyStartDialogProps = {
    isOpen: boolean;
    onClose: () => void;
    /** Without one, the user first chooses from the list. */
    chosen: ReadyStart | undefined;
    onChoose: (start: ReadyStart | undefined) => void;
};

/** Shows what is in an example, and makes a collection out of it. */
export function ReadyStartDialog({
    isOpen,
    onClose,
    chosen,
    onChoose,
}: ReadyStartDialogProps) {
    return (
        <Dialog open={isOpen} onOpenChange={(open) => !open && onClose()}>
            <DialogContent>
                {chosen ? (
                    <Preview
                        key={chosen.id}
                        start={chosen}
                        onBack={() => onChoose(undefined)}
                    />
                ) : (
                    <>
                        <DialogHeader>
                            <DialogTitle>Start from an example</DialogTitle>
                            <DialogDescription>
                                A few notes and tasks to begin with. You can
                                change or delete everything.
                            </DialogDescription>
                        </DialogHeader>
                        <ReadyStartList onChoose={onChoose} />
                    </>
                )}
            </DialogContent>
        </Dialog>
    );
}

type PreviewProps = { start: ReadyStart; onBack: () => void };

function Preview({ start, onBack }: PreviewProps) {
    const router = useRouter();
    const use = useStart();

    return (
        <>
            <DialogHeader>
                <DialogTitle>{start.name}</DialogTitle>
                <DialogDescription>
                    {start.description} This is in it:
                </DialogDescription>
            </DialogHeader>

            <div className="flex flex-col gap-4">
                {start.parts.map(({ title, things }) => (
                    <section key={title} aria-label={title ?? undefined}>
                        {title && (
                            <h3 className="mb-1.5 font-semibold">{title}</h3>
                        )}
                        <ul className="flex flex-col gap-1.5">
                            {things.map(({ kind, name }) => {
                                const Icon = itemIcons[toItemKind(kind)];

                                return (
                                    <li key={name} className="flex gap-2.5">
                                        <Icon
                                            aria-hidden="true"
                                            className="mt-1 size-4 shrink-0 text-muted-foreground"
                                        />
                                        <span className="min-w-0">{name}</span>
                                    </li>
                                );
                            })}
                        </ul>
                    </section>
                ))}
            </div>

            <FormError>{use.error?.message}</FormError>

            <DialogFooter>
                <Button
                    variant="outline"
                    disabled={use.isPending}
                    onClick={onBack}
                >
                    Other examples
                </Button>
                <Button
                    autoFocus
                    loading={use.isPending || use.isSuccess}
                    onClick={() =>
                        use.mutate(start.id, {
                            onSuccess: ({ id }) =>
                                router.push(`/collections/${id}`),
                        })
                    }
                >
                    Use this
                </Button>
            </DialogFooter>
        </>
    );
}
