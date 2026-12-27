import type { ReportOutcome } from "./use-report";

/** What the person reads after sending a report. */
export const outcomes: Record<ReportOutcome, { title: string; text: string }> =
    {
        received: {
            title: "Your report has arrived",
            text: "Thank you for telling us. We will look at the link, and turn it off if it is harmful.",
        },
        "already stopped": {
            title: "This link is already turned off",
            text: "We stopped it before, so nobody can open it. Thank you for telling us.",
        },
    };
