import type { Metadata } from "next";
import { PeopleScreen } from "@/features/community/people/people-screen";

export const metadata: Metadata = {
    title: "Following",
};

export default function FollowingPage() {
    return <PeopleScreen list="following" />;
}
