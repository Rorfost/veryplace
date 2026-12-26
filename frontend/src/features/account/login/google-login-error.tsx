import { FormError } from "@/components/ui/form";
import { googleLoginMessage } from "./google-login-problem";

type GoogleLoginErrorProps = {
    searchParams: Promise<Record<string, string | string[] | undefined>>;
};

/** Explains why a login with Google did not work. It shows nothing on a normal visit. */
export async function GoogleLoginError({
    searchParams,
}: GoogleLoginErrorProps) {
    const { error } = await searchParams;

    return (
        <FormError>
            {googleLoginMessage(typeof error === "string" ? error : undefined)}
        </FormError>
    );
}
