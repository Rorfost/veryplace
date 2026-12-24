import type { BlockColor } from "@/components/tile";
import { AuthWall, Place, WallLogo, WallTile, WallWords } from "../auth-wall";

const PLACE_COLORS: BlockColor[] = [
    "cobalt",
    "sky",
    "ink",
    "mist",
    "ink",
    "cobalt",
    "mist",
    "sky",
];

const DELAY_BETWEEN_LETTERS = 50;

type UsernameWallProps = {
    /** What the user has typed so far. */
    typed: string;
    /** The suggestion fills one place after the other. While the user types, nothing waits. */
    isSuggestion: boolean;
};

/** Every letter of the username gets its own tile, as far as there are places. */
export function UsernameWall({ typed, isSuggestion }: UsernameWallProps) {
    const letters = typed.toLowerCase().replace(/[^a-z0-9_]/g, "");

    return (
        <AuthWall>
            {/* On large screens, the logo is above the form. */}
            <WallLogo className="lg:hidden" />

            <WallTile drawing="link" color="mist" />
            <WallTile drawing="person" color="ink" />
            <WallTile drawing="search" color="sky" />
            <WallTile drawing="eye" color="cobalt" />

            <WallWords color="coral">This is you</WallWords>

            {PLACE_COLORS.map((color, index) => (
                <Place
                    key={index}
                    color={color}
                    isFilled={index < letters.length}
                    delayInMilliseconds={
                        isSuggestion ? index * DELAY_BETWEEN_LETTERS : 0
                    }
                >
                    <span className="font-display text-[9cqw] leading-none font-bold tracking-tight lg:text-[17cqw]">
                        {letters[index]}
                    </span>
                </Place>
            ))}
        </AuthWall>
    );
}
