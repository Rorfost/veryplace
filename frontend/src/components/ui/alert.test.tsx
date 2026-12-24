import { render, screen } from "@testing-library/react";
import { expect, test } from "vitest";
import { Alert, AlertDescription, AlertTitle } from "./alert";
import { LoadingIndicator } from "./spinner";

test.each([
    ["error", "alert"],
    ["warning", "alert"],
    ["success", "status"],
    ["info", "status"],
] as const)("a message of type %s has the role %s", (variant, role) => {
    render(
        <Alert variant={variant}>
            <AlertTitle>Title</AlertTitle>
            <AlertDescription>More text</AlertDescription>
        </Alert>,
    );

    const message = screen.getByRole(role);

    expect(message).toHaveTextContent("TitleMore text");
    expect(message).toHaveClass(`bg-${variant}-soft`);
    expect(message.querySelector("svg")).toHaveClass(`text-${variant}`);
});

test("the loading indicator says what is loading", () => {
    render(<LoadingIndicator>Loading your notes</LoadingIndicator>);

    expect(screen.getByRole("status")).toHaveTextContent("Loading your notes");
});
