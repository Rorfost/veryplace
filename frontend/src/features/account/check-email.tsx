"use client";

import { useState } from "react";
import type { UseMutationResult } from "@tanstack/react-query";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { FormError } from "@/components/ui/form";
import type { ApiError } from "@/lib/api-client";
import { FormHeading } from "./form-heading";
import { textLink } from "./form-parts";
import {
    SECONDS_BETWEEN_LINKS,
    toShortTime,
    useCountdown,
} from "./use-countdown";

type CheckEmailProps = {
    email: string;
    /** Says what we sent. Never says more than the backend, which gives the same answer for every address. */
    children: React.ReactNode;
    /** Sends the link again. */
    sendLink: UseMutationResult<void, ApiError, string>;
    /** Shows after the link was sent again. */
    sentAgain: string;
    onUseOtherEmail: () => void;
};

/** Takes the place of a form after we sent an email. */
export function CheckEmail({
    email,
    children,
    sendLink,
    sentAgain,
    onUseOtherEmail,
}: CheckEmailProps) {
    const [isSentAgain, setIsSentAgain] = useState(false);
    const [secondsLeft, startCountdown] = useCountdown(SECONDS_BETWEEN_LINKS);

    function sendAgain() {
        setIsSentAgain(false);

        sendLink.mutate(email, {
            onSuccess: () => {
                setIsSentAgain(true);
                startCountdown(SECONDS_BETWEEN_LINKS);
            },
            onError: (error) => startCountdown(error.retryAfterSeconds ?? 0),
        });
    }

    return (
        <>
            <FormHeading title="Check your email" takesFocus>
                {children}
            </FormHeading>

            <div className="flex flex-col items-stretch gap-5">
                <FormError>{sendLink.error?.message}</FormError>

                {isSentAgain && <Alert variant="success">{sentAgain}</Alert>}

                <p className="text-pretty text-muted-foreground">
                    Nothing there after a minute? Look in your spam folder. If
                    you find it there, choose &ldquo;Not spam&rdquo;, so our
                    next emails reach your inbox.
                </p>

                <Button
                    variant="outline"
                    loading={sendLink.isPending}
                    disabled={secondsLeft > 0}
                    onClick={sendAgain}
                    className="tabular-nums"
                >
                    {secondsLeft > 0
                        ? `Send again in ${toShortTime(secondsLeft)}`
                        : "Send again"}
                </Button>

                <button
                    type="button"
                    onClick={onUseOtherEmail}
                    className={`${textLink} min-h-11 cursor-pointer self-start`}
                >
                    Use another email
                </button>
            </div>
        </>
    );
}
