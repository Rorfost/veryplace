import type { ReportOutcome } from "./use-report";

/**
 * What the person reads after sending a report.
 *
 * @param name such as "link" or "note"
 */
export function describeOutcome(outcome: ReportOutcome, name: string) {
    switch (outcome) {
        case "received":
            return {
                title: "Your report has arrived",
                text:
                    name === "link" || name === "profile"
                        ? `Thank you for telling us. We will look at the ${name}, and turn it off if it is harmful.`
                        : `Thank you for telling us. We will read your report, and stop the ${name} for everybody if it is harmful.`,
            };

        case "already stopped":
            return {
                title: `This ${name} is already turned off`,
                text: "We stopped it before, so nobody can open it. Thank you for telling us.",
            };
    }
}
