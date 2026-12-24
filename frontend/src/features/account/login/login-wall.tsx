import type { MutationStatus } from "@tanstack/react-query";
import {
    AuthWall,
    FormTile,
    WallLogo,
    WallTile,
    WallWords,
} from "../auth-wall";

type LoginWallProps = {
    isEmailComplete: boolean;
    isPasswordVisible: boolean;
    isWaitingForEmail: boolean;
    status: MutationStatus;
    /** When the user pressed "Log in". The lock shakes once for each wrong login. */
    submittedAt: number;
};

/**
 * Four tiles follow the form: the letter gets a seal, the eye opens when the password is visible,
 * and the lock opens or says no.
 */
export function LoginWall({
    isEmailComplete,
    isPasswordVisible,
    isWaitingForEmail,
    status,
    submittedAt,
}: LoginWallProps) {
    return (
        <AuthWall>
            <WallLogo />
            <FormTile
                drawing="mail"
                color="sky"
                data-sealed={isEmailComplete ? "" : undefined}
            />
            <WallTile drawing="file" color="cobalt" />

            <WallTile drawing="link" color="sky" />
            <FormTile
                drawing="eye"
                color="mist"
                data-closed={isPasswordVisible ? undefined : ""}
            />
            <WallTile drawing="note" color="ink" />
            <WallTile drawing="code" color="mist" />

            <WallWords color="cobalt">
                {chooseWords(status, isWaitingForEmail)}
            </WallWords>

            <FormTile
                key={submittedAt}
                drawing="lock"
                color="ink"
                data-open={status === "success" ? "" : undefined}
                className={
                    status === "error"
                        ? "motion-safe:[&>svg]:animate-refuse"
                        : undefined
                }
            />
            <WallTile drawing="task" color="sky" />
            <WallTile drawing="search" color="mist" />
            <FormTile drawing="symbol" color="ink" />
        </AuthWall>
    );
}

function chooseWords(status: MutationStatus, isWaitingForEmail: boolean) {
    if (status === "success") {
        return "There you are";
    }

    return isWaitingForEmail ? "Almost there" : "Welcome back";
}
