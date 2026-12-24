import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { Button } from "./button";
import {
    Dialog,
    DialogContent,
    DialogDescription,
    DialogHeader,
    DialogTitle,
    DialogTrigger,
} from "./dialog";

function RenameDialog() {
    return (
        <Dialog>
            <DialogTrigger render={<Button />}>Rename</DialogTrigger>
            <DialogContent>
                <DialogHeader>
                    <DialogTitle>Rename note</DialogTitle>
                    <DialogDescription>Choose a new name.</DialogDescription>
                </DialogHeader>
            </DialogContent>
        </Dialog>
    );
}

async function openDialog() {
    const user = userEvent.setup();
    render(<RenameDialog />);

    await user.click(screen.getByRole("button", { name: "Rename" }));

    return { user, dialog: await screen.findByRole("dialog") };
}

test("it has a name and a description, and takes the focus", async () => {
    const { dialog } = await openDialog();

    expect(dialog).toHaveAccessibleName("Rename note");
    expect(dialog).toHaveAccessibleDescription("Choose a new name.");
    await waitFor(() =>
        expect(dialog).toContainElement(document.activeElement as HTMLElement),
    );
});

test("Escape closes it and the focus goes back to the button", async () => {
    const { user } = await openDialog();

    await user.keyboard("{Escape}");

    await waitFor(() =>
        expect(screen.queryByRole("dialog")).not.toBeInTheDocument(),
    );
    await waitFor(() =>
        expect(screen.getByRole("button", { name: "Rename" })).toHaveFocus(),
    );
});

test("the close button closes it", async () => {
    const { user } = await openDialog();

    await user.click(screen.getByRole("button", { name: "Close" }));

    await waitFor(() =>
        expect(screen.queryByRole("dialog")).not.toBeInTheDocument(),
    );
});
