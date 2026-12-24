import { BrandSymbolShapes } from "@/components/brand-symbol";

/*
 * The drawings of the tiles. All of them use the same box of 100 x 100. "fill-(--block)" is the
 * color of the tile, so these shapes look cut out. When the user points at a tile, one part of the
 * drawing moves and shows what the thing does.
 */

const MOVES =
    "origin-center [transform-box:fill-box] transition-transform duration-450 ease-settle motion-reduce:transition-none";
const LINE = "fill-none stroke-current stroke-8";
const CUT_LINE = "fill-none stroke-(--block)";
const DRAWN = "[stroke-dasharray:60] motion-safe:group-hover/tile:animate-draw";

export const tileDrawings = {
    note: (
        <g className={`${MOVES} motion-safe:group-hover/tile:-translate-y-1.5`}>
            <path
                className="fill-current"
                d="M33 24h23l15 15v34a4 4 0 0 1-4 4H33a4 4 0 0 1-4-4V28a4 4 0 0 1 4-4z"
            />
            <path
                className={`${CUT_LINE} stroke-6 ${DRAWN}`}
                d="M41 49h18M41 62h18"
            />
        </g>
    ),

    task: (
        <>
            <circle className="fill-current" cx="50" cy="50" r="27" />
            <path
                className={`${CUT_LINE} stroke-8 ${DRAWN}`}
                d="M38 51l8.5 8.5L63 42"
            />
        </>
    ),

    bookmark: (
        <path
            className={`fill-current ${MOVES} motion-safe:group-hover/tile:translate-y-1.5`}
            d="M35 23h30a3 3 0 0 1 3 3v49a3 3 0 0 1-4.8 2.4L50 67.5 36.8 77.4A3 3 0 0 1 32 75V26a3 3 0 0 1 3-3z"
        />
    ),

    file: (
        <>
            <path
                className={`fill-current opacity-55 ${MOVES} motion-safe:group-hover/tile:-translate-y-1.5`}
                d="M31 28h38v20H31z"
            />
            <path
                className="fill-current"
                d="M24 39a4 4 0 0 1 4-4h13l7 8h24a4 4 0 0 1 4 4v24a4 4 0 0 1-4 4H28a4 4 0 0 1-4-4z"
            />
        </>
    ),

    link: (
        <>
            <circle
                className={`${LINE} ${MOVES} motion-safe:group-hover/tile:translate-x-1`}
                cx="39"
                cy="50"
                r="15"
            />
            <circle
                className={`${LINE} ${MOVES} motion-safe:group-hover/tile:-translate-x-1`}
                cx="61"
                cy="50"
                r="15"
            />
        </>
    ),

    search: (
        <g
            className={`${MOVES} motion-safe:group-hover/tile:translate-x-1 motion-safe:group-hover/tile:-translate-y-1`}
        >
            <circle className={LINE} cx="46" cy="46" r="17" />
            <path className={LINE} d="M59 59l14 14" />
        </g>
    ),

    // data-open on the tile opens the lock.
    lock: (
        <>
            <path
                className={`${LINE} ${MOVES} group-data-open/tile:-translate-y-2.5 motion-safe:group-hover/tile:-translate-y-1.5`}
                d="M37 48V38a13 13 0 0 1 26 0v10"
            />
            <rect
                className="fill-current"
                x="28"
                y="46"
                width="44"
                height="32"
                rx="4"
            />
            <circle className="fill-(--block)" cx="50" cy="62" r="5.5" />
        </>
    ),

    // data-closed on the tile closes the eye.
    eye: (
        <>
            <g className="opacity-0 transition-opacity delay-120 duration-120 group-data-closed/tile:opacity-100">
                <path className={LINE} d="M21 45q29 27 58 0" />
                <path className={LINE} d="M31 58l-5 8M50 63v9M69 58l5 8" />
            </g>
            <g className="origin-center transition-[transform,scale,opacity] duration-280 ease-settle [transform-box:fill-box] group-data-closed/tile:scale-y-5 group-data-closed/tile:opacity-0 motion-safe:group-hover/tile:animate-blink motion-reduce:transition-none">
                <path
                    className="fill-current"
                    d="M18 50Q50 16 82 50Q50 84 18 50z"
                />
                <circle className="fill-(--block)" cx="50" cy="50" r="10.5" />
            </g>
        </>
    ),

    // data-sealed on the tile puts a Coral seal on the letter.
    mail: (
        <>
            <rect
                className="fill-current"
                x="24"
                y="32"
                width="52"
                height="38"
                rx="4"
            />
            <path className={`${CUT_LINE} stroke-5`} d="M29 38l21 16 21-16" />
            <circle
                className="origin-center scale-0 fill-highlight transition-[scale] duration-400 ease-drop [transform-box:fill-box] group-data-sealed/tile:scale-100 motion-reduce:transition-none"
                cx="74"
                cy="33"
                r="10"
            />
        </>
    ),

    code: (
        <g
            className={`fill-current ${MOVES} motion-safe:group-hover/tile:rotate-90`}
            fillRule="evenodd"
        >
            <path d="M27 27h20v20H27zm6.5 6.5v7h7v-7z" />
            <path d="M27 53h20v20H27zm6.5 6.5v7h7v-7z" />
            <path d="M53 27h20v20H53zm6.5 6.5v7h7v-7z" />
            <path d="M53 53h8v8h-8zM65 53h8v8h-8zM53 65h8v8h-8zM65 65h8v8h-8z" />
        </g>
    ),

    person: (
        <>
            <circle className="fill-current" cx="50" cy="39" r="13" />
            <path className="fill-current" d="M25 76a25 21 0 0 1 50 0z" />
        </>
    ),

    arrow: (
        <path
            className={`${LINE} ${MOVES} motion-safe:group-hover/tile:translate-x-1 motion-safe:group-hover/tile:-translate-y-1`}
            d="M37 63l27-27M43 35h22v22"
        />
    ),

    // Two rings that do not hold each other, for a page that does not exist.
    apart: (
        <>
            <circle
                className={`${LINE} ${MOVES} motion-safe:group-hover/tile:translate-x-1.5 motion-safe:group-hover/tile:translate-y-1`}
                cx="33"
                cy="41"
                r="14"
            />
            <circle
                className={`${LINE} ${MOVES} motion-safe:group-hover/tile:-translate-x-1.5 motion-safe:group-hover/tile:-translate-y-1`}
                cx="67"
                cy="60"
                r="14"
            />
        </>
    ),

    // A page with an exclamation mark, for a page that did not open.
    problem: (
        <>
            <path
                className="fill-current"
                d="M33 24h23l15 15v34a4 4 0 0 1-4 4H33a4 4 0 0 1-4-4V28a4 4 0 0 1 4-4z"
            />
            <path className={`${CUT_LINE} stroke-[6.5]`} d="M50 44v13" />
            <circle className="fill-(--block)" cx="50" cy="67.5" r="4" />
        </>
    ),

    symbol: (
        <g className="fill-current" transform="translate(23.5 27) scale(.62)">
            <BrandSymbolShapes />
        </g>
    ),
};

export type TileName = keyof typeof tileDrawings;
