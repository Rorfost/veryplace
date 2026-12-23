import Image from "next/image";

export default function Home() {
    return (
        <main className="flex flex-1 flex-col items-center justify-center gap-6 px-6 py-16 text-center">
            <Image
                src="/logo.svg"
                alt="VeryPlace"
                width={280}
                height={46}
                className="h-auto w-56 sm:w-70"
                preload
            />
            <h1 className="font-display text-3xl font-bold tracking-tight text-balance sm:text-5xl">
                The very place for everything.
            </h1>
            <p className="max-w-md text-lg text-pretty text-foreground-muted">
                We are building one place to save your things, find them quickly
                and share them safely.
            </p>
        </main>
    );
}
