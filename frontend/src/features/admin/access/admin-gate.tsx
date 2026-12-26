"use client";

import { useEffect, useRef, useState } from "react";
import { LoadingProblem } from "@/components/loading-problem";
import { MessagePage } from "@/components/message";
import { LoadingIndicator } from "@/components/ui/spinner";
import { reloadPage } from "@/lib/fresh-page";
import { useAdminAccess } from "./admin-access";
import { LockedAdminArea } from "./locked-admin-area";

/** Shows the pages of the admin area only while it is open in this browser. */
export function AdminGate({ children }: { children: React.ReactNode }) {
    const { data: access, error, isFetching, refetch } = useAdminAccess();
    const isOpen = Boolean(access?.openUntil);

    const [wasOpen, setWasOpen] = useState(false);

    if (isOpen && !wasOpen) {
        setWasOpen(true);
    }

    const hasLocked = wasOpen && !isOpen;

    useEffect(() => {
        if (hasLocked) {
            // The browser then forgets everything that it loaded in the area.
            reloadPage();
        }
    }, [hasLocked]);

    const hadForm = useRef(false);

    useEffect(() => {
        if (access && !isOpen) {
            hadForm.current = true;
        } else if (isOpen && hadForm.current) {
            // The button that had the focus is gone, so the page gets it.
            document.getElementById("page")?.focus();
            hadForm.current = false;
        }
    }, [access, isOpen]);

    if (hasLocked) {
        return null;
    }

    if (isOpen) {
        return children;
    }

    return (
        <MessagePage>
            {access ? (
                <LockedAdminArea />
            ) : error ? (
                <div className="my-auto w-full max-w-160">
                    <LoadingProblem
                        title="We could not open the admin area"
                        message={error.message}
                        loading={isFetching}
                        onTryAgain={() => refetch()}
                    />
                </div>
            ) : (
                <LoadingIndicator className="my-auto animate-appear [animation-delay:0.3s] motion-reduce:[animation-duration:1ms]">
                    Opening the page…
                </LoadingIndicator>
            )}
        </MessagePage>
    );
}
