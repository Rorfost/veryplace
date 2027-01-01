import { useFormContext } from "react-hook-form";
import { Input } from "@/components/ui/input";

/**
 * For the end of a link that people can choose. "My Guide" becomes "my-guide" while the user types. Use
 * it inside a Form that has a "name".
 */
export function NameInput(props: React.ComponentProps<typeof Input>) {
    const { register, setValue, formState } = useFormContext<{
        name: string;
    }>();

    return (
        <Input
            autoComplete="off"
            autoCapitalize="none"
            autoCorrect="off"
            spellCheck={false}
            {...props}
            {...register("name", {
                onChange: ({ target }) =>
                    setValue("name", toName(target.value), {
                        shouldDirty: true,
                        shouldValidate: formState.isSubmitted,
                    }),
            })}
        />
    );
}

function toName(typed: string) {
    return typed.toLowerCase().replaceAll(/\s+/g, "-");
}
