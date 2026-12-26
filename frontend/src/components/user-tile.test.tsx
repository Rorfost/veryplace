import { fireEvent, render } from "@testing-library/react";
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

test("shows the photo, or the letter when it cannot be loaded", () => {
    const { container, rerender } = render(
        <UserTile name="Asha" photoUrl="/photo/1" />,
    );
    const photo = () => container.querySelector("img");
    expect(photo()).toHaveAttribute("src", "/photo/1");
    expect(container).toHaveTextContent("");

    fireEvent.error(photo()!);
    expect(photo()).toBeNull();
    expect(container).toHaveTextContent("A");

    // A new photo gets a new chance.
    rerender(<UserTile name="Asha" photoUrl="/photo/2" />);
    expect(photo()).toHaveAttribute("src", "/photo/2");
});
