"use client";

import { useState } from "react";
import Link from "next/link";
import { zodResolver } from "@hookform/resolvers/zod";
import { useForm, useWatch } from "react-hook-form";
import { showServerError } from "@/lib/form-errors";
import { AuthFrame } from "./auth-frame";
import { CheckEmail } from "./check-email";
import { FormHeading, textLink } from "./form-parts";
import { useSignUp } from "./mutations";
import { signUpSchema, type SignUpValues } from "./schemas";
import { SignUpForm } from "./sign-up-form";
import { SignUpWall } from "./sign-up-wall";

export function SignUpScreen() {
    const signUp = useSignUp();
    const [sentTo, setSentTo] = useState<string>();

    const form = useForm<SignUpValues>({
        resolver: zodResolver(signUpSchema),
        defaultValues: { name: "", email: "", password: "" },
    });

    const values = useWatch({ control: form.control });

    const submit = form.handleSubmit((checkedValues) =>
        signUp.mutate(checkedValues, {
            onSuccess: () => setSentTo(checkedValues.email),
            onError: (error) => {
                if (error.code === "LEAKED_PASSWORD") {
                    form.setError(
                        "password",
                        { message: error.message },
                        { shouldFocus: true },
                    );
                } else {
                    showServerError(form, error);
                }
            },
        }),
    );

    return (
        <AuthFrame
            wallSide="right"
            wall={
                <SignUpWall
                    values={values}
                    isWaitingForEmail={sentTo !== undefined}
                />
            }
        >
            {sentTo === undefined ? (
                <>
                    <FormHeading title="Create your account">
                        Already have one?{" "}
                        <Link href="/login" className={textLink}>
                            Log in
                        </Link>
                    </FormHeading>

                    <SignUpForm
                        form={form}
                        isPending={signUp.isPending}
                        onSubmit={submit}
                    />
                </>
            ) : (
                <CheckEmail
                    email={sentTo}
                    onUseOtherEmail={() => setSentTo(undefined)}
                />
            )}
        </AuthFrame>
    );
}
