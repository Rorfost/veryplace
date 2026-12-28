import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { api, ApiError } from "@/lib/api-client";
import { showServerError } from "@/lib/form-errors";
import { readPastedLink } from "./pasted-link";
import { reportSchema, type ReportValues } from "./schemas";

export type ReportOutcome = "received" | "already stopped";

/**
 * The report about one link. It lives outside the dialog, so closing the dialog keeps the text.
 *
 * @param link such as "/s/raj/my-trip". Without it, the form has to ask for the link
 */
export function useReport(link?: string) {
    const form = useForm<ReportValues>({
        resolver: zodResolver(reportSchema),
        // Without a reason, so nobody sends a wrong one by accident.
        defaultValues: { link: link ?? "", details: "", email: "" },
    });

    const send = useMutation<ReportOutcome, ApiError, ReportValues>({
        mutationFn: sendReport,
    });

    return {
        form,
        asksForLink: link === undefined,
        isSending: send.isPending,
        /** Undefined until the report is sent. */
        outcome: send.data,

        submit: form.handleSubmit((report) =>
            send.mutate(report, {
                onError: (error) =>
                    showServerError(
                        form,
                        error,
                        link === undefined
                            ? { SHARED_ITEM_NOT_FOUND: "link" }
                            : {},
                    ),
            }),
        ),

        startAgain: () => {
            form.reset();
            send.reset();
        },
    };
}

export type Report = ReturnType<typeof useReport>;

async function sendReport({ link, ...report }: ReportValues) {
    try {
        await api.post("/content-reports", {
            ...report,
            // Never what the person pasted, because it can hold the key of a secret.
            link: readPastedLink(link) ?? "",
        });

        return "received";
    } catch (error) {
        // For the person this is good news, and not a problem with the report.
        if (error instanceof ApiError && error.code === "SHARED_ITEM_BLOCKED") {
            return "already stopped";
        }

        throw error;
    }
}
