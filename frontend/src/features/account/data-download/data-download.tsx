import { useState } from "react";
import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { DownloadLink } from "@/components/ui/download-link";
import { startDownload } from "@/lib/start-download";
import { useConfirmDataDownload } from "../mutations";
import { OwnerProofForm } from "../owner-proof-form";

const ADDRESS = "/api/v1/accounts/me/export";

/** Everything of the user as one ZIP file. The browser downloads it, so a large one needs no memory here. */
export function DataDownload() {
    const [step, setStep] = useState<
        "not opened" | "open" | "closed" | "started"
    >("not opened");
    const confirm = useConfirmDataDownload();

    if (step === "started") {
        return (
            <div className="flex max-w-md flex-col items-start gap-5">
                <Alert variant="success">
                    <AlertTitle>Your download starts now</AlertTitle>
                    <AlertDescription>
                        With many files, it can take some minutes. If nothing
                        happens, use the button. It works for 10 minutes.
                    </AlertDescription>
                </Alert>

                <DownloadLink
                    href={ADDRESS}
                    label="Download again"
                    variant="outline"
                />
            </div>
        );
    }

    if (step === "open") {
        return (
            <OwnerProofForm
                button="Download"
                autoFocus
                send={confirm}
                onDone={() => {
                    setStep("started");
                    startDownload(ADDRESS);
                }}
                cancel={
                    <Button
                        variant="outline"
                        disabled={confirm.isPending}
                        onClick={() => setStep("closed")}
                    >
                        Cancel
                    </Button>
                }
            />
        );
    }

    return (
        <Button
            variant="outline"
            // The form had the focus, so the button gets it back.
            autoFocus={step === "closed"}
            onClick={() => setStep("open")}
        >
            Download my data
        </Button>
    );
}
