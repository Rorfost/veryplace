import type { Metadata } from "next";
import { FreshVisit } from "@/components/fresh-visit";
import { CaseScreen } from "@/features/admin/reports/case-screen";

export const metadata: Metadata = {
    title: "Report",
};

export default async function ReportCasePage({
    params,
}: PageProps<"/admin/reports/[caseId]">) {
    const { caseId } = await params;

    return (
        <FreshVisit>
            <CaseScreen caseId={caseId} />
        </FreshVisit>
    );
}
