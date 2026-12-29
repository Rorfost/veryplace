"use client";

import { PageError } from "@/components/page-error";
import { FeedbackButton } from "@/features/feedback/feedback-button";

/** In place of a private page that failed. The menu around it still works. */
export default function PrivatePageError({ retry }: { retry: () => void }) {
    return (
        <PageError
            retry={retry}
            otherPage={{ address: "/dashboard", name: "start page" }}
        >
            <FeedbackButton />
        </PageError>
    );
}
