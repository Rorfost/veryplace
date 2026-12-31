/** Where a person is: in a collection that they have, or in one that a link opened for this visit. */
export type CollectionPlace = { collectionId: string } | { visitKey: string };

/** For the names of saved answers. A visit never mixes with the page of the owner. */
export const idOfPlace = (place: CollectionPlace) =>
    "visitKey" in place ? place.visitKey : place.collectionId;
