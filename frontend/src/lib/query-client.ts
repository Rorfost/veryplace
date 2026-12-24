import { QueryClient } from "@tanstack/react-query";
import { ApiError } from "./api-client";

const MAX_RETRIES = 2;

/** True for a lost connection or a problem on our side. Other answers would be the same again. */
function mayGoAway(error: Error) {
    return (
        error instanceof ApiError && (error.status === 0 || error.status >= 500)
    );
}

export function createQueryClient() {
    return new QueryClient({
        defaultOptions: {
            queries: {
                retry: (failures, error) =>
                    failures < MAX_RETRIES && mayGoAway(error),

                // By default, a query without internet waits and shows no error.
                networkMode: "always",
                refetchOnReconnect: true,
            },

            mutations: {
                // The first try may have worked even when the answer got lost, so a second one
                // could save the same thing twice.
                retry: false,
                networkMode: "always",
            },
        },
    });
}
