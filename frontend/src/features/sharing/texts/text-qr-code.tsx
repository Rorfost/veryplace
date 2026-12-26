import { withIds } from "@/lib/api-path";
import { QrCodeButton } from "../qr-code/qr-code-button";
import type { SharedText } from "./queries";

export function TextQrCode({ text }: { text: SharedText }) {
    return (
        <QrCodeButton
            kind="text"
            path={withIds("/texts/{textId}/qr-code", { textId: text.id })}
            url={text.url}
        />
    );
}
