package com.placement.dto;

import java.util.List;
import java.util.Map;

public final class ReportDtos {

    private ReportDtos() {}

    public record AdminDashboardDto(
            long totalStudents,
            long totalCompanies,
            long totalJobs,
            long openJobs,
            long totalApplications,
            long pendingReviewCount,
            long shortlistedOrInterviewCount,
            long placedStudents,
            double placementRate,
            double highestPackageLpa,
            double averagePackageLpa,
            Map<String, Long> applicationStatusBreakdown,
            List<DepartmentPlacementStat> departmentStats,
            List<ApplicationDtos.ApplicationResponse> recentApplications
    ) {}

    public record DepartmentPlacementStat(
            String department,
            long totalStudents,
            long placedStudents,
            double placementPercentage,
            double averagePackageLpa
    ) {}

    public record CompanyPlacementStat(
            Long companyId,
            String companyName,
            String industry,
            long jobCount,
            long totalApplications,
            long selectedCount,
            double maxPackageLpa
    ) {}

    public record PlacementReportDto(
            long totalStudents,
            long placedStudents,
            long unplacedStudents,
            double placementRate,
            double highestPackageLpa,
            double averagePackageLpa,
            double lowestPackageLpa,
            long totalCompanies,
            long totalJobs,
            long openJobs,
            long totalApplications,
            Map<String, Long> applicationStatusBreakdown,
            List<DepartmentPlacementStat> departmentStats,
            List<CompanyPlacementStat> companyStats
    ) {}
}
