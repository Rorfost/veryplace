import { UserTile } from "@/components/user-tile";
import { PhotoButtons } from "../photo/photo-buttons";
import { useAccount } from "../session/login-watcher";

const PHOTO_INPUT_ID = "profile-photo";

type ProfileCardProps = {
    /** What the user types in the form below, before it is saved. */
    name: string;
};

/** How the user looks in VeryPlace. */
export function ProfileCard({ name }: ProfileCardProps) {
    const { photoUrl, photosEnabled } = useAccount();

    const tile = (
        <UserTile
            name={name}
            photoUrl={photoUrl}
            className="size-20 text-4xl sm:size-24"
            letterClassName="motion-safe:animate-rise"
        />
    );

    return (
        <div className="mt-8 grid max-w-xl grid-cols-[auto_minmax(0,1fr)] items-center gap-x-5 gap-y-4 rounded-xl border bg-card p-5 sm:gap-x-6 sm:p-6">
            {photosEnabled ? (
                // The button next to it says what a click does.
                <label
                    htmlFor={PHOTO_INPUT_ID}
                    className="cursor-pointer rounded-full transition-opacity hover:opacity-85 motion-reduce:transition-none sm:row-span-2 sm:self-start"
                >
                    {tile}
                </label>
            ) : (
                tile
            )}

            <div>
                <p className="truncate font-display text-2xl font-bold tracking-tight">
                    {name || "Your name"}
                </p>
                <p className="text-pretty text-muted-foreground">
                    People see your name and photo when you share with them, and
                    on your public profile when it is on.
                </p>
            </div>

            {photosEnabled && (
                // A phone has no space for them next to the photo.
                <div className="max-sm:col-span-full">
                    <PhotoButtons inputId={PHOTO_INPUT_ID} />
                </div>
            )}
        </div>
    );
}
