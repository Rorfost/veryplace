import { toast } from "@/components/ui/toast";

/** For things that are no buttons to copy at first sight. The message says what was copied. */
export async function copyText(text: string) {
    try {
        // Browsers have it only on a page with https.
        await navigator.clipboard.writeText(text);
        toast.add({ type: "success", title: `Copied: ${text}`, timeout: 2000 });
    } catch {
        toast.add({ type: "error", title: "Your browser did not copy it" });
    }
}
