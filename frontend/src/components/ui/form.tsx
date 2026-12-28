"use client";

import { useEffect, useRef } from "react";
import {
    type FieldValues,
    FormProvider,
    type UseFormReturn,
} from "react-hook-form";
import { cn } from "cn";
import { Alert } from "@/components/ui/alert";
import { sendEarlySubmit } from "@/lib/early-submit";

type FormProps<Values extends FieldValues> = Omit<
    React.ComponentProps<"form">,
    "form" | "method" | "noValidate" | "ref"
> & {
    form: UseFormReturn<Values>;
};

/**
 * Use it for every form, with a Field for each input.
 *
 * On a slow connection, the user can send it before the page is ready. Then it waits, and goes out
 * as soon as it can. It says "post" in case the browser is faster than this. The usual "get" would
 * put a password into the address.
 *
 * Fields that several forms share, such as ShareOptions, get the form with "useFormContext".
 */
function Form<Values extends FieldValues>({
    form,
    className,
    ...props
}: FormProps<Values>) {
    const ref = useRef<HTMLFormElement>(null);

    useEffect(() => {
        // First, all parts of the form must know what the user typed.
        const timer = setTimeout(() => sendEarlySubmit(ref.current));

        return () => clearTimeout(timer);
    }, []);

    return (
        <FormProvider {...form}>
            <form
                ref={ref}
                data-slot="form"
                method="post"
                // Our own messages take the place of the ones from the browser.
                noValidate
                // An error of the last try is old as soon as the user changes something.
                onChange={() => form.clearErrors("root")}
                className={cn("flex flex-col gap-5", className)}
                {...props}
            />
        </FormProvider>
    );
}

/** An error that is not about one input. Without a message it shows nothing. */
function FormError({ children }: { children: React.ReactNode }) {
    if (!children) {
        return null;
    }

    return (
        <Alert variant="error" className="motion-safe:animate-appear">
            {children}
        </Alert>
    );
}

export { Form, FormError };
