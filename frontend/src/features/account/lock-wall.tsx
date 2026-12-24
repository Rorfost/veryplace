import type { MutationStatus } from "@tanstack/react-query";
import { AuthWall, FormTile, WallLogo, WallTile, WallWords } from "./auth-wall";

type LockWallProps = {
    words: string;
    isMailSealed: boolean;
    isEyeOpen?: boolean;
    /** The lock opens after "success" and says no after "error". */
    status?: MutationStatus;
    /** When the user sent the form. The lock shakes once for each time. */
    submittedAt?: number;
};

/** For users who already have an account. Four tiles follow what they do in the form. */
export function LockWall({
    words,
    isMailSealed,
    isEyeOpen = false,
    status = "idle",
    submittedAt,
}: LockWallProps) {
    return (
        <AuthWall>
            <WallLogo />
            <FormTile
                drawing="mail"
                color="sky"
                data-sealed={isMailSealed ? "" : undefined}
            />
            <WallTile drawing="file" color="cobalt" />

            <WallTile drawing="link" color="sky" />
            <FormTile
                drawing="eye"
                color="mist"
                data-closed={isEyeOpen ? undefined : ""}
            />
            <WallTile drawing="note" color="ink" />
            <WallTile drawing="code" color="mist" />

            <WallWords color="cobalt">{words}</WallWords>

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
