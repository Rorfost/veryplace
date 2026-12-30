import { useState } from "react";
import { useQueryClient } from "@tanstack/react-query";
import { RefreshCwIcon } from "lucide-react";
import { Button } from "@/components/ui/button";

/** Every request of the admin area starts with it. */
const ADMIN_KEY = ["admin"];

/** Loads everything on the open page again, so the admin does not have to reload the browser. */
export function RefreshButton() {
    const queryClient = useQueryClient();
    const [isLoading, setIsLoading] = useState(false);
    const [refreshedAt, setRefreshedAt] = useState<string>();

    async function refresh() {
        setIsLoading(true);
        // A request that fails shows its own message on the page.
        await queryClient.invalidateQueries({ queryKey: ADMIN_KEY });

        setRefreshedAt(
            new Date().toLocaleTimeString("en-GB", { timeStyle: "medium" }),
        );
        setIsLoading(false);
    }

    return (
        <div className="absolute top-0 right-0 flex items-center gap-3">
            <p
                role="status"
                className="text-sm text-muted-foreground tabular-nums max-sm:sr-only"
            >
                {refreshedAt && `Updated at ${refreshedAt}`}
            </p>

            <Button
                variant="outline"
                loading={isLoading}
                onClick={refresh}
                className="max-sm:px-3"
            >
                <RefreshCwIcon aria-hidden="true" />
                <span className="max-sm:sr-only">Refresh</span>
            </Button>
        </div>
    );
}
