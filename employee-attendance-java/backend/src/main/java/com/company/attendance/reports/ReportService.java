package com.company.attendance.reports;

import com.company.attendance.attendance.AttendanceRecord;
import com.company.attendance.attendance.AttendanceRecordRepository;
import com.company.attendance.employees.Employee;
import com.company.attendance.employees.EmployeeRepository;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final AttendanceRecordRepository attendanceRecordRepository;
    private final EmployeeRepository employeeRepository;

    @Data
    @Builder
    public static class AttendanceOverviewStats {
        private long totalEmployees;
        private long presentCount;
        private long lateCount;
        private long absentCount;
        private long earlyDepartureCount;
        private long onLeaveCount;
        private double attendanceRate;
    }

    @Transactional(readOnly = true)
    public AttendanceOverviewStats getOverviewStats(LocalDate date) {
        long total = employeeRepository.count();
        long present = attendanceRecordRepository.countPresentByDate(date);
        long late = attendanceRecordRepository.countLateByDate(date);
        long absent = attendanceRecordRepository.countAbsentByDate(date);
        long missingCheckout = attendanceRecordRepository.countMissingCheckoutByDate(date);

        long actualAttended = present + late;
        double rate = total > 0 ? ((double) actualAttended / (double) total) * 100.0 : 0.0;

        return AttendanceOverviewStats.builder()
                .totalEmployees(total)
                .presentCount(present)
                .lateCount(late)
                .absentCount(absent)
                .earlyDepartureCount(missingCheckout)
                .onLeaveCount(0)
                .attendanceRate(Math.round(rate * 10.0) / 10.0)
                .build();
    }

    @Transactional(readOnly = true)
    public String generateAttendanceCsv(LocalDate startDate, LocalDate endDate, UUID departmentId) {
        Specification<AttendanceRecord> spec = (root, query, cb) -> {
            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                var empFetch = root.fetch("employee", JoinType.LEFT);
                empFetch.fetch("department", JoinType.LEFT);
            }
            List<Predicate> predicates = new ArrayList<>();
            if (startDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("attendanceDate"), startDate));
            }
            if (endDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("attendanceDate"), endDate));
            }
            if (departmentId != null) {
                predicates.add(cb.equal(root.get("employee").get("department").get("id"), departmentId));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<AttendanceRecord> recordsPage = attendanceRecordRepository.findAll(
                spec, PageRequest.of(0, 10000, Sort.by("attendanceDate").descending())
        );

        StringWriter sw = new StringWriter();
        sw.write('\uFEFF'); // UTF-8 BOM for Arabic Excel compatibility
        PrintWriter pw = new PrintWriter(sw);

        // CSV Header
        pw.println("Date,Employee Code,Employee Name,Department,Check-In,Check-Out,Status,Late (min),Early Departure (min),Worked (min)");

        DateTimeFormatter dtFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
                .withZone(ZoneId.systemDefault());

        for (AttendanceRecord r : recordsPage.getContent()) {
            Employee emp = r.getEmployee();
            String deptName = emp.getDepartment() != null ? emp.getDepartment().getName() : "-";
            String checkIn = r.getCheckInTime() != null ? dtFormatter.format(r.getCheckInTime()) : "-";
            String checkOut = r.getCheckOutTime() != null ? dtFormatter.format(r.getCheckOutTime()) : "-";

            pw.printf("\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",%d,%d,%d%n",
                    r.getAttendanceDate(),
                    emp.getEmployeeCode(),
                    emp.getFullName().replace("\"", "\"\""),
                    deptName.replace("\"", "\"\""),
                    checkIn,
                    checkOut,
                    r.getStatus().name(),
                    r.getLateMinutes(),
                    r.getEarlyDepartureMinutes(),
                    r.getActualMinutesWorked() != null ? r.getActualMinutesWorked() : 0
            );
        }

        pw.flush();
        return sw.toString();
    }
}
