import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { fromMia } from "@/test/access-app";
import { asha } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { fillIn } from "@/test/fill-in";
import { someFile, someShare } from "@/test/some-file";
import { FileScreen } from "./file-screen";
import type { SavedFile } from "./queries";

const replace = vi.fn();
vi.mock("next/navigation", async () => ({
    ...(await import("@/test/next-address")),
    useRouter: () => ({ replace }),
}));

beforeEach(() => void replace.mockReset());

const answer = (changes: Partial<SavedFile> = {}) => ({
    status: 200,
    body: { ...someFile, ...changes },
});

const space = (enabled = true) => ({
    status: 200,
    body: { enabled, usedBytes: 5, trashBytes: 0, maxBytes: null },
});

async function openFile() {
    render(
        <LoginWatcher account={asha}>
            <FileScreen fileId={someFile.id} />
            <Toaster />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );
    await screen.findByRole("heading", { level: 1 });

    return userEvent.setup();
}

const press = (name: string) => screen.getByRole("button", { name });

test("shows the file and gives it back", async () => {
    fakeBackend(answer(), space());
    await openFile();

    expect(
        screen.getByRole("heading", { name: "Trip to Goa.pdf" }),
    ).toBeVisible();
    expect(screen.getByText("2.4 MB, added 3 January 2027")).toBeVisible();
    expect(screen.getByRole("link", { name: "Download" })).toHaveAttribute(
        "href",
        `/api/v1/files/${someFile.id}/content`,
    );
});

test("changes the name, and warns when the ending is gone", async () => {
    const requests = fakeBackend(answer(), space(), answer({ name: "Beach" }));
    const user = await openFile();
    const warning = () => screen.queryByText(/your device may not know/);

    await user.clear(screen.getByLabelText("File name"));
    await fillIn(user, "File name", "Beach.PDF");
    expect(warning()).not.toBeInTheDocument();

    await user.clear(screen.getByLabelText("File name"));
    await fillIn(user, "File name", " Beach ");
    expect(warning()).toHaveTextContent("Without .pdf at the end");

    await user.click(press("Save name"));

    expect(await screen.findByRole("heading", { name: "Beach" })).toBeVisible();
    expect(requests[2]).toEqual({
        path: `/files/${someFile.id}`,
        body: { name: "Beach" },
    });
    expect(warning()).not.toBeInTheDocument();
});

test.each([
    ["", "Enter a name."],
    ["a/b.pdf", "A name cannot have / or \\."],
    ["a".repeat(256), "Use at most 255 characters."],
])("does not send the name '%s'", async (name, message) => {
    const requests = fakeBackend(answer(), space());
    const user = await openFile();

    await user.clear(screen.getByLabelText("File name"));
    if (name) {
        await fillIn(user, "File name", name);
    }
    await user.click(press("Save name"));

    expect(await screen.findByText(message)).toBeVisible();
    expect(requests).toHaveLength(2);
});

test("deletes the file, and brings it back", async () => {
    const requests = fakeBackend(
        answer(),
        space(),
        { status: 204 },
        space(),
        answer(),
        answer(),
        space(),
    );
    const user = await openFile();

    await user.click(press("Delete file"));

    await waitFor(() => expect(replace).toHaveBeenCalledWith("/files"));
    expect(requests[2]).toEqual({ path: `/files/${someFile.id}`, body: null });

    await user.click(await screen.findByRole("button", { name: "Undo" }));

    await waitFor(() =>
        expect(requests[4]?.path).toBe(`/files/${someFile.id}/restore`),
    );
});

test("stays on the page when the file cannot be deleted", async () => {
    fakeBackend(answer(), space(), { status: 500 });
    const user = await openFile();

    await user.click(press("Delete file"));

    expect(await screen.findByText("That did not work")).toBeVisible();
    expect(replace).not.toHaveBeenCalled();
});

test("says what happens to the link of a deleted file", async () => {
    fakeBackend(answer({ share: someShare }), space());
    await openFile();

    expect(
        screen.getByText(/30 days.*Until then, its link does not work/),
    ).toBeVisible();
});

test("without a storage, nobody can download", async () => {
    fakeBackend(answer(), space(false));
    await openFile();

    expect(
        await screen.findByText("Files are turned off at the moment"),
    ).toBeVisible();
    expect(
        screen.queryByRole("link", { name: "Download" }),
    ).not.toBeInTheDocument();
});

test("a file that does not exist says so", async () => {
    fakeBackend({
        status: 404,
        body: { code: "FILE_NOT_FOUND", detail: "This file does not exist." },
    });
    await openFile();

    expect(
        screen.getByRole("heading", { name: "This file does not exist" }),
    ).toBeVisible();
    expect(screen.getByRole("link", { name: "Show my files" })).toHaveAttribute(
        "href",
        "/files",
    );
});

test("a file of somebody else has only a download", async () => {
    fakeBackend(answer({ access: fromMia("VIEW") }), space());
    await openFile();

    expect(screen.getByText(/^Shared by Mia/)).toBeVisible();
    expect(screen.getByRole("link", { name: "Download" })).toBeVisible();
    expect(screen.queryByLabelText("File name")).toBeNull();
    // Nothing else to do here than to report it, or to keep a copy.
    expect(screen.getAllByRole("button")).toEqual([
        screen.getByRole("button", { name: "Report this file" }),
        screen.getByRole("button", { name: "Save a copy" }),
    ]);
});
