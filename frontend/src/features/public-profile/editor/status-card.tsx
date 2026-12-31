import { cn } from "cn";
import { ExternalLinkIcon, GlobeIcon, LockIcon } from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { showProblem } from "@/components/show-problem";
import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { buttonVariants } from "@/components/ui/button-variants";
import { CopyButton } from "@/components/ui/copy-button";
import { QrCodeButton } from "@/features/sharing/qr-code/qr-code-button";
import { withoutScheme } from "@/lib/short-address";
import { useChangeProfile } from "../mutations";
import type { MyProfile } from "../queries";

type StatusCardProps = { profile: MyProfile; username: string };

/** Who can see the page now, its address, and the button that turns it on or off. */
export function StatusCard({
    profile: { isOn, blockReason },
    username,
}: StatusCardProps) {
    const change = useChangeProfile();
    const path = `/u/${username}`;
    const url = new URL(path, window.location.origin).href;

    const turn = (isOn: boolean) =>
        change.mutate({ isOn }, { onError: showProblem });

    if (blockReason) {
        return (
            <Alert variant="error">
                <AlertTitle>We turned off your public profile</AlertTitle>
                <AlertDescription>
                    Nobody can open it, because it is against our rules. We sent
                    you an email with the reason. If this is a mistake, choose
                    “Send feedback” in the menu and tell us why.
                </AlertDescription>
            </Alert>
        );
    }

    return (
        <div className="flex flex-col gap-5">
            <div role="status" className="flex items-start gap-3.5">
                <IconBox
                    icon={isOn ? GlobeIcon : LockIcon}
                    tone={isOn ? "strong" : "soft"}
                    className="mt-0.5"
                />
                <div className="min-w-0">
                    <p className="text-lg font-semibold">
                        {isOn ? "Everybody can see it" : "Only you can see it"}
                    </p>
                    <p className="text-pretty text-muted-foreground">
                        {isOn
                            ? "Your page has your username in its address. Search engines do not list it."
                            : "Prepare it first, and turn it on when you like it. When it is off, the links of your things still work."}
                    </p>
                </div>
            </div>

            <p className="font-display text-xl font-bold tracking-tight wrap-anywhere">
                {withoutScheme(url)}
            </p>

            {isOn ? (
                <div className="grid grid-cols-2 gap-3 *:first:col-span-2 sm:flex sm:flex-wrap">
                    <CopyButton text={url} label="Copy address" />
                    <QrCodeButton
                        path="/my-profile/qr-code"
                        url={url}
                        title="QR code of your profile"
                        help="Good for a business card or a poster. A printed code still works when you change your username."
                    />
                    <a
                        href={path}
                        target="_blank"
                        rel="noreferrer"
                        // "cn" keeps the border of the variant.
                        className={cn(buttonVariants({ variant: "outline" }))}
                    >
                        <ExternalLinkIcon aria-hidden="true" />
                        Open page
                        <span className="sr-only">(new tab)</span>
                    </a>
                    <Button
                        variant="outline"
                        loading={change.isPending}
                        onClick={() => turn(false)}
                        className="max-sm:col-span-2"
                    >
                        <LockIcon aria-hidden="true" />
                        Turn off
                    </Button>
                </div>
            ) : (
                <Button
                    size="lg"
                    loading={change.isPending}
                    onClick={() => turn(true)}
                    className="sm:self-start"
                >
                    <GlobeIcon aria-hidden="true" />
                    Turn on
                </Button>
            )}
        </div>
    );
}
