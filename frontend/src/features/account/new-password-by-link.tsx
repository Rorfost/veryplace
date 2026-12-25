"use client";

import { useState } from "react";
import { zodResolver } from "@hookform/resolvers/zod";
import { useForm, useWatch } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import { Form } from "@/components/ui/form";
import { showServerError } from "@/lib/form-errors";
import { AuthFrame } from "./auth-frame";
import { FormHeading } from "./form-heading";
import { FormError } from "./form-parts";
import { FreshVisit } from "./fresh-visit";
import { isInvalidLink } from "./link-problem";
import { LockWall } from "./lock-wall";
import { type NewPasswordAddress, useNewPasswordByLink } from "./mutations";
import { NewPasswordField } from "./new-password-field";
import { resetPasswordSchema, type ResetPasswordValues } from "./schemas";
import { useLinkToken } from "./use-link-token";

type NewPasswordByLinkProps = {
    /** The address of our API that gets the code and the new password. */
    address: NewPasswordAddress;
    wallWords: string;
    form: { title: string; text: string; button: string };
    success: { title: string; text: string };
    invalidLink: { text: string; nextPage: string; button: string };
};

/**
 * A page that someone opens with a link from an email, to choose a new password without a login.
 *
 * The code and the result stay when the user comes back to this page. The password does not.
 */
export function NewPasswordByLink(props: NewPasswordByLinkProps) {
    const token = useLinkToken();
    const [isDone, setIsDone] = useState(false);

    return (
        <FreshVisit>
            <NewPassword
                {...props}
                token={token}
                isDone={isDone}
                onDone={() => setIsDone(true)}
            />
        </FreshVisit>
    );
}

type NewPasswordProps = NewPasswordByLinkProps & {
    token: string | null | undefined;
    isDone: boolean;
    onDone: () => void;
};

function NewPassword({
    address,
    wallWords,
    form: words,
    success,
    invalidLink,
    token,
    isDone,
    onDone,
}: NewPasswordProps) {
    const save = useNewPasswordByLink(address);
    const [isPasswordVisible, setIsPasswordVisible] = useState(false);

    const form = useForm<ResetPasswordValues>({
        resolver: zodResolver(resetPasswordSchema),
        defaultValues: { newPassword: "" },
    });

    const { errors } = form.formState;
    const password = useWatch({ control: form.control, name: "newPassword" });

    const isLinkInvalid = token === null || isInvalidLink(save.error);

    const submit = form.handleSubmit(({ newPassword }) => {
        if (!token) {
            return;
        }

        save.mutate(
            { token, newPassword },
            {
                onSuccess: onDone,
                onError: (error) =>
                    showServerError(form, error, {
                        LEAKED_PASSWORD: "newPassword",
                    }),
            },
        );
    });

    return (
        <AuthFrame
            wallSide="left"
            wall={
                <LockWall
                    words={isDone ? "All set" : wallWords}
                    isMailSealed
                    isEyeOpen={isPasswordVisible}
                    status={isDone ? "success" : save.status}
                    submittedAt={save.submittedAt}
                />
            }
        >
            {isDone ? (
                <>
                    <FormHeading title={success.title} takesFocus>
                        {success.text}
                    </FormHeading>

                    <ButtonLink href="/login" className="w-full">
                        Log in
                    </ButtonLink>
                </>
            ) : isLinkInvalid ? (
                <>
                    <FormHeading title="This link does not work" takesFocus>
                        {invalidLink.text}
                    </FormHeading>

                    <ButtonLink href={invalidLink.nextPage} className="w-full">
                        {invalidLink.button}
                    </ButtonLink>
                </>
            ) : (
                <>
                    <FormHeading title={words.title}>{words.text}</FormHeading>

                    <Form form={form} onSubmit={submit}>
                        <FormError>{errors.root?.server?.message}</FormError>

                        <NewPasswordField
                            label="New password"
                            password={password}
                            error={errors.newPassword}
                            onVisibilityChange={setIsPasswordVisible}
                            {...form.register("newPassword")}
                        />

                        <Button type="submit" loading={save.isPending}>
                            {words.button}
                        </Button>
                    </Form>
                </>
            )}
        </AuthFrame>
    );
}
