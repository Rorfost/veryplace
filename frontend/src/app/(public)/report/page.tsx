import type { Metadata } from "next";
import { FreshVisit } from "@/components/fresh-visit";
import { MessagePage } from "@/components/message";
import { ReportScreen } from "@/features/sharing/report/report-screen";

export const metadata: Metadata = {
    title: "Report a link",
    description:
        "Tell us about a link or a profile on VeryPlace that is spam or harmful. You need no account.",
};

export default function Page() {
    return (
        <FreshVisit>
            <MessagePage>
                <ReportScreen />
            </MessagePage>
        </FreshVisit>
    );
}
