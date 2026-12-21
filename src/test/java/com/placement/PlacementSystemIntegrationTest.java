package com.placement;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PlacementSystemIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void unauthenticatedRequestsShouldReturn401() throws Exception {
        mockMvc.perform(get("/api/student/dashboard"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/admin/dashboard"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void studentRegistrationLoginProfileAcademicsResumeAndJobApplicationFlow() throws Exception {
        // 1. Validation error on invalid registration
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "A",
                                  "email": "not-an-email",
                                  "password": "123",
                                  "rollNumber": "",
                                  "department": "Computer Science",
                                  "graduationYear": 2027
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isMap());

        // 2. Successful student registration
        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Kiran Rao",
                                  "email": "kiran.test@student.edu",
                                  "password": "Password@123",
                                  "rollNumber": "CS2023999",
                                  "department": "Computer Science",
                                  "graduationYear": 2027,
                                  "phone": "+91 9876501234"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.authenticated").value(true))
                .andReturn();

        MockHttpSession studentSession = (MockHttpSession) regResult.getRequest().getSession(false);

        // 3. Student cannot access admin endpoints (403)
        mockMvc.perform(get("/api/admin/dashboard").session(studentSession))
                .andExpect(status().isForbidden());

        // 4. Update academic details (CGPA 8.6, 0 active backlogs)
        mockMvc.perform(put("/api/student/academics")
                        .session(studentSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tenthPercentage": 92.0,
                                  "tenthBoard": "CBSE",
                                  "tenthPassingYear": 2021,
                                  "twelfthPercentage": 90.5,
                                  "twelfthBoard": "CBSE",
                                  "twelfthPassingYear": 2023,
                                  "cgpa": 8.6,
                                  "currentSemester": 7,
                                  "activeBacklogs": 0,
                                  "totalBacklogs": 0,
                                  "degree": "B.Tech",
                                  "specialization": "Computer Science"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.academics.cgpa").value(8.6));

        // 5. Update profile
        mockMvc.perform(put("/api/student/profile")
                        .session(studentSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Kiran Rao",
                                  "rollNumber": "CS2023999",
                                  "phone": "+91 9876501234",
                                  "department": "Computer Science",
                                  "graduationYear": 2027,
                                  "skills": "Java, Spring Boot, MySQL",
                                  "bio": "Backend engineer"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.skills").value("Java, Spring Boot, MySQL"));

        // 6. Upload, download, and delete resume
        MockMultipartFile pdf = new MockMultipartFile(
                "file",
                "kiran_resume.pdf",
                "application/pdf",
                "%PDF-1.4 sample resume content".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/api/student/resume").file(pdf).session(studentSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasResume").value(true))
                .andExpect(jsonPath("$.resumeOriginalName").value("kiran_resume.pdf"));

        mockMvc.perform(get("/api/student/resume").session(studentSession))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("kiran_resume.pdf")));

        // 7. Browse eligible jobs & apply to first open eligible job
        MvcResult jobsResult = mockMvc.perform(get("/api/jobs?eligibleOnly=true").session(studentSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))))
                .andReturn();

        String jobsJson = jobsResult.getResponse().getContentAsString();
        long jobId = JsonPath.<Number>read(jobsJson, "$[0].id").longValue();

        MvcResult applyResult = mockMvc.perform(post("/api/applications")
                        .session(studentSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":" + jobId + ",\"coverNote\":\"Excited to apply!\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("APPLIED"))
                .andReturn();

        String appJson = applyResult.getResponse().getContentAsString();
        long appId = JsonPath.<Number>read(appJson, "$.id").longValue();

        // 8. Duplicate apply blocked with 409
        mockMvc.perform(post("/api/applications")
                        .session(studentSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":" + jobId + ",\"coverNote\":\"Second attempt\"}"))
                .andExpect(status().isConflict());

        // 9. Withdraw application
        mockMvc.perform(put("/api/applications/" + appId + "/withdraw").session(studentSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("WITHDRAWN"));
    }

    @Test
    void adminCanManageCompaniesJobsApplicationsAndExportReports() throws Exception {
        // 1. Login as seeded Admin
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "admin@placement.edu",
                                  "password": "Admin@123",
                                  "expectedRole": "ADMIN"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andReturn();

        MockHttpSession adminSession = (MockHttpSession) loginResult.getRequest().getSession(false);

        // 2. Admin cannot hit student-only endpoint (403)
        mockMvc.perform(get("/api/student/dashboard").session(adminSession))
                .andExpect(status().isForbidden());

        // 3. Create a company
        MvcResult companyRes = mockMvc.perform(post("/api/admin/companies")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Apex Cloud Labs",
                                  "industry": "Cloud Computing",
                                  "location": "Bengaluru",
                                  "website": "https://apexcloud.example.com",
                                  "hrName": "Neha Kapoor",
                                  "hrEmail": "hr@apexcloud.example.com"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Apex Cloud Labs"))
                .andReturn();

        long companyId = JsonPath.<Number>read(companyRes.getResponse().getContentAsString(), "$.id").longValue();

        // 4. Create a job for that company
        mockMvc.perform(post("/api/admin/jobs")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "companyId": %d,
                                  "title": "Platform Engineer",
                                  "roleType": "FULL_TIME",
                                  "location": "Bengaluru",
                                  "packageLpa": 15.0,
                                  "salaryDisplay": "15.00 LPA",
                                  "minCgpa": 7.5,
                                  "maxActiveBacklogs": 0,
                                  "eligibleDepartments": "Computer Science,Information Technology",
                                  "requiredSkills": "Java, Kubernetes",
                                  "description": "Build resilient cloud services.",
                                  "applicationDeadline": "2027-06-30",
                                  "openings": 4
                                }
                                """.formatted(companyId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Platform Engineer"));

        // 5. Fetch reports & CSV export
        mockMvc.perform(get("/api/admin/reports").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStudents").value(greaterThanOrEqualTo(5)))
                .andExpect(jsonPath("$.departmentStats").isArray())
                .andExpect(jsonPath("$.companyStats").isArray());

        mockMvc.perform(get("/api/admin/reports/export.csv").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Roll Number,Full Name,Email,Department")));

        // 6. Update a seeded application status and verify students directory
        MvcResult appsRes = mockMvc.perform(get("/api/admin/applications").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))))
                .andReturn();
        long firstAppId = JsonPath.<Number>read(appsRes.getResponse().getContentAsString(), "$[0].id").longValue();

        mockMvc.perform(put("/api/admin/applications/" + firstAppId + "/status")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "SHORTLISTED",
                                  "adminRemarks": "Moved to technical interview round"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SHORTLISTED"));

        mockMvc.perform(get("/api/admin/students?q=Aarav").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].fullName").value("Aarav Sharma"));
    }

    @Test
    void staticFrontendAssetsAndSeededStudentEligibilityWork() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/css/styles.css"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/js/app.js"))
                .andExpect(status().isOk());

        // Seeded student with 1 active backlog & CGPA 7.40
        MvcResult rohanLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "rohan@student.edu",
                                  "password": "Student@123",
                                  "expectedRole": "STUDENT"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession rohanSession = (MockHttpSession) rohanLogin.getRequest().getSession(false);

        mockMvc.perform(get("/api/student/dashboard").session(rohanSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rollNumber").value("EC2023029"));

        // Find FinEdge job (requires CGPA >= 8.0 and 0 active backlogs) and verify apply fails with 400
        MvcResult jobsRes = mockMvc.perform(get("/api/jobs").queryParam("q", "Associate Data Engineer").session(rohanSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eligible").value(false))
                .andReturn();

        long ineligibleJobId = JsonPath.<Number>read(jobsRes.getResponse().getContentAsString(), "$[0].id").longValue();

        mockMvc.perform(post("/api/applications")
                        .session(rohanSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":" + ineligibleJobId + ",\"coverNote\":\"Please consider\"}"))
                .andExpect(status().isBadRequest());
    }
}
