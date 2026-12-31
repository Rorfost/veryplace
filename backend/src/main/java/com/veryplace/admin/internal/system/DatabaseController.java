package com.veryplace.admin.internal.system;

import com.veryplace.files.FileNumbers.Space;
import com.veryplace.files.FileStatistics;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Only reads. There is no address for own SQL, because one mistake there could destroy everything. */
@RestController
@RequestMapping("/api/v1/admin/database")
@RequiredArgsConstructor
class DatabaseController {

    private final FileStatistics files;
    private final TableSizes tables;

    @Operation(
            summary = "Show the size of the database and of each table",
            description = "The largest table is first. It shows only numbers, never what is in a table.")
    @GetMapping
    DatabaseResponse showDatabase() {
        Space space = files.count().database();

        return new DatabaseResponse(space.usedBytes(), space.maxBytes(), tables.findAll());
    }
}
