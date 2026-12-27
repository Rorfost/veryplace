package com.veryplace.files.internal.service;

import com.veryplace.files.FileNumbers;
import com.veryplace.files.FileStatistics;
import com.veryplace.files.FileTotals;
import com.veryplace.files.UserFileNumbers;
import com.veryplace.files.internal.persistence.FileRepository;
import com.veryplace.files.internal.persistence.FileTraffic;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultFileStatistics implements FileStatistics {

    private final FileRepository files;
    private final FileTraffic traffic;
    private final AppUsage usage;

    @Override
    @Transactional(readOnly = true)
    public FileNumbers count() {
        return new FileNumbers(
                files.count(),
                files.countInTheTrash(),
                files.countBytesInTheTrash(),
                usage.ofStorage(),
                usage.ofTraffic(),
                usage.ofDatabase());
    }

    @Override
    @Transactional(readOnly = true)
    public long countTraffic(LocalDate day) {
        return traffic.countAllBytesOn(day);
    }

    @Override
    @Transactional(readOnly = true)
    public UserFileNumbers countOf(UUID accountId) {
        FileTotals totals = files.countTotals(List.of(accountId), UploadService.failedBefore()).stream()
                .findFirst()
                .orElseGet(() -> new FileTotals(accountId, 0, 0));

        return new UserFileNumbers(
                totals.files(),
                files.countInTheTrashOf(accountId),
                totals.usedBytes(),
                traffic.countAllBytesOf(accountId, FileDownloads.firstDayOfTraffic()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<FileTotals> countTotals(Collection<UUID> accountIds) {
        return files.countTotals(accountIds, UploadService.failedBefore());
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> findLargestUsers(int max) {
        return files.findLargestOwners(UploadService.failedBefore(), max);
    }
}
