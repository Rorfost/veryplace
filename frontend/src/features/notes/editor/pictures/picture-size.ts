/** The highest that a picture gets on the page, so a tall one does not fill two screens. */
const MAX_HEIGHT_REM = 40;

/** Never wider than the picture really is, and the browser knows the height before it loads. */
export function widthOnThePage({
    width,
    height,
}: {
    width: number;
    height: number;
}) {
    const highest = (width / height) * MAX_HEIGHT_REM;

    return `min(100%, ${width}px, ${highest.toFixed(2)}rem)`;
}
