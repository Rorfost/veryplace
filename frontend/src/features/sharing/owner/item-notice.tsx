import { GoogleAdvisory } from "@/components/google-advisory";
import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { toDateAndTime, toLongDate } from "@/lib/long-date";
import type { Counted, SharedItem } from "./item-state";

type ItemNoticeProps = {
    item: SharedItem;
    counted?: Counted;
};

const blockReasons = {
    SPAM: "it looks like spam",
    PHISHING: "it may try to steal data from people",
    HARMFUL: "it may be harmful",
};

/**
 * Says why a link does not work now, and what the owner can do now. Shows nothing when it works, or when the
 * owner turned it off.
 */
export function ItemNotice({ item, counted = "open" }: ItemNoticeProps) {
    switch (item.status) {
        case "ACTIVE":
        case "TURNED_OFF":
            return null;

        case "NOT_OPEN_YET":
            return (
                <Alert variant="info">
                    <AlertTitle>
                        It opens on {toDateAndTime(item.opensAt ?? "")}
                    </AlertTitle>
                    <AlertDescription>
                        You can send the link now. Before this moment, it shows
                        only when it opens, and not what it is.
                    </AlertDescription>
                </Alert>
            );

        case "BLOCKED":
            if (item.blockReason === "DANGEROUS_WEBSITE") {
                return (
                    <Alert variant="error">
                        <AlertTitle>
                            The website of this link may be dangerous
                        </AlertTitle>
                        <AlertDescription>
                            <p>
                                Nobody can open the link, because its website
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
                    <AlertTitle>VeryPlace blocked this link</AlertTitle>
                    <AlertDescription>
                        Nobody can open it, because{" "}
                        {blockReasons[item.blockReason ?? "HARMFUL"]}. You
                        cannot change or delete it.
                    </AlertDescription>
                </Alert>
            );

        case "EXPIRED":
            return (
                <Alert variant="warning">
                    <AlertTitle>This link has expired</AlertTitle>
                    <AlertDescription>
                        It stopped on {toLongDate(item.expiresAt ?? "")}. Choose
                        how long it works below, and people can open it again.
                    </AlertDescription>
                </Alert>
            );

        case "USED_UP":
            return (
                <Alert variant="warning">
                    <AlertTitle>This link is used up</AlertTitle>
                    <AlertDescription>
                        People {counted}ed it as often as you allowed. Raise the{" "}
                        {counted} limit below, and they can {counted} it again.
                    </AlertDescription>
                </Alert>
            );
    }
}
