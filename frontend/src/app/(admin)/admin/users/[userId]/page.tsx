import type { Metadata } from "next";
import { FreshVisit } from "@/components/fresh-visit";
import { UserScreen } from "@/features/admin/users/user-screen";

export const metadata: Metadata = {
    title: "User",
};

export default async function UserPage({
    params,
}: PageProps<"/admin/users/[userId]">) {
    const { userId } = await params;

    return (
        <FreshVisit>
            <UserScreen userId={userId} />
        </FreshVisit>
    );
}
