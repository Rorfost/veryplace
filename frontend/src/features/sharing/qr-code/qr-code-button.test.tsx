import { fireEvent, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { QrCodeButton } from "./qr-code-button";

async function openQrCode() {
    const user = userEvent.setup();
    render(
        <QrCodeButton
            kind="link"
            path={"/links/1/qr-code" as "/links/{linkId}/qr-code"}
            url="https://veryplace.example/s/asha/goa"
        />,
    );

    await user.click(screen.getByRole("button", { name: "QR code" }));
    await screen.findByRole("dialog", { name: "QR code" });

    return user;
}

const picture = () => screen.getByRole("img", { hidden: true });

test("shows the QR code and says when it stops", async () => {
    await openQrCode();

    expect(screen.getByRole("status")).toHaveTextContent(
        "Loading the QR code…",
    );
    fireEvent.load(picture());

    expect(screen.queryByRole("status")).toBeNull();
    expect(picture()).toHaveAttribute(
        "src",
        "/api/v1/links/1/qr-code?format=SVG",
    );
    expect(picture()).toHaveAccessibleName(
        "QR code for veryplace.example/s/asha/goa",
    );
    expect(screen.getByText(/It stops when you delete the link/)).toBeVisible();
});

test("saves both formats with a name that says which link it is", async () => {
    await openQrCode();

    const png = screen.getByRole("link", { name: "Save as PNG" });
    expect(png).toHaveAttribute("href", "/api/v1/links/1/qr-code?format=PNG");
    expect(png).toHaveAttribute("download", "veryplace-goa.png");

    const svg = screen.getByRole("link", { name: "Save as SVG" });
    expect(svg).toHaveAttribute("href", "/api/v1/links/1/qr-code?format=SVG");
    expect(svg).toHaveAttribute("download", "veryplace-goa.svg");
});

test("can try again when the picture does not load", async () => {
    const user = await openQrCode();

    fireEvent.error(picture());
    expect(screen.getByText("We could not load the QR code")).toBeVisible();

    await user.click(screen.getByRole("button", { name: "Try again" }));
    expect(picture()).toBeInTheDocument();
});
