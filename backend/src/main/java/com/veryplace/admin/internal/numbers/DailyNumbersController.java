package com.veryplace.admin.internal.numbers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/daily-numbers")
@RequiredArgsConstructor
class DailyNumbersController {

    private final DailyNumbers numbers;

    @Operation(
            summary = "Show how the numbers of the app change",
            description = "The totals of each day in UTC. A number is empty when the backend was off on that day.")
    @GetMapping
    DailyNumbersResponse showDailyNumbers(
            @Parameter(description = "How many days, together with today.")
                    @RequestParam(defaultValue = "30")
                    @Min(1)
                    @Max(365)
                    int days) {

        return numbers.findLast(days);
    }
}
