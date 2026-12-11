package com.company.attendance.holidays;

import com.company.attendance.common.ApiResponse;
import com.company.attendance.security.PermissionChecker;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/holidays")
@RequiredArgsConstructor
public class HolidayController {

    private final HolidayRepository holidayRepository;
    private final PermissionChecker permissionChecker;

    @Data
    public static class CreateHolidayDto {
        @NotBlank
        private String name;
        @NotNull
        private LocalDate holidayDate;
        private boolean recurring;
        private String description;
    }

    @GetMapping
    public ApiResponse<List<Holiday>> getHolidays(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        if (start != null && end != null) {
            return ApiResponse.ok(holidayRepository.findByHolidayDateBetweenOrderByHolidayDateAsc(start, end));
        }
        return ApiResponse.ok(holidayRepository.findAll());
    }

    @PostMapping
    public ApiResponse<Holiday> createHoliday(@Valid @RequestBody CreateHolidayDto dto) {
        permissionChecker.requirePermission("schedules.edit");
        Holiday holiday = new Holiday();
        holiday.setName(dto.getName());
        holiday.setHolidayDate(dto.getHolidayDate());
        holiday.setRecurring(dto.isRecurring());
        holiday.setDescription(dto.getDescription());
        return ApiResponse.ok("Holiday created", holidayRepository.save(holiday));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteHoliday(@PathVariable UUID id) {
        permissionChecker.requirePermission("schedules.edit");
        holidayRepository.deleteById(id);
        return ApiResponse.okMessage("Holiday deleted");
    }
}
