"use client";

import { useState } from "react";
import { usePathname } from "next/navigation";
import { FlagIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { ReportDialog } from "./report-dialog";
import { useReport } from "./use-report";

/**
 * At the end of the page of a shared link. The form opens above the page, because an opened secret
 * would be gone on another page.
 */
export function ReportButton() {
    const [isOpen, setIsOpen] = useState(false);
    // Without the end after "#", which is the key of a secret.
    const report = useReport(usePathname());

    return (
        <ReportDialog
            report={report}
            isOpen={isOpen}
            onOpenChange={setIsOpen}
            trigger={
                <Button
                    variant="ghost"
                    size="sm"
                    className="mt-12 text-muted-foreground"
                >
                    <FlagIcon aria-hidden="true" />
                    Report this link
                </Button>
            }
        />
    );
}
