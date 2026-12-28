import type { MetadataRoute } from "next";
import { websiteAddress } from "@/lib/website-address";

/**
 * What search engines may read. Private pages and shared links are not in this list: they say it
 * themselves, and a search engine can only see that when it may open the page.
 */
export default function robots(): MetadataRoute.Robots {
    return {
        rules: { userAgent: "*", allow: "/", disallow: "/api/" },
        sitemap: `${websiteAddress}/sitemap.xml`,
    };
}
