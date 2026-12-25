package com.veryplace.sharing;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

/**
 * How often people opened a shared item in the last days. Links, texts and files all give this answer to their owner.
 *
 * @param opens all opens in these days
 * @param days every day, also without an open. Today is the last one
 * @param websites where most visitors clicked the link, at most 10. The first one has the most opens
 * @param devices what the visitors used. The first one has the most opens
 */
public record AnalyticsResponse(
        long opens,
        List<DayOpensResponse> days,
        List<WebsiteOpensResponse> websites,
        List<DeviceOpensResponse> devices) {

    public record DayOpensResponse(LocalDate date, long opens) {}

    /** @param website such as "instagram.com". Empty when we do not know it */
    public record WebsiteOpensResponse(
            @Schema(nullable = true) String website, long opens) {}

    public record DeviceOpensResponse(Device device, long opens) {}
}
