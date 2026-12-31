import type { Metadata } from "next";
import { InsideScreen } from "@/features/developers/inside/inside-screen";

export const metadata: Metadata = {
    title: "Inside VeryPlace",
};

export default function Page() {
    return <InsideScreen />;
}
