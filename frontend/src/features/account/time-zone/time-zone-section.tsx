import { useMemo, useState } from "react";
import { ChevronDownIcon, GlobeIcon } from "lucide-react";
import { PageSection } from "@/components/page-section";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import {
    Picker,
    PickerContent,
    PickerInput,
    PickerItem,
    PickerList,
    PickerTrigger,
} from "@/components/ui/picker";
import {
    allTimeZones,
    deviceTimeZone,
    offsetOf,
    placeOf,
} from "@/lib/time-zones";
import { useHasStarted } from "@/lib/use-has-started";
import { useSaveTimeZone } from "../mutations";
import { useSettings } from "../queries";

/** Where the user is. It decides when a day begins, and when a reminder comes. */
export function TimeZoneSection() {
    const hasStarted = useHasStarted();
    const settings = useSettings();
    const save = useSaveTimeZone();

    const choose = (timeZone: string) =>
        save.mutate(timeZone, { onError: showProblem });

    return (
        <PageSection
            title="Time zone"
            help="Your due dates and reminders use it, on all your devices."
        >
            {/* The theme needs the settings too, so they may be here before this page. */}
            {hasStarted && settings.data && (
                <TimeZonePicker
                    // The user sees the new one at once.
                    timeZone={
                        (save.isPending ? save.variables : null) ??
                        settings.data.timeZone ??
                        deviceTimeZone()
                    }
                    now={settings.dataUpdatedAt}
                    onChoose={choose}
                />
            )}
        </PageSection>
    );
}

type TimeZonePickerProps = {
    timeZone: string;
    /** In milliseconds. */
    now: number;
    onChoose: (timeZone: string) => void;
};

function TimeZonePicker({ timeZone, now, onChoose }: TimeZonePickerProps) {
    const [isOpen, setIsOpen] = useState(false);
    const [typed, setTyped] = useState("");
    const device = deviceTimeZone();

    const all = useMemo(
        () =>
            isOpen
                ? allTimeZones().map((id) => ({
                      id,
                      ...placeOf(id),
                      offset: offsetOf(id, now),
                  }))
                : [],
        [isOpen, now],
    );
    const wanted = typed.trim().toLowerCase();
    const found = all.filter(({ city, region, offset }) =>
        `${city} ${region} ${offset}`.toLowerCase().includes(wanted),
    );

    return (
        <>
            <Picker<string>
                items={found.map(({ id }) => id)}
                // We look for the places by ourselves, because the list has only IDs.
                filter={null}
                autoHighlight
                value={timeZone}
                onValueChange={(chosen) => chosen && onChoose(chosen)}
                inputValue={typed}
                onInputValueChange={setTyped}
                open={isOpen}
                onOpenChange={(open) => {
                    setIsOpen(open);
                    setTyped("");
                }}
            >
                <PickerTrigger
                    render={
                        <Button
                            variant="outline"
                            aria-label={`Time zone: ${placeOf(timeZone).city}`}
                            className="w-full max-w-sm justify-start font-medium"
                        >
                            <GlobeIcon aria-hidden="true" />
                            <span className="min-w-0 truncate">
                                {placeOf(timeZone).city}
                            </span>
                            <span className="font-normal text-muted-foreground tabular-nums">
                                {offsetOf(timeZone, now)}
                            </span>
                            <ChevronDownIcon
                                aria-hidden="true"
                                className="ml-auto opacity-70"
                            />
                        </Button>
                    }
                />

                <PickerContent aria-label="Choose a time zone" className="w-84">
                    <PickerInput
                        aria-label="Find a city"
                        placeholder="Find a city"
                    />

                    {found.length === 0 && (
                        <p className="px-4.5 pt-4 pb-3 text-muted-foreground">
                            Nothing found. Try a large city near you.
                        </p>
                    )}

                    <PickerList>
                        {(id: string) => {
                            const place = found.find((zone) => zone.id === id)!;

                            return (
                                <PickerItem key={id} value={id}>
                                    <span className="min-w-0 truncate">
                                        {place.city}
                                        <span className="ml-2 text-sm font-normal text-muted-foreground">
                                            {place.region}
                                        </span>
                                    </span>
                                    <span className="ml-auto shrink-0 text-sm font-normal text-muted-foreground tabular-nums">
                                        {place.offset}
                                    </span>
                                </PickerItem>
                            );
                        }}
                    </PickerList>
                </PickerContent>
            </Picker>

            {device !== timeZone && (
                <p className="mt-4 flex flex-wrap items-center gap-x-4 gap-y-2 text-muted-foreground">
                    This device uses the time of {placeOf(device).city}.
                    <Button
                        variant="outline"
                        size="sm"
                        onClick={() => onChoose(device)}
                    >
                        Use {placeOf(device).city}
                    </Button>
                </p>
            )}
        </>
    );
}
