/** Why somebody reports a shared item. */
export const reportReasons = [
    {
        value: "SPAM",
        label: "Spam",
        description: "Advertising that nobody asked for.",
    },
    {
        value: "PHISHING",
        label: "Phishing",
        description: "It tries to steal passwords, money or data.",
    },
    {
        value: "HARMFUL",
        label: "Harmful",
        description: "A virus, violence, hate or something illegal.",
    },
    {
        value: "OTHER",
        label: "Something else",
        description: "Such as a private photo or a copy of your work.",
    },
] as const;
