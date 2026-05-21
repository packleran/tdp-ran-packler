package com.att.tdp.issueflow.controller;

import com.att.tdp.issueflow.dto.request.*;
import com.att.tdp.issueflow.enums.Priority;
import com.att.tdp.issueflow.enums.Role;
import com.att.tdp.issueflow.enums.TicketStatus;
import com.att.tdp.issueflow.enums.TicketType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TicketControllerIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    private String token;
    private Long projectId;
    private Long userId;
    private String lastCreatedUsername;

    @BeforeEach
    void setUp() throws Exception {
        // Create user
        CreateUserRequest userReq = new CreateUserRequest();
        userReq.setUsername("testuser_" + System.nanoTime());
        userReq.setEmail("test_" + System.nanoTime() + "@example.com");
        userReq.setFullName("Test User");
        userReq.setPassword("password");
        userReq.setRole(Role.ADMIN);

        MvcResult userResult = mockMvc.perform(post("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(userReq)))
                .andExpect(status().isOk())
                .andReturn();

        userId = objectMapper.readTree(userResult.getResponse().getContentAsString()).get("id").asLong();

        // Login
        LoginRequest loginReq = new LoginRequest();
        loginReq.setUsername(userReq.getUsername());
        loginReq.setPassword("password");

        MvcResult loginResult = mockMvc.perform(post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andReturn();

        token = objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .get("accessToken").asText();

        // Create project
        CreateProjectRequest projReq = new CreateProjectRequest();
        projReq.setName("Test Project");
        projReq.setDescription("Integration test project");
        projReq.setOwnerId(userId);

        MvcResult projResult = mockMvc.perform(post("/projects")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(projReq)))
                .andExpect(status().isOk())
                .andReturn();

        projectId = objectMapper.readTree(projResult.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    void createTicket_success() throws Exception {
        CreateTicketRequest req = new CreateTicketRequest();
        req.setTitle("Fix login bug");
        req.setDescription("Users cannot log in");
        req.setStatus(TicketStatus.TODO);
        req.setPriority(Priority.HIGH);
        req.setType(TicketType.BUG);
        req.setProjectId(projectId);

        mockMvc.perform(post("/tickets")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("Fix login bug")))
                .andExpect(jsonPath("$.status", is("TODO")))
                .andExpect(jsonPath("$.priority", is("HIGH")))
                .andExpect(jsonPath("$.assigneeId", nullValue()));
    }

    @Test
    void createUser_duplicateUsernameOrEmailCaseInsensitive_returns422() throws Exception {
        CreateUserRequest req = new CreateUserRequest();
        req.setUsername("CaseUser_" + System.nanoTime());
        req.setEmail("CaseUser_" + System.nanoTime() + "@example.com");
        req.setFullName("Case User");
        req.setPassword("password");
        req.setRole(Role.DEVELOPER);

        mockMvc.perform(post("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        CreateUserRequest duplicateUsername = new CreateUserRequest();
        duplicateUsername.setUsername(req.getUsername().toLowerCase());
        duplicateUsername.setEmail("other_" + System.nanoTime() + "@example.com");
        duplicateUsername.setFullName("Duplicate Username");
        duplicateUsername.setPassword("password");
        duplicateUsername.setRole(Role.DEVELOPER);

        mockMvc.perform(post("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(duplicateUsername)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message", containsString("Username")));

        CreateUserRequest duplicateEmail = new CreateUserRequest();
        duplicateEmail.setUsername("other_" + System.nanoTime());
        duplicateEmail.setEmail(req.getEmail().toUpperCase());
        duplicateEmail.setFullName("Duplicate Email");
        duplicateEmail.setPassword("password");
        duplicateEmail.setRole(Role.DEVELOPER);

        mockMvc.perform(post("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(duplicateEmail)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message", containsString("Email")));
    }

    @Test
    void createUser_invalidUsername_returns400() throws Exception {
        CreateUserRequest req = new CreateUserRequest();
        req.setUsername("bad-name");
        req.setEmail("bad_" + System.nanoTime() + "@example.com");
        req.setFullName("Bad Name");
        req.setPassword("password");
        req.setRole(Role.DEVELOPER);

        mockMvc.perform(post("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("username")));
    }

    @Test
    void createTicket_invalidEnum_returns400() throws Exception {
        String body = """
                {
                  "title": "Bad status",
                  "status": "BLOCKED",
                  "priority": "MEDIUM",
                  "type": "BUG",
                  "projectId": %d
                }
                """.formatted(projectId);

        mockMvc.perform(post("/tickets")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("invalid")));
    }

    @Test
    void logout_revokesJwtByTokenId() throws Exception {
        mockMvc.perform(get("/auth/me")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(userId.intValue())));

        mockMvc.perform(post("/auth/logout")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/auth/me")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateTicket_statusTransition_todoToInProgress() throws Exception {
        Long ticketId = createTicket(TicketStatus.TODO);

        UpdateTicketRequest req = new UpdateTicketRequest();
        req.setStatus(TicketStatus.IN_PROGRESS);

        mockMvc.perform(patch("/tickets/" + ticketId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("IN_PROGRESS")));
    }

    @Test
    void updateTicket_invalidTransition_returns422() throws Exception {
        Long ticketId = createTicket(TicketStatus.TODO);

        UpdateTicketRequest req = new UpdateTicketRequest();
        req.setStatus(TicketStatus.DONE); // skip IN_PROGRESS and IN_REVIEW

        mockMvc.perform(patch("/tickets/" + ticketId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message", containsString("transition")));
    }

    @Test
    void softDeleteTicket_thenNotInList() throws Exception {
        Long ticketId = createTicket(TicketStatus.TODO);

        mockMvc.perform(delete("/tickets/" + ticketId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/tickets")
                .header("Authorization", "Bearer " + token)
                .param("projectId", String.valueOf(projectId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + ticketId + ")]", empty()));
    }

    @Test
    void softDeleteProject_hidesTicketsFromStandardEndpoints() throws Exception {
        Long ticketId = createTicket(TicketStatus.TODO);

        mockMvc.perform(delete("/projects/" + projectId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/tickets")
                .header("Authorization", "Bearer " + token)
                .param("projectId", String.valueOf(projectId)))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/tickets/" + ticketId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/tickets/" + ticketId + "/comments")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void autoAssignment_usesOnlyLinkedProjectDevelopers() throws Exception {
        Long devWithOpenTicket = createUser(Role.DEVELOPER);
        Long devWithNoOpenTickets = createUser(Role.DEVELOPER);

        createTicket(TicketStatus.TODO, devWithOpenTicket);
        createTicket(TicketStatus.DONE, devWithNoOpenTickets);

        mockMvc.perform(get("/projects/" + projectId + "/workload")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].userId", is(devWithNoOpenTickets.intValue())))
                .andExpect(jsonPath("$[0].openTicketCount", is(0)))
                .andExpect(jsonPath("$[1].userId", is(devWithOpenTicket.intValue())))
                .andExpect(jsonPath("$[1].openTicketCount", is(1)));

        CreateTicketRequest req = new CreateTicketRequest();
        req.setTitle("Auto assign me");
        req.setStatus(TicketStatus.TODO);
        req.setPriority(Priority.MEDIUM);
        req.setType(TicketType.BUG);
        req.setProjectId(projectId);

        mockMvc.perform(post("/tickets")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assigneeId", is(devWithNoOpenTickets.intValue())));
    }

    @Test
    void attachmentUpload_validatesContentTypeAndPersistsValidFile() throws Exception {
        Long ticketId = createTicket(TicketStatus.TODO);

        MockMultipartFile validFile = new MockMultipartFile(
                "file", "note.txt", "text/plain", "hello".getBytes());
        mockMvc.perform(multipart("/tickets/" + ticketId + "/attachments")
                .file(validFile)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticketId", is(ticketId.intValue())))
                .andExpect(jsonPath("$.filename", is("note.txt")))
                .andExpect(jsonPath("$.contentType", is("text/plain")));

        MockMultipartFile invalidFile = new MockMultipartFile(
                "file", "payload.json", "application/json", "{}".getBytes());
        mockMvc.perform(multipart("/tickets/" + ticketId + "/attachments")
                .file(invalidFile)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message", containsString("File type not allowed")));
    }

    @Test
    void csvImportExport_roundTripsTicketData() throws Exception {
        String csv = """
                title,status,priority,type,description,assigneeId
                Imported ticket,TODO,LOW,BUG,Imported from CSV,
                """;
        MockMultipartFile file = new MockMultipartFile(
                "file", "tickets.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/tickets/import")
                .file(file)
                .param("projectId", String.valueOf(projectId))
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created", is(1)))
                .andExpect(jsonPath("$.failed", is(0)))
                .andExpect(jsonPath("$.errors", hasSize(0)));

        mockMvc.perform(get("/tickets/export")
                .header("Authorization", "Bearer " + token)
                .param("projectId", String.valueOf(projectId)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("tickets.csv")))
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(content().string(containsString("Imported ticket")));
    }

    @Test
    void softDeleteAdminEndpoints_requireAdminRole() throws Exception {
        Long ticketId = createTicket(TicketStatus.TODO);
        Long developerId = createUser(Role.DEVELOPER);
        String developerToken = login(lastCreatedUsername, "password");

        mockMvc.perform(delete("/tickets/" + ticketId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/tickets/deleted")
                .header("Authorization", "Bearer " + developerToken)
                .param("projectId", String.valueOf(projectId)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/tickets/" + ticketId + "/restore")
                .header("Authorization", "Bearer " + developerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/tickets/deleted")
                .header("Authorization", "Bearer " + token)
                .param("projectId", String.valueOf(projectId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + ticketId + ")]", hasSize(1)));

        mockMvc.perform(post("/tickets/" + ticketId + "/restore")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/projects/" + projectId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/projects/deleted")
                .header("Authorization", "Bearer " + developerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/projects/" + projectId + "/restore")
                .header("Authorization", "Bearer " + developerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/projects/deleted")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + projectId + ")]", hasSize(1)));

        mockMvc.perform(post("/projects/" + projectId + "/restore")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/users/" + developerId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void addComment_authorMustMatchAuthenticatedUser() throws Exception {
        Long ticketId = createTicket(TicketStatus.TODO);
        Long otherUserId = createUser(Role.DEVELOPER);

        AddCommentRequest impersonation = new AddCommentRequest();
        impersonation.setAuthorId(otherUserId);
        impersonation.setContent("I should not be allowed");

        mockMvc.perform(post("/tickets/" + ticketId + "/comments")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(impersonation)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("author")));

        AddCommentRequest valid = new AddCommentRequest();
        valid.setAuthorId(userId);
        valid.setContent("Authenticated author");

        mockMvc.perform(post("/tickets/" + ticketId + "/comments")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(valid)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authorId", is(userId.intValue())))
                .andExpect(jsonPath("$.content", is("Authenticated author")));
    }

    @Test
    void mentionsPagination_returnsRequestedPageAndTotal() throws Exception {
        Long mentionedUserId = createUser(Role.DEVELOPER);
        String mentionedUsername = lastCreatedUsername;
        Long ticketId = createTicket(TicketStatus.TODO);

        addComment(ticketId, "First @" + mentionedUsername);
        addComment(ticketId, "Second @" + mentionedUsername);

        mockMvc.perform(get("/users/" + mentionedUserId + "/mentions")
                .header("Authorization", "Bearer " + token)
                .param("page", "1")
                .param("pageSize", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.total", is(2)))
                .andExpect(jsonPath("$.page", is(1)));
    }

    @Test
    void auditLogsPagination_keepsListResponseShape() throws Exception {
        createTicket(TicketStatus.TODO);

        mockMvc.perform(get("/audit-logs")
                .header("Authorization", "Bearer " + token)
                .param("page", "1")
                .param("pageSize", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void unauthenticatedRequest_returns403() throws Exception {
        mockMvc.perform(get("/tickets").param("projectId", "1"))
                .andExpect(status().isForbidden());
    }

    private Long createTicket(TicketStatus status) throws Exception {
        return createTicket(status, null);
    }

    private Long createTicket(TicketStatus status, Long assigneeId) throws Exception {
        CreateTicketRequest req = new CreateTicketRequest();
        req.setTitle("Test ticket");
        req.setStatus(status);
        req.setPriority(Priority.MEDIUM);
        req.setType(TicketType.FEATURE);
        req.setProjectId(projectId);
        req.setAssigneeId(assigneeId);

        MvcResult result = mockMvc.perform(post("/tickets")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private Long createUser(Role role) throws Exception {
        long suffix = System.nanoTime();
        CreateUserRequest userReq = new CreateUserRequest();
        userReq.setUsername("user_" + suffix);
        userReq.setEmail("user_" + suffix + "@example.com");
        userReq.setFullName("Generated User");
        userReq.setPassword("password");
        userReq.setRole(role);

        MvcResult userResult = mockMvc.perform(post("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(userReq)))
                .andExpect(status().isOk())
                .andReturn();

        lastCreatedUsername = userReq.getUsername();
        return objectMapper.readTree(userResult.getResponse().getContentAsString()).get("id").asLong();
    }

    private String login(String username, String password) throws Exception {
        LoginRequest loginReq = new LoginRequest();
        loginReq.setUsername(username);
        loginReq.setPassword(password);

        MvcResult loginResult = mockMvc.perform(post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .get("accessToken").asText();
    }

    private void addComment(Long ticketId, String content) throws Exception {
        AddCommentRequest req = new AddCommentRequest();
        req.setAuthorId(userId);
        req.setContent(content);

        mockMvc.perform(post("/tickets/" + ticketId + "/comments")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());
    }
}
