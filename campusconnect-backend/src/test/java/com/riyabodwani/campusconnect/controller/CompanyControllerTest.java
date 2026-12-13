package com.riyabodwani.campusconnect.controller;

import com.riyabodwani.campusconnect.entity.Company;
import com.riyabodwani.campusconnect.entity.Recruiter;
import com.riyabodwani.campusconnect.repository.ApplicationRepository;
import com.riyabodwani.campusconnect.repository.CompanyRepository;
import com.riyabodwani.campusconnect.repository.PlacementDriveRepository;
import com.riyabodwani.campusconnect.repository.RecruiterRepository;
import com.riyabodwani.campusconnect.util.JwtUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
public class CompanyControllerTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private PlacementDriveRepository placementDriveRepository;

    @Autowired
    private RecruiterRepository recruiterRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    private String studentToken;
    private String recruiterToken;
    private String otherRecruiterToken;
    private Company companyA;
    private Company companyB;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        cleanUp();

        companyA = companyRepository.save(new Company(
                "Acme Global", "Logistics", "https://acme.example.com",
                "contact@acme.example.com", "9876543210", "Chennai", "Global logistics solutions"));
        companyB = companyRepository.save(new Company(
                "Beta Corp", "Fintech", "https://beta.example.com",
                "hr@beta.example.com", "9876543211", "Mumbai", "Fintech solutions"));

        Recruiter recruiterA = recruiterRepository.save(new Recruiter(
                "Acme HR", "hr@acme.example.com", passwordEncoder.encode("Secret123!"), "9876543210", companyA));
        Recruiter recruiterB = recruiterRepository.save(new Recruiter(
                "Beta HR", "hr@beta.example.com", passwordEncoder.encode("Secret123!"), "9876543211", companyB));

        studentToken = jwtUtil.generateToken("student@example.com", 1L, "STUDENT");
        recruiterToken = jwtUtil.generateRecruiterToken(recruiterA.getEmail(), recruiterA.getId());
        otherRecruiterToken = jwtUtil.generateRecruiterToken(recruiterB.getEmail(), recruiterB.getId());
    }

    @AfterEach
    void cleanUp() {
        applicationRepository.deleteAll();
        placementDriveRepository.deleteAll();
        recruiterRepository.deleteAll();
        companyRepository.deleteAll();
    }

    @Test
    void testGetCompaniesAndDtoAudit_Success() throws Exception {
        mockMvc.perform(get("/companies")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(get("/companies/" + companyA.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(companyA.getId()))
                .andExpect(jsonPath("$.name").value("Acme Global"))
                .andExpect(jsonPath("$.industry").value("Logistics"))
                .andExpect(jsonPath("$.website").value("https://acme.example.com"))
                .andExpect(jsonPath("$.contactEmail").value("contact@acme.example.com"))
                .andExpect(jsonPath("$.contactPhone").value("9876543210"))
                .andExpect(jsonPath("$.location").value("Chennai"))
                .andExpect(jsonPath("$.description").value("Global logistics solutions"))
                .andExpect(jsonPath("$.recruiters").doesNotExist())
                .andExpect(jsonPath("$.placementDrives").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void testGetCompanyById_NotFound_Returns404() throws Exception {
        mockMvc.perform(get("/companies/999999")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void testUpdateCompany_AsOwningRecruiter_Returns200() throws Exception {
        String updatePayload = "{\"name\":\"Acme Global Updated\",\"industry\":\"Logistics\",\"website\":\"https://acme.example.com\",\"contactEmail\":\"contact@acme.example.com\",\"contactPhone\":\"9876543210\",\"location\":\"Hyderabad\",\"description\":\"Updated logistics\"}";

        mockMvc.perform(put("/companies/" + companyA.getId())
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Acme Global Updated"))
                .andExpect(jsonPath("$.location").value("Hyderabad"));
    }

    @Test
    void testUpdateCompany_AsStudentOrCrossCompanyRecruiter_Returns403() throws Exception {
        String updatePayload = "{\"name\":\"Hijacked Company\",\"industry\":\"Tech\"}";

        mockMvc.perform(put("/companies/" + companyA.getId())
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/companies/" + companyA.getId())
                        .header("Authorization", "Bearer " + otherRecruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isForbidden());
    }

    @Test
    void testCreateAndDeleteCompany_BlockedForStudentsAndRecruiters_Returns403() throws Exception {
        String payload = "{\"name\":\"Unauthorized Co\",\"industry\":\"Software\"}";

        mockMvc.perform(post("/companies")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/companies")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/companies/" + companyA.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/companies/" + companyA.getId())
                        .header("Authorization", "Bearer " + recruiterToken))
                .andExpect(status().isForbidden());
    }
}
