import type { Metadata } from "next";
import { headers } from "next/headers";
import { findDevice } from "@/features/download/device";
import { DownloadPage } from "@/features/download/download-page";

export const metadata: Metadata = {
    title: "Download",
    description:
        "Install VeryPlace on Windows, Mac, Linux, Android, iPhone and iPad. Free, and without an app store.",
};

/** The page waits for the kind of device, so nobody sees the button of another one for a moment. */
export const instant = false;

export default async function Page() {
    const userAgent = (await headers()).get("user-agent") ?? "";

    return <DownloadPage device={findDevice(userAgent)} />;
}
