package com.vipin.vidyavichar.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vipin.vidyavichar.dto.AnswerRequest;
import com.vipin.vidyavichar.dto.LoginRequest;
import com.vipin.vidyavichar.dto.QuestionRequest;
import com.vipin.vidyavichar.dto.RegisterRequest;
import com.vipin.vidyavichar.dto.StatusChangeRequest;
import com.vipin.vidyavichar.entity.QuestionStatus;
import com.vipin.vidyavichar.entity.Role;
import com.vipin.vidyavichar.repository.AnswerRepository;
import com.vipin.vidyavichar.repository.QuestionRepository;
import com.vipin.vidyavichar.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class QuestionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AnswerRepository answerRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private UserRepository userRepository;

    private String studentAToken;
    private String studentBToken;
    private String teacherToken;

    @BeforeEach
    void setUp() throws Exception {
        answerRepository.deleteAll();
        questionRepository.deleteAll();
        userRepository.deleteAll();

        studentAToken = registerAndLogin("Asha", "asha@example.com", Role.STUDENT);
        studentBToken = registerAndLogin("Rohan", "rohan@example.com", Role.STUDENT);
        teacherToken = registerAndLogin("Dr. Mehta", "mehta@example.com", Role.TEACHER);
    }

    @Test
    void noToken_returns401() throws Exception {
        mockMvc.perform(get("/api/questions"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void studentCreatingQuestion_returns201Open() throws Exception {
        QuestionRequest request = new QuestionRequest("What is deadlock?", "Explain with example.");

        mockMvc.perform(post("/api/questions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.authorName").value("Asha"));
    }

    @Test
    void teacherCreatingQuestion_returns403() throws Exception {
        QuestionRequest request = new QuestionRequest("Can I post?", "Should be blocked.");

        mockMvc.perform(post("/api/questions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentCannotSeeAnotherStudentsQuestion() throws Exception {
        long questionId = createQuestion(studentAToken, "Private question", "Only Asha should see this.");

        mockMvc.perform(get("/api/questions/{id}", questionId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentBToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/questions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentBToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void fullLifecycle_openToAnsweredToResolved_blocksFurtherEditsAndAnswers() throws Exception {
        long questionId = createQuestion(studentAToken, "TCP vs UDP", "When should I pick UDP?");

        // Teacher answers -> moves OPEN -> ANSWERED
        mockMvc.perform(post("/api/questions/{id}/answers", questionId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AnswerRequest("Use UDP for low-latency streams like gaming or VoIP."))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.teacherName").value("Dr. Mehta"));

        // Student sees status ANSWERED and the answer
        mockMvc.perform(get("/api/questions/{id}", questionId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ANSWERED"))
                .andExpect(jsonPath("$.answerCount").value(1));

        // Student resolves -> moves ANSWERED -> RESOLVED
        mockMvc.perform(patch("/api/questions/{id}/status", questionId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new StatusChangeRequest(QuestionStatus.RESOLVED))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));

        // Further answer is rejected with 409
        mockMvc.perform(post("/api/questions/{id}/answers", questionId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AnswerRequest("One more note"))))
                .andExpect(status().isConflict());

        // Further edit is rejected with 409
        mockMvc.perform(put("/api/questions/{id}", questionId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new QuestionRequest("Edited", "Edited body"))))
                .andExpect(status().isConflict());
    }

    @Test
    void listQuestions_supportsPaginationParamsForTeacher() throws Exception {
        createQuestion(studentAToken, "Q1", "Body 1");
        createQuestion(studentAToken, "Q2", "Body 2");
        createQuestion(studentBToken, "Q3", "Body 3");

        mockMvc.perform(get("/api/questions")
                        .param("page", "0")
                        .param("size", "2")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content.length()").value(2));
    }

    private String registerAndLogin(String name, String email, Role role) throws Exception {
        RegisterRequest register = new RegisterRequest(name, email, "Passw0rd!", role);
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isCreated());

        LoginRequest login = new LoginRequest(email, "Passw0rd!");
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    private long createQuestion(String token, String title, String body) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/questions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new QuestionRequest(title, body))))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asLong();
    }
}
