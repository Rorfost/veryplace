import { Alert, AlertTitle } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { countOf } from "@/lib/count-of";
import type { FailedUpload } from "./upload-queue";

type FailedUploadsProps = {
    uploads: FailedUpload[];
    onTryAgain: () => void;
    onClose: () => void;
};

/** The files that did not arrive, and why. It stays until the user has seen it. */
export function FailedUploads({
    uploads,
    onTryAgain,
    onClose,
}: FailedUploadsProps) {
    const canTryAgain = uploads.some((upload) => upload.canTryAgain);

    return (
        <Alert variant="error" className="motion-safe:animate-appear">
            <AlertTitle>
                {countOf(uploads.length, "file")} could not be uploaded
            </AlertTitle>

            <ul className="mt-1 flex max-h-72 flex-col gap-3 overflow-y-auto">
                {uploads.map(({ file, problem }, index) => (
                    // Two files can have the same name.
                    <li key={index}>
                        <p dir="auto" className="font-medium wrap-anywhere">
                            {file.name}
                        </p>
                        <p className="text-pretty text-muted-foreground">
                            {problem}
                        </p>
                    </li>
                ))}
            </ul>

            <div className="mt-3 flex flex-wrap gap-3">
                {canTryAgain && (
                    <Button variant="outline" onClick={onTryAgain}>
                        Try again
                    </Button>
                )}
                <Button variant="outline" onClick={onClose}>
                    Close
                </Button>
            </div>
        </Alert>
    );
}
