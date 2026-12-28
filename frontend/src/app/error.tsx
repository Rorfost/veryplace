"use client";

import { MessagePage } from "@/components/message";
import { PageError } from "@/components/page-error";

/** In place of a page outside the app that failed, such as the login page. */
export default function PublicPageError({ retry }: { retry: () => void }) {
    return (
        <MessagePage>
            <PageError
                retry={retry}
                otherPage={{ address: "/", name: "home page" }}
            />
        </MessagePage>
    );
}
