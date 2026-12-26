import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { asha } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { fillIn } from "@/test/fill-in";
import { someFile } from "@/test/some-file";
import { FileScreen } from "./file-screen";
import type { SavedFile } from "./queries";

const replace = vi.fn();
vi.mock("next/navigation", () => ({ useRouter: () => ({ replace }) }));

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

test("deletes the file after a question", async () => {
    const requests = fakeBackend(answer(), space(), { status: 204 }, space());
    const user = await openFile();

    await user.click(press("Delete file"));
    const dialog = await screen.findByRole("alertdialog");
    await user.click(
        within(dialog).getByRole("button", { name: "Delete file" }),
    );

    await waitFor(() => expect(replace).toHaveBeenCalledWith("/files"));
    expect(requests[2]).toEqual({ path: `/files/${someFile.id}`, body: null });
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
