package com.veryplace.files.internal.service;

import com.veryplace.files.FileNumbers;
import com.veryplace.files.FileStatistics;
import com.veryplace.files.internal.persistence.FileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultFileStatistics implements FileStatistics {

    private final FileRepository files;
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
}
