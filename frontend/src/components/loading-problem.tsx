import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";

type LoadingProblemProps = {
    /** Such as "We could not load your links". */
    title: string;
    message: string;
    loading: boolean;
    onTryAgain: () => void;
};

/** In place of a part of the page that did not load. */
export function LoadingProblem({
    title,
    message,
    loading,
    onTryAgain,
}: LoadingProblemProps) {
    return (
        <div className="flex max-w-md flex-col items-start gap-5">
            <Alert variant="error">
                <AlertTitle>{title}</AlertTitle>
                <AlertDescription>{message}</AlertDescription>
            </Alert>

            <Button variant="outline" loading={loading} onClick={onTryAgain}>
                Try again
            </Button>
        </div>
    );
}
