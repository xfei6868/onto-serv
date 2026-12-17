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
class InterfaceControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    // ---- Create ----

    @Test
    void create_returnsCreated() throws Exception {
        // Need Property first
        mockMvc.perform(post("/api/ontologies/default/properties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"prop1\",\"name\":\"Property 1\",\"dataType\":\"STRING\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/ontologies/default/interfaces")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"iface1\",\"name\":\"My Interface\",\"description\":\"desc\",\"requiredPropertyIds\":[\"prop1\"]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("iface1"))
                .andExpect(jsonPath("$.name").value("My Interface"))
                .andExpect(jsonPath("$.requiredPropertyIds[0]").value("prop1"))
                .andExpect(jsonPath("$.expandedRequiredPropertyIds[0]").value("prop1"))
                .andExpect(jsonPath("$.refCount").value(0));
    }

    @Test
    void create_duplicate_returnsConflict() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/interfaces")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"dup1\",\"name\":\"First\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/ontologies/default/interfaces")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"dup1\",\"name\":\"Second\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void create_missingName_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/interfaces")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"test\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void create_nonexistentProperty_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/interfaces")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"iface1\",\"name\":\"Test\",\"requiredPropertyIds\":[\"nonexistent\"]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void create_circularInheritance_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/interfaces")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"iface1\",\"name\":\"Test\",\"parentInterfaceId\":\"iface1\"}"))
                .andExpect(status().isBadRequest());
    }

    // ---- Get ----

    @Test
    void get_found() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/interfaces")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"iface1\",\"name\":\"Test\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/ontologies/default/interfaces/iface1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("iface1"));
    }

    @Test
    void get_notFound() throws Exception {
        mockMvc.perform(get("/api/ontologies/default/interfaces/nonexistent"))
                .andExpect(status().isNotFound());
    }

    // ---- Update ----

    @Test
    void update_success() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/interfaces")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"iface1\",\"name\":\"Old\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/api/ontologies/default/interfaces/iface1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"New Name\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("New Name"));
    }

    // ---- Delete ----

    @Test
    void delete_success() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/interfaces")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"temp\",\"name\":\"Temp\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/ontologies/default/interfaces/temp"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/ontologies/default/interfaces/temp"))
                .andExpect(status().isNotFound());
    }

    // ---- List ----

    @Test
    void list_returnsPage() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/interfaces")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"a\",\"name\":\"A\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/ontologies/default/interfaces")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"b\",\"name\":\"B\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/ontologies/default/interfaces"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(2));
    }
}
