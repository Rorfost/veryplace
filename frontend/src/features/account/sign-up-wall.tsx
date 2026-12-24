import {
    AuthWall,
    FormTile,
    Place,
    WallLogo,
    WallTile,
    WallWords,
} from "./auth-wall";
import { signUpSchema, type SignUpValues } from "./schemas";

type SignUpWallProps = {
    values: Partial<SignUpValues>;
    isWaitingForEmail: boolean;
};

const { name, email, password } = signUpSchema.shape;

/** Three places are empty at first. Each one gets its tile when that part of the form is right. */
export function SignUpWall({ values, isWaitingForEmail }: SignUpWallProps) {
    const [initial] = values.name?.trim() ?? "";

    return (
        <AuthWall>
            {/* On large screens, the logo is above the form. */}
            <WallLogo className="lg:hidden" />

            <WallTile drawing="link" color="sky" />
            <WallTile drawing="file" color="ink" />
            <WallTile drawing="task" color="mist" />
            <WallTile drawing="search" color="cobalt" />

            <WallWords color="coral">
                {isWaitingForEmail ? "Almost there" : "Find your place"}
            </WallWords>

            <Place
                drawing="person"
                color="cobalt"
                isFilled={name.safeParse(values.name).success}
            >
                <span className="font-display text-[9cqw] leading-none font-bold tracking-tight lg:text-[17cqw]">
                    {initial?.toLocaleUpperCase()}
                </span>
            </Place>
            <Place
                drawing="mail"
                color="ink"
                isFilled={email.safeParse(values.email).success}
            />
            <Place
                drawing="lock"
                color="cobalt"
                isFilled={password.safeParse(values.password).success}
            />
            <FormTile drawing="symbol" color="sky" />

            <WallTile drawing="bookmark" color="ink" />
            <WallTile drawing="eye" color="sky" />
            <WallTile drawing="code" color="cobalt" />
            <WallTile drawing="note" color="mist" />
        </AuthWall>
    );
}
