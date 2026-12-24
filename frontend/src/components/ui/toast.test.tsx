import { act, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test, vi } from "vitest";
import { Toaster, toast } from "./toast";

test("a message appears and the user can close it", async () => {
    const user = userEvent.setup();
    render(<Toaster />);

    act(() => {
        toast.add({
            type: "success",
            title: "Note saved",
            description: "In Travel",
        });
    });

    const message = await screen.findByRole("dialog", { name: "Note saved" });
    expect(message).toHaveTextContent("In Travel");
    expect(message.querySelector("svg")).toHaveClass("text-success");

    await user.click(screen.getByLabelText("Close message"));

    await waitFor(() =>
        expect(screen.queryByText("Note saved")).not.toBeInTheDocument(),
    );
});

test("a message can have one action", async () => {
    const user = userEvent.setup();
    const undo = vi.fn();
    render(<Toaster />);

    act(() => {
        toast.add({
            title: "Note moved",
            actionProps: { children: "Undo", onClick: undo },
        });
    });
    await user.click(await screen.findByText("Undo"));

    expect(undo).toHaveBeenCalledTimes(1);
});
