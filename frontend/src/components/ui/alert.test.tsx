import { render, screen } from "@testing-library/react";
import { expect, test } from "vitest";
import { Alert, AlertDescription, AlertTitle } from "./alert";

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
