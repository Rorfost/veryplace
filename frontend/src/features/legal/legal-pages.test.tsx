import { render, screen, within } from "@testing-library/react";
import { afterEach, beforeEach, expect, test, vi } from "vitest";

beforeEach(() => {
    vi.resetModules();
});

afterEach(() => {
    vi.unstubAllEnvs();
});

async function openPages() {
    const { PrivacyPolicy } = await import("./privacy-policy");
    const { Terms } = await import("./terms");

    return [PrivacyPolicy, Terms];
}

test("both pages say who runs the website and how to write to this person", async () => {
    vi.stubEnv("OPERATOR_NAME", "Asha Rao");
    vi.stubEnv("OPERATOR_COUNTRY", "Iceland");
    vi.stubEnv("CONTACT_EMAIL", "help@example.com");

    for (const LegalText of await openPages()) {
        const { unmount } = render(<LegalText />);

        expect(
            screen.getByText(/is run by Asha Rao in Iceland/),
        ).toBeInTheDocument();
        expect(
            screen.getAllByRole("link", { name: "help@example.com" })[0],
        ).toHaveAttribute("href", "mailto:help@example.com");

        unmount();
    }
});

test("the terms name the person for complaints, and how long an answer takes", async () => {
    vi.stubEnv("OPERATOR_NAME", "Asha Rao");
    vi.stubEnv("CONTACT_EMAIL", "help@example.com");

    const [, Terms] = await openPages();
    render(<Terms />);

    const complaints = within(
        screen.getByRole("region", { name: "Complaints" }),
    );

    expect(
        complaints.getByText(/Asha Rao.*Grievance Officer/),
    ).toBeInTheDocument();
    expect(
        complaints.getByRole("link", { name: "help@example.com" }),
    ).toBeInTheDocument();
    expect(complaints.getByText(/24 hours/)).toBeInTheDocument();
    expect(complaints.getByText(/7 days/)).toBeInTheDocument();
});

test("a missing name is easy to see", async () => {
    vi.stubEnv("OPERATOR_NAME", "");

    const [PrivacyPolicy] = await openPages();
    render(<PrivacyPolicy />);

    expect(screen.getByText(/OPERATOR_NAME is missing/)).toBeInTheDocument();
});

test("each line of the table of contents opens a part that exists", async () => {
    for (const LegalText of await openPages()) {
        const { container, unmount } = render(<LegalText />);
        const contents = screen.getByRole("navigation", {
            name: "On this page",
        });

        for (const link of within(contents).getAllByRole("link")) {
            const part = container.querySelector(link.getAttribute("href")!);

            expect(part).toHaveAccessibleName(link.textContent);
        }

        unmount();
    }
});
