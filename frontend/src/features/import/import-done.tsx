import { CheckIcon } from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import { countOf } from "@/lib/count-of";
import type { ImportResult } from "./run-import";

type ImportDoneProps = { result: ImportResult; onStartAgain: () => void };

export function ImportDone({
    result: { saved, known, failed, stoppedBy },
    onStartAgain,
}: ImportDoneProps) {
    return (
        <div className="flex flex-col items-start gap-6">
            <div role="status" className="flex items-start gap-4">
                <IconBox icon={CheckIcon} tone="strong" />
                <div>
                    <p className="text-lg font-semibold">
                        {countOf(saved, "thing")} saved
                    </p>
                    {known > 0 && (
                        <p className="text-pretty text-muted-foreground">
                            You already had {known} of them, so we did not save
                            them again.
                        </p>
                    )}
                </div>
            </div>

            {stoppedBy && (
                <Alert variant="warning">
                    We had to stop: {stoppedBy} Choose the same files again
                    later. What you have now is not saved twice.
                </Alert>
            )}

            {failed.length > 0 && (
                <section aria-label="Not saved" className="max-w-full">
                    <h2 className="font-semibold">
                        {countOf(failed.length, "thing")} did not work
                    </h2>
                    <ul className="mt-2 flex max-h-80 flex-col gap-2 overflow-y-auto">
                        {failed.map(({ name, reason }, index) => (
                            <li key={index} className="wrap-anywhere">
                                <span dir="auto">{name}</span>
                                <span className="block text-sm text-muted-foreground">
                                    {reason}
                                </span>
                            </li>
                        ))}
                    </ul>
                </section>
            )}

            <div className="flex flex-wrap gap-3">
                <ButtonLink href="/collections">Open my collections</ButtonLink>
                <Button variant="outline" onClick={onStartAgain}>
                    Import more
                </Button>
            </div>
        </div>
    );
}
