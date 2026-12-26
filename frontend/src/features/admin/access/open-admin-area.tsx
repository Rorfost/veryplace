"use client";

import { LockKeyholeOpenIcon } from "lucide-react";
import { Message, MessagePage } from "@/components/message";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import { FormError } from "@/components/ui/form";
import { useLockAdminArea } from "./admin-access";

/** The admin area while it has no pages of its own. */
export function OpenAdminArea() {
    const lock = useLockAdminArea();

    return (
        <MessagePage>
            <Message
                icon={LockKeyholeOpenIcon}
                title="The admin area is open"
                text="Lock it when you leave your computer."
                takesFocus
            >
                <FormError>{lock.error?.message}</FormError>

                <Button
                    size="lg"
                    loading={lock.isPending}
                    onClick={() => lock.mutate()}
                >
                    Lock
                </Button>
                <ButtonLink href="/dashboard" variant="outline" size="lg">
                    Go to the dashboard
                </ButtonLink>
            </Message>
        </MessagePage>
    );
}
