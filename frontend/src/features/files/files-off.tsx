import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";

/** When the backend has no storage service. */
export function FilesOff() {
    return (
        <Alert variant="info">
            <AlertTitle>Files are turned off at the moment</AlertTitle>
            <AlertDescription>
                You cannot upload or download files now. Everything that you
                saved is still there. Try again later.
            </AlertDescription>
        </Alert>
    );
}
