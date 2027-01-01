"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { CodeBox } from "../api/code-box";
import { newId } from "./text-tools";

const HOW_MANY = 5;

export function IdTool() {
    const [ids, setIds] = useState("");

    return (
        <div className="flex max-w-xl flex-col items-start gap-3">
            <Button
                variant="outline"
                onClick={() =>
                    setIds(
                        Array.from({ length: HOW_MANY }, () => newId()).join(
                            "\n",
                        ),
                    )
                }
            >
                Make {HOW_MANY} new IDs
            </Button>
            {ids && (
                <CodeBox code={ids} label="Copy the IDs" className="w-full" />
            )}
        </div>
    );
}
