"use client";

import { useEffect } from "react";
import { Button } from "@/components/ui/button";
import { Form } from "@/components/ui/form";
import { Toaster } from "@/components/ui/toast";
import { AuthFrame } from "../auth-frame";
import { FormHeading } from "../form-heading";
import { EmailAddress, FormError, textLink } from "../form-parts";
import { useUsernameDetails } from "../queries";
import { useLogOut } from "../session/log-out";
import { useAccount } from "../session/login-watcher";
import { useUsernameForm } from "./use-username-form";
import { UsernameField } from "./username-field";
import { UsernameWall } from "./username-wall";

/** The last step of a new account. Most users only need one click, because we suggest a free name. */
export function ChooseUsernameScreen() {
    const { email } = useAccount();
    const { logOut, isLeaving } = useLogOut();

    const suggestion = useUsernameDetails().data?.suggestion ?? "";
    const { form, typed, check, submit, change } = useUsernameForm(suggestion);
    const { errors } = form.formState;

    // The page takes the place of this step, so the keyboard and the screen reader continue there.
    useEffect(() => () => document.getElementById("page")?.focus(), []);

    return (
        <AuthFrame
            wallSide="right"
            wall={
                <UsernameWall
                    typed={typed}
                    isSuggestion={typed === suggestion}
                />
            }
        >
            <FormHeading title="Choose your username">
                This is your public name in VeryPlace. You can change it later,
                once every 30 days.
            </FormHeading>

            <Form form={form} onSubmit={submit}>
                <FormError>{errors.root?.server?.message}</FormError>

                <UsernameField
                    typed={typed}
                    check={check}
                    error={errors.username}
                    {...form.register("username")}
                />

                <Button type="submit" loading={change.isPending}>
                    Use this username
                </Button>
            </Form>

            <div className="mt-7 flex flex-col items-start text-sm text-muted-foreground">
                <p>
                    You are logged in as <EmailAddress>{email}</EmailAddress>.
                </p>
                <button
                    type="button"
                    onClick={logOut}
                    aria-busy={isLeaving}
                    className={`${textLink} min-h-11 cursor-pointer`}
                >
                    Log out
                </button>
            </div>

            <Toaster />
        </AuthFrame>
    );
}
