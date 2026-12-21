package com.placement.service;

import com.placement.dto.ApplicationDtos.ApplicationResponse;
import com.placement.dto.ReportDtos.*;
import com.placement.model.*;
import com.placement.repository.CompanyRepository;
import com.placement.repository.JobApplicationRepository;
import com.placement.repository.JobListingRepository;
import com.placement.repository.StudentProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class AdminReportService {

    private final StudentProfileRepository studentProfileRepository;
    private final CompanyRepository companyRepository;
    private final JobListingRepository jobListingRepository;
    private final JobApplicationRepository jobApplicationRepository;

    public AdminReportService(
            StudentProfileRepository studentProfileRepository,
            CompanyRepository companyRepository,
            JobListingRepository jobListingRepository,
            JobApplicationRepository jobApplicationRepository) {
        this.studentProfileRepository = studentProfileRepository;
        this.companyRepository = companyRepository;
        this.jobListingRepository = jobListingRepository;
        this.jobApplicationRepository = jobApplicationRepository;
    }

    @Transactional(readOnly = true)
    public AdminDashboardDto getAdminDashboard() {
        List<StudentProfile> students = studentProfileRepository.findAllWithDetails();
        List<Company> companies = companyRepository.findAllByOrderByNameAsc();
        List<JobListing> jobs = jobListingRepository.findAllWithCompanyOrderByCreatedAtDesc();
        List<JobApplication> applications = jobApplicationRepository.findAllWithDetails();

        PlacementMetrics metrics = computeMetrics(students, companies, jobs, applications);

        long pendingReview = metrics.statusBreakdown().getOrDefault(ApplicationStatus.APPLIED.name(), 0L)
                + metrics.statusBreakdown().getOrDefault(ApplicationStatus.UNDER_REVIEW.name(), 0L);
        long shortlistedOrInterview = metrics.statusBreakdown().getOrDefault(ApplicationStatus.SHORTLISTED.name(), 0L)
                + metrics.statusBreakdown().getOrDefault(ApplicationStatus.INTERVIEW_SCHEDULED.name(), 0L);

        List<ApplicationResponse> recentApps = applications.stream()
                .limit(6)
                .map(ApplicationService::toApplicationResponse)
                .toList();

        return new AdminDashboardDto(
                students.size(),
                companies.size(),
                jobs.size(),
                metrics.openJobs(),
                applications.size(),
                pendingReview,
                shortlistedOrInterview,
                metrics.placedStudents(),
                metrics.placementRate(),
                metrics.highestPackage(),
                metrics.averagePackage(),
                metrics.statusBreakdown(),
                metrics.departmentStats(),
                recentApps
        );
    }

    @Transactional(readOnly = true)
    public PlacementReportDto getPlacementReport() {
        List<StudentProfile> students = studentProfileRepository.findAllWithDetails();
        List<Company> companies = companyRepository.findAllByOrderByNameAsc();
        List<JobListing> jobs = jobListingRepository.findAllWithCompanyOrderByCreatedAtDesc();
        List<JobApplication> applications = jobApplicationRepository.findAllWithDetails();

        PlacementMetrics metrics = computeMetrics(students, companies, jobs, applications);

        return new PlacementReportDto(
                students.size(),
                metrics.placedStudents(),
                Math.max(0, students.size() - metrics.placedStudents()),
                metrics.placementRate(),
                metrics.highestPackage(),
                metrics.averagePackage(),
                metrics.lowestPackage(),
                companies.size(),
                jobs.size(),
                metrics.openJobs(),
                applications.size(),
                metrics.statusBreakdown(),
                metrics.departmentStats(),
                metrics.companyStats()
        );
    }

    @Transactional(readOnly = true)
    public String exportPlacementReportCsv() {
        List<StudentProfile> students = studentProfileRepository.findAllWithDetails();
        List<JobApplication> applications = jobApplicationRepository.findAllWithDetails();

        Map<Long, List<JobApplication>> appsByStudent = new HashMap<>();
        for (JobApplication app : applications) {
            appsByStudent.computeIfAbsent(app.getStudentProfile().getId(), k -> new ArrayList<>()).add(app);
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Roll Number,Full Name,Email,Department,Graduation Year,CGPA,Active Backlogs,Placement Status,Company,Role,Package (LPA)\n");

        for (StudentProfile sp : students) {
            AcademicDetails ac = sp.getAcademicDetails();
            List<JobApplication> studentApps = appsByStudent.getOrDefault(sp.getId(), List.of());
            Optional<JobApplication> selected = studentApps.stream()
                    .filter(a -> a.getStatus() == ApplicationStatus.SELECTED)
                    .max(Comparator.comparingDouble(a -> a.getJobListing().getPackageLpa()));

            String placementStatus = selected.isPresent() ? "Placed" : "Unplaced";
            String company = selected.map(a -> a.getJobListing().getCompany().getName()).orElse("");
            String role = selected.map(a -> a.getJobListing().getTitle()).orElse("");
            String pkg = selected.map(a -> String.format(Locale.US, "%.2f", a.getJobListing().getPackageLpa())).orElse("");

            sb.append(csvCell(sp.getRollNumber()))
                    .append(',').append(csvCell(sp.getUser().getFullName()))
                    .append(',').append(csvCell(sp.getUser().getEmail()))
                    .append(',').append(csvCell(sp.getDepartment()))
                    .append(',').append(sp.getGraduationYear() != null ? sp.getGraduationYear() : "")
                    .append(',').append(ac != null && ac.getCgpa() != null ? String.format(Locale.US, "%.2f", ac.getCgpa()) : "")
                    .append(',').append(ac != null && ac.getActiveBacklogs() != null ? ac.getActiveBacklogs() : 0)
                    .append(',').append(csvCell(placementStatus))
                    .append(',').append(csvCell(company))
                    .append(',').append(csvCell(role))
                    .append(',').append(csvCell(pkg))
                    .append('\n');
        }
        return sb.toString();
    }

    private PlacementMetrics computeMetrics(
            List<StudentProfile> students,
            List<Company> companies,
            List<JobListing> jobs,
            List<JobApplication> applications) {

        Map<String, Long> statusBreakdown = new LinkedHashMap<>();
        for (ApplicationStatus s : ApplicationStatus.values()) {
            statusBreakdown.put(s.name(), 0L);
        }

        Map<Long, Double> bestPackageByStudent = new HashMap<>();
        Map<Long, Long> appsByCompany = new HashMap<>();
        Map<Long, Long> selectedByCompany = new HashMap<>();

        for (JobApplication app : applications) {
            statusBreakdown.merge(app.getStatus().name(), 1L, Long::sum);
            Long companyId = app.getJobListing().getCompany().getId();
            appsByCompany.merge(companyId, 1L, Long::sum);

            if (app.getStatus() == ApplicationStatus.SELECTED) {
                selectedByCompany.merge(companyId, 1L, Long::sum);
                double pkg = app.getJobListing().getPackageLpa();
                bestPackageByStudent.merge(app.getStudentProfile().getId(), pkg, Math::max);
            }
        }

        long placedCount = bestPackageByStudent.size();
        double placementRate = students.isEmpty() ? 0.0 : round2((placedCount * 100.0) / students.size());

        DoubleSummaryStatistics pkgStats = bestPackageByStudent.values().stream()
                .mapToDouble(Double::doubleValue)
                .summaryStatistics();
        double highestPkg = pkgStats.getCount() > 0 ? round2(pkgStats.getMax()) : 0.0;
        double averagePkg = pkgStats.getCount() > 0 ? round2(pkgStats.getAverage()) : 0.0;
        double lowestPkg = pkgStats.getCount() > 0 ? round2(pkgStats.getMin()) : 0.0;

        long openJobs = jobs.stream().filter(j -> j.getStatus() == JobStatus.OPEN).count();

        Map<String, List<StudentProfile>> studentsByDept = new TreeMap<>();
        for (StudentProfile sp : students) {
            String dept = sp.getDepartment() != null && !sp.getDepartment().isBlank()
                    ? sp.getDepartment().trim()
                    : "Unassigned";
            studentsByDept.computeIfAbsent(dept, k -> new ArrayList<>()).add(sp);
        }

        List<DepartmentPlacementStat> departmentStats = new ArrayList<>();
        for (Map.Entry<String, List<StudentProfile>> entry : studentsByDept.entrySet()) {
            List<StudentProfile> deptStudents = entry.getValue();
            long deptPlaced = 0;
            double deptPkgSum = 0.0;
            for (StudentProfile sp : deptStudents) {
                Double pkg = bestPackageByStudent.get(sp.getId());
                if (pkg != null) {
                    deptPlaced++;
                    deptPkgSum += pkg;
                }
            }
            double pct = deptStudents.isEmpty() ? 0.0 : round2((deptPlaced * 100.0) / deptStudents.size());
            double avgDeptPkg = deptPlaced == 0 ? 0.0 : round2(deptPkgSum / deptPlaced);
            departmentStats.add(new DepartmentPlacementStat(entry.getKey(), deptStudents.size(), deptPlaced, pct, avgDeptPkg));
        }

        Map<Long, List<JobListing>> jobsByCompany = new HashMap<>();
        for (JobListing job : jobs) {
            jobsByCompany.computeIfAbsent(job.getCompany().getId(), k -> new ArrayList<>()).add(job);
        }

        List<CompanyPlacementStat> companyStats = new ArrayList<>();
        for (Company company : companies) {
            List<JobListing> companyJobs = jobsByCompany.getOrDefault(company.getId(), List.of());
            double maxPkg = companyJobs.stream().mapToDouble(JobListing::getPackageLpa).max().orElse(0.0);
            companyStats.add(new CompanyPlacementStat(
                    company.getId(),
                    company.getName(),
                    company.getIndustry(),
                    companyJobs.size(),
                    appsByCompany.getOrDefault(company.getId(), 0L),
                    selectedByCompany.getOrDefault(company.getId(), 0L),
                    round2(maxPkg)
            ));
        }

        return new PlacementMetrics(
                placedCount,
                placementRate,
                highestPkg,
                averagePkg,
                lowestPkg,
                openJobs,
                statusBreakdown,
                departmentStats,
                companyStats
        );
    }

    private static double round2(double val) {
        return Math.round(val * 100.0) / 100.0;
    }

    private static String csvCell(String raw) {
        if (raw == null) return "";
        String escaped = raw.replace("\"", "\"\"");
        if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n")) {
            return "\"" + escaped + "\"";
        }
        return escaped;
    }

    private record PlacementMetrics(
            long placedStudents,
            double placementRate,
            double highestPackage,
            double averagePackage,
            double lowestPackage,
            long openJobs,
            Map<String, Long> statusBreakdown,
            List<DepartmentPlacementStat> departmentStats,
            List<CompanyPlacementStat> companyStats
    ) {}
}
