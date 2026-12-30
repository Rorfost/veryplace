import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { startDownload } from "@/lib/start-download";
import { fakeBackend } from "@/test/fake-backend";
import type { FoundItem } from "./find-shared-item";
import { SharedItemScreen } from "./shared-item-screen";

vi.mock("@/lib/start-download");

beforeEach(() => void vi.mocked(startDownload).mockReset());

const DOWNLOAD = "/api/v1/shared-files/3q2-7w";
const photo = { name: "goa.jpg", contentType: "image/jpeg", sizeBytes: 5000 };
const file = {
    kind: "FILE",
    needsPassword: false,
    hasOpenLimit: false,
    collects: false,
    website: null,
    targetUrl: null,
    opensAt: null,
    preview: null,
    file: photo,
} as const;

const openedFile = {
    targetUrl: null,
    text: null,
    encryptedText: null,
    file: { ...photo, downloadUrl: DOWNLOAD },
};

function openPage(item: FoundItem) {
    render(<SharedItemScreen link={{ code: "k7m2xq9r" }} item={item} />, {
        wrapper: QueryProvider,
    });

    return userEvent.setup();
}

const heading = (name: string) => screen.findByRole("heading", { name });
const downloadButton = () =>
    screen.getByRole("button", { name: "Download file" });

test("shows the file and downloads it only after a click", async () => {
    const requests = fakeBackend({ status: 200, body: openedFile });
    const user = openPage(file);

    expect(await heading("This file is ready to download")).toBeVisible();
    expect(screen.getByText("goa.jpg")).toBeVisible();
    expect(screen.getByText("5 KB")).toBeVisible();
    expect(screen.getByText(/only if you trust/)).toBeVisible();
    expect(requests).toEqual([]);

    await user.click(downloadButton());

    expect(await heading("Your download starts now")).toHaveFocus();
    expect(startDownload).toHaveBeenCalledExactlyOnceWith(DOWNLOAD);
    expect(requests).toEqual([
        { path: "/shared-items/k7m2xq9r/opens", body: {} },
    ]);
});

test("a broken download can start again without another open", async () => {
    const requests = fakeBackend({ status: 200, body: openedFile });
    const user = openPage({ ...file, hasOpenLimit: true });

    expect(screen.getByText(/limited number of times/)).toBeVisible();
    await user.click(downloadButton());

    const again = await screen.findByRole("link", { name: "Download again" });
    expect(again).toHaveAttribute("href", DOWNLOAD);
    // Without it, an error of the server would replace this page.
    expect(again).toHaveAttribute("download");
    expect(requests).toHaveLength(1);
});

test("a password comes before the name of the file", async () => {
    fakeBackend({ status: 200, body: openedFile });
    const user = openPage({ ...file, needsPassword: true, file: null });

    expect(await heading("This file needs a password")).toBeVisible();
    expect(screen.queryByText("goa.jpg")).toBeNull();

    await user.type(screen.getByLabelText("Password"), "goa2026");
    await user.click(downloadButton());

    expect(await screen.findByText("goa.jpg")).toBeVisible();
    expect(startDownload).toHaveBeenCalledExactlyOnceWith(DOWNLOAD);
});

test("when files do not work, the visitor stays here and can try again", async () => {
    fakeBackend({
        status: 403,
        body: { code: "FILES_OFF", detail: "Files are off right now." },
    });
    const user = openPage(file);

    await user.click(downloadButton());

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "Files are off right now.",
    );
    expect(downloadButton()).toBeEnabled();
    expect(startDownload).not.toHaveBeenCalled();
});
