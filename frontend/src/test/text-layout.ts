/** The test browser has no layout, but the editor of a note asks where its text is. */
export function installTextLayout() {
    const nowhere = () => new DOMRect();
    const noLines = () => [] as unknown as DOMRectList;

    Range.prototype.getBoundingClientRect = nowhere;
    Range.prototype.getClientRects = noLines;
    Element.prototype.getClientRects = noLines;
    document.elementFromPoint = () => null;
}
