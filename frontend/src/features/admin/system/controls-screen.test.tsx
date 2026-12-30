import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import { fakeBackend } from "@/test/fake-backend";
import { ControlsScreen } from "./controls-screen";

vi.mock("next/navigation", () => ({
    usePathname: () => "/admin/system/controls",
}));

type Changes = { uploads?: boolean; announcement?: object | null };

const controls = ({ uploads = true, announcement = null }: Changes = {}) => ({
    status: 200,
    body: {
        switches: [
            { part: "SIGN_UP", isOn: true },
            { part: "GUEST_SHARING", isOn: true },
            { part: "UPLOADS", isOn: uploads },
        ],
        announcement,
    },
});

function openControls() {
    render(
        <>
            <ControlsScreen />
            <Toaster />
        </>,
        { wrapper: QueryProvider },
    );

    return userEvent.setup();
}

test("turns a part of the app off", async () => {
    const requests = fakeBackend(controls(), controls({ uploads: false }));
    const user = openControls();

    const uploads = await screen.findByRole("switch", { name: "New files" });
    expect(uploads).toBeChecked();

    await user.click(uploads);

    await vi.waitFor(() => expect(uploads).not.toBeChecked());
    expect(screen.getByRole("switch", { name: "New accounts" })).toBeChecked();
    expect(requests[1]).toEqual({
        path: "/admin/controls/switches/UPLOADS",
        body: { isOn: false },
    });
});

test("shows a message to everybody, and removes it", async () => {
    const announcement = {
        kind: "WARNING",
        text: "Tonight we move the server.",
        shownUntil: null,
        createdAt: new Date().toISOString(),
    };
    const requests = fakeBackend(
        controls(),
        controls({ announcement }),
        controls(),
    );
    const user = openControls();
    const show = await screen.findByRole("button", {
        name: "Show the message",
    });

    await user.click(show);
    expect(screen.getByText("Write the message first.")).toBeVisible();

    await user.type(screen.getByLabelText("Message"), announcement.text);
    await user.click(screen.getByRole("radio", { name: "Warning" }));
    await user.click(screen.getByRole("radio", { name: "Until I remove it" }));
    await user.click(show);

    await user.click(
        await screen.findByRole("button", { name: "Remove the message" }),
    );
    await user.click(
        within(screen.getByRole("alertdialog")).getByRole("button", {
            name: "Remove the message",
        }),
    );

    expect(await screen.findByLabelText("Message")).toBeVisible();
    expect(requests[1]).toEqual({
        path: "/admin/controls/announcement",
        body: { kind: "WARNING", text: announcement.text },
    });
    expect(requests).toHaveLength(3);
});
