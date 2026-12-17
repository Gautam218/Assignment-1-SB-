package com.devconnect.DevConnect;

import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class DevConnectIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private DeveloperRepository developerRepository;

    @Autowired
    private SkillRepository skillRepository;

    @BeforeEach
    void cleanDatabase() {
        projectRepository.deleteAll();
        developerRepository.deleteAll();
        skillRepository.deleteAll();
    }

    @Test
    void healthAndStatusEndpointsReturnOk() throws Exception {
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("LIVE")));

        mockMvc.perform(get("/api/v1/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.Service").value("DevConnect"))
                .andExpect(jsonPath("$.Status").value("Running"));
    }

    @Test
    void developerModuleEndToEndCrudSearchPutPatchAndErrorHandling() throws Exception {
        // Empty collection returns 204 No Content
        mockMvc.perform(get("/api/v1/developers"))
                .andExpect(status().isNoContent());

        // 1. Create Developer 1
        String alicePayload = """
                {
                  "name": "Alice Sharma",
                  "email": "alice@devconnect.io",
                  "phoneNumber": "+91-9876543210",
                  "bio": "Backend Java developer",
                  "city": "Bengaluru",
                  "yearsOfExperience": 4.5,
                  "gitHubUrl": "alice-sharma",
                  "linkedInUrl": "https://linkedin.com/in/alice-sharma",
                  "skills": ["Java", "Spring Boot", "PostgreSQL"]
                }
                """;

        MvcResult createResult = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(alicePayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Alice Sharma"))
                .andExpect(jsonPath("$.email").value("alice@devconnect.io"))
                .andExpect(jsonPath("$.phoneNumber").value("+91-9876543210"))
                .andExpect(jsonPath("$.city").value("Bengaluru"))
                .andExpect(jsonPath("$.githubUrl").value("alice-sharma"))
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "PostgreSQL", "Spring Boot")))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.ownedProjects").doesNotExist())
                .andExpect(jsonPath("$.enrolledProjects").doesNotExist())
                .andReturn();

        JsonNode createdNode = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long aliceId = createdNode.get("id").asLong();
        String originalCreatedAt = createdNode.get("createdAt").asString();

        // Verify persistence in repository
        Developer persistedAlice = developerRepository.findById(aliceId).orElseThrow();
        assertEquals("Alice Sharma", persistedAlice.getName());
        LocalDateTime persistedCreatedAt = persistedAlice.getCreatedAt();
        assertNotNull(persistedCreatedAt);

        // 2. Duplicate email -> 409 Conflict
        String duplicateEmailPayload = """
                {
                  "name": "Alice Duplicate",
                  "email": "alice@devconnect.io",
                  "phoneNumber": "+91-9000000000",
                  "bio": "Duplicate email check",
                  "yearsOfExperience": 2.0
                }
                """;
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateEmailPayload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message", containsString("Email")));

        // 3. Invalid validation payload -> 400 Bad Request
        String invalidPayload = """
                {
                  "name": "A",
                  "email": "bad-email",
                  "phoneNumber": "bad",
                  "bio": "",
                  "yearsOfExperience": -2
                }
                """;
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.email").isNotEmpty())
                .andExpect(jsonPath("$.errors.yearsOfExperience").isNotEmpty());

        // 4. Create Developer 2
        String bobPayload = """
                {
                  "name": "Bob Verma",
                  "email": "bob@devconnect.io",
                  "phoneNumber": "+91-9123456789",
                  "bio": "Frontend React developer",
                  "city": "Pune",
                  "yearsOfExperience": 3.0,
                  "skills": ["React", "TypeScript"]
                }
                """;
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bobPayload))
                .andExpect(status().isCreated());

        // 5. Get all developers -> 200 OK
        mockMvc.perform(get("/api/v1/developers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        // 6. Get developer by ID -> 200 OK and 404 Not Found
        mockMvc.perform(get("/api/v1/developers/{id}", aliceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(aliceId))
                .andExpect(jsonPath("$.name").value("Alice Sharma"));

        mockMvc.perform(get("/api/v1/developers/{id}", 99999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        // 7. Search developers by skill (matching case-insensitive & non-matching)
        mockMvc.perform(get("/api/v1/developers/search").param("skill", "java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(aliceId));

        mockMvc.perform(get("/api/v1/developers/search").param("skill", "COBOL"))
                .andExpect(status().isNoContent());

        // 8. PUT full replacement preserves id & createdAt
        Thread.sleep(15);
        String putPayload = """
                {
                  "name": "Alice Replaced",
                  "email": "alice@devconnect.io",
                  "phoneNumber": "+91-9876543210",
                  "bio": "Senior Java Architect",
                  "city": "Hyderabad",
                  "yearsOfExperience": 6.0,
                  "gitHubUrl": "alice-sharma-new",
                  "linkedInUrl": "https://linkedin.com/in/alice-sharma",
                  "skills": ["Java", "Docker"]
                }
                """;
        MvcResult putResult = mockMvc.perform(put("/api/v1/developers/{id}", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(aliceId))
                .andExpect(jsonPath("$.name").value("Alice Replaced"))
                .andExpect(jsonPath("$.city").value("Hyderabad"))
                .andExpect(jsonPath("$.yearsOfExperience").value(6.0))
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Docker", "Java")))
                .andReturn();

        JsonNode putNode = objectMapper.readTree(putResult.getResponse().getContentAsString());
        assertEquals(
                LocalDateTime.parse(originalCreatedAt).truncatedTo(ChronoUnit.MILLIS),
                LocalDateTime.parse(putNode.get("createdAt").asString()).truncatedTo(ChronoUnit.MILLIS)
        );
        assertTrue(LocalDateTime.parse(putNode.get("updatedAt").asString())
                .isAfter(LocalDateTime.parse(originalCreatedAt)));

        // 9. PATCH partial update leaves untouched fields unchanged
        MvcResult patchResult = mockMvc.perform(patch("/api/v1/developers/{id}", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "bio": "Principal Platform Engineer"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(aliceId))
                .andExpect(jsonPath("$.name").value("Alice Replaced"))
                .andExpect(jsonPath("$.email").value("alice@devconnect.io"))
                .andExpect(jsonPath("$.city").value("Hyderabad"))
                .andExpect(jsonPath("$.bio").value("Principal Platform Engineer"))
                .andExpect(jsonPath("$.yearsOfExperience").value(6.0))
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Docker", "Java")))
                .andReturn();

        JsonNode patchNode = objectMapper.readTree(patchResult.getResponse().getContentAsString());
        assertEquals(
                LocalDateTime.parse(originalCreatedAt).truncatedTo(ChronoUnit.MILLIS),
                LocalDateTime.parse(patchNode.get("createdAt").asString()).truncatedTo(ChronoUnit.MILLIS)
        );

        // 10. PATCH explicit null on optional field clears it; explicit null on required field returns 400
        mockMvc.perform(patch("/api/v1/developers/{id}", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"city\": null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city").value(nullValue()))
                .andExpect(jsonPath("$.name").value("Alice Replaced"));

        mockMvc.perform(patch("/api/v1/developers/{id}", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // 11. PUT/PATCH on missing ID -> 404 Not Found
        mockMvc.perform(put("/api/v1/developers/{id}", 99999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putPayload))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/v1/developers/{id}", 99999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bio\": \"Missing\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void projectModuleEndToEndCrudSearchBySkillByDeveloperPutPatchAndErrorHandling() throws Exception {
        // Create 3 developers
        long aliceId = createDeveloper("Alice", "alice.p@devconnect.io", "+91-9800000001");
        long bobId = createDeveloper("Bob", "bob.p@devconnect.io", "+91-9800000002");
        long charlieId = createDeveloper("Charlie", "charlie.p@devconnect.io", "+91-9800000003");

        // Empty project list returns 204
        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isNoContent());

        // 1. Create Project (owner=Alice, memberIds=[Alice, Bob] to verify owner+member deduplication)
        String createProjectJson = """
                {
                  "title": "DevConnect Hub",
                  "description": "Open-source collaboration platform",
                  "status": "OPEN",
                  "ownerId": %d,
                  "memberIds": [%d, %d],
                  "skills": ["Java", "Spring Boot", "PostgreSQL"]
                }
                """.formatted(aliceId, aliceId, bobId);

        MvcResult createdResult = mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProjectJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title").value("DevConnect Hub"))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.owner.id").value(aliceId))
                .andExpect(jsonPath("$.owner.ownedProjects").doesNotExist())
                .andExpect(jsonPath("$.members", hasSize(2)))
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "PostgreSQL", "Spring Boot")))
                .andReturn();

        JsonNode createdProjectNode = objectMapper.readTree(createdResult.getResponse().getContentAsString());
        long projectId = createdProjectNode.get("id").asLong();
        String originalCreatedAt = createdProjectNode.get("createdAt").asString();

        // Verify persistence in ProjectRepository
        Project persistedProject = projectRepository.findById(projectId).orElseThrow();
        assertEquals("DevConnect Hub", persistedProject.getTitle());

        // 2. Duplicate project title for same owner -> 409 Conflict
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProjectJson))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // 3. Create project with unknown owner -> 404 Not Found
        String missingOwnerJson = """
                {
                  "title": "Missing Owner Project",
                  "description": "Should fail",
                  "ownerId": 99999
                }
                """;
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(missingOwnerJson))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        // 4. Get all & get by ID & missing ID
        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/v1/projects/{id}", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(projectId));

        mockMvc.perform(get("/api/v1/projects/{id}", 99999))
                .andExpect(status().isNotFound());

        // 5. Search projects by skill (match & non-match)
        mockMvc.perform(get("/api/v1/projects/search").param("skill", "spring boot"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(projectId));

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "Rust"))
                .andExpect(status().isNoContent());

        // 6. Get projects by Developer ID (owner Alice, contributor Bob, no projects Charlie, unknown 99999)
        mockMvc.perform(get("/api/v1/projects/developer/{developerId}", aliceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(projectId));

        mockMvc.perform(get("/api/v1/projects/developer/{developerId}", bobId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(projectId));

        mockMvc.perform(get("/api/v1/projects/developer/{developerId}", charlieId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/projects/developer/{developerId}", 99999))
                .andExpect(status().isNotFound());

        // 7. PUT full replacement (swap member from Bob to Charlie, change skills)
        Thread.sleep(15);
        String putProjectJson = """
                {
                  "title": "DevConnect Hub v2",
                  "description": "Updated collaboration platform",
                  "status": "IN_PROGRESS",
                  "ownerId": %d,
                  "memberIds": [%d],
                  "skills": ["Java", "React"]
                }
                """.formatted(aliceId, charlieId);

        MvcResult putProjectResult = mockMvc.perform(put("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putProjectJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(projectId))
                .andExpect(jsonPath("$.title").value("DevConnect Hub v2"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.members", hasSize(2)))
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "React")))
                .andReturn();

        JsonNode putProjectNode = objectMapper.readTree(putProjectResult.getResponse().getContentAsString());
        assertEquals(
                LocalDateTime.parse(originalCreatedAt).truncatedTo(ChronoUnit.MILLIS),
                LocalDateTime.parse(putProjectNode.get("createdAt").asString()).truncatedTo(ChronoUnit.MILLIS)
        );
        assertTrue(LocalDateTime.parse(putProjectNode.get("updatedAt").asString())
                .isAfter(LocalDateTime.parse(originalCreatedAt)));

        // Verify Bob no longer belongs to project after PUT, and Charlie does
        mockMvc.perform(get("/api/v1/projects/developer/{developerId}", bobId))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/projects/developer/{developerId}", charlieId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // 8. PATCH partial update (only status updated; title, description, owner, members, skills preserved)
        MvcResult patchProjectResult = mockMvc.perform(patch("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"COMPLETED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(projectId))
                .andExpect(jsonPath("$.title").value("DevConnect Hub v2"))
                .andExpect(jsonPath("$.description").value("Updated collaboration platform"))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.members", hasSize(2)))
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "React")))
                .andReturn();

        JsonNode patchProjectNode = objectMapper.readTree(patchProjectResult.getResponse().getContentAsString());
        assertEquals(
                LocalDateTime.parse(originalCreatedAt).truncatedTo(ChronoUnit.MILLIS),
                LocalDateTime.parse(patchProjectNode.get("createdAt").asString()).truncatedTo(ChronoUnit.MILLIS)
        );

        // 9. PATCH explicit null on required field -> 400 Bad Request
        mockMvc.perform(patch("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    private long createDeveloper(String name, String email, String phone) throws Exception {
        String json = """
                {
                  "name": "%s",
                  "email": "%s",
                  "phoneNumber": "%s",
                  "bio": "Developer bio for testing",
                  "yearsOfExperience": 3.0,
                  "skills": ["Java"]
                }
                """.formatted(name, email, phone);
        MvcResult result = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
}
