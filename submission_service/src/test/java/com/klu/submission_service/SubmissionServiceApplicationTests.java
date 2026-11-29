package com.klu.submission_service;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.opaqueToken;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class SubmissionServiceApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void contextLoads() {
	}

	@Test
	void submissionsRequireAuthenticationAndStudentRoleForCreation() throws Exception {
		mockMvc.perform(get("/api/submissions"))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/submissions").with(opaqueToken()
				.attributes(attributes -> {
					attributes.put("userId", 987654L);
					attributes.put("role", "STUDENT");
				})
				.authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))))
				.andExpect(status().isOk());
		mockMvc.perform(post("/api/submissions")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{}")
				.with(opaqueToken()
						.attributes(attributes -> {
							attributes.put("userId", 987654L);
							attributes.put("role", "TEACHER");
						})
						.authorities(new SimpleGrantedAuthority("ROLE_TEACHER"))))
				.andExpect(status().isForbidden());
	}
}
