"use client";

import { useState } from "react";
import { QueryClientProvider } from "@tanstack/react-query";
import { createQueryClient } from "@/lib/query-client";

/** Lets every page load data with "useQuery" and change it with "useMutation". */
export function QueryProvider({ children }: { children: React.ReactNode }) {
    // Created here and not outside, so two users never share data on the server.
    const [queryClient] = useState(createQueryClient);

    return (
        <QueryClientProvider client={queryClient}>
            {children}
        </QueryClientProvider>
    );
}
