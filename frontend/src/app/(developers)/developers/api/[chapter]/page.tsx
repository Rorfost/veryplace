import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { ChapterScreen } from "@/features/developers/api/chapter-screen";
import { chapters } from "@/features/developers/api/contract";

type PageProps = { params: Promise<{ chapter: string }> };

const findChapter = async ({ params }: PageProps) => {
    const { chapter } = await params;

    return chapters.find(({ slug }) => slug === chapter);
};

export async function generateMetadata(props: PageProps): Promise<Metadata> {
    return { title: (await findChapter(props))?.name };
}

export default async function Page(props: PageProps) {
    const chapter = await findChapter(props);

    if (!chapter) {
        notFound();
    }

    return <ChapterScreen chapter={chapter} />;
}
