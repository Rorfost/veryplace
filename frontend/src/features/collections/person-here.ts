import type { PlacedThing } from "./queries";

/** Who did something in a collection. */
export type PersonHere = NonNullable<PlacedThing["addedBy"]>;

/** Such as "Mia", or "you" in the middle of a sentence. */
export const nameOfPerson = ({ isMe, person }: PersonHere) =>
    isMe ? "you" : (person?.name ?? "somebody who left");
