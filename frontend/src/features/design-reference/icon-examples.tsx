"use client";

import { useState } from "react";
import {
    ActivityIcon,
    ArchiveIcon,
    BellIcon,
    BookmarkIcon,
    CalendarIcon,
    CheckIcon,
    CopyIcon,
    DownloadIcon,
    EyeIcon,
    FileTextIcon,
    FolderIcon,
    GlobeIcon,
    HeartIcon,
    HouseIcon,
    ImageIcon,
    LayersIcon,
    LinkIcon,
    LockIcon,
    MailIcon,
    MenuIcon,
    MoonIcon,
    PencilIcon,
    PinIcon,
    PlusIcon,
    PrinterIcon,
    QrCodeIcon,
    SearchIcon,
    SendIcon,
    SettingsIcon,
    Share2Icon,
    StarIcon,
    SunIcon,
    TagIcon,
    Trash2Icon,
    UploadIcon,
    UserIcon,
    UsersRoundIcon,
    XIcon,
} from "lucide-react";
import { SearchInput } from "@/components/ui/search-input";
import { CopyTile } from "./copy-tile";

const icons = {
    ActivityIcon,
    ArchiveIcon,
    BellIcon,
    BookmarkIcon,
    CalendarIcon,
    CheckIcon,
    CopyIcon,
    DownloadIcon,
    EyeIcon,
    FileTextIcon,
    FolderIcon,
    GlobeIcon,
    HeartIcon,
    HouseIcon,
    ImageIcon,
    LayersIcon,
    LinkIcon,
    LockIcon,
    MailIcon,
    MenuIcon,
    MoonIcon,
    PencilIcon,
    PinIcon,
    PlusIcon,
    PrinterIcon,
    QrCodeIcon,
    SearchIcon,
    SendIcon,
    SettingsIcon,
    Share2Icon,
    StarIcon,
    SunIcon,
    TagIcon,
    Trash2Icon,
    UploadIcon,
    UserIcon,
    UsersRoundIcon,
    XIcon,
};

/** The icons that we use most. A click copies the line for React. */
export function IconExamples() {
    const [search, setSearch] = useState("");
    const found = Object.entries(icons).filter(([name]) =>
        name.toLowerCase().includes(search.trim().toLowerCase()),
    );

    return (
        <>
            <div className="max-w-sm">
                <SearchInput
                    label="Search the icons"
                    placeholder="Search the icons"
                    value={search}
                    onChange={({ target }) => setSearch(target.value)}
                />
            </div>
            <ul className="mt-4 grid grid-cols-[repeat(auto-fill,minmax(6.5rem,1fr))] gap-1">
                {found.map(([name, Icon]) => (
                    <li key={name}>
                        <CopyTile
                            text={`<${name} aria-hidden="true" />`}
                            title={`Copy ${name}`}
                            className="flex w-full flex-col items-center gap-2 px-1 py-3"
                        >
                            <Icon aria-hidden="true" className="size-5" />
                            <span className="max-w-full truncate text-xs text-muted-foreground">
                                {name.replace(/Icon$/, "")}
                            </span>
                        </CopyTile>
                    </li>
                ))}
            </ul>
            {found.length === 0 && (
                <p role="status" className="text-muted-foreground">
                    We do not use such an icon here. All of them are at
                    lucide.dev.
                </p>
            )}
        </>
    );
}
