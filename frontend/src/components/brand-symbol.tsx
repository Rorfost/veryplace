const V_PATH =
    "M1.66 4.12A3 3 0 0 1 4.44 0L25.97 0A3 3 0 0 1 28.76 1.88L39.97 29.71A26 26 0 0 0 71.23 45A2.5 2.5 0 0 1 74.23 48.34L65.46 70.12A3 3 0 0 1 62.68 72L31.03 72A3 3 0 0 1 28.24 70.12Z";

/**
 * The V and the ball in its seat, inside a box of 85 x 72. Set the color of the V with "fill" on
 * the parent. The ball is always Coral.
 */
export function BrandSymbolShapes({
    ballClassName,
}: {
    ballClassName?: string;
}) {
    return (
        <>
            <path d={V_PATH} />
            <circle
                cx="64.09"
                cy="20"
                r="20"
                className={`fill-highlight ${ballClassName ?? ""}`}
            />
        </>
    );
}
