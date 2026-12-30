import type { PlacedThing } from "../queries";

/** The kinds of pictures that our backend can make smaller. Everything else is a card without one. */
const PICTURES = ["image/jpeg", "image/png"];

export const isPicture = ({ file }: Pick<PlacedThing, "file">) =>
    file !== null && PICTURES.includes(file.contentType);

/** A picture that somebody can look at in large. */
export type Picture = { id: string; name: string; address: string };

type PictureThing = Pick<PlacedThing, "placeId" | "id" | "name" | "file">;

/** The pictures of a gallery, in the order of the page. Without a gallery, there are none. */
export const picturesIn = (
    things: PictureThing[],
    addressOf: (fileId: string) => string,
): Picture[] =>
    things.filter(isPicture).map(({ placeId, id, name }) => ({
        id: placeId,
        name: name ?? "Picture",
        address: addressOf(id),
    }));
