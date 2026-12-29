/** The ticked places after one click. */
export const withTick = (
    ticked: string[],
    placeId: string,
    isTicked: boolean,
) => [...ticked.filter((id) => id !== placeId), ...(isTicked ? [placeId] : [])];
