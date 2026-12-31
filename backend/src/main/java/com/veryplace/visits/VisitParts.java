package com.veryplace.visits;

import java.util.List;

/**
 * The same visits, split in three ways. The largest part is first, and a part without a visit is missing.
 *
 * @param areas where people arrived
 * @param sources where they came from
 */
public record VisitParts(List<AreaVisits> areas, List<DeviceVisits> devices, List<SourceVisits> sources) {

    public record AreaVisits(VisitArea area, long visits) {}

    public record DeviceVisits(VisitDevice device, long visits) {}

    public record SourceVisits(VisitSource source, long visits) {}
}
