import type { FieldValues, UseFormReturn } from "react-hook-form";
import { cn } from "cn";

type FormProps<Values extends FieldValues> = Omit<
    React.ComponentProps<"form">,
    "form" | "method" | "noValidate"
> & {
    form: UseFormReturn<Values>;
};

/**
 * Use it for every form, with a Field for each input.
 *
 * It says "post" because of slow connections. When the user sends the form before the page is
 * ready, the browser sends it by itself. The usual "get" would put a password into the address.
 */
function Form<Values extends FieldValues>({
    form,
    className,
    ...props
}: FormProps<Values>) {
    return (
        <form
            data-slot="form"
            method="post"
            // Our own messages take the place of the ones from the browser.
            noValidate
            // An error of the last try is old as soon as the user changes something.
            onChange={() => form.clearErrors("root")}
            className={cn("flex flex-col gap-5", className)}
            {...props}
        />
    );
}

export { Form };
