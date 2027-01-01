import type { Metadata } from "next";
import { PeopleScreen } from "@/features/community/people/people-screen";

export const metadata: Metadata = {
    title: "Followers",
};

export default function FollowersPage() {
    return <PeopleScreen list="followers" />;
}
