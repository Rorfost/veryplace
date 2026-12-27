"use client";

import { useTransition } from "react";
import { usePathname } from "next/navigation";
import { WrenchIcon } from "lucide-react";
import { Message } from "@/components/message";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";

type PageErrorProps = {
    /** Comes from Next.js. Loads the page again. */
    retry: () => void;
    /** A page that probably works. */
    otherPage: { address: string; name: string };
    /** More buttons. */
    children?: React.ReactNode;
};

/** In place of a page that failed, for the "error.tsx" files. */
export function PageError({ retry, otherPage, children }: PageErrorProps) {
    const pathname = usePathname();
    const [isLoading, startLoading] = useTransition();

    return (
        <Message
            icon={WrenchIcon}
            isBroken
            title="This page did not open"
            text="Something went wrong on our side. Your things are safe."
        >
            <Button
                size="lg"
                loading={isLoading}
                onClick={() => startLoading(retry)}
            >
                Try again
            </Button>

            {pathname !== otherPage.address && (
                <ButtonLink
                    href={otherPage.address}
                    variant="outline"
                    size="lg"
                >
                    Go to the {otherPage.name}
                </ButtonLink>
            )}

            {children}
        </Message>
    );
}
