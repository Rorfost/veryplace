import { useState } from "react";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test, vi } from "vitest";
import {
    Menu,
    MenuContent,
    MenuItem,
    MenuSwitchItem,
    MenuTrigger,
} from "./menu";

function NoteMenu({ onDelete }: { onDelete: () => void }) {
    const [isPinned, setIsPinned] = useState(false);

    return (
        <Menu>
            <MenuTrigger>Note</MenuTrigger>
            <MenuContent>
                <MenuSwitchItem
                    checked={isPinned}
                    onCheckedChange={setIsPinned}
                >
                    Pin
                </MenuSwitchItem>
                <MenuItem onClick={onDelete}>Delete</MenuItem>
            </MenuContent>
        </Menu>
    );
}

test("works with the keyboard only, and gives the focus back", async () => {
    const user = userEvent.setup();
    const handleDelete = vi.fn();
    render(<NoteMenu onDelete={handleDelete} />);

    await user.tab();
    await user.keyboard("{Enter}");
    await screen.findByRole("menu");
    await user.keyboard("{End}{Enter}");

    expect(handleDelete).toHaveBeenCalledOnce();
    await waitFor(() =>
        expect(screen.queryByRole("menu")).not.toBeInTheDocument(),
    );
    expect(screen.getByRole("button", { name: "Note" })).toHaveFocus();
});

test("a switch says if it is on, and the menu stays open", async () => {
    const user = userEvent.setup();
    render(<NoteMenu onDelete={vi.fn()} />);
    await user.click(screen.getByRole("button", { name: "Note" }));

    const pin = await screen.findByRole("menuitemcheckbox", { name: "Pin" });
    expect(pin).not.toBeChecked();

    await user.click(pin);

    expect(pin).toBeChecked();
    expect(screen.getByRole("menu")).toBeInTheDocument();
});
