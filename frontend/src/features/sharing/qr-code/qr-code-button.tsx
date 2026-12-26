import { useState } from "react";
import { cn } from "cn";
import { DownloadIcon, QrCodeIcon } from "lucide-react";
import { LoadingProblem } from "@/components/loading-problem";
import { Button } from "@/components/ui/button";
import { buttonVariants } from "@/components/ui/button-variants";
import {
    Dialog,
    DialogContent,
    DialogDescription,
    DialogHeader,
    DialogTitle,
    DialogTrigger,
} from "@/components/ui/dialog";
import { LoadingIndicator } from "@/components/ui/spinner";
import type { ApiPath } from "@/lib/api-contract";
import { withoutScheme } from "@/lib/short-address";

type QrCodeButtonProps = {
    /** Such as "link". */
    kind: string;
    /** The address of the picture. */
    path: Extract<ApiPath<"get">, `${string}/qr-code`>;
    /** What people open with it. */
    url: string;
};

/** Shows the QR code of a link or a text, and lets the user save it for a poster or a card. */
export function QrCodeButton({ kind, path, url }: QrCodeButtonProps) {
    const address = `/api/v1${path}`;
    // The last part of the link, so the user finds the right file later.
    const fileName = `veryplace-${url.split("/").at(-1)}`;

    return (
        <Dialog>
            <DialogTrigger render={<Button variant="outline" />}>
                <QrCodeIcon aria-hidden="true" />
                QR code
            </DialogTrigger>

            <DialogContent>
                <DialogHeader>
                    <DialogTitle>QR code</DialogTitle>
                    <DialogDescription>
                        Point the camera of a phone at it to open this {kind}.
                    </DialogDescription>
                </DialogHeader>

                <Picture
                    src={`${address}?format=SVG`}
                    alt={`QR code for ${withoutScheme(url)}`}
                />

                <p className="text-pretty text-muted-foreground">
                    A printed code still works when you change this {kind} or
                    its name. It stops when you delete the {kind}.
                </p>

                <div className="grid gap-3 sm:grid-cols-2">
                    <Download
                        href={`${address}?format=PNG`}
                        fileName={`${fileName}.png`}
                        isMain
                    >
                        Save as PNG
                    </Download>
                    <Download
                        href={`${address}?format=SVG`}
                        fileName={`${fileName}.svg`}
                    >
                        Save as SVG
                    </Download>
                </div>
            </DialogContent>
        </Dialog>
    );
}

function Picture({ src, alt }: { src: string; alt: string }) {
    const [status, setStatus] = useState<"loading" | "ready" | "failed">(
        "loading",
    );

    if (status === "failed") {
        return (
            <LoadingProblem
                title="We could not load the QR code"
                message="Check your internet connection, and try again."
                loading={false}
                onTryAgain={() => setStatus("loading")}
            />
        );
    }

    return (
        <div className="relative mx-auto aspect-square w-full max-w-64">
            {status === "loading" && (
                <LoadingIndicator className="absolute inset-0 justify-center">
                    Loading the QR code…
                </LoadingIndicator>
            )}

            {/* The picture has its own white background, because a camera needs it in the dark theme too. */}
            {/* eslint-disable-next-line @next/next/no-img-element -- It is an SVG from our own API. */}
            <img
                src={src}
                alt={alt}
                onLoad={() => setStatus("ready")}
                onError={() => setStatus("failed")}
                className={cn(
                    "size-full rounded-lg",
                    status === "loading" && "opacity-0",
                )}
            />
        </div>
    );
}

type DownloadProps = {
    href: string;
    fileName: string;
    isMain?: boolean;
    children: React.ReactNode;
};

/** A normal link, because Next.js would load the picture as a page. */
function Download({ href, fileName, isMain, children }: DownloadProps) {
    return (
        <a
            href={href}
            download={fileName}
            className={cn(
                buttonVariants({ variant: isMain ? "default" : "outline" }),
            )}
        >
            <DownloadIcon aria-hidden="true" />
            {children}
        </a>
    );
}
