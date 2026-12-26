"use client";

import { PageError } from "@/components/page-error";

/** In place of an admin page that failed. The menu around it still works. */
export default function AdminPageError({ retry }: { retry: () => void }) {
    return (
        <PageError
            retry={retry}
            otherPage={{ address: "/admin", name: "overview" }}
        />
    );
}
