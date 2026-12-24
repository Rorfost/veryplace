import { render, screen } from "@testing-library/react";
import { beforeEach, expect, test, vi } from "vitest";
import { installVisibleArea } from "@/test/visible-area";
import { Reveal } from "./reveal";

let scrollTo: (target: Element) => void;

beforeEach(() => {
    scrollTo = installVisibleArea();
});

function renderAt(top: number) {
    vi.spyOn(Element.prototype, "getBoundingClientRect").mockReturnValue({
        top,
    } as DOMRect);

    render(<Reveal data-testid="part">Notes</Reveal>);

    return screen.getByTestId("part");
}

test("a part below the screen waits until the user scrolls to it", () => {
    const part = renderAt(window.innerHeight + 100);
    expect(part).toHaveAttribute("data-reveal", "waiting");

    scrollTo(part);

    expect(part).toHaveAttribute("data-reveal", "shown");
});

test("a part that the user already sees stays as it is", () => {
    expect(renderAt(100)).not.toHaveAttribute("data-reveal");
});
