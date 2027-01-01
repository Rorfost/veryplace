import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { api, ApiError } from "@/lib/api-client";
import { showServerError } from "@/lib/form-errors";
import { readPastedLink } from "./pasted-link";
import {
    linkReportSchema,
    type ReportValues,
    thingReportSchema,
} from "./schemas";

export type ReportOutcome = "received" | "already stopped";

/** Something that another person shares with the user. It may have no link. */
export type ReportedThing = {
    kind: "COLLECTION" | "NOTE" | "FILE";
    itemId: string;
};

/**
 * One report. It lives outside the dialog, so closing the dialog keeps the text.
 *
 * @param reported a link such as "/s/raj/my-guide", or a thing. Without it, the form has to ask for
 *     the link
 * @param linkName what the link opens
 */
export function useReport(
    reported?: string | ReportedThing,
    linkName: "link" | "profile" = "link",
) {
    const thing = typeof reported === "object" ? reported : undefined;

    const form = useForm<ReportValues>({
        resolver: zodResolver(thing ? thingReportSchema : linkReportSchema),
        // Without a reason, so nobody sends a wrong one by accident.
        defaultValues: {
            link: typeof reported === "string" ? reported : "",
            details: "",
            email: "",
        },
    });

    const send = useMutation<ReportOutcome, ApiError, ReportValues>({
        mutationFn: (report) => sendReport(report, thing),
    });

    return {
        form,
        asksForLink: reported === undefined,
        isAboutThing: thing !== undefined,
        /** Such as "link", "profile" or "note". */
        name: thing ? thing.kind.toLowerCase() : linkName,
        isSending: send.isPending,
        /** Undefined until the report is sent. */
        outcome: send.data,

        submit: form.handleSubmit((report) =>
            send.mutate(report, {
                onError: (error) =>
                    showServerError(
                        form,
                        error,
                        reported === undefined
                            ? {
                                  SHARED_ITEM_NOT_FOUND: "link",
                                  PROFILE_NOT_FOUND: "link",
                              }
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

async function sendReport(
    { link, ...report }: ReportValues,
    thing?: ReportedThing,
) {
    try {
        if (thing) {
            await api.post("/content-reports/things", { ...report, ...thing });
        } else {
            await api.post("/content-reports", {
                ...report,
                // Never what the person pasted, because it can hold the key of a secret.
                link: readPastedLink(link) ?? "",
            });
        }

        return "received";
    } catch (error) {
        // For the person this is good news, and not a problem with the report.
        if (error instanceof ApiError && error.code === "SHARED_ITEM_BLOCKED") {
            return "already stopped";
        }

        throw error;
    }
}
