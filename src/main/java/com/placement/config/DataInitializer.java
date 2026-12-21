package com.placement.config;

import com.placement.model.*;
import com.placement.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final JobListingRepository jobListingRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            UserRepository userRepository,
            CompanyRepository companyRepository,
            JobListingRepository jobListingRepository,
            JobApplicationRepository jobApplicationRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.companyRepository = companyRepository;
        this.jobListingRepository = jobListingRepository;
        this.jobApplicationRepository = jobApplicationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        // 1. Seed Admin User
        User admin = new User();
        admin.setFullName("Placement Cell Admin");
        admin.setEmail("admin@placement.edu");
        admin.setPasswordHash(passwordEncoder.encode("Admin@123"));
        admin.setRole(Role.ADMIN);
        admin.setEnabled(true);
        userRepository.save(admin);

        // 2. Seed Sample Students
        StudentProfile aarav = createStudent(
                "Aarav Sharma", "aarav@student.edu", "Student@123",
                "CS2023001", "+91 9876543210", "Computer Science", 2027,
                LocalDate.of(2005, 4, 14), "Male", "Bengaluru, Karnataka",
                "Java, Spring Boot, MySQL, React, Docker, Git",
                "Passionate backend developer focused on scalable distributed services.",
                93.4, "CBSE", 2021, 91.2, "CBSE", 2023,
                8.75, 7, 0, 0, "B.Tech", "Computer Science & Engineering"
        );

        StudentProfile priya = createStudent(
                "Priya Nair", "priya@student.edu", "Student@123",
                "IT2023014", "+91 9811223344", "Information Technology", 2027,
                LocalDate.of(2005, 8, 22), "Female", "Kochi, Kerala",
                "Python, SQL, Spring Boot, AWS, Machine Learning, REST APIs",
                "Full-stack & cloud enthusiast with internship experience in fintech.",
                95.0, "ICSE", 2021, 94.0, "CBSE", 2023,
                9.15, 7, 0, 0, "B.Tech", "Information Technology"
        );

        StudentProfile rohan = createStudent(
                "Rohan Verma", "rohan@student.edu", "Student@123",
                "EC2023029", "+91 9765432109", "Electronics", 2027,
                LocalDate.of(2004, 11, 5), "Male", "Pune, Maharashtra",
                "C++, Embedded C, IoT, Java, MATLAB",
                "Electronics undergraduate building connected hardware & firmware.",
                86.5, "State Board", 2021, 82.0, "State Board", 2023,
                7.40, 7, 1, 2, "B.Tech", "Electronics & Communication"
        );

        StudentProfile sneha = createStudent(
                "Sneha Kulkarni", "sneha@student.edu", "Student@123",
                "CS2023042", "+91 9890011223", "Computer Science", 2027,
                LocalDate.of(2005, 2, 19), "Female", "Hyderabad, Telangana",
                "Java, Spring Data JPA, TypeScript, HTML, CSS, PostgreSQL",
                "Problem solver who enjoys building clean user interfaces and APIs.",
                90.2, "CBSE", 2021, 88.6, "CBSE", 2023,
                8.35, 7, 0, 0, "B.Tech", "Computer Science & Engineering"
        );

        StudentProfile vikram = createStudent(
                "Vikram Patel", "vikram@student.edu", "Student@123",
                "ME2023018", "+91 9723456789", "Mechanical", 2027,
                LocalDate.of(2004, 7, 30), "Male", "Ahmedabad, Gujarat",
                "AutoCAD, SolidWorks, Python, Data Analysis",
                "Mechanical engineering student interested in automation and robotics.",
                84.0, "CBSE", 2021, 79.5, "CBSE", 2023,
                7.10, 7, 0, 1, "B.Tech", "Mechanical Engineering"
        );

        // 3. Seed Sample Companies
        Company techNova = createCompany(
                "TechNova Solutions", "Enterprise Software", "https://technova.example.com",
                "Bengaluru", "Ananya Rao", "hr@technova.example.com", "+91 8044112200",
                "Leading enterprise cloud and microservices engineering company."
        );
        Company cloudPulse = createCompany(
                "CloudPulse Systems", "Cloud Infrastructure", "https://cloudpulse.example.com",
                "Hyderabad", "Karthik Menon", "talent@cloudpulse.example.com", "+91 4022334455",
                "High-availability observability and cloud platform provider."
        );
        Company finEdge = createCompany(
                "FinEdge Analytics", "FinTech & Data", "https://finedge.example.com",
                "Mumbai", "Meera Joshi", "careers@finedge.example.com", "+91 2266778899",
                "Real-time financial analytics and payment infrastructure."
        );
        Company nexaCore = createCompany(
                "NexaCore Robotics", "Industrial Automation", "https://nexacore.example.com",
                "Pune", "Siddharth Iyer", "jobs@nexacore.example.com", "+91 2055443322",
                "Autonomous robotics and smart manufacturing solutions."
        );
        Company vertexDigital = createCompany(
                "Vertex Digital", "Product Engineering", "https://vertexdigital.example.com",
                "Chennai", "Divya Krishnan", "campus@vertexdigital.example.com", "+91 4433221100",
                "Digital product studio building consumer web and mobile apps."
        );

        companyRepository.saveAll(List.of(techNova, cloudPulse, finEdge, nexaCore, vertexDigital));

        // 4. Seed Sample Job Listings
        JobListing job1 = createJob(
                techNova, "Software Engineer - Backend", JobType.FULL_TIME, "Bengaluru",
                12.5, "12.50 LPA", 7.5, 0, "Computer Science,Information Technology",
                "Java, Spring Boot, MySQL, REST APIs",
                "Design and build resilient Java & Spring Boot microservices powering enterprise workflows.",
                LocalDate.now().plusDays(30), JobStatus.OPEN, 8
        );
        JobListing job2 = createJob(
                cloudPulse, "Cloud Platform Intern", JobType.INTERNSHIP, "Hyderabad",
                6.0, "₹50,000/month (PPO 11 LPA)", 7.0, 0, "Computer Science,Information Technology,Electronics",
                "Linux, Docker, Python, Java, Networking",
                "6-month engineering internship working on telemetry pipelines and Kubernetes operators.",
                LocalDate.now().plusDays(21), JobStatus.OPEN, 10
        );
        JobListing job3 = createJob(
                finEdge, "Associate Data Engineer", JobType.PPO, "Mumbai",
                14.0, "14.00 LPA", 8.0, 0, "Computer Science,Information Technology",
                "SQL, Python, Java, Distributed Systems",
                "Build low-latency financial data pipelines and real-time risk scoring services.",
                LocalDate.now().plusDays(25), JobStatus.OPEN, 5
        );
        JobListing job4 = createJob(
                nexaCore, "Embedded & Automation Engineer", JobType.FULL_TIME, "Pune",
                8.5, "8.50 LPA", 6.5, 1, "Electronics,Mechanical,Computer Science",
                "C++, Embedded C, Python, Control Systems",
                "Develop firmware and control software for industrial robotic arms and AGVs.",
                LocalDate.now().plusDays(35), JobStatus.OPEN, 6
        );
        JobListing job5 = createJob(
                vertexDigital, "Full Stack Developer", JobType.FULL_TIME, "Chennai",
                9.5, "9.50 LPA", 7.0, 0, "ALL",
                "JavaScript, HTML, CSS, Java, Spring Boot",
                "Work with product designers and backend engineers to ship modern web experiences.",
                LocalDate.now().plusDays(18), JobStatus.OPEN, 7
        );
        JobListing job6 = createJob(
                techNova, "QA Automation Engineer", JobType.FULL_TIME, "Bengaluru",
                7.2, "7.20 LPA", 6.5, 0, "ALL",
                "Java, Selenium, JUnit, API Testing",
                "Build automated end-to-end test suites for enterprise web applications.",
                LocalDate.now().minusDays(2), JobStatus.CLOSED, 4
        );

        jobListingRepository.saveAll(List.of(job1, job2, job3, job4, job5, job6));

        // 5. Seed Sample Applications for Realistic Dashboards & Reports
        createApplication(priya, job3, ApplicationStatus.SELECTED,
                "Excited to contribute my Python and SQL pipeline experience.",
                "Outstanding technical & system design rounds. Offer letter issued.",
                LocalDateTime.now().minusDays(4));

        createApplication(aarav, job1, ApplicationStatus.INTERVIEW_SCHEDULED,
                "Built multiple Spring Boot + MySQL projects and eager to join TechNova.",
                "Cleared coding assessment. Final technical panel scheduled.",
                LocalDateTime.now().plusDays(3));

        createApplication(aarav, job5, ApplicationStatus.SHORTLISTED,
                "Strong full-stack fundamentals in Java and modern JS.",
                "Shortlisted for technical interview round 1.",
                null);

        createApplication(sneha, job1, ApplicationStatus.SELECTED,
                "Experienced with Spring Data JPA and REST API design.",
                "Selected for Backend Engineering cohort 2027.",
                LocalDateTime.now().minusDays(2));

        createApplication(rohan, job4, ApplicationStatus.UNDER_REVIEW,
                "Interested in embedded firmware and industrial automation.",
                "Resume forwarded to hardware engineering lead.",
                null);

        createApplication(vikram, job4, ApplicationStatus.APPLIED,
                "Solid CAD and automation background with Python scripting.",
                null,
                null);

        createApplication(priya, job1, ApplicationStatus.REJECTED,
                "Applying for backend engineering role.",
                "Candidate already accepted offer at FinEdge Analytics.",
                null);
    }

    private StudentProfile createStudent(
            String fullName, String email, String rawPassword,
            String rollNumber, String phone, String department, int gradYear,
            LocalDate dob, String gender, String address, String skills, String bio,
            double tenthPct, String tenthBoard, int tenthYear,
            double twelfthPct, String twelfthBoard, int twelfthYear,
            double cgpa, int sem, int activeBacklogs, int totalBacklogs,
            String degree, String specialization) {

        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setRole(Role.STUDENT);
        user.setEnabled(true);

        StudentProfile profile = new StudentProfile();
        profile.setUser(user);
        profile.setRollNumber(rollNumber);
        profile.setPhone(phone);
        profile.setDepartment(department);
        profile.setGraduationYear(gradYear);
        profile.setDateOfBirth(dob);
        profile.setGender(gender);
        profile.setAddress(address);
        profile.setSkills(skills);
        profile.setBio(bio);
        profile.setLinkedinUrl("https://linkedin.com/in/" + rollNumber.toLowerCase());
        profile.setGithubUrl("https://github.com/" + rollNumber.toLowerCase());

        AcademicDetails ac = new AcademicDetails();
        ac.setStudentProfile(profile);
        ac.setTenthPercentage(tenthPct);
        ac.setTenthBoard(tenthBoard);
        ac.setTenthPassingYear(tenthYear);
        ac.setTwelfthPercentage(twelfthPct);
        ac.setTwelfthBoard(twelfthBoard);
        ac.setTwelfthPassingYear(twelfthYear);
        ac.setCgpa(cgpa);
        ac.setCurrentSemester(sem);
        ac.setActiveBacklogs(activeBacklogs);
        ac.setTotalBacklogs(totalBacklogs);
        ac.setDegree(degree);
        ac.setSpecialization(specialization);

        profile.setAcademicDetails(ac);
        user.setStudentProfile(profile);
        userRepository.save(user);
        return profile;
    }

    private Company createCompany(
            String name, String industry, String website, String location,
            String hrName, String hrEmail, String hrPhone, String description) {
        Company c = new Company();
        c.setName(name);
        c.setIndustry(industry);
        c.setWebsite(website);
        c.setLocation(location);
        c.setHrName(hrName);
        c.setHrEmail(hrEmail);
        c.setHrPhone(hrPhone);
        c.setDescription(description);
        return c;
    }

    private JobListing createJob(
            Company company, String title, JobType roleType, String location,
            double packageLpa, String salaryDisplay, double minCgpa, int maxBacklogs,
            String eligibleDepts, String skills, String description,
            LocalDate deadline, JobStatus status, int openings) {
        JobListing job = new JobListing();
        job.setCompany(company);
        job.setTitle(title);
        job.setRoleType(roleType);
        job.setLocation(location);
        job.setPackageLpa(packageLpa);
        job.setSalaryDisplay(salaryDisplay);
        job.setMinCgpa(minCgpa);
        job.setMaxActiveBacklogs(maxBacklogs);
        job.setEligibleDepartments(eligibleDepts);
        job.setRequiredSkills(skills);
        job.setDescription(description);
        job.setApplicationDeadline(deadline);
        job.setStatus(status);
        job.setOpenings(openings);
        return job;
    }

    private void createApplication(
            StudentProfile student, JobListing job, ApplicationStatus status,
            String coverNote, String remarks, LocalDateTime interviewDate) {
        JobApplication app = new JobApplication();
        app.setStudentProfile(student);
        app.setJobListing(job);
        app.setStatus(status);
        app.setCoverNote(coverNote);
        app.setAdminRemarks(remarks);
        app.setInterviewDate(interviewDate);
        jobApplicationRepository.save(app);
    }
}
