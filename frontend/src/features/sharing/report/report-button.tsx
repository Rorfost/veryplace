"use client";

import { useState } from "react";
import { usePathname } from "next/navigation";
import { cn } from "cn";
import { FlagIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { ReportDialog } from "./report-dialog";
import { useReport } from "./use-report";

type ReportButtonProps = {
    /** What the page shows. */
    what?: "link" | "profile";
    className?: string;
};

/**
 * At the end of a page that somebody shares. The form opens above the page, because an opened secret
 * would be gone on another page.
 */
export function ReportButton({
    what = "link",
    className = "mt-12",
}: ReportButtonProps) {
    const [isOpen, setIsOpen] = useState(false);
    // Without the end after "#", which is the key of a secret.
    const report = useReport(usePathname(), what);

    return (
        <ReportDialog
            report={report}
            isOpen={isOpen}
            onOpenChange={setIsOpen}
            trigger={
                <Button
                    variant="ghost"
                    size="sm"
                    className={cn("text-muted-foreground", className)}
                >
                    <FlagIcon aria-hidden="true" />
                    Report this {what}
                </Button>
            }
        />
    );
}
