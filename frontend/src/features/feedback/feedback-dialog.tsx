import { zodResolver } from "@hookform/resolvers/zod";
import { usePathname } from "next/navigation";
import { Controller, useForm, useWatch } from "react-hook-form";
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
} from "@/components/ui/dialog";
import {
    Field,
    FieldDescription,
    FieldError,
    FieldLabel,
} from "@/components/ui/field";
import { Form, FormError } from "@/components/ui/form";
import { Textarea } from "@/components/ui/textarea";
import { toast } from "@/components/ui/toast";
import { useAccount } from "@/features/account/session/login-watcher";
import { showServerError } from "@/lib/form-errors";
import { useSendFeedback } from "./mutations";
import { PictureField } from "./picture-field";
import { emptyFeedback, feedbackSchema, type FeedbackValues } from "./schemas";
import { usePicture } from "./use-picture";

const kinds = [
    { value: "PROBLEM", label: "Problem" },
    { value: "IDEA", label: "Idea" },
    { value: "OTHER", label: "Something else" },
] as const;

const questions = {
    PROBLEM: {
        label: "What happened?",
        help: "What did you do before, and what did you expect?",
    },
    IDEA: {
        label: "What is your idea?",
        help: "What would it help you to do?",
    },
    OTHER: { label: "What do you want to tell us?", help: undefined },
};

type FeedbackDialogProps = {
    open: boolean;
    onOpenChange: (open: boolean) => void;
};

/** It keeps the text and the picture when the user closes it, until they are sent. */
export function FeedbackDialog({ open, onOpenChange }: FeedbackDialogProps) {
    // Pictures in feedback need the same storage as the profile photos.
    const { email, photosEnabled: canAddPicture } = useAccount();
    const page = usePathname();
    const picture = usePicture();
    const send = useSendFeedback();

    const form = useForm<FeedbackValues>({
        resolver: zodResolver(feedbackSchema),
        defaultValues: emptyFeedback,
    });
    const { errors } = form.formState;
    const question =
        questions[useWatch({ control: form.control, name: "kind" })];

    const submit = form.handleSubmit((values) =>
        send.mutate(
            { ...values, page, picture: picture.file },
            {
                onSuccess: ({ pictureError }) => {
                    onOpenChange(false);
                    form.reset();
                    picture.remove();
                    showThanks(pictureError);
                },
                onError: (error) => showServerError(form, error),
            },
        ),
    );

    function handleOpenChange(nextOpen: boolean) {
        // The message is already on its way, so the user should see how it ends.
        if (!send.isPending) {
            onOpenChange(nextOpen);
        }
    }

    function takePasted(event: React.ClipboardEvent) {
        const { files, types } = event.clipboardData;

        // Some programs, such as Excel, copy a text together with a picture of it.
        if (canAddPicture && files[0] && !types.includes("text/plain")) {
            event.preventDefault();
            picture.choose(files[0]);
        }
    }

    return (
        <Dialog open={open} onOpenChange={handleOpenChange}>
            <DialogContent
                showCloseButton={!send.isPending}
                onPaste={takePasted}
                className="max-w-lg"
            >
                <DialogHeader>
                    <DialogTitle>Send feedback</DialogTitle>
                    <DialogDescription>
                        Tell us what does not work, or what you miss.
                    </DialogDescription>
                </DialogHeader>

                <Form form={form} onSubmit={submit}>
                    <FormError>{errors.root?.server?.message}</FormError>

                    <Field>
                        <FieldLabel>What is it about?</FieldLabel>
                        <Controller
                            control={form.control}
                            name="kind"
                            render={({ field }) => (
                                <ChoiceGroup
                                    options={kinds}
                                    value={field.value}
                                    onValueChange={field.onChange}
                                />
                            )}
                        />
                    </Field>

                    <Field invalid={errors.message !== undefined}>
                        <FieldLabel>{question.label}</FieldLabel>
                        <Textarea dir="auto" {...form.register("message")} />
                        <FieldError>{errors.message?.message}</FieldError>
                        {question.help && (
                            <FieldDescription>{question.help}</FieldDescription>
                        )}
                    </Field>

                    {canAddPicture && <PictureField picture={picture} />}

                    <p className="border-t pt-5 text-sm text-pretty wrap-anywhere text-muted-foreground">
                        We also save your account, this page ({page}), the names
                        of your browser and its system, and the size of the
                        window. We may answer to {email}. We delete a picture
                        after 90 days, and everything else after one year.
                    </p>

                    <DialogFooter>
                        <DialogClose
                            disabled={send.isPending}
                            render={<Button variant="outline" />}
                        >
                            Cancel
                        </DialogClose>
                        <Button
                            type="submit"
                            loading={send.isPending}
                            disabled={picture.isPreparing}
                        >
                            Send feedback
                        </Button>
                    </DialogFooter>
                </Form>
            </DialogContent>
        </Dialog>
    );
}

function showThanks(pictureError: Error | undefined) {
    if (pictureError) {
        toast.add({
            type: "warning",
            title: "Feedback sent, but without the picture",
            description: pictureError.message,
            // It stays until the user closes it.
            timeout: 0,
        });

        return;
    }

    toast.add({
        type: "success",
        title: "Feedback sent",
        description: "Thank you for your help.",
    });
}
