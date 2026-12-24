import { render, screen } from "@testing-library/react";
import { expect, test } from "vitest";
import { Progress } from "./progress";

test("it shows how much is done", () => {
    render(
        <Progress
            label="Uploading photo.jpg"
            value={42}
            detail="8 MB of 19 MB"
        />,
    );
    const progress = screen.getByRole("progressbar", {
        name: "Uploading photo.jpg",
    });

    expect(progress).toHaveAttribute("aria-valuenow", "42");
    expect(screen.getByText("42%")).toBeInTheDocument();
    expect(screen.getByText("8 MB of 19 MB")).toBeInTheDocument();
});

test.each([
    [41.6, "41%"],
    [99.9, "99%"],
    [100, "100%"],
])("%s is shown as %s, so it says 100%% only at the end", (value, text) => {
    render(<Progress label="Uploading" value={value} />);

    expect(screen.getByText(text)).toBeInTheDocument();
});

test("it shows no number when nobody knows how much is left", () => {
    render(<Progress label="Preparing your files" value={null} />);

    expect(screen.getByRole("progressbar")).not.toHaveAttribute(
        "aria-valuenow",
    );
    expect(screen.queryByText(/%/)).not.toBeInTheDocument();
});
