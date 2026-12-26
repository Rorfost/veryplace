import { GoogleAdvisory } from "@/components/google-advisory";
import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { toLongDate } from "@/lib/long-date";
import type { Counted, SharedItem } from "./item-state";

type ItemNoticeProps = {
    item: SharedItem;
    /** Such as "link". */
    kind: string;
    counted?: Counted;
};

const blockReasons = {
    SPAM: "it looks like spam",
    PHISHING: "it may try to steal data from people",
    HARMFUL: "it may be harmful",
};

/** Says why nobody can open an item, and what the owner can do now. Shows nothing when it works. */
export function ItemNotice({ item, kind, counted = "open" }: ItemNoticeProps) {
    switch (item.status) {
        case "ACTIVE":
            return null;

        case "BLOCKED":
            if (item.blockReason === "DANGEROUS_WEBSITE") {
                return (
                    <Alert variant="error">
                        <AlertTitle>
                            The website of this {kind} may be dangerous
                        </AlertTitle>
                        <AlertDescription>
                            <p>
                                Nobody can open the {kind}, because its website
                                may try to steal data or harm a device. It works
                                again when Google does not warn about the
                                website any more.
                            </p>
                            <GoogleAdvisory className="mt-2 block" />
                        </AlertDescription>
                    </Alert>
                );
            }

            return (
                <Alert variant="error">
                    <AlertTitle>VeryPlace blocked this {kind}</AlertTitle>
                    <AlertDescription>
                        Nobody can open it, because{" "}
                        {blockReasons[item.blockReason ?? "HARMFUL"]}. You
                        cannot change or delete it.
                    </AlertDescription>
                </Alert>
            );

        case "TURNED_OFF":
            return (
                <Alert variant="info">
                    <AlertTitle>This {kind} is turned off</AlertTitle>
                    <AlertDescription>
                        Nobody can open it until you turn it on again.
                    </AlertDescription>
                </Alert>
            );

        case "EXPIRED":
            return (
                <Alert variant="warning">
                    <AlertTitle>This {kind} has expired</AlertTitle>
                    <AlertDescription>
                        It stopped on {toLongDate(item.expiresAt ?? "")}. Choose
                        how long it works below, and people can open it again.
                    </AlertDescription>
                </Alert>
            );

        case "USED_UP":
            return (
                <Alert variant="warning">
                    <AlertTitle>This {kind} is used up</AlertTitle>
                    <AlertDescription>
                        People {counted}ed it as often as you allowed. Raise the{" "}
                        {counted} limit below, and they can {counted} it again.
                    </AlertDescription>
                </Alert>
            );
    }
}
