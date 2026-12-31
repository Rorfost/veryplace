package com.veryplace.visits.internal;

import com.veryplace.visits.VisitArea;
import com.veryplace.visits.VisitDevice;
import com.veryplace.visits.VisitNumbers;
import com.veryplace.visits.VisitParts;
import com.veryplace.visits.VisitParts.AreaVisits;
import com.veryplace.visits.VisitParts.DeviceVisits;
import com.veryplace.visits.VisitParts.SourceVisits;
import com.veryplace.visits.VisitSource;
import com.veryplace.visits.VisitStatistics;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class DefaultVisitStatistics implements VisitStatistics {

    private final VisitTotalsRepository visits;

    @Override
    public VisitNumbers count() {
        return visits.count();
    }

    @Override
    public Long countOn(LocalDate day) {
        return visits.countOn(day);
    }

    @Override
    public VisitParts findParts(LocalDate firstDay) {
        return new VisitParts(
                visits.findParts(
                        "area",
                        firstDay,
                        (row, _) -> new AreaVisits(VisitArea.valueOf(row.getString(1)), row.getLong(2))),
                visits.findParts(
                        "device",
                        firstDay,
                        (row, _) -> new DeviceVisits(VisitDevice.valueOf(row.getString(1)), row.getLong(2))),
                visits.findParts(
                        "source",
                        firstDay,
                        (row, _) -> new SourceVisits(VisitSource.valueOf(row.getString(1)), row.getLong(2))));
    }
}
