"use client";

import { useEffect } from "react";
import { useMutation } from "@tanstack/react-query";
import { BellOffIcon } from "lucide-react";
import { Message } from "@/components/message";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import { LoadingIndicator } from "@/components/ui/spinner";
import { useLinkToken } from "@/features/account/use-link-token";
import { api, type ApiError } from "@/lib/api-client";

/** The link in every email about a followed collection leads here. It stops the emails at once. */
export function StopFollowingScreen() {
    const key = useLinkToken();
    const { mutate, isSuccess, isPending, error } = useMutation<
        void,
        ApiError,
        string
    >({ mutationFn: (key) => api.post("/stopped-follows", { key }) });

    useEffect(() => {
        if (key) {
            mutate(key);
        }
    }, [key, mutate]);

    if (key === null) {
        return (
            <Message
                isBroken
                icon={BellOffIcon}
                title="This link is not complete"
                text="Open the link “Stop following” in the email again."
            >
                <ButtonLink href="/">Go to VeryPlace</ButtonLink>
            </Message>
        );
    }

    if (isSuccess) {
        return (
            <Message
                icon={BellOffIcon}
                title="You do not follow it anymore"
                text="We send you no more emails about this collection. You can follow it again on its page at any time."
                takesFocus
            >
                <ButtonLink href="/" variant="outline">
                    Go to VeryPlace
                </ButtonLink>
            </Message>
        );
    }

    if (error && !isPending) {
        return (
            <Message
                isBroken
                icon={BellOffIcon}
                title="That did not work"
                text="You still follow the collection."
            >
                <Alert variant="error" className="w-full">
                    {error.message}
                </Alert>
                <Button onClick={() => mutate(key!)}>Try again</Button>
            </Message>
        );
    }

    return <LoadingIndicator>Stopping the emails…</LoadingIndicator>;
}
