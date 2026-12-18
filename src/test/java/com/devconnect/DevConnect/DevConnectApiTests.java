package com.devconnect.DevConnect;

import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class DevConnectApiTests {

    @LocalServerPort
    private int port;
    @Autowired
    private ObjectMapper mapper;
    @Autowired
    private DeveloperRepository developers;
    @Autowired
    private ProjectRepository projects;
    @Autowired
    private SkillRepository skills;
    @Autowired
    private JdbcTemplate jdbc;

    private final HttpClient client = HttpClient.newHttpClient();
    private Long javaSkillId;
    private Long sqlSkillId;

    private record Result(int status, JsonNode body, String location) {
    }

    @BeforeEach
    void prepareDatabase() {
        projects.deleteAll();
        developers.deleteAll();
        skills.deleteAll();
        javaSkillId = skills.saveAndFlush(new Skill("Java", "Language")).getSkillId();
        sqlSkillId = skills.saveAndFlush(new Skill("SQL", "Database")).getSkillId();
    }

    private Result call(String method, String path, Object body) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
        if (body == null) {
            request.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            request.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)));
        }
        HttpResponse<String> response = client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        return new Result(response.statusCode(), mapper.readTree(response.body()),
                response.headers().firstValue("Location").orElse(""));
    }

    private Map<String, Object> developerBody(String label, List<Long> skillIds) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", label);
        body.put("email", label.toLowerCase() + "@example.com");
        body.put("phoneNumber", "phone-" + label);
        body.put("bio", "Learning Spring Boot");
        body.put("city", "Delhi");
        body.put("yearsOfExperience", 1.5);
        body.put("skillIds", skillIds);
        return body;
    }

    private JsonNode createDeveloper(String label, List<Long> skillIds) throws Exception {
        Result result = call("POST", "/api/v1/developers", developerBody(label, skillIds));
        assertThat(result.status()).as(result.body().toString()).isEqualTo(201);
        assertThat(result.location()).isEqualTo("/api/v1/developers/" + result.body().get("developerId").asLong());
        return result.body();
    }

    private Map<String, Object> projectBody(String title, Long ownerId, List<Map<String, Object>> members) {
        return new LinkedHashMap<>(Map.of("title", title, "description", "A class project",
                "status", "OPEN", "ownerId", ownerId, "members", members));
    }

    private JsonNode createProject(String title, Long ownerId, List<Map<String, Object>> members) throws Exception {
        Result result = call("POST", "/api/v1/projects", projectBody(title, ownerId, members));
        assertThat(result.status()).as(result.body().toString()).isEqualTo(201);
        assertThat(result.location()).isEqualTo("/api/v1/projects/" + result.body().get("projectId").asLong());
        return result.body();
    }

    private Map<String, Object> member(Long id, String role) {
        return Map.of("developerId", id, "memberRole", role);
    }

    @Test
    void emptyListsAndSearchesAreArraysAndUnknownIdsAre404() throws Exception {
        for (String path : List.of("/api/v1/developers", "/api/v1/projects",
                "/api/v1/developers/search?skill=Rust", "/api/v1/projects/search?skill=Rust")) {
            Result result = call("GET", path, null);
            assertThat(result.status()).isEqualTo(200);
            assertThat(result.body().isArray()).isTrue();
            assertThat(result.body().size()).isZero();
        }
        for (String path : List.of("/api/v1/developers/999999", "/api/v1/projects/999999",
                "/api/v1/projects/developer/999999")) {
            assertThat(call("GET", path, null).status()).isEqualTo(404);
        }
    }

    @Test
    void developerCreateListAndGetUseBoundedResponseDtos() throws Exception {
        JsonNode developer = createDeveloper("Alice", List.of(javaSkillId, sqlSkillId));
        long id = developer.get("developerId").asLong();
        assertThat(call("GET", "/api/v1/developers/" + id, null).body()).isEqualTo(developer);
        assertThat(call("GET", "/api/v1/developers", null).body().size()).isEqualTo(1);
        assertThat(developer.get("skills").size()).isEqualTo(2);
        assertThat(developer.get("createdAt").asText()).isNotBlank();
        Set<String> fields = new HashSet<>();
        developer.propertyNames().forEach(fields::add);
        assertThat(fields).containsExactlyInAnyOrder("developerId", "name", "email", "phoneNumber", "bio", "city",
                "yearsOfExperience", "gitHubUrl", "linkedInUrl", "skills", "createdAt", "updatedAt");
        assertThat(developer.get("skills").get(0).has("developers")).isFalse();
        assertThat(developers.findById(id).orElseThrow().getName()).isEqualTo("Alice");
    }

    @Test
    void developerPutReplacesOptionalValuesAndPreservesIdentityAndCreationTime() throws Exception {
        JsonNode original = createDeveloper("Alice", List.of(javaSkillId));
        long id = original.get("developerId").asLong();
        Map<String, Object> replacement = developerBody("AliceUpdated", List.of(sqlSkillId));
        replacement.remove("city");
        replacement.remove("yearsOfExperience");
        Result result = call("PUT", "/api/v1/developers/" + id, replacement);
        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().get("developerId")).isEqualTo(original.get("developerId"));
        assertThat(result.body().get("createdAt")).isEqualTo(original.get("createdAt"));
        assertThat(result.body().get("city").isNull()).isTrue();
        assertThat(result.body().get("yearsOfExperience").isNull()).isTrue();
        assertThat(result.body().get("skills").get(0).get("skillId").asLong()).isEqualTo(sqlSkillId);
        assertThat(call("GET", "/api/v1/developers/" + id, null).body()).isEqualTo(result.body());
    }

    @Test
    void developerPatchPreservesOmittedFieldsAndClearsExplicitOptionalNulls() throws Exception {
        JsonNode original = createDeveloper("Alice", List.of(javaSkillId));
        long id = original.get("developerId").asLong();
        Map<String, Object> patch = new HashMap<>();
        patch.put("city", null);
        patch.put("bio", "Updated bio");
        Result result = call("PATCH", "/api/v1/developers/" + id, patch);
        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().get("city").isNull()).isTrue();
        assertThat(result.body().get("bio").asText()).isEqualTo("Updated bio");
        for (String field : List.of("developerId", "name", "email", "phoneNumber", "skills", "createdAt")) {
            assertThat(result.body().get(field)).as(field).isEqualTo(original.get(field));
        }
        assertThat(call("PATCH", "/api/v1/developers/" + id, Map.of("skillIds", List.of()))
                .body().get("skills").size()).isZero();
    }

    @Test
    void developerRequiredNullsInvalidRelationsAndServerFieldsAreRejectedWithoutChangingData() throws Exception {
        JsonNode original = createDeveloper("Alice", List.of(javaSkillId));
        String path = "/api/v1/developers/" + original.get("developerId").asLong();
        for (String field : List.of("name", "email", "phoneNumber", "bio", "skillIds")) {
            Map<String, Object> patch = new HashMap<>();
            patch.put(field, null);
            assertThat(call("PATCH", path, patch).status()).as(field).isEqualTo(400);
        }
        assertThat(call("PATCH", path, Map.of("skillIds", List.of(999999))).status()).isEqualTo(404);
        assertThat(call("PATCH", path, Map.of("skillIds", List.of(javaSkillId, javaSkillId))).status()).isEqualTo(400);
        for (String field : List.of("developerId", "createdAt", "unknownField")) {
            assertThat(call("PATCH", path, Map.of(field, 123)).status()).as(field).isEqualTo(400);
        }
        assertThat(call("GET", path, null).body()).isEqualTo(original);
    }

    @Test
    void duplicateDeveloperEmailPhoneAndProfileUrlsReturn409AndUpdatesRollBack() throws Exception {
        Map<String, Object> first = developerBody("Alice", List.of());
        first.put("gitHubUrl", "https://github.com/alice-example");
        first.put("linkedInUrl", "https://www.linkedin.com/in/alice-example");
        assertThat(call("POST", "/api/v1/developers", first).status()).isEqualTo(201);
        JsonNode second = createDeveloper("Bob", List.of());
        String path = "/api/v1/developers/" + second.get("developerId").asLong();
        for (String field : List.of("email", "phoneNumber", "gitHubUrl", "linkedInUrl")) {
            Map<String, Object> duplicate = developerBody("Charlie", List.of());
            duplicate.put(field, first.get(field));
            assertThat(call("POST", "/api/v1/developers", duplicate).status()).as(field).isEqualTo(409);
            assertThat(call("PATCH", path, Map.of("name", "Should roll back", field, first.get(field))).status())
                    .as(field).isEqualTo(409);
            assertThat(call("GET", path, null).body()).isEqualTo(second);
        }
        Map<String, Object> caseDuplicate = developerBody("Charlie", List.of());
        caseDuplicate.put("email", "ALICE@EXAMPLE.COM");
        assertThat(call("POST", "/api/v1/developers", caseDuplicate).status()).isEqualTo(409);
    }

    @Test
    void developerSearchIsCaseInsensitiveAndMatchesActualSkills() throws Exception {
        JsonNode alice = createDeveloper("Alice", List.of(javaSkillId, sqlSkillId));
        createDeveloper("Bob", List.of(sqlSkillId));
        Result result = call("GET", "/api/v1/developers/search?skill=jAvA", null);
        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().size()).isEqualTo(1);
        assertThat(result.body().get(0)).isEqualTo(alice);
        assertThat(call("GET", "/api/v1/developers/search?skill=SQL", null).body().size()).isEqualTo(2);
    }

    @Test
    void projectCreateListAndGetReturnOwnerAndMemberSummaries() throws Exception {
        long owner = createDeveloper("Alice", List.of(javaSkillId)).get("developerId").asLong();
        long member = createDeveloper("Bob", List.of(sqlSkillId)).get("developerId").asLong();
        JsonNode project = createProject("DevConnect", owner, List.of(member(member, "CONTRIBUTOR")));
        long id = project.get("projectId").asLong();
        assertThat(call("GET", "/api/v1/projects/" + id, null).body()).isEqualTo(project);
        assertThat(call("GET", "/api/v1/projects", null).body().size()).isEqualTo(1);
        assertThat(project.get("owner").get("developerId").asLong()).isEqualTo(owner);
        assertThat(project.get("owner").size()).isEqualTo(2);
        assertThat(project.get("members").get(0).get("developerId").asLong()).isEqualTo(member);
        assertThat(project.get("members").get(0).get("joinedAt").asText()).isNotBlank();
        assertThat(project.get("members").get(0).has("project")).isFalse();
    }

    @Test
    void projectPutReplacesFieldsOwnerAndMembersButKeepsCreationTime() throws Exception {
        long alice = createDeveloper("Alice", List.of()).get("developerId").asLong();
        long bob = createDeveloper("Bob", List.of()).get("developerId").asLong();
        JsonNode original = createProject("Before", alice, List.of(member(bob, "CONTRIBUTOR")));
        long id = original.get("projectId").asLong();
        Map<String, Object> replacement = projectBody("After", bob, List.of(member(alice, "MENTOR")));
        replacement.put("status", "IN_PROGRESS");
        replacement.put("description", "Replacement description");
        Result result = call("PUT", "/api/v1/projects/" + id, replacement);
        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().get("createdAt")).isEqualTo(original.get("createdAt"));
        assertThat(result.body().get("projectId")).isEqualTo(original.get("projectId"));
        assertThat(result.body().get("owner").get("developerId").asLong()).isEqualTo(bob);
        assertThat(result.body().get("members").size()).isEqualTo(1);
        assertThat(result.body().get("members").get(0).get("developerId").asLong()).isEqualTo(alice);
        assertThat(call("GET", "/api/v1/projects/" + id, null).body()).isEqualTo(result.body());
    }

    @Test
    void projectPatchPreservesOmittedFieldsAndMembershipIdentityWhenRolesChange() throws Exception {
        long alice = createDeveloper("Alice", List.of()).get("developerId").asLong();
        long bob = createDeveloper("Bob", List.of()).get("developerId").asLong();
        JsonNode original = createProject("Original", alice, List.of(member(bob, "CONTRIBUTOR")));
        long id = original.get("projectId").asLong();
        Long membershipId = jdbc.queryForObject("select id from project_members where project_id = ?", Long.class, id);
        Result patch = call("PATCH", "/api/v1/projects/" + id, Map.of("status", "COMPLETED"));
        assertThat(patch.status()).isEqualTo(200);
        for (String field : List.of("projectId", "title", "description", "owner", "members", "createdAt")) {
            assertThat(patch.body().get(field)).as(field).isEqualTo(original.get(field));
        }
        Result changedRole = call("PATCH", "/api/v1/projects/" + id,
                Map.of("members", List.of(member(bob, "ADMIN"))));
        assertThat(changedRole.status()).isEqualTo(200);
        assertThat(changedRole.body().get("members").get(0).get("memberRole").asText()).isEqualTo("ADMIN");
        assertThat(changedRole.body().get("members").get(0).get("joinedAt"))
                .isEqualTo(original.get("members").get(0).get("joinedAt"));
        assertThat(jdbc.queryForObject("select id from project_members where project_id = ?", Long.class, id))
                .isEqualTo(membershipId);
        assertThat(call("PATCH", "/api/v1/projects/" + id, Map.of("members", List.of()))
                .body().get("members").size()).isZero();
        assertThat(jdbc.queryForObject("select count(*) from project_members where project_id = ?", Long.class, id)).isZero();
    }

    @Test
    void projectSkillSearchUsesOwnerOrMemberSkillsAndDeduplicatesJoins() throws Exception {
        long alice = createDeveloper("Alice", List.of(javaSkillId, sqlSkillId)).get("developerId").asLong();
        long bob = createDeveloper("Bob", List.of(javaSkillId)).get("developerId").asLong();
        long carol = createDeveloper("Carol", List.of(javaSkillId)).get("developerId").asLong();
        long noSkills = createDeveloper("NoSkills", List.of()).get("developerId").asLong();
        createProject("Owner and members match", alice, List.of(member(bob, "ADMIN"), member(carol, "MENTOR")));
        createProject("Member only match", noSkills, List.of(member(bob, "CONTRIBUTOR")));
        createProject("No match", noSkills, List.of());
        Result result = call("GET", "/api/v1/projects/search?skill=jAvA", null);
        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().size()).isEqualTo(2);
        assertThat(result.body().get(0).get("projectId")).isNotEqualTo(result.body().get(1).get("projectId"));
        assertThat(call("GET", "/api/v1/projects/search?skill=SQL", null).body().size()).isEqualTo(1);
        assertThat(call("GET", "/api/v1/projects/search?skill=Rust", null).body().size()).isZero();
    }

    @Test
    void projectsByDeveloperIncludesOwnershipAndMembershipOnce() throws Exception {
        long alice = createDeveloper("Alice", List.of()).get("developerId").asLong();
        long bob = createDeveloper("Bob", List.of()).get("developerId").asLong();
        long carol = createDeveloper("Carol", List.of()).get("developerId").asLong();
        createProject("Owned and enrolled", alice, List.of(member(alice, "OWNER"), member(bob, "ADMIN")));
        createProject("Enrolled only", bob, List.of(member(alice, "MENTOR")));
        assertThat(call("GET", "/api/v1/projects/developer/" + alice, null).body().size()).isEqualTo(2);
        assertThat(call("GET", "/api/v1/projects/developer/" + bob, null).body().size()).isEqualTo(2);
        assertThat(call("GET", "/api/v1/projects/developer/" + carol, null).body().size()).isZero();
    }

    @Test
    void projectRequiredNullsUnknownIdsAndReadOnlyFieldsAreRejectedAtomically() throws Exception {
        long alice = createDeveloper("Alice", List.of()).get("developerId").asLong();
        JsonNode original = createProject("Original", alice, List.of());
        String path = "/api/v1/projects/" + original.get("projectId").asLong();
        for (String field : List.of("title", "description", "status", "ownerId", "members")) {
            Map<String, Object> patch = new HashMap<>();
            patch.put(field, null);
            assertThat(call("PATCH", path, patch).status()).as(field).isEqualTo(400);
        }
        assertThat(call("PATCH", path, Map.of("ownerId", 999999)).status()).isEqualTo(404);
        assertThat(call("PATCH", path, Map.of("status", "INVALID")).status()).isEqualTo(400);
        assertThat(call("PATCH", path, Map.of("projectId", 2)).status()).isEqualTo(400);
        assertThat(call("PATCH", path, Map.of("createdAt", "2000-01-01T00:00:00")).status()).isEqualTo(400);
        assertThat(call("GET", path, null).body()).isEqualTo(original);
    }

    @Test
    void duplicateProjectTitlesConflictOnlyWithinTheSameOwner() throws Exception {
        long alice = createDeveloper("Alice", List.of()).get("developerId").asLong();
        long bob = createDeveloper("Bob", List.of()).get("developerId").asLong();
        createProject("Same title", alice, List.of());
        assertThat(call("POST", "/api/v1/projects", projectBody("Same title", alice, List.of())).status()).isEqualTo(409);
        JsonNode bobs = createProject("Same title", bob, List.of());
        String path = "/api/v1/projects/" + bobs.get("projectId").asLong();
        assertThat(call("PATCH", path, Map.of("ownerId", alice)).status()).isEqualTo(409);
        assertThat(call("GET", path, null).body()).isEqualTo(bobs);
    }

    @Test
    void duplicateOrUnknownProjectMembersAreRejectedAndExistingMembersAreKept() throws Exception {
        long alice = createDeveloper("Alice", List.of()).get("developerId").asLong();
        long bob = createDeveloper("Bob", List.of()).get("developerId").asLong();
        JsonNode original = createProject("Original", alice, List.of(member(bob, "CONTRIBUTOR")));
        String path = "/api/v1/projects/" + original.get("projectId").asLong();
        assertThat(call("PATCH", path, Map.of("members", List.of(member(bob, "ADMIN"), member(bob, "MENTOR"))))
                .status()).isEqualTo(409);
        assertThat(call("PATCH", path, Map.of("members", List.of(member(999999L, "CONTRIBUTOR")))).status()).isEqualTo(404);
        assertThat(call("PATCH", path, Map.of("members", List.of(Map.of("developerId", bob, "memberRole", "INVALID"))))
                .status()).isEqualTo(400);
        assertThat(call("GET", path, null).body()).isEqualTo(original);
    }

    @Test
    void incompleteFullUpdatesAndMalformedRequestsReturn400() throws Exception {
        long alice = createDeveloper("Alice", List.of()).get("developerId").asLong();
        long project = createProject("Original", alice, List.of()).get("projectId").asLong();
        assertThat(call("PUT", "/api/v1/developers/" + alice, Map.of("name", "Only name")).status()).isEqualTo(400);
        assertThat(call("PUT", "/api/v1/projects/" + project, Map.of("title", "Only title")).status()).isEqualTo(400);
        assertThat(call("POST", "/api/v1/developers", Map.of()).status()).isEqualTo(400);
        assertThat(call("POST", "/api/v1/projects", Map.of()).status()).isEqualTo(400);
        assertThat(call("GET", "/api/v1/developers/search", null).status()).isEqualTo(400);
        assertThat(call("GET", "/api/v1/projects/search?skill=%20", null).status()).isEqualTo(400);
        assertThat(call("GET", "/api/v1/developers/not-a-number", null).status()).isEqualTo(400);
        assertThat(call("PATCH", "/api/v1/developers/" + alice, Map.of("yearsOfExperience", -1)).status()).isEqualTo(400);
    }

    @Test
    void changingDeveloperSkillsChangesProjectSearchResultsInTheDatabase() throws Exception {
        long alice = createDeveloper("Alice", List.of(javaSkillId)).get("developerId").asLong();
        createProject("Uses Java", alice, List.of());
        assertThat(call("GET", "/api/v1/projects/search?skill=Java", null).body().size()).isEqualTo(1);
        assertThat(call("PATCH", "/api/v1/developers/" + alice, Map.of("skillIds", List.of(sqlSkillId))).status()).isEqualTo(200);
        assertThat(call("GET", "/api/v1/projects/search?skill=Java", null).body().size()).isZero();
        assertThat(call("GET", "/api/v1/projects/search?skill=SQL", null).body().size()).isEqualTo(1);
    }

    @Test
    void createValidationReportsFieldsAndKeepsOptionalExperienceAndProfileUrls() throws Exception {
        Result invalid = call("POST", "/api/v1/developers", Map.of());
        assertThat(invalid.status()).isEqualTo(400);
        assertThat(invalid.body().get("status").asInt()).isEqualTo(400);
        assertThat(invalid.body().get("error").asText()).isEqualTo("Bad Request");
        assertThat(invalid.body().get("path").asText()).isEqualTo("/api/v1/developers");
        java.time.Instant.parse(invalid.body().get("timestamp").asText());
        for (String field : List.of("name", "email", "phoneNumber", "bio")) {
            assertThat(invalid.body().get("errors").has(field)).as(field).isTrue();
        }
        assertThat(developers.count()).isZero();
        Map<String, Object> request = developerBody("Alice", List.of());
        request.remove("yearsOfExperience");
        request.put("gitHubUrl", "https://github.com/alice-example");
        Result valid = call("POST", "/api/v1/developers", request);
        assertThat(valid.status()).isEqualTo(201);
        assertThat(valid.body().get("yearsOfExperience").isNull()).isTrue();
        assertThat(valid.body().get("gitHubUrl").asText()).isEqualTo(request.get("gitHubUrl"));
    }

    @Test
    void missingResourcesHaveStructuredErrorsForBothModules() throws Exception {
        for (String path : List.of("/api/v1/developers/999999", "/api/v1/projects/999999")) {
            Result missing = call("GET", path, null);
            assertThat(missing.status()).isEqualTo(404);
            assertThat(missing.body().get("status").asInt()).isEqualTo(404);
            assertThat(missing.body().get("error").asText()).isEqualTo("Not Found");
            assertThat(missing.body().get("message").asText()).contains("999999");
            assertThat(missing.body().get("path").asText()).isEqualTo(path);
            java.time.Instant.parse(missing.body().get("timestamp").asText());
            assertThat(missing.body().has("errors")).isFalse();
        }
    }

    @Test
    void duplicateErrorsAndExistingLabHandlersKeepTheirStatuses() throws Exception {
        JsonNode alice = createDeveloper("Alice", List.of());
        assertThat(developers.existsByEmail("alice@example.com")).isTrue();
        assertThat(developers.existsByPhoneNumber("phone-Alice")).isTrue();
        Result duplicate = call("POST", "/api/v1/developers", developerBody("Alice", List.of()));
        assertThat(duplicate.status()).isEqualTo(409);
        assertThat(duplicate.body().get("error").asText()).isEqualTo("Conflict");
        assertThat(duplicate.body().get("message").asText()).contains("already exists");
        Map<String, Object> invalidPatch = new HashMap<>();
        invalidPatch.put("name", null);
        Result invalid = call("PATCH", "/api/v1/developers/" + alice.get("developerId").asLong(), invalidPatch);
        assertThat(invalid.status()).isEqualTo(400);
        assertThat(invalid.body().get("message").asText()).isEqualTo("name is required");
        Result unknown = call("PATCH", "/api/v1/developers/" + alice.get("developerId").asLong(), Map.of("developerId", 10));
        assertThat(unknown.status()).isEqualTo(400);
        assertThat(unknown.body().get("message").asText()).contains("Invalid JSON");
    }

    @Test
    void developerPaginationReturnsCompleteMetadataAndHonorsSorting() throws Exception {
        createDeveloper("Alice", List.of(javaSkillId));
        createDeveloper("Bob", List.of(javaSkillId));
        createDeveloper("Carol", List.of(sqlSkillId));
        Result first = call("GET", "/api/v1/developers?page=0&size=2&sort=name&order=asc", null);
        assertThat(first.status()).isEqualTo(200);
        assertThat(first.body().get("content").size()).isEqualTo(2);
        assertThat(first.body().get("content").get(0).get("name").asText()).isEqualTo("Alice");
        assertThat(first.body().get("page").asInt()).isZero();
        assertThat(first.body().get("size").asInt()).isEqualTo(2);
        assertThat(first.body().get("totalElements").asLong()).isEqualTo(3);
        assertThat(first.body().get("totalPages").asLong()).isEqualTo(2);
        assertThat(first.body().get("first").asBoolean()).isTrue();
        assertThat(first.body().get("last").asBoolean()).isFalse();
        Result last = call("GET", "/api/v1/developers?page=1&size=2&sort=name&order=asc", null);
        assertThat(last.body().get("content").get(0).get("name").asText()).isEqualTo("Carol");
        assertThat(last.body().get("last").asBoolean()).isTrue();
        Result descending = call("GET", "/api/v1/developers?page=0&sort=name&order=DESC", null);
        assertThat(descending.body().get("content").get(0).get("name").asText()).isEqualTo("Carol");
        assertThat(call("GET", "/api/v1/developers", null).body().isArray()).isTrue();
    }

    @Test
    void paginatedSkillSearchUsesRealRelationshipsAndReturnsAnEmptyPageForNoMatch() throws Exception {
        createDeveloper("Alice", List.of(javaSkillId, sqlSkillId));
        createDeveloper("Bob", List.of(javaSkillId));
        createDeveloper("Carol", List.of(sqlSkillId));
        Result result = call("GET", "/api/v1/developers/search?skill=jAvA&page=0&size=1&sort=name&order=desc", null);
        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().get("content").get(0).get("name").asText()).isEqualTo("Bob");
        assertThat(result.body().get("totalElements").asLong()).isEqualTo(2);
        assertThat(result.body().get("totalPages").asLong()).isEqualTo(2);
        Result empty = call("GET", "/api/v1/developers/search?skill=Rust&page=0", null);
        assertThat(empty.status()).isEqualTo(200);
        assertThat(empty.body().get("content").size()).isZero();
        assertThat(empty.body().get("totalElements").asLong()).isZero();
        assertThat(empty.body().get("totalPages").asLong()).isZero();
        assertThat(empty.body().get("first").asBoolean()).isTrue();
        assertThat(empty.body().get("last").asBoolean()).isTrue();
        assertThat(call("GET", "/api/v1/developers/search?skill=Java", null).body().isArray()).isTrue();
    }

    @Test
    void anyPagingParameterOptsInAndPageSizeUsesTheInstructorBounds() throws Exception {
        createDeveloper("Alice", List.of(javaSkillId));
        for (String query : List.of("page=0", "size=1", "sort=name", "order=asc")) {
            Result result = call("GET", "/api/v1/developers?" + query, null);
            assertThat(result.status()).as(query).isEqualTo(200);
            assertThat(result.body().has("content")).as(query).isTrue();
            assertThat(call("GET", "/api/v1/developers/search?skill=Java&" + query, null)
                    .body().has("content")).as(query).isTrue();
        }
        assertThat(call("GET", "/api/v1/developers?size=1000", null).body().get("size").asInt()).isEqualTo(100);
        assertThat(call("GET", "/api/v1/developers?size=0", null).body().get("size").asInt()).isEqualTo(20);
        assertThat(call("GET", "/api/v1/developers?size=-1", null).body().get("size").asInt()).isEqualTo(20);
        Result beyondLast = call("GET", "/api/v1/developers?page=5&size=1", null);
        assertThat(beyondLast.status()).isEqualTo(200);
        assertThat(beyondLast.body().get("content").size()).isZero();
        assertThat(beyondLast.body().get("totalElements").asLong()).isEqualTo(1);
    }

    @Test
    void invalidPaginationAndFrameworkErrorsKeepTheirHttpStatus() throws Exception {
        for (String query : List.of("page=-1", "page=abc", "size=abc", "sort=skills", "order=sideways")) {
            assertThat(call("GET", "/api/v1/developers?" + query, null).status()).as(query).isEqualTo(400);
            assertThat(call("GET", "/api/v1/developers/search?skill=Java&" + query, null).status()).as(query).isEqualTo(400);
        }
        assertThat(call("GET", "/api/v1/developers/search?page=0", null).status()).isEqualTo(400);
        assertThat(call("GET", "/api/v1/developers/not-a-number", null).status()).isEqualTo(400);
        assertThat(call("DELETE", "/api/v1/developers", null).status()).isEqualTo(405);
    }
}
