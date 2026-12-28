import { withIds } from "@/lib/api-path";
import { QrCodeButton } from "../qr-code/qr-code-button";
import type { Link } from "./queries";

export function LinkQrCode({ link }: { link: Link }) {
    return (
        <QrCodeButton
            kind="link"
            path={withIds("/links/{linkId}/qr-code", { linkId: link.id })}
            url={link.shortUrl}
        />
    );
}
