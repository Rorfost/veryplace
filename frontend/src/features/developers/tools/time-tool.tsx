"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { CopyTile } from "@/features/design-reference/copy-tile";
import { readTime } from "./text-tools";

export function TimeTool() {
    const [text, setText] = useState("");
    const time = readTime(text);

    return (
        <div className="max-w-xl">
            <div className="flex gap-2">
                <Input
                    aria-label="A time or an ID"
                    placeholder="1798711200, 2026-12-31 or an ID"
                    value={text}
                    spellCheck={false}
                    autoComplete="off"
                    onChange={({ target }) => setText(target.value)}
                />
                <Button
                    variant="outline"
                    onClick={() => setText(String(Date.now()))}
                >
                    Now
                </Button>
            </div>

            {time ? (
                <ul className="-mx-2 mt-2" aria-live="polite">
                    <Row name="Here" value={time.toLocaleString("en-GB")} />
                    <Row name="UTC" value={time.toISOString()} />
                    <Row
                        name="Seconds"
                        value={String(Math.floor(time.getTime() / 1000))}
                    />
                    <Row name="Milliseconds" value={String(time.getTime())} />
                </ul>
            ) : (
                text !== "" && (
                    <p role="status" className="mt-2 text-muted-foreground">
                        We found no time in it.
                    </p>
                )
            )}
        </div>
    );
}

function Row({ name, value }: { name: string; value: string }) {
    return (
        <li>
            <CopyTile
                text={value}
                className="flex w-full justify-between gap-4 px-2 py-1.5"
            >
                <span className="text-muted-foreground">{name}</span>
                <span translate="no" className="font-mono text-sm">
                    {value}
                </span>
            </CopyTile>
        </li>
    );
}
