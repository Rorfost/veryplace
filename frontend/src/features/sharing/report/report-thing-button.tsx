import { useState } from "react";
import { FlagIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { ReportDialog } from "./report-dialog";
import { type ReportedThing, useReport } from "./use-report";

/** For something that another person shares with the user, also without a link. */
export function ReportThingButton({ thing }: { thing: ReportedThing }) {
    const [isOpen, setIsOpen] = useState(false);
    const report = useReport(thing);

    return (
        <ReportDialog
            report={report}
            isOpen={isOpen}
            onOpenChange={setIsOpen}
            trigger={
                <Button
                    variant="ghost"
                    size="icon"
                    aria-label={`Report this ${report.name}`}
                    title={`Report this ${report.name}`}
                    className="text-muted-foreground pointer-fine:size-8"
                >
                    <FlagIcon aria-hidden="true" className="size-4" />
                </Button>
            }
        />
    );
}
