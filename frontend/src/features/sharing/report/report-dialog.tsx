import type { ReactElement } from "react";
import { Button } from "@/components/ui/button";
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
import { Form } from "@/components/ui/form";
import { describeOutcome } from "./outcomes";
import { ReportFields } from "./report-fields";
import type { Report } from "./use-report";

type ReportDialogProps = {
    /** It lives outside, so closing the dialog keeps the text. */
    report: Report;
    /** Leave it out when something else opens the dialog, such as a menu. */
    trigger?: ReactElement;
    isOpen: boolean;
    onOpenChange: (isOpen: boolean) => void;
};

/** The form for one report, and the thanks after it. */
export function ReportDialog({
    report,
    trigger,
    isOpen,
    onOpenChange,
}: ReportDialogProps) {
    const { outcome, isSending, name } = report;

    function handleOpenChange(nextOpen: boolean) {
        // The report is already on its way, so the person should see how it ends.
        if (!isSending) {
            onOpenChange(nextOpen);
        }
    }

    return (
        <Dialog open={isOpen} onOpenChange={handleOpenChange}>
            {trigger && <DialogTrigger render={trigger} />}

            <DialogContent showCloseButton={!isSending} className="max-w-lg">
                {outcome ? (
                    <Thanks {...describeOutcome(outcome, name)} />
                ) : (
                    <ReportForm {...report} />
                )}
            </DialogContent>
        </Dialog>
    );
}

function ReportForm({
    form,
    submit,
    isSending,
    asksForLink,
    isAboutThing,
    name,
}: Report) {
    return (
        <>
            <DialogHeader>
                <DialogTitle>Report this {name}</DialogTitle>
                <DialogDescription>
                    {isAboutThing
                        ? `Tell us if it is spam or harmful. Our team cannot see the ${name}, so your words help us to decide.`
                        : "Tell us if it is spam or harmful."}
                </DialogDescription>
            </DialogHeader>

            <Form form={form} onSubmit={submit}>
                <ReportFields
                    asksForLink={asksForLink}
                    isAboutThing={isAboutThing}
                    name={name}
                />

                <DialogFooter>
                    <DialogClose
                        disabled={isSending}
                        render={<Button variant="outline" />}
                    >
                        Cancel
                    </DialogClose>
                    <Button type="submit" loading={isSending}>
                        Send report
                    </Button>
                </DialogFooter>
            </Form>
        </>
    );
}

/** The button that sent the form is gone, so a screen reader needs a new place to read from. */
function takeFocus(title: HTMLElement | null) {
    title?.focus();
}

function Thanks({ title, text }: { title: string; text: string }) {
    return (
        <>
            <DialogHeader>
                <DialogTitle
                    ref={takeFocus}
                    tabIndex={-1}
                    className="outline-none"
                >
                    {title}
                </DialogTitle>
                <DialogDescription>{text}</DialogDescription>
            </DialogHeader>

            <DialogFooter>
                <DialogClose render={<Button />}>Done</DialogClose>
            </DialogFooter>
        </>
    );
}
