import { render, screen } from "@testing-library/react";
import { expect, test } from "vitest";
import { Meter } from "./meter";

function showMeter(used: number, max = 1000) {
    render(<Meter label="Files" used={used} max={max} detail="Some of it" />);

    return screen.getByRole("meter", { name: "Files" });
}

test.each([
    [0, "0%"],
    [1, "Less than 1%"],
    [420, "42%"],
    [799, "79%"],
])("%d of 1000 are shown as %s, without a warning", (used, text) => {
    const meter = showMeter(used);

    expect(screen.getByText(text)).toBeInTheDocument();
    expect(meter).toHaveAttribute("aria-valuetext", `Some of it, ${text}`);
    expect(screen.queryByText(/full/i)).not.toBeInTheDocument();
});

test.each([
    [800, "80%", "Almost full"],
    [999, "99%", "Almost full"],
    [1000, "100%", "Full"],
])(
    "%d of 1000 are %s, and words say that it is full",
    (used, percent, words) => {
        showMeter(used);

        expect(screen.getByText(percent)).toBeInTheDocument();
        expect(screen.getByText(words)).toBeInTheDocument();
    },
);

test("more than the limit still fits into the bar", () => {
    const meter = showMeter(1300);

    expect(meter).toHaveAttribute("aria-valuenow", "100");
    expect(screen.getByText("130%")).toBeInTheDocument();
});
