import { render } from "@testing-library/react";
import { expect, test } from "vitest";
import { FoundText, toWords } from "./found-text";

test.each([
    ["goa", "Goa trip", ["Goa"]],
    ["tri goa", "Goa trip, GOATS", ["Goa", "tri", "GOA"]],
    ["oa", "Goa trip", []],
    ["sea seaside", "The seaside", ["seaside"]],
    ["view", "sea/view, sea_view", ["view", "view"]],
    ["c++ (goa", "C++ in Goa", ["C", "Goa"]],
    ["“goa”", "to “Goa”", ["Goa"]],
    ["नोट्स", "मीटिंग के नोट्स", ["नोट्स"]],
    // The second letter of "मीटिंग" comes after a vowel sign, and is not the start of a word.
    ["ट", "मीटिंग", []],
    ["", "Goa trip", []],
    ["!?", "Goa trip!?", []],
])("marks %j in %j", (search, text, marked) => {
    const { container } = render(
        <FoundText text={text} words={toWords(search)} />,
    );

    expect(container).toHaveTextContent(text);
    expect(
        [...container.querySelectorAll("mark")].map((mark) => mark.textContent),
    ).toEqual(marked);
});
