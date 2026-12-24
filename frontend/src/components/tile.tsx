import { cn } from "cn";
import { tileDrawings, type TileName } from "@/components/tile-drawings";

/** The colors of the flat areas. See "blocks.css". */
export type BlockColor = "cobalt" | "ink" | "sky" | "mist" | "peach" | "coral";

type TileProps = React.ComponentProps<"div"> & {
    drawing: TileName;
    color: BlockColor;
};

export function TileDrawing({
    name,
    className,
}: {
    name: TileName;
    className?: string;
}) {
    return (
        <svg
            aria-hidden="true"
            viewBox="0 0 100 100"
            strokeLinecap="round"
            strokeLinejoin="round"
            className={cn("block size-full", className)}
        >
            {tileDrawings[name]}
        </svg>
    );
}

/**
 * A square in one color with a large drawing. It is a picture only, so screen readers skip it.
 * Some drawings have a second state: data-open for "lock", data-closed for "eye" and data-sealed
 * for "mail".
 */
export function Tile({ drawing, color, className, ...props }: TileProps) {
    return (
        <div
            aria-hidden="true"
            data-block={color}
            className={cn(
                "group/tile relative grid min-h-0 place-items-center overflow-hidden",
                className,
            )}
            {...props}
        >
            <TileDrawing name={drawing} />
        </div>
    );
}
