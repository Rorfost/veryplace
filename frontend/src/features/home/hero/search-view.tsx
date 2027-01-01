import { useState } from "react";
import { Input } from "@/components/ui/input";
import { itemNames } from "../item-names";
import { findItems } from "../sample-data";
import { ItemRow, View, ViewTitle } from "./view-parts";

export function SearchView() {
    const [text, setText] = useState("photo");
    const found = findItems(text);

    return (
        <View>
            <ViewTitle>Search</ViewTitle>

            <Input
                aria-label="Search in the example data"
                placeholder="Type a word, such as rent"
                autoComplete="off"
                spellCheck={false}
                maxLength={24}
                value={text}
                onChange={(event) => setText(event.target.value)}
                className="mb-6"
            />

            <ul>
                {found.map((item) => (
                    <ItemRow
                        key={item.title}
                        item={{ ...item, detail: itemNames[item.kind] }}
                        search={text}
                    />
                ))}
            </ul>

            {found.length === 0 && (
                <p className="text-muted-foreground">
                    {text.trim() === ""
                        ? "Notes, tasks, bookmarks, files and links, all together."
                        : "Nothing found. Try a shorter word."}
                </p>
            )}
        </View>
    );
}
