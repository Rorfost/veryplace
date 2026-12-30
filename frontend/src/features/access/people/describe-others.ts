import { countOf } from "@/lib/count-of";

/** Who can open a thing besides its owner, such as "3 people, and anyone with the link". */
export function describeOthers(people: number, hasLink: boolean) {
    const some = countOf(people, "person", "people");

    if (!hasLink) {
        return some;
    }

    return people === 0
        ? "anyone with the link"
        : `${some}, and anyone with the link`;
}
