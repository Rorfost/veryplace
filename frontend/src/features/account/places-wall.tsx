import {
    AuthWall,
    FormTile,
    Place,
    WallLogo,
    WallTile,
    WallWords,
} from "./auth-wall";

type PlacesWallProps = {
    words: string;
    isPersonFilled: boolean;
    isMailFilled: boolean;
    isLockFilled: boolean;
    /** The first letter of the name. Without it, the place shows a person. */
    initial?: string;
};

/** A new account starts with three empty places. Each one gets its tile when that part is done. */
export function PlacesWall({
    words,
    isPersonFilled,
    isMailFilled,
    isLockFilled,
    initial,
}: PlacesWallProps) {
    return (
        <AuthWall>
            {/* On large screens, the logo is above the form. */}
            <WallLogo className="lg:hidden" />

            <WallTile drawing="link" color="sky" />
            <WallTile drawing="file" color="ink" />
            <WallTile drawing="task" color="mist" />
            <WallTile drawing="search" color="cobalt" />

            <WallWords color="coral">{words}</WallWords>

            <Place drawing="person" color="cobalt" isFilled={isPersonFilled}>
                {initial && (
                    <span className="font-display text-[9cqw] leading-none font-bold tracking-tight lg:text-[17cqw]">
                        {initial.toLocaleUpperCase()}
                    </span>
                )}
            </Place>
            <Place drawing="mail" color="ink" isFilled={isMailFilled} />
            <Place drawing="lock" color="cobalt" isFilled={isLockFilled} />
            <FormTile drawing="symbol" color="sky" />

            <WallTile drawing="bookmark" color="ink" />
            <WallTile drawing="eye" color="sky" />
            <WallTile drawing="code" color="cobalt" />
            <WallTile drawing="note" color="mist" />
        </AuthWall>
    );
}
