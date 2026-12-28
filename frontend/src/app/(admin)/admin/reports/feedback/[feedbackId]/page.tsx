import type { Metadata } from "next";
import { FreshVisit } from "@/components/fresh-visit";
import { MessageScreen } from "@/features/admin/feedback/message-screen";

export const metadata: Metadata = {
    title: "Feedback",
};

export default async function FeedbackMessagePage({
    params,
}: PageProps<"/admin/reports/feedback/[feedbackId]">) {
    const { feedbackId } = await params;

    return (
        <FreshVisit>
            <MessageScreen feedbackId={feedbackId} />
        </FreshVisit>
    );
}
