package com.ontoserv.controller;

import com.ontoserv.testconfig.RequiresDocker;
import com.ontoserv.testconfig.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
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
class ActionTypeControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/object-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"user\",\"displayName\":\"User\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void create_returnsCreated() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/action-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"act1\",\"name\":\"CreateUser\",\"targetType\":\"OBJECT_TYPE\","
                                + "\"targetId\":\"user\",\"description\":\"Creates a user\","
                                + "\"precondition\":{\"auth\":true},\"effect\":{\"write\":\"user\"},"
                                + "\"requiredRoles\":[\"admin\"]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("act1"))
                .andExpect(jsonPath("$.name").value("CreateUser"))
                .andExpect(jsonPath("$.targetType").value("OBJECT_TYPE"))
                .andExpect(jsonPath("$.targetId").value("user"))
                .andExpect(jsonPath("$.description").value("Creates a user"))
                .andExpect(jsonPath("$.precondition.auth").value(true))
                .andExpect(jsonPath("$.effect.write").value("user"))
                .andExpect(jsonPath("$.requiredRoles[0]").value("admin"));
    }

    @Test
    void create_withParameters() throws Exception {
        createProperty("email");

        mockMvc.perform(post("/api/ontologies/default/action-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"act2\",\"name\":\"ActionWithParams\",\"targetType\":\"OBJECT_TYPE\","
                                + "\"targetId\":\"user\",\"parameters\":[{\"name\":\"input\",\"propertyId\":\"email\","
                                + "\"required\":true}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.parameters[0].name").value("input"))
                .andExpect(jsonPath("$.parameters[0].propertyId").value("email"))
                .andExpect(jsonPath("$.parameters[0].required").value(true));
    }

    @Test
    void create_duplicate_returnsConflict() throws Exception {
        var body = "{\"id\":\"dup\",\"name\":\"First\",\"targetType\":\"OBJECT_TYPE\",\"targetId\":\"user\"}";
        mockMvc.perform(post("/api/ontologies/default/action-types")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/ontologies/default/action-types")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void create_nonexistentTarget_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/action-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"act3\",\"name\":\"BadTarget\",\"targetType\":\"OBJECT_TYPE\","
                                + "\"targetId\":\"nonexistent\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void create_nonexistentPropertyInParameter_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/action-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"act4\",\"name\":\"BadParam\",\"targetType\":\"OBJECT_TYPE\","
                                + "\"targetId\":\"user\",\"parameters\":[{\"name\":\"input\","
                                + "\"propertyId\":\"nonexistent\"}]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void create_duplicateParameterName_returnsBadRequest() throws Exception {
        createProperty("email");
        createProperty("phone");

        mockMvc.perform(post("/api/ontologies/default/action-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"act5\",\"name\":\"DupParam\",\"targetType\":\"OBJECT_TYPE\","
                                + "\"targetId\":\"user\",\"parameters\":["
                                + "{\"name\":\"input\",\"propertyId\":\"email\"},"
                                + "{\"name\":\"input\",\"propertyId\":\"phone\"}]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void get_found() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/action-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"act6\",\"name\":\"GetMe\",\"targetType\":\"OBJECT_TYPE\",\"targetId\":\"user\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/ontologies/default/action-types/act6"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("act6"));
    }

    @Test
    void get_notFound() throws Exception {
        mockMvc.perform(get("/api/ontologies/default/action-types/nonexistent"))
                .andExpect(status().isNotFound());
    }

    @Test
    void update_success() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/action-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"act7\",\"name\":\"OldName\",\"targetType\":\"OBJECT_TYPE\",\"targetId\":\"user\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/api/ontologies/default/action-types/act7")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"NewName\",\"targetType\":\"OBJECT_TYPE\",\"targetId\":\"user\","
                                + "\"description\":\"Updated\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("NewName"))
                .andExpect(jsonPath("$.description").value("Updated"));
    }

    @Test
    void delete_success() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/action-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"temp\",\"name\":\"Temp\",\"targetType\":\"OBJECT_TYPE\",\"targetId\":\"user\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/ontologies/default/action-types/temp"))
                .andExpect(status().isNoContent());
    }

    @Test
    void list_returnsPage() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/action-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"a\",\"name\":\"A\",\"targetType\":\"OBJECT_TYPE\",\"targetId\":\"user\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/ontologies/default/action-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"b\",\"name\":\"B\",\"targetType\":\"OBJECT_TYPE\",\"targetId\":\"user\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/ontologies/default/action-types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void list_targetTypeFilter() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/action-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"x\",\"name\":\"X\",\"targetType\":\"OBJECT_TYPE\",\"targetId\":\"user\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/ontologies/default/action-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"y\",\"name\":\"Y\",\"targetType\":\"LINK_TYPE\",\"targetId\":\"user\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/ontologies/default/action-types?targetType=OBJECT_TYPE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value("x"));
    }

    private void createProperty(String id) throws Exception {
        mockMvc.perform(post("/api/ontologies/default/properties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"" + id + "\",\"name\":\"Prop-" + id + "\",\"dataType\":\"STRING\"}"))
                .andExpect(status().isCreated());
    }
}
