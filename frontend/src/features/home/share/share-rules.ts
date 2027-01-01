/** What the owner decides about a shared link. */
export type ShareRules = {
    isOn: boolean;
    needsPassword: boolean;
    opensOnce: boolean;
    closesSoon: boolean;
};

export const firstRules: ShareRules = {
    isOn: true,
    needsPassword: false,
    opensOnce: true,
    closesSoon: false,
};

export const ruleTexts: {
    rule: keyof ShareRules;
    title: string;
    detail: string;
}[] = [
    {
        rule: "isOn",
        title: "Link is on",
        detail: "Turn it off at any time",
    },
    {
        rule: "needsPassword",
        title: "Ask for a password",
        detail: "Only people who know it get in",
    },
    {
        rule: "opensOnce",
        title: "Open only once",
        detail: "After that, nobody gets in",
    },
    {
        rule: "closesSoon",
        title: "Stop after 7 days",
        detail: "The link closes by itself",
    },
];

/** Only a secret opens one time. A text stays, so the page has another name for it. */
export function nameOfKind({ opensOnce }: ShareRules) {
    return opensOnce ? "secret" : "text";
}

/** Changes a name into one that can be a part of a link, such as "studio-wifi". */
export function toLinkName(text: string) {
    return text.toLowerCase().replace(/[^a-z0-9-]/g, "-");
}
