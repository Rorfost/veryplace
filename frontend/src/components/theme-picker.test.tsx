import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { renderToString } from "react-dom/server";
import { expect, test } from "vitest";
import { THEME_KEY, applySavedThemeScript } from "@/lib/theme-script";
import { ThemePicker } from "./theme-picker";

const page = document.documentElement;

function option(name: string) {
    return screen.getByRole("radio", { name });
}

test("it has three options and starts with system", () => {
    render(<ThemePicker />);

    expect(screen.getByRole("group", { name: "Theme" })).toBeInTheDocument();
    expect(screen.getAllByRole("radio")).toHaveLength(3);
    expect(option("System")).toBeChecked();
});

test("a click chooses a theme and remembers it", async () => {
    const user = userEvent.setup();
    render(<ThemePicker />);

    await user.click(option("Dark"));

    expect(option("Dark")).toBeChecked();
    expect(page).toHaveClass("dark");
    expect(localStorage.getItem(THEME_KEY)).toBe("dark");

    await user.click(option("Light"));

    expect(option("Light")).toBeChecked();
    expect(page).not.toHaveClass("dark");
    expect(localStorage.getItem(THEME_KEY)).toBe("light");
});

test("the arrow keys move between the options", async () => {
    const user = userEvent.setup();
    render(<ThemePicker />);

    await user.tab();
    expect(option("System")).toHaveFocus();

    await user.keyboard("{ArrowRight}{ArrowRight}");

    expect(option("Dark")).toBeChecked();
    expect(page).toHaveClass("dark");
});

test("a saved choice is right after a reload, without a React warning", () => {
    localStorage.setItem(THEME_KEY, "dark");
    const warnings: unknown[] = [];
    const container = document.createElement("div");
    document.body.append(container);

    container.innerHTML = renderToString(<ThemePicker />);
    new Function(applySavedThemeScript)();

    render(<ThemePicker />, {
        container,
        hydrate: true,
        onRecoverableError: (error) => warnings.push(error),
    });

    expect(option("Dark")).toBeChecked();
    expect(warnings).toEqual([]);
});
