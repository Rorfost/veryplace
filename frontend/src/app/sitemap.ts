import type { MetadataRoute } from "next";
import { websiteAddress } from "@/lib/website-address";

const publicPages = [
    "/",
    "/signup",
    "/login",
    "/report",
    "/privacy",
    "/terms",
    "/developers",
    "/download",
];

/** The pages that search engines should show. */
export default function sitemap(): MetadataRoute.Sitemap {
    return publicPages.map((page) => ({
        url: new URL(page, websiteAddress).href,
    }));
}
