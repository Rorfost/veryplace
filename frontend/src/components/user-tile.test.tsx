import { render } from "@testing-library/react";
import { expect, test } from "vitest";
import { UserTile } from "./user-tile";

test.each([
    ["asha Rao", "A"],
    ["李小龍", "李"],
    ["👩‍🚀 Mira", "👩‍🚀"],
    // The large form of this letter is "SS".
    ["ßen", "S"],
])("the tile of %s shows %s", (name, letter) => {
    const { container } = render(<UserTile name={name} />);

    expect(container).toHaveTextContent(new RegExp(`^${letter}$`));
});
