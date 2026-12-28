package com.veryplace.files.internal.service;

import com.veryplace.files.FileNumbers.Space;
import com.veryplace.files.internal.persistence.FileRepository;
import com.veryplace.files.internal.persistence.FileTraffic;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** How much of the plans of our services the whole app uses. */
@Component
@RequiredArgsConstructor
class AppUsage {

    private final FileRepository files;
    private final FileTraffic traffic;
    private final UsedSpace usedSpace;
    private final UsageProperties limits;

    Space ofStorage() {
        return new Space(usedSpace.countBytes(), limits.maxFiles().toBytes());
    }

    Space ofTraffic() {
        return new Space(
                traffic.countAllBytes(FileDownloads.firstDayOfTraffic()),
                limits.maxTraffic().toBytes());
    }

    Space ofDatabase() {
        return new Space(files.countBytesOfTheDatabase(), limits.maxDatabase().toBytes());
    }
}
