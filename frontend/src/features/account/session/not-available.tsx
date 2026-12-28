"use client";

import { UnplugIcon } from "lucide-react";
import { Message, MessagePage } from "@/components/message";
import { Button } from "@/components/ui/button";
import { reloadPage } from "@/lib/fresh-page";

/** In place of a private page while the backend does not answer. The user may still be logged in. */
export function NotAvailable() {
    return (
        <MessagePage>
            <Message
                icon={UnplugIcon}
                isBroken
                title="VeryPlace is not available"
                text="We cannot open your page right now. Your things are safe. Try again in a few minutes."
            >
                <Button size="lg" onClick={reloadPage}>
                    Try again
                </Button>
            </Message>
        </MessagePage>
    );
}
