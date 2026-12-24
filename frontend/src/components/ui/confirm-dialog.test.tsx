import { act, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test, vi } from "vitest";
import { Button } from "./button";
import { ConfirmDialog } from "./confirm-dialog";

async function openDialog(onConfirm: () => void | Promise<void>) {
    const user = userEvent.setup();
    render(
        <ConfirmDialog
            trigger={<Button>Delete</Button>}
            title="Delete this note?"
            description="You cannot undo this."
            confirmLabel="Delete note"
            destructive
            errorMessage="The note was not deleted."
            onConfirm={onConfirm}
        />,
    );

    await user.click(screen.getByRole("button", { name: "Delete" }));
    await screen.findByRole("alertdialog");

    return user;
}

async function expectClosed() {
    await waitFor(() =>
        expect(screen.queryByRole("alertdialog")).not.toBeInTheDocument(),
    );
}

test("it asks first, and the focus starts on the safe button", async () => {
    const onConfirm = vi.fn();
    await openDialog(onConfirm);

    const dialog = screen.getByRole("alertdialog");

    expect(dialog).toHaveAccessibleName("Delete this note?");
    expect(dialog).toHaveAccessibleDescription("You cannot undo this.");
    expect(screen.getByRole("button", { name: "Delete note" })).toHaveClass(
        "bg-destructive",
    );
    await waitFor(() =>
        expect(screen.getByRole("button", { name: "Cancel" })).toHaveFocus(),
    );
    expect(onConfirm).not.toHaveBeenCalled();
});

test("Cancel, the cross and Escape close it and do nothing", async () => {
    const onConfirm = vi.fn();
    const user = await openDialog(onConfirm);

    await user.click(screen.getByRole("button", { name: "Cancel" }));
    await expectClosed();

    await user.click(screen.getByRole("button", { name: "Delete" }));
    await screen.findByRole("alertdialog");
    await user.click(screen.getByRole("button", { name: "Close" }));
    await expectClosed();

    await user.click(screen.getByRole("button", { name: "Delete" }));
    await screen.findByRole("alertdialog");
    await user.keyboard("{Escape}");
    await expectClosed();

    expect(onConfirm).not.toHaveBeenCalled();
});

test("it waits for the action, and cannot be closed or sent twice meanwhile", async () => {
    let finish = () => {};
    const onConfirm = vi.fn(
        () => new Promise<void>((resolve) => (finish = resolve)),
    );
    const user = await openDialog(onConfirm);
    const confirm = screen.getByRole("button", { name: "Delete note" });

    await user.click(confirm);
    await user.click(confirm);
    await user.keyboard("{Escape}");

    expect(onConfirm).toHaveBeenCalledTimes(1);
    expect(confirm).toHaveAttribute("aria-busy", "true");
    expect(screen.getByRole("button", { name: "Cancel" })).toBeDisabled();
    expect(
        screen.queryByRole("button", { name: "Close" }),
    ).not.toBeInTheDocument();
    expect(screen.getByRole("alertdialog")).toBeInTheDocument();

    await act(async () => finish());

    await expectClosed();
});

test("when the action fails, it stays open, says so and lets the user try again", async () => {
    const onConfirm = vi
        .fn<() => Promise<void>>()
        .mockRejectedValueOnce(new Error("No connection"))
        .mockResolvedValueOnce();
    const user = await openDialog(onConfirm);

    await user.click(screen.getByRole("button", { name: "Delete note" }));

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "The note was not deleted.",
    );

    await user.click(screen.getByRole("button", { name: "Delete note" }));

    await expectClosed();
    expect(onConfirm).toHaveBeenCalledTimes(2);
});
