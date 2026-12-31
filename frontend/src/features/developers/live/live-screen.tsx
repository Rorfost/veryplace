import { PageHeading } from "@/components/page-heading";
import { ServerStatus } from "@/features/server-status/server-status";

export function LiveScreen() {
    return (
        <>
            <PageHeading>Live</PageHeading>
            <p className="mt-3 mb-8 max-w-prose text-lg text-pretty text-muted-foreground">
                How the server of this website is doing at this moment. The
                numbers come from GET /api/v1/health and /health/services.
            </p>
            <div className="flex flex-col gap-10">
                <ServerStatus area="developers" />
            </div>
        </>
    );
}
