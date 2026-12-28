"use client";

import { Button } from "@/components/ui/button";
import { useOpenFeedback } from "./feedback-provider";

/** Next to the other buttons of a page that failed. */
export function FeedbackButton() {
    return (
        <Button variant="ghost" size="lg" onClick={useOpenFeedback()}>
            Tell us about it
        </Button>
    );
}
