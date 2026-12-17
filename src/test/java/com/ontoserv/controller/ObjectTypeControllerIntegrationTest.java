package com.ontoserv.controller;

import com.ontoserv.testconfig.RequiresDocker;
import com.ontoserv.testconfig.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@RequiresDocker
class ObjectTypeControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void create_returnsCreated() throws Exception {
        // Need Property first
        mockMvc.perform(post("/api/ontologies/default/properties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"email\",\"name\":\"Email\",\"dataType\":\"STRING\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/ontologies/default/object-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"user\",\"displayName\":\"User\",\"namespace\":\"core\",\"tags\":[\"crm\"],"
                                + "\"propertyBindings\":[{\"propertyId\":\"email\",\"overrideRequired\":true}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("user"))
                .andExpect(jsonPath("$.displayName").value("User"))
                .andExpect(jsonPath("$.namespace").value("core"))
                .andExpect(jsonPath("$.tags[0]").value("crm"))
                .andExpect(jsonPath("$.propertyBindings[0].propertyId").value("email"));
    }

    @Test
    void create_duplicate_returnsConflict() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/object-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"dup\",\"displayName\":\"First\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/ontologies/default/object-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"dup\",\"displayName\":\"Second\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void create_nonexistentProperty_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/object-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"user\",\"displayName\":\"User\","
                                + "\"propertyBindings\":[{\"propertyId\":\"nonexistent\"}]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void get_found() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/object-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"user\",\"displayName\":\"User\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/ontologies/default/object-types/user"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("user"));
    }

    @Test
    void get_notFound() throws Exception {
        mockMvc.perform(get("/api/ontologies/default/object-types/nonexistent"))
                .andExpect(status().isNotFound());
    }

    @Test
    void update_success() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/object-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"user\",\"displayName\":\"Old\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/api/ontologies/default/object-types/user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"New User\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("New User"));
    }

    @Test
    void delete_success() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/object-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"temp\",\"displayName\":\"Temp\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/ontologies/default/object-types/temp"))
                .andExpect(status().isNoContent());
    }

    @Test
    void list_returnsPage() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/object-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"a\",\"displayName\":\"A\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/ontologies/default/object-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"b\",\"displayName\":\"B\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/ontologies/default/object-types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(2));
    }
}
