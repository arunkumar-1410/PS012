package com.klu.exam_service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.opaqueToken;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.jayway.jsonpath.JsonPath;
import com.klu.exam_service.entity.Exam;
import com.klu.exam_service.entity.Question;
import com.klu.exam_service.repository.ExamRepository;
import com.klu.exam_service.repository.QuestionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
class ExamServiceApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ExamRepository examRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void contextLoads() {
    }

    @Test
    void protectedEndpointsRequireAuthenticationAndStudentsCannotWrite() throws Exception {
        mockMvc.perform(get("/api/exams"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/questions"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/exams")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(examRequest())
                        .with(user(11L, "STUDENT")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(questionRequest(1L, "A"))
                        .with(user(11L, "STUDENT")))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/exams/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(examRequest())
                        .with(user(11L, "STUDENT")))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/exams/1").with(user(11L, "STUDENT")))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/questions/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(questionRequest(1L, "A"))
                        .with(user(11L, "STUDENT")))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/questions/1").with(user(11L, "STUDENT")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/exams").with(user(11L, "ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    @Transactional
    void examLifecycleOwnershipAndStudentQuestionResponsesAreEnforced() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/exams")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Phase 2 test exam",
                                  "description":"temporary test fixture",
                                  "date":"2026-01-01",
                                  "durationMinutes":30,
                                  "totalMarks":20,
                                  "ownerId":999,
                                  "lifecycleState":"PUBLISHED",
                                  "status":true
                                }
                                """)
                        .with(user(101L, "TEACHER")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ownerId").value(101))
                .andExpect(jsonPath("$.lifecycleState").value("DRAFT"))
                .andExpect(jsonPath("$.status").value(false))
                .andReturn();
        long examId = ((Number) JsonPath.read(
                created.getResponse().getContentAsString(), "$.id")).longValue();

        mockMvc.perform(get("/api/exams/" + examId).with(user(201L, "STUDENT")))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/exams").with(user(201L, "STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + examId + ")]").isEmpty());

        mockMvc.perform(put("/api/exams/" + examId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(examRequest())
                        .with(user(202L, "TEACHER")))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/exams/" + examId).with(user(202L, "TEACHER")))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/exams/" + examId + "/publish")
                        .with(user(202L, "TEACHER")))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(questionRequest(examId, "B"))
                        .with(user(202L, "TEACHER")))
                .andExpect(status().isNotFound());

        MvcResult questionCreated = mockMvc.perform(post("/api/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(questionRequest(examId, "Option B"))
                        .with(user(101L, "TEACHER")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.examId").value(examId))
                .andExpect(jsonPath("$.correctAnswer").value("B"))
                .andReturn();
        long questionId = ((Number) JsonPath.read(
                questionCreated.getResponse().getContentAsString(), "$.id")).longValue();

        mockMvc.perform(get("/api/questions/" + questionId).with(user(202L, "TEACHER")))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/questions?examId=" + examId)
                        .with(user(201L, "STUDENT")))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/exams/" + examId + "/publish")
                        .with(user(101L, "TEACHER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lifecycleState").value("PUBLISHED"))
                .andExpect(jsonPath("$.status").value(true));
        mockMvc.perform(post("/api/exams/" + examId + "/publish")
                        .with(user(101L, "TEACHER")))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/api/exams/" + examId).with(user(201L, "STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lifecycleState").value("PUBLISHED"));
        MvcResult publishedList = mockMvc.perform(get("/api/exams")
                        .with(user(201L, "STUDENT")))
                .andExpect(status().isOk())
                .andReturn();
        List<?> publishedIds = JsonPath.read(
                publishedList.getResponse().getContentAsString(), "$[*].id");
        assertTrue(publishedIds.stream()
                .anyMatch(id -> ((Number) id).longValue() == examId));
        mockMvc.perform(get("/api/questions?examId=" + examId)
                        .with(user(201L, "STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].examId").value(examId))
                .andExpect(content().string(not(containsString("correctAnswer"))));
        mockMvc.perform(get("/api/questions/" + questionId)
                        .with(user(101L, "TEACHER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correctAnswer").value("B"));

        mockMvc.perform(put("/api/questions/" + questionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(questionRequest(examId, "Z"))
                        .with(user(101L, "TEACHER")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/questions/" + questionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(questionRequest(examId, "A"))
                        .with(user(202L, "TEACHER")))
                .andExpect(status().isNotFound());
        mockMvc.perform(put("/api/questions/" + questionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(questionRequest(examId, "A"))
                        .with(user(201L, "STUDENT")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/exams/" + examId + "/close")
                        .with(user(202L, "TEACHER")))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/exams/" + examId + "/close")
                        .with(user(101L, "TEACHER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lifecycleState").value("CLOSED"))
                .andExpect(jsonPath("$.status").value(false));
        mockMvc.perform(get("/api/exams/" + examId).with(user(201L, "STUDENT")))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/questions/" + questionId)
                        .with(user(201L, "STUDENT")))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/exams/" + examId + "/publish")
                        .with(user(101L, "TEACHER")))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/exams/" + examId).with(user(101L, "TEACHER")))
                .andExpect(status().isConflict());
        mockMvc.perform(delete("/api/questions/" + questionId)
                        .with(user(101L, "TEACHER")))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/exams/" + examId).with(user(101L, "TEACHER")))
                .andExpect(status().isNoContent());
    }

    @Test
    @Transactional
    void legacyExamAndQuestionAssociationsRemainNullable() {
        Exam legacyExam = new Exam();
        legacyExam.setTitle("Legacy fixture");
        legacyExam.setDurationMinutes(30);
        legacyExam.setTotalMarks(10);
        examRepository.saveAndFlush(legacyExam);

        Question legacyQuestion = new Question();
        legacyQuestion.setQuestionText("Legacy unassigned fixture");
        legacyQuestion.setExam(null);
        questionRepository.saveAndFlush(legacyQuestion);

        assertNull(legacyExam.getOwnerId());
        assertNull(legacyExam.getLifecycleState());
        assertNull(legacyQuestion.getExam());
    }

    @Test
    void additiveOwnershipAndAssociationColumnsRemainNullable() {
        Map<String, String> nullableByColumn = new HashMap<>();
        jdbcTemplate.query(
                """
                SELECT table_name, column_name, is_nullable
                FROM information_schema.columns
                WHERE table_schema = current_schema()
                  AND ((table_name = 'exam' AND column_name IN ('owner_id', 'lifecycle_state'))
                    OR (table_name = 'question' AND column_name = 'exam_id'))
                """,
                resultSet -> {
                    while (resultSet.next()) {
                        nullableByColumn.put(
                                resultSet.getString("table_name") + "."
                                        + resultSet.getString("column_name"),
                                resultSet.getString("is_nullable"));
                    }
                    return nullableByColumn;
                });

        assertEquals("YES", nullableByColumn.get("exam.owner_id"));
        assertEquals("YES", nullableByColumn.get("exam.lifecycle_state"));
        assertEquals("YES", nullableByColumn.get("question.exam_id"));
        assertEquals(1, jdbcTemplate.queryForObject(
                """
                SELECT count(*)
                FROM pg_constraint constraint_row
                JOIN pg_class source_table ON source_table.oid = constraint_row.conrelid
                JOIN pg_namespace source_schema ON source_schema.oid = source_table.relnamespace
                JOIN pg_class target_table ON target_table.oid = constraint_row.confrelid
                JOIN pg_attribute source_column
                  ON source_column.attrelid = source_table.oid
                 AND source_column.attnum = ANY(constraint_row.conkey)
                WHERE constraint_row.contype = 'f'
                  AND source_schema.nspname = current_schema()
                  AND source_table.relname = 'question'
                  AND target_table.relname = 'exam'
                  AND source_column.attname = 'exam_id'
                """,
                Integer.class));
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor user(
            long userId,
            String role) {
        return opaqueToken()
                .attributes(attributes -> {
                    attributes.put("userId", userId);
                    attributes.put("role", role);
                })
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private static String examRequest() {
        return """
                {
                  "title":"Fixture exam",
                  "description":"temporary test fixture",
                  "date":"2026-01-01",
                  "durationMinutes":30,
                  "totalMarks":20
                }
                """;
    }

    private static String questionRequest(long examId, String correctAnswer) {
        return """
                {
                  "examId":%d,
                  "questionText":"What is two plus two?",
                  "optionA":"Option A",
                  "optionB":"Option B",
                  "optionC":"Option C",
                  "optionD":"Option D",
                  "correctAnswer":"%s",
                  "marks":2
                }
                """.formatted(examId, correctAnswer);
    }
}
