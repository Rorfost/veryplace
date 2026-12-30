import { useState } from "react";
import { zodResolver } from "@hookform/resolvers/zod";
import { Controller, useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { ChoiceGroup } from "@/components/ui/choice-group";
import {
    Dialog,
    DialogClose,
    DialogContent,
    DialogDescription,
    DialogFooter,
    DialogHeader,
    DialogTitle,
    DialogTrigger,
} from "@/components/ui/dialog";
import { Field, FieldError, FieldLabel } from "@/components/ui/field";
import { Form, FormError } from "@/components/ui/form";
import { reportReasons } from "@/features/sharing/report/reasons";
import { showServerError } from "@/lib/form-errors";
import { useDecide } from "./mutations";
import { turnOffSchema, type TurnOffValues } from "./schemas";

// The owner sees the reason, so it must say something.
const reasons = reportReasons.filter((reason) => reason.value !== "OTHER");

type TurnOffButtonProps = {
    caseId: string;
    /** Such as "link" or "note". */
    word: string;
    onDone: (title: string) => void;
};

/** Asks for the reason, and then stops a link or a thing for everybody but its owner. */
export function TurnOffButton({ caseId, word, onDone }: TurnOffButtonProps) {
    const [isOpen, setIsOpen] = useState(false);
    const decide = useDecide(caseId);

    const form = useForm<TurnOffValues>({
        resolver: zodResolver(turnOffSchema),
    });
    const { errors } = form.formState;

    const submit = form.handleSubmit(({ reason }) =>
        decide.mutate(
            { decision: "TURNED_OFF", reason },
            {
                onSuccess: () => onDone(`The ${word} is turned off`),
                onError: (error) => showServerError(form, error),
            },
        ),
    );

    function handleOpenChange(nextOpen: boolean) {
        // The decision is already on its way, so the admin should see how it ends.
        if (!decide.isPending) {
            setIsOpen(nextOpen);
            form.reset();
        }
    }

    return (
        <Dialog open={isOpen} onOpenChange={handleOpenChange}>
            <DialogTrigger render={<Button variant="destructive" />}>
                Turn off
            </DialogTrigger>

            <DialogContent
                showCloseButton={!decide.isPending}
                className="max-w-lg"
            >
                <DialogHeader>
                    <DialogTitle>Turn off this {word}?</DialogTitle>
                    <DialogDescription>
                        {word === "link"
                            ? "Nobody can open it anymore, and its owner cannot change or delete it. An owner with an account gets an email with your reason. You can turn the link on again."
                            : `All other people lose it at once, also in a collection. Its owner keeps the ${word} and gets an email with your reason. You can turn it on again.`}
                    </DialogDescription>
                </DialogHeader>

                <Form form={form} onSubmit={submit}>
                    <FormError>{errors.root?.server?.message}</FormError>

                    <Field invalid={errors.reason !== undefined}>
                        <FieldLabel>What is wrong with it?</FieldLabel>
                        <Controller
                            control={form.control}
                            name="reason"
                            render={({ field }) => (
                                <ChoiceGroup
                                    ref={field.ref}
                                    options={reasons}
                                    value={field.value ?? null}
                                    onValueChange={field.onChange}
                                    className="grid"
                                />
                            )}
                        />
                        <FieldError>{errors.reason?.message}</FieldError>
                    </Field>

                    <DialogFooter>
                        <DialogClose
                            disabled={decide.isPending}
                            render={<Button variant="outline" />}
                        >
                            Cancel
                        </DialogClose>
                        <Button
                            type="submit"
                            variant="destructive"
                            loading={decide.isPending}
                        >
                            Turn off
                        </Button>
                    </DialogFooter>
                </Form>
            </DialogContent>
        </Dialog>
    );
}
