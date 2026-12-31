import type { MetadataRoute } from "next";
import icon192 from "@/features/save-from-anywhere/icons/app-icon-192.png";
import icon512 from "@/features/save-from-anywhere/icons/app-icon-512.png";
import maskableIcon from "@/features/save-from-anywhere/icons/app-icon-maskable-512.png";

/**
 * Lets people install the website on a phone. After that, it is in the "Share" menu of Android.
 * iPhones do not know "share_target". Nothing works without internet, so there is no service worker.
 */
export default function manifest(): MetadataRoute.Manifest {
    return {
        id: "/",
        name: "VeryPlace",
        short_name: "VeryPlace",
        description: "Put anything together. Share it with one link.",
        start_url: "/dashboard",
        display: "standalone",
        background_color: "#f5f7fd",
        theme_color: "#f5f7fd",
        icons: [
            { src: icon192.src, sizes: "192x192", type: "image/png" },
            { src: icon512.src, sizes: "512x512", type: "image/png" },
            {
                src: maskableIcon.src,
                sizes: "512x512",
                type: "image/png",
                purpose: "maskable",
            },
        ],
        share_target: {
            action: "/incoming/shared",
            method: "POST",
            enctype: "multipart/form-data",
            params: { title: "title", text: "text", url: "url" },
        },
    };
}
