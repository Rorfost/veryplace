import { PlacesWall } from "../places-wall";
import { signUpSchema, type SignUpValues } from "../schemas";

type SignUpWallProps = {
    values: Partial<SignUpValues>;
    isWaitingForEmail: boolean;
};

const { name, email, password } = signUpSchema.shape;

/** A place gets its tile when that part of the form is right. */
export function SignUpWall({ values, isWaitingForEmail }: SignUpWallProps) {
    const [initial] = values.name?.trim() ?? "";

    return (
        <PlacesWall
            words={isWaitingForEmail ? "Almost there" : "Find your place"}
            initial={initial}
            isPersonFilled={name.safeParse(values.name).success}
            isMailFilled={email.safeParse(values.email).success}
            isLockFilled={password.safeParse(values.password).success}
        />
    );
}
