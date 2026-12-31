import {
    AtSignIcon,
    BriefcaseIcon,
    CodeXmlIcon,
    GlobeIcon,
    type LucideIcon,
    MailIcon,
    PlayIcon,
    TrophyIcon,
} from "lucide-react";
import { withoutScheme } from "@/lib/short-address";
import type { ProfileLink } from "./queries";

const MAIL = "mailto:";

type Look = { name: string; icon: LucideIcon };

/** Websites that many people link to. Every other one gets the name of its domain. */
const websites: Record<string, Look> = {
    "github.com": { name: "GitHub", icon: CodeXmlIcon },
    "gitlab.com": { name: "GitLab", icon: CodeXmlIcon },
    "stackoverflow.com": { name: "Stack Overflow", icon: CodeXmlIcon },
    "leetcode.com": { name: "LeetCode", icon: TrophyIcon },
    "codeforces.com": { name: "Codeforces", icon: TrophyIcon },
    "codechef.com": { name: "CodeChef", icon: TrophyIcon },
    "hackerrank.com": { name: "HackerRank", icon: TrophyIcon },
    "kaggle.com": { name: "Kaggle", icon: TrophyIcon },
    "linkedin.com": { name: "LinkedIn", icon: BriefcaseIcon },
    "behance.net": { name: "Behance", icon: BriefcaseIcon },
    "dribbble.com": { name: "Dribbble", icon: BriefcaseIcon },
    "youtube.com": { name: "YouTube", icon: PlayIcon },
    "instagram.com": { name: "Instagram", icon: AtSignIcon },
    "x.com": { name: "X", icon: AtSignIcon },
    "threads.net": { name: "Threads", icon: AtSignIcon },
    "facebook.com": { name: "Facebook", icon: AtSignIcon },
    "reddit.com": { name: "Reddit", icon: AtSignIcon },
    "medium.com": { name: "Medium", icon: GlobeIcon },
};

/** "in.linkedin.com" and "www.linkedin.com" are LinkedIn, but "linkedin.com.example" is not. */
function findWebsite(host: string) {
    const domain = Object.keys(websites).find(
        (known) => host === known || host.endsWith(`.${known}`),
    );

    return domain ? websites[domain] : undefined;
}

/** The name, the icon and the address below the name. The user can choose another name. */
export function describeLink({ url, label }: ProfileLink) {
    if (url.startsWith(MAIL)) {
        const email = url.slice(MAIL.length);

        return { name: label ?? "Email", address: email, icon: MailIcon };
    }

    const host = (URL.parse(url)?.hostname ?? "").replace(/^www\./, "");
    const known = findWebsite(host);

    return {
        name: label ?? known?.name ?? host,
        address: withoutScheme(url).replace(/^www\./, ""),
        icon: known?.icon ?? GlobeIcon,
    };
}

/** Without "mailto:", which nobody typed. */
export const toTyped = (url: string) =>
    url.startsWith(MAIL) ? url.slice(MAIL.length) : withoutScheme(url);
