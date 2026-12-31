import { DownloadIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { saveAsFile } from "@/lib/save-as-file";
import { toCsv } from "./to-csv";
import type { DayNumbers } from "./queries";

/** The same numbers as a table for Excel or Google Sheets. */
export function DownloadNumbers({ days }: { days: DayNumbers[] }) {
    return (
        <Button
            variant="outline"
            onClick={() =>
                saveAsFile(
                    new Blob([toCsv(days)], { type: "text/csv" }),
                    `veryplace-numbers-${days.at(-1)?.day}.csv`,
                )
            }
        >
            <DownloadIcon aria-hidden="true" />
            Download as CSV
        </Button>
    );
}
