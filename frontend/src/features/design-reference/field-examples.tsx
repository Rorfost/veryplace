"use client";

import { useState } from "react";
import { Checkbox } from "@/components/ui/checkbox";
import { ChoiceGroup } from "@/components/ui/choice-group";
import {
    Field,
    FieldDescription,
    FieldError,
    FieldGroup,
    FieldLabel,
} from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { PasswordInput } from "@/components/ui/password-input";
import { SearchInput } from "@/components/ui/search-input";
import { Textarea } from "@/components/ui/textarea";

const lifetimes = [
    { value: "1 day", label: "1 day" },
    { value: "7 days", label: "7 days" },
    { value: "30 days", label: "30 days" },
] as const;

const visitors = [
    {
        value: "everyone",
        label: "Everyone",
        description: "All people who have the link.",
    },
    {
        value: "password",
        label: "With a password",
        description: "Only people who also know the password.",
    },
] as const;

export function FieldExamples() {
    const [lifetime, setLifetime] =
        useState<(typeof lifetimes)[number]["value"]>("7 days");
    const [visitor, setVisitor] = useState<
        (typeof visitors)[number]["value"] | null
    >(null);

    return (
        <FieldGroup>
            <Field>
                <FieldLabel>Name</FieldLabel>
                <Input placeholder="Asha Rao" autoComplete="off" />
            </Field>

            <Field>
                <FieldLabel>Password</FieldLabel>
                <PasswordInput defaultValue="blue river" autoComplete="off" />
                <FieldDescription>Use at least 6 characters.</FieldDescription>
            </Field>

            <Field invalid>
                <FieldLabel>Email</FieldLabel>
                <Input
                    type="email"
                    defaultValue="asha@example"
                    autoComplete="off"
                />
                <FieldError>
                    Enter the full email address, such as asha@example.com.
                </FieldError>
            </Field>

            <Field disabled>
                <FieldLabel>Username</FieldLabel>
                <Input defaultValue="asha" />
                <FieldDescription>
                    You can change your username once every 30 days.
                </FieldDescription>
            </Field>

            <Field>
                <FieldLabel>Shared link</FieldLabel>
                <Input readOnly defaultValue="https://example.com/s/7f3k9" />
                <FieldDescription>
                    Can be copied, but not changed.
                </FieldDescription>
            </Field>

            <Field>
                <FieldLabel>Your text</FieldLabel>
                <Textarea defaultValue={"Camera\nCharger"} />
            </Field>

            <SearchInput label="Search your links" placeholder="Search" />

            <Field>
                <FieldLabel>How long it works</FieldLabel>
                <ChoiceGroup
                    options={lifetimes}
                    value={lifetime}
                    onValueChange={setLifetime}
                />
            </Field>

            <Field>
                <FieldLabel>Who can open it</FieldLabel>
                <ChoiceGroup
                    options={visitors}
                    value={visitor}
                    onValueChange={setVisitor}
                    className="grid sm:grid-cols-2"
                />
            </Field>

            <Field>
                <FieldLabel className="flex min-h-control cursor-pointer items-center gap-3 font-normal">
                    <Checkbox defaultChecked />
                    Keep me logged in for 30 days
                </FieldLabel>
            </Field>

            <Field disabled>
                <FieldLabel className="flex min-h-control items-center gap-3 font-normal">
                    <Checkbox />
                    Send me an email each week
                </FieldLabel>
            </Field>
        </FieldGroup>
    );
}
