import { useState } from "react";
import Cropper from "react-easy-crop";
import "react-easy-crop/react-easy-crop.css";
import { Slider } from "@/components/ui/slider";
import type { Area } from "@/lib/picture";

const MAX_ZOOM = 3;

type CropAreaProps = {
    /** The address of the picture. */
    picture: string;
    /** Gets the part that is inside the square now. */
    onChange: (area: Area) => void;
};

/** The user moves a picture behind a square until the right part is inside. */
export function CropArea({ picture, onChange }: CropAreaProps) {
    const [position, setPosition] = useState({ x: 0, y: 0 });
    const [zoom, setZoom] = useState(1);

    return (
        <div className="flex flex-col gap-3">
            <div className="grid place-items-center overflow-hidden rounded-lg bg-muted">
                {/*
                 * The short side of the picture is as long as the square, so nothing has to be cut off
                 * from a square picture. The rest of a longer one is dark, next to the square.
                 */}
                <div className="relative size-72 sm:size-80">
                    <Cropper
                        image={picture}
                        aspect={1}
                        objectFit="cover"
                        crop={position}
                        onCropChange={setPosition}
                        zoom={zoom}
                        maxZoom={MAX_ZOOM}
                        onZoomChange={setZoom}
                        onCropAreaChange={(_, pixels) => onChange(pixels)}
                        showGrid={false}
                        keyboardStep={10}
                        // The styles come from the file above, so the page needs no new style tag.
                        disableAutomaticStylesInjection
                        style={{ containerStyle: { overflow: "visible" } }}
                        classes={{
                            cropAreaClassName:
                                "focus-visible:outline-3 focus-visible:-outline-offset-3 focus-visible:outline-ring",
                        }}
                        cropperProps={{
                            // Screen readers then pass the arrow keys on to it.
                            role: "application",
                            "aria-label":
                                "Your photo. Move it with the arrow keys.",
                        }}
                    />
                </div>
            </div>

            <Slider
                label="Zoom"
                min={1}
                max={MAX_ZOOM}
                step={0.05}
                format={{ style: "percent" }}
                value={zoom}
                onValueChange={setZoom}
            />
        </div>
    );
}
