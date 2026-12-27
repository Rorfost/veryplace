"use client";

import { useState } from "react";
import { usePathname } from "next/navigation";
import { FlagIcon } from "lucide-react";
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
import { outcomes } from "./outcomes";
import { ReportFields } from "./report-fields";
import { type Report, useReport } from "./use-report";

/**
 * At the end of the page of a shared link. The form opens above the page, because an opened secret
 * would be gone on another page.
 */
export function ReportButton() {
    const [isOpen, setIsOpen] = useState(false);
    // Without the end after "#", which is the key of a secret.
    const report = useReport(usePathname());

    function handleOpenChange(nextOpen: boolean) {
        // The report is already on its way, so the visitor should see how it ends.
        if (!report.isSending) {
            setIsOpen(nextOpen);
        }
    }

    return (
        <Dialog open={isOpen} onOpenChange={handleOpenChange}>
            <DialogTrigger
                render={
                    <Button
                        variant="ghost"
                        size="sm"
                        className="mt-12 text-muted-foreground"
                    />
                }
            >
                <FlagIcon aria-hidden="true" />
                Report this link
            </DialogTrigger>

            <DialogContent
                showCloseButton={!report.isSending}
                className="max-w-lg"
            >
                {report.outcome ? (
                    <Thanks {...outcomes[report.outcome]} />
                ) : (
                    <ReportForm {...report} />
                )}
            </DialogContent>
        </Dialog>
    );
}

function ReportForm({ form, submit, isSending, asksForLink }: Report) {
    return (
        <>
            <DialogHeader>
                <DialogTitle>Report this link</DialogTitle>
                <DialogDescription>
                    Tell us if it is spam or harmful.
                </DialogDescription>
            </DialogHeader>

            <Form form={form} onSubmit={submit}>
                <ReportFields asksForLink={asksForLink} />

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
