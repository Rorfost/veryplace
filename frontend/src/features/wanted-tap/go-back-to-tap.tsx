"use client";

import { useEffect } from "react";
import { useRouter } from "next/navigation";
import { takeWayBack } from "./wanted-tap";

/** The link in the email of a sign-up opens the start page. This brings the person back to the vote. */
export function GoBackToTap() {
    const router = useRouter();

    useEffect(() => {
        const page = takeWayBack();

        if (page) {
            router.replace(page);
        }
    }, [router]);

    return null;
}
