import { useId, useState } from "react";
import { Controller, useFormContext, useWatch } from "react-hook-form";
import { cn } from "cn";
import { ChevronDownIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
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
import { countOf } from "@/lib/count-of";
import { deviceTimeZone } from "@/lib/time-zones";
import type { Counted } from "../owner/item-state";
import { NameInput } from "./name-input";
import type {
    EndChoice,
    ShareKind,
    ShareOptionsValues,
} from "./share-options-values";

const ends: { value: EndChoice; label: string }[] = [
    { value: "always", label: "Always" },
    { value: "1 hour", label: "1 hour" },
    { value: "1 day", label: "1 day" },
    { value: "7 days", label: "7 days" },
    { value: "30 days", label: "30 days" },
    { value: "own date", label: "Own date" },
];

type ShareOptionsProps = {
    kind: ShareKind;
    /** For the address with a name. Somebody without an account has none, so there is no name. */
    username?: string;
    /** What it has now, when the user changes it later. */
    saved?: { name: string | null; hasPassword: boolean; openCount: number };
};

/**
 * What the user can choose for everything that is shared. It shows only what this kind supports. Use
 * it inside a Form that has "shareOptionsShape" in its schema.
 */
export function ShareOptions({ kind, username, saved }: ShareOptionsProps) {
    // The link of a secret is long and random, and it always opens one time.
    const isSecret = kind === "secret";

    return (
        <FieldGroup>
            {!isSecret && username && (
                <NameField username={username} savedName={saved?.name} />
            )}

            {!isSecret && username !== undefined && <StartField />}

            <EndField canBeForever={!isSecret} isSaved={saved !== undefined} />

            <PasswordField kind={kind} hasPassword={saved?.hasPassword} />

            {!isSecret && (
                <OpenLimitField
                    counted={kind === "file" ? "download" : "open"}
                    count={saved?.openCount}
                />
            )}
        </FieldGroup>
    );
}

type HiddenShareOptionsProps = ShareOptionsProps & {
    /** The button that sends the form. It stands next to "Options", and below them when they are open. */
    children: React.ReactNode;
};

/** The options behind a button, because most people need none of them. */
export function HiddenShareOptions({
    children,
    ...options
}: HiddenShareOptionsProps) {
    const { errors } = useFormContext<ShareOptionsValues>().formState;
    const [wasOpened, setWasOpened] = useState(false);
    const id = useId();

    const hasError = Boolean(
        errors.name ||
        errors.start ||
        errors.end ||
        errors.password ||
        errors.maxOpens,
    );
    const isOpen = wasOpened || hasError;

    return (
        <div className="grid grid-cols-[1fr_auto] items-center gap-y-5">
            <Button
                variant="ghost"
                aria-expanded={isOpen}
                aria-controls={id}
                onClick={() => setWasOpened(!isOpen)}
                // The text starts at the same line as the fields.
                className="-ml-4 justify-self-start aria-expanded:bg-transparent"
            >
                Options
                <ChevronDownIcon
                    aria-hidden="true"
                    className={cn(
                        "transition-transform duration-200 motion-reduce:transition-none",
                        isOpen && "rotate-180",
                    )}
                />
            </Button>

            <div
                id={id}
                hidden={!isOpen}
                className="col-span-full motion-safe:animate-appear"
            >
                <ShareOptions {...options} />
            </div>

            <div className="col-start-2">{children}</div>
        </div>
    );
}

type NameFieldProps = {
    username: string;
    savedName?: string | null;
};

function NameField({ username, savedName }: NameFieldProps) {
    const { errors } = useFormContext<ShareOptionsValues>().formState;
    const error = errors.name;
    const typed = useWatch<ShareOptionsValues, "name">({ name: "name" });
    const isOldNameLeft = Boolean(savedName) && typed !== savedName;

    return (
        <Field invalid={error !== undefined}>
            <FieldLabel>Name</FieldLabel>
            <NameInput />
            <FieldError>{error?.message}</FieldError>
            <FieldDescription>
                Your link ends with{" "}
                <span className="font-medium wrap-anywhere text-foreground">
                    /s/{username}/{typed || "…"}
                </span>
                . A name is easy to guess, so add a password to private things.
            </FieldDescription>

            {isOldNameLeft && (
                <FieldDescription>
                    The link with the name{" "}
                    <span className="font-medium wrap-anywhere text-foreground">
                        {savedName}
                    </span>{" "}
                    stops at once when you save.
                </FieldDescription>
            )}
        </Field>
    );
}

const starts: {
    value: ShareOptionsValues["start"]["choice"];
    label: string;
}[] = [
    { value: "now", label: "At once" },
    { value: "own date", label: "On a day" },
];

/** Before this day, visitors see only when it opens. */
function StartField() {
    const { control, register, formState } =
        useFormContext<ShareOptionsValues>();
    const error = formState.errors.start?.date;
    const choice = useWatch<ShareOptionsValues, "start.choice">({
        name: "start.choice",
    });

    return (
        <div className="flex flex-col gap-3">
            <Field>
                <FieldLabel>When it opens</FieldLabel>
                <Controller
                    control={control}
                    name="start.choice"
                    render={({ field }) => (
                        <ChoiceGroup
                            options={starts}
                            value={field.value}
                            onValueChange={field.onChange}
                            className="grid grid-cols-2 @xl:flex"
                        />
                    )}
                />
            </Field>

            {choice === "own date" && (
                <Field invalid={error !== undefined}>
                    <FieldLabel>Opens on</FieldLabel>
                    <Input
                        type="datetime-local"
                        className="max-w-xs"
                        {...register("start.date")}
                    />
                    <FieldError>{error?.message}</FieldError>
                    <FieldDescription>
                        In your time zone ({deviceTimeZone()}). Before this
                        moment, visitors see only when it opens. People in your
                        list can open it earlier.
                    </FieldDescription>
                </Field>
            )}
        </div>
    );
}

type EndFieldProps = {
    canBeForever: boolean;
    isSaved: boolean;
};

/** Also for a form that has only "end" of all options. */
export function EndField({ canBeForever, isSaved }: EndFieldProps) {
    const { control, register, formState } =
        useFormContext<ShareOptionsValues>();
    const error = formState.errors.end?.date;
    const choice = useWatch<ShareOptionsValues, "end.choice">({
        name: "end.choice",
    });

    return (
        <div className="flex flex-col gap-3">
            <Field>
                <FieldLabel>How long it works</FieldLabel>
                <Controller
                    control={control}
                    name="end.choice"
                    render={({ field }) => (
                        <ChoiceGroup
                            options={canBeForever ? ends : ends.slice(1)}
                            value={field.value}
                            onValueChange={field.onChange}
                            className="grid grid-cols-3 @xl:flex"
                        />
                    )}
                />
                {isSaved && (
                    <FieldDescription>
                        Hours and days count from the moment when you save.
                    </FieldDescription>
                )}
            </Field>

            {(choice === "own date" || error) && (
                <Field invalid={error !== undefined}>
                    {choice === "own date" && (
                        <>
                            <FieldLabel>Works until</FieldLabel>
                            <Input
                                type="datetime-local"
                                className="max-w-xs"
                                {...register("end.date")}
                            />
                        </>
                    )}
                    <FieldError>{error?.message}</FieldError>
                </Field>
            )}
        </div>
    );
}

type PasswordFieldProps = {
    kind: ShareKind;
    hasPassword?: boolean;
};

const passwordHelp: Record<ShareKind, string> = {
    link: "It protects only the short link. After opening it, people know the long address.",
    text: "People need it to see the text.",
    secret: "People need it together with the link. Do not send both in the same message.",
    file: "Without it, people cannot download the file or see its name.",
    note: "People need it to read the note.",
    collection: "People need it to see what is in the collection.",
};

function PasswordField({ kind, hasPassword }: PasswordFieldProps) {
    const { control, register, formState } =
        useFormContext<ShareOptionsValues>();
    const error = formState.errors.password;
    const removesPassword = useWatch<ShareOptionsValues, "removesPassword">({
        name: "removesPassword",
    });

    return (
        <div className="flex flex-col gap-1">
            <Field invalid={error !== undefined} disabled={removesPassword}>
                <FieldLabel>
                    {hasPassword ? "New password" : "Password"}
                </FieldLabel>
                <PasswordInput
                    // Not the password of the account. With "off", browsers still fill it in, and the
                    // email into the field before it.
                    autoComplete="new-password"
                    disabled={removesPassword}
                    {...register("password")}
                />
                <FieldError>{error?.message}</FieldError>
                <FieldDescription>
                    {hasPassword
                        ? `This ${kind} has a password. Leave the field empty to keep it.`
                        : `At least 6 characters. We cannot show it to you again. ${passwordHelp[kind]}`}
                </FieldDescription>
            </Field>

            {hasPassword && (
                <Field>
                    <FieldLabel className="flex min-h-control cursor-pointer items-center gap-3 font-normal">
                        <Controller
                            control={control}
                            name="removesPassword"
                            render={({ field }) => (
                                <Checkbox
                                    checked={field.value}
                                    onCheckedChange={field.onChange}
                                />
                            )}
                        />
                        Remove the password
                    </FieldLabel>
                </Field>
            )}
        </div>
    );
}

type OpenLimitFieldProps = {
    counted: Counted;
    /** How many there are already. */
    count?: number;
};

function OpenLimitField({ counted, count = 0 }: OpenLimitFieldProps) {
    const { register, formState } = useFormContext<ShareOptionsValues>();
    const error = formState.errors.maxOpens;

    return (
        <Field invalid={error !== undefined}>
            <FieldLabel>
                {counted === "open" ? "Open limit" : "Download limit"}
            </FieldLabel>
            <Input
                inputMode="numeric"
                autoComplete="off"
                placeholder="No limit"
                className="max-w-40"
                {...register("maxOpens")}
            />
            <FieldError>{error?.message}</FieldError>
            <FieldDescription>
                Every {counted} counts, also when the same person {counted}s it
                again.
                {count > 0 && ` It already has ${countOf(count, counted)}.`}
            </FieldDescription>
        </Field>
    );
}
