"use client";

import {
    Field,
    FieldDescription,
    FieldError,
    FieldGroup,
    FieldLabel,
} from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { PasswordInput } from "@/components/ui/password-input";

export function FieldExamples() {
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
        </FieldGroup>
    );
}
