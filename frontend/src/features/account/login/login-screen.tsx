"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { zodResolver } from "@hookform/resolvers/zod";
import type { MutationStatus } from "@tanstack/react-query";
import { useForm, useWatch } from "react-hook-form";
import { showServerError } from "@/lib/form-errors";
import { openFreshPage } from "@/lib/fresh-page";
import { AuthFrame } from "../auth-frame";
import { CheckEmail } from "../check-email";
import { FormHeading } from "../form-heading";
import { EmailAddress, textLink } from "../form-parts";
import { LoginForm } from "./login-form";
import { LockWall } from "../lock-wall";
import { useLogin, useResendVerification } from "../mutations";
import { START_PAGE, withLinkCode } from "../next-page";
import { emailSchema, loginSchema, type LoginValues } from "../schemas";

/** Long enough to see that the lock opens. */
const MILLISECONDS_BEFORE_LEAVING = 700;

type LoginScreenProps = {
    /** Opens after the login. "pageAfterLogin" has checked it. */
    nextPage?: Promise<string>;
    /** Says why a login with Google did not work. */
    googleError?: React.ReactNode;
};

export function LoginScreen({ nextPage, googleError }: LoginScreenProps) {
    const login = useLogin();
    const sendLink = useResendVerification();
    const [isPasswordVisible, setIsPasswordVisible] = useState(false);
    const [emailToConfirm, setEmailToConfirm] = useState<string>();

    const form = useForm<LoginValues>({
        resolver: zodResolver(loginSchema),
        defaultValues: { email: "", password: "", keepLoggedIn: false },
    });

    const email = useWatch({ control: form.control, name: "email" });

    useEffect(() => {
        if (!login.isSuccess) {
            return;
        }

        const timer = setTimeout(
            async () =>
                openFreshPage(withLinkCode((await nextPage) ?? START_PAGE)),
            MILLISECONDS_BEFORE_LEAVING,
        );

        return () => clearTimeout(timer);
    }, [login.isSuccess, nextPage]);

    const submit = form.handleSubmit((values) =>
        login.mutate(values, {
            onError: (error) => {
                showServerError(form, error);

                if (error.code === "WRONG_LOGIN") {
                    form.setFocus("password");
                }
            },
        }),
    );

    return (
        <AuthFrame
            wallSide="left"
            wall={
                <LockWall
                    words={chooseWords(login.status, emailToConfirm)}
                    isMailSealed={emailSchema.safeParse(email).success}
                    isEyeOpen={isPasswordVisible}
                    status={login.status}
                    submittedAt={login.submittedAt}
                />
            }
        >
            {emailToConfirm === undefined ? (
                <>
                    <FormHeading title="Log in">
                        New to VeryPlace?{" "}
                        <Link href="/signup" className={textLink}>
                            Create an account
                        </Link>
                    </FormHeading>

                    <LoginForm
                        nextPage={nextPage}
                        form={form}
                        isPending={login.isPending}
                        isDone={login.isSuccess}
                        googleError={login.isIdle && googleError}
                        onSubmit={submit}
                        onPasswordVisibilityChange={setIsPasswordVisible}
                        onNewLinkSent={setEmailToConfirm}
                    />
                </>
            ) : (
                <CheckEmail
                    email={emailToConfirm}
                    sendLink={sendLink}
                    sentAgain="If this email still needs to be confirmed, we sent a new link."
                    onUseOtherEmail={() => setEmailToConfirm(undefined)}
                >
                    We sent an email to{" "}
                    <EmailAddress>{emailToConfirm}</EmailAddress>. Open it to
                    continue.
                </CheckEmail>
            )}
        </AuthFrame>
    );
}

function chooseWords(status: MutationStatus, emailToConfirm?: string) {
    if (status === "success") {
        return "There you are";
    }

    return emailToConfirm === undefined ? "Welcome back" : "Almost there";
}
