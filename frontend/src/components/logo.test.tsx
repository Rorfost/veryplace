import { readFileSync } from "node:fs";
import { render, screen } from "@testing-library/react";
import { expect, test } from "vitest";
import { Logo } from "./logo";

test("the logo has the same shapes as the brand file", () => {
    const brandFile = readFileSync(
        "../branding/logo/logo-on-light.svg",
        "utf8",
    );
    const brandShapes = [...brandFile.matchAll(/ d="([^"]+)"/g)].map(
        (match) => match[1],
    );

    render(<Logo />);

    const paths = screen
        .getByRole("img", { name: "VeryPlace" })
        .querySelectorAll("path");
    expect([...paths].map((path) => path.getAttribute("d"))).toEqual(
        brandShapes,
    );
});
