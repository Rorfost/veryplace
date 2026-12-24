"use client";

import { useState } from "react";
import type { UseMutationResult } from "@tanstack/react-query";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import type { ApiError } from "@/lib/api-client";
import { FormHeading } from "./form-heading";
import { FormError, textLink } from "./form-parts";
import { useCountdown } from "./use-countdown";

/** The backend sends at most one link per minute. */
const SECONDS_BETWEEN_LINKS = 60;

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
                {children} If you cannot find it, look in your spam folder.
            </FormHeading>

            <div className="flex flex-col items-stretch gap-5">
                <FormError>{sendLink.error?.message}</FormError>

                {isSentAgain && <Alert variant="success">{sentAgain}</Alert>}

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

function toShortTime(seconds: number) {
    return seconds > 60 ? `${Math.ceil(seconds / 60)} min` : `${seconds} s`;
}
