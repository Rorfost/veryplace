"use client";

import { useState } from "react";
import { Fan } from "@/components/fan";
import { Logo } from "@/components/logo";
import { Button } from "@/components/ui/button";

const pages = ["Notes", "Tasks", "Bookmarks"];

export function FieldAreaExamples() {
    const [page, setPage] = useState(pages[0]);

    return (
        <div
            data-field="brand"
            className="overflow-hidden rounded-xl px-5 pt-5"
        >
            <Logo className="h-7 w-auto" />

            <div className="mt-5 flex flex-col items-start gap-1">
                {pages.map((name) => (
                    <Button
                        key={name}
                        variant="ghost"
                        aria-pressed={name === page}
                        className="aria-pressed:bg-leaf-4 aria-pressed:text-leaf-4-foreground"
                        onClick={() => setPage(name)}
                    >
                        {name}
                    </Button>
                ))}
            </div>

            <div className="mt-5 flex flex-wrap gap-3">
                <Button>Main button</Button>
                <Button variant="outline">Second button</Button>
            </div>

            <Fan className="mx-auto mt-6 -mb-6 [--leaf:4rem]" />
        </div>
    );
}
