"use client";

import { useEffect } from "react";
import { Button } from "@/components/ui/button";
import { Form, FormError } from "@/components/ui/form";
import { Toaster } from "@/components/ui/toast";
import { AuthFrame } from "../auth-frame";
import type { FanLeaf, FanLeaves } from "@/components/fan";
import { FormHeading } from "../form-heading";
import { EmailAddress, textLink } from "../form-parts";
import {
    GooglePhotoChoice,
    useGooglePhotoChoice,
} from "../photo/google-photo-choice";
import { useUsernameDetails } from "../queries";
import { useLogOut } from "../session/log-out";
import { useAccount } from "../session/login-watcher";
import { useUsernameForm } from "./use-username-form";
import { UsernameField } from "./username-field";

/** The last step of a new account. Most users only need one click, because we suggest a free name. */
export function ChooseUsernameScreen() {
    const { email } = useAccount();
    const { logOut, isLeaving } = useLogOut();

    const suggestion = useUsernameDetails().data?.suggestion ?? "";
    const { savePhoto, ...photo } = useGooglePhotoChoice();
    const { form, typed, check, submit, change } = useUsernameForm(
        suggestion,
        savePhoto,
    );
    const { errors } = form.formState;

    // The page takes the place of this step, so the keyboard and the screen reader continue there.
    useEffect(() => () => document.getElementById("page")?.focus(), []);

    return (
        <AuthFrame
            side="right"
            words="This is you"
            text="People find you with this name when you share something with them."
            leaves={firstLetters(typed)}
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

                <GooglePhotoChoice {...photo} />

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
                    className={`${textLink} min-h-control cursor-pointer`}
                >
                    Log out
                </button>
            </div>

            <Toaster />
        </AuthFrame>
    );
}

/** The first letters of the username. Each one gets its own leaf while the user types. */
function firstLetters(typed: string): FanLeaves {
    const letters = typed.toLowerCase().replace(/[^a-z0-9_]/g, "");

    function leafAt(index: number): FanLeaf {
        return {
            name: `letter ${index + 1}`,
            thing: letters[index],
            isFilled: index < letters.length,
        };
    }

    return [leafAt(0), leafAt(1), leafAt(2), leafAt(3)];
}
