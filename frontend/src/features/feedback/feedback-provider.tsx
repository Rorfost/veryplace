"use client";

import { createContext, use, useState } from "react";
import { FeedbackDialog } from "./feedback-dialog";

const OpenFeedbackContext = createContext<(() => void) | null>(null);

/** Around all private pages, so the form opens above the page and nothing on it is lost. */
export function FeedbackProvider({ children }: { children: React.ReactNode }) {
    const [isOpen, setIsOpen] = useState(false);

    return (
        <OpenFeedbackContext value={() => setIsOpen(true)}>
            {children}
            <FeedbackDialog open={isOpen} onOpenChange={setIsOpen} />
        </OpenFeedbackContext>
    );
}

/** Opens the form. */
export function useOpenFeedback() {
    const openFeedback = use(OpenFeedbackContext);

    if (!openFeedback) {
        throw new Error("useOpenFeedback needs a page that is inside (app)");
    }

    return openFeedback;
}
