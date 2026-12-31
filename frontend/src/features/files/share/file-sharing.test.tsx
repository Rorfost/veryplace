import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { asha } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { fillIn } from "@/test/fill-in";
import { someFile, someShare } from "@/test/some-file";
import { FileScreen } from "../file-screen";
import type { FileShare } from "../queries";

vi.mock("next/navigation", async () => ({
    ...(await import("@/test/next-address")),
    useRouter: () => ({}),
}));

const file = (share: Partial<FileShare> | null) => ({
    status: 200,
    body: { ...someFile, share: share && { ...someShare, ...share } },
});

const space = {
    status: 200,
    body: { enabled: true, usedBytes: 5, trashBytes: 0, maxBytes: null },
};

/** The answer after a change of the link is only the link, and not the whole file. */
const link = (changes: Partial<FileShare> = {}, status = 200) => ({
    status,
    body: { ...someShare, ...changes },
});

async function openFile() {
    render(
        <LoginWatcher account={asha}>
            <FileScreen fileId={someFile.id} />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );
    await screen.findByRole("heading", { level: 1 });

    return userEvent.setup();
}

const press = (name: string) => screen.getByRole("button", { name });
const heading = (name: string) => screen.queryByRole("heading", { name });

test("shares a private file, and then shows its link", async () => {
    const requests = fakeBackend(file(null), space, link({}, 201));
    const user = await openFile();

    expect(screen.getByText("Only you")).toBeVisible();
    expect(screen.getByText(/^Everyone who has the link can/)).toBeVisible();

    await user.click(press("Create link"));

    expect(
        await screen.findByText("veryplace.example/s/f1l3abcd"),
    ).toBeVisible();
    expect(press("Copy link")).toHaveFocus();
    expect(press("QR code")).toBeVisible();
    expect(screen.getByText(/^Nobody downloaded this file yet/)).toBeVisible();
    expect(screen.getByText("Anyone with the link")).toBeVisible();
    expect(requests[2]).toEqual({
        path: `/files/${someFile.id}/share`,
        body: {},
    });
});

test("shares a file with all options", async () => {
    const requests = fakeBackend(
        file(null),
        space,
        link({ name: "goa", hasPassword: true, maxOpens: 5 }, 201),
    );
    const user = await openFile();

    await user.click(press("Options"));
    await fillIn(user, "Name", "goa");
    await user.click(screen.getByRole("radio", { name: "7 days" }));
    await fillIn(user, "Password", "beach-2027");
    await fillIn(user, "Download limit", "5");
    await user.click(press("Create link"));

    expect(
        await screen.findByText("Anyone with the link and the password"),
    ).toBeVisible();
    expect(requests[2].body).toEqual({
        name: "goa",
        expiresAt: expect.any(String),
        password: "beach-2027",
        maxOpens: 5,
    });
});

test("says why a program cannot be shared", async () => {
    fakeBackend(file(null), space, {
        status: 400,
        body: {
            code: "PROGRAM_NOT_SHAREABLE",
            detail: "You cannot share a program.",
        },
    });
    const user = await openFile();

    await user.click(press("Create link"));

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "You cannot share a program.",
    );
    expect(press("Create link")).toBeEnabled();
});

test("shows a name that is taken at its field", async () => {
    fakeBackend(file(null), space, {
        status: 409,
        body: {
            code: "SHARE_NAME_TAKEN",
            detail: "You already use this name.",
        },
    });
    const user = await openFile();

    await user.click(press("Options"));
    await fillIn(user, "Name", "goa");
    await user.click(press("Create link"));

    expect(await screen.findByText("You already use this name.")).toBeVisible();
    expect(screen.getByLabelText("Name")).toBeInvalid();
});

test("shows the link that the user made in another tab", async () => {
    fakeBackend(
        file(null),
        space,
        {
            status: 409,
            body: {
                code: "FILE_ALREADY_SHARED",
                detail: "This file already has a link.",
            },
        },
        file({}),
    );
    const user = await openFile();

    await user.click(press("Create link"));

    expect(
        await screen.findByText("veryplace.example/s/f1l3abcd"),
    ).toBeVisible();
    expect(press("Copy link")).toHaveFocus();
});

test("changes only one option", async () => {
    const saved = { name: "goa", maxOpens: 5, openCount: 2 };
    const requests = fakeBackend(
        file(saved),
        {
            status: 200,
            body: {
                opens: 2,
                days: [{ date: "2027-01-03", opens: 2 }],
                websites: [],
                devices: [],
            },
        },
        space,
        link({ ...saved, maxOpens: 10 }),
    );
    const user = await openFile();
    expect(await screen.findByText("2 of 5 downloads are used")).toBeVisible();

    await user.clear(screen.getByLabelText("Download limit"));
    await fillIn(user, "Download limit", "10");
    await user.click(press("Save options"));

    expect(await screen.findByText("2 of 10 downloads are used")).toBeVisible();
    expect(requests[3]).toEqual({
        path: `/files/${someFile.id}/share`,
        body: { maxOpens: 10 },
    });
    // The name of the file is still there, because the answer has only the link.
    expect(heading("Trip to Goa.pdf")).toBeVisible();
});

test("turns the link off, and the owner still gets the file", async () => {
    const requests = fakeBackend(
        file({}),
        space,
        link({ status: "TURNED_OFF" }),
    );
    const user = await openFile();

    await user.click(press("Only me"));

    expect(await screen.findByText("Only you")).toBeVisible();
    expect(press("Share again")).toBeVisible();
    expect(screen.getByRole("link", { name: "Download" })).toBeVisible();
    expect(requests[2].body).toEqual({ turnedOff: true });
});

test("deletes the link, and keeps the file", async () => {
    const requests = fakeBackend(file({}), space, { status: 204 });
    const user = await openFile();

    await user.click(press("Delete link"));
    const dialog = await screen.findByRole("alertdialog");
    expect(dialog).toHaveTextContent("Your file stays.");
    await user.click(
        within(dialog).getByRole("button", { name: "Delete link" }),
    );

    await waitFor(() => expect(press("Create link")).toHaveFocus());
    expect(heading("Trip to Goa.pdf")).toBeVisible();
    expect(screen.getByText("Only you")).toBeVisible();
    expect(requests[2]).toEqual({
        path: `/files/${someFile.id}/share`,
        body: null,
    });
});

test("says when all downloads are used up", async () => {
    fakeBackend(file({ status: "USED_UP", maxOpens: 1 }), space);
    await openFile();

    expect(screen.getByText("This link is used up")).toBeVisible();
    expect(
        screen.getByText(
            "People downloaded it as often as you allowed. Raise the download limit below, and they can download it again.",
        ),
    ).toBeVisible();
});

test("nobody can change a blocked link, but the file stays", async () => {
    fakeBackend(file({ status: "BLOCKED", blockReason: "HARMFUL" }), space);
    await openFile();

    expect(screen.getByText("VeryPlace blocked this link")).toBeVisible();
    for (const name of ["Copy link", "QR code", "Save options", "Only me"]) {
        expect(screen.queryByRole("button", { name })).not.toBeInTheDocument();
    }
    expect(screen.getByRole("link", { name: "Download" })).toBeVisible();
    expect(press("Delete file")).toBeVisible();
});
