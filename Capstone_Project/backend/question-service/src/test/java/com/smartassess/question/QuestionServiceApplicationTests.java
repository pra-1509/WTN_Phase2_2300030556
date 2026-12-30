package com.smartassess.question;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class QuestionServiceApplicationTests {
    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    @Test
    void facultyCanCreateSubjectAndMcq() throws Exception {
        String subjectBody = objectMapper.writeValueAsString(Map.of("name", "Computer Science", "code", "CS"));
        String subjectResult = mockMvc.perform(post("/api/v1/subjects")
                .with(user(UUID.randomUUID().toString()).roles("FACULTY"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(subjectBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Computer Science"))
                .andReturn().getResponse().getContentAsString();

        String subjectId = objectMapper.readTree(subjectResult).get("id").asText();
        Map<String, Object> mcq = Map.of(
                "subjectId", subjectId,
                "type", "SINGLE_CHOICE",
                "difficulty", "MEDIUM",
                "prompt", "What is the time complexity of binary search?",
                "marks", 2,
                "negativeMarks", 0,
                "published", true,
                "tags", List.of("algorithms", "search"),
                "options", List.of(
                        Map.of("label", "A", "text", "O(n)", "correct", false),
                        Map.of("label", "B", "text", "O(log n)", "correct", true)));

        mockMvc.perform(post("/api/v1/questions")
                .with(user(UUID.randomUUID().toString()).roles("FACULTY"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(mcq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("SINGLE_CHOICE"))
                .andExpect(jsonPath("$.options.length()").value(2));
    }

    @Test
    void singleChoiceRequiresExactlyOneCorrectOption() throws Exception {
        String subjectResult = mockMvc.perform(post("/api/v1/subjects")
                .with(user(UUID.randomUUID().toString()).roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Mathematics\",\"code\":\"MATH\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String subjectId = objectMapper.readTree(subjectResult).get("id").asText();

        Map<String, Object> invalidMcq = Map.of(
                "subjectId", subjectId,
                "type", "SINGLE_CHOICE",
                "difficulty", "EASY",
                "prompt", "Select all correct answers",
                "marks", 1,
                "negativeMarks", 0,
                "options", List.of(
                        Map.of("label", "A", "text", "First", "correct", false),
                        Map.of("label", "B", "text", "Second", "correct", false)));

        mockMvc.perform(post("/api/v1/questions")
                .with(user(UUID.randomUUID().toString()).roles("FACULTY"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidMcq)))
                .andExpect(status().isBadRequest());
    }
}
