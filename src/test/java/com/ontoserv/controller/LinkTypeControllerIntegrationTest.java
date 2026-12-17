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
class LinkTypeControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private void createObjectType(String id) throws Exception {
        mockMvc.perform(post("/api/ontologies/default/object-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"" + id + "\",\"displayName\":\"OT-" + id + "\"}"))
                .andExpect(status().isCreated());
    }

    private void createProperty(String id) throws Exception {
        mockMvc.perform(post("/api/ontologies/default/properties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"" + id + "\",\"name\":\"Prop-" + id + "\",\"dataType\":\"STRING\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void create_returnsCreated() throws Exception {
        createObjectType("src");
        createObjectType("tgt");

        mockMvc.perform(post("/api/ontologies/default/link-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"lt1\",\"name\":\"MyLink\",\"sourceObjectTypeId\":\"src\","
                                + "\"targetObjectTypeId\":\"tgt\",\"cardinality\":\"ONE_TO_ONE\","
                                + "\"reverseName\":\"rev\",\"bidirectional\":true,\"semantic\":\"COMPOSITION\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("lt1"))
                .andExpect(jsonPath("$.name").value("MyLink"))
                .andExpect(jsonPath("$.sourceObjectTypeId").value("src"))
                .andExpect(jsonPath("$.targetObjectTypeId").value("tgt"))
                .andExpect(jsonPath("$.cardinality").value("ONE_TO_ONE"))
                .andExpect(jsonPath("$.reverseName").value("rev"))
                .andExpect(jsonPath("$.bidirectional").value(true))
                .andExpect(jsonPath("$.semantic").value("COMPOSITION"));
    }

    @Test
    void create_withPropertyBindings() throws Exception {
        createObjectType("src");
        createObjectType("tgt");
        createProperty("email");

        mockMvc.perform(post("/api/ontologies/default/link-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"lt2\",\"name\":\"LinkWithProp\",\"sourceObjectTypeId\":\"src\","
                                + "\"targetObjectTypeId\":\"tgt\",\"propertyBindings\":[{\"propertyId\":\"email\","
                                + "\"overrideRequired\":true}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.propertyBindings[0].propertyId").value("email"))
                .andExpect(jsonPath("$.propertyBindings[0].overrideRequired").value(true));
    }

    @Test
    void create_duplicate_returnsConflict() throws Exception {
        createObjectType("src");
        createObjectType("tgt");

        var body = "{\"id\":\"dup\",\"name\":\"First\",\"sourceObjectTypeId\":\"src\",\"targetObjectTypeId\":\"tgt\"}";
        mockMvc.perform(post("/api/ontologies/default/link-types")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/ontologies/default/link-types")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void create_sameSourceTarget_returnsBadRequest() throws Exception {
        createObjectType("same");

        mockMvc.perform(post("/api/ontologies/default/link-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"lt3\",\"name\":\"Self\",\"sourceObjectTypeId\":\"same\",\"targetObjectTypeId\":\"same\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void create_nonexistentProperty_returnsBadRequest() throws Exception {
        createObjectType("src");
        createObjectType("tgt");

        mockMvc.perform(post("/api/ontologies/default/link-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"lt4\",\"name\":\"BadProp\",\"sourceObjectTypeId\":\"src\","
                                + "\"targetObjectTypeId\":\"tgt\",\"propertyBindings\":[{\"propertyId\":\"nonexistent\"}]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void create_duplicateReverseName_returnsBadRequest() throws Exception {
        createObjectType("src");
        createObjectType("tgt");

        var body = "{\"id\":\"lt5\",\"name\":\"First\",\"sourceObjectTypeId\":\"src\","
                + "\"targetObjectTypeId\":\"tgt\",\"reverseName\":\"sameRev\"}";
        mockMvc.perform(post("/api/ontologies/default/link-types")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/ontologies/default/link-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"lt6\",\"name\":\"Second\",\"sourceObjectTypeId\":\"src\","
                                + "\"targetObjectTypeId\":\"tgt\",\"reverseName\":\"sameRev\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void get_found() throws Exception {
        createObjectType("src");
        createObjectType("tgt");

        mockMvc.perform(post("/api/ontologies/default/link-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"lt7\",\"name\":\"Name\",\"sourceObjectTypeId\":\"src\",\"targetObjectTypeId\":\"tgt\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/ontologies/default/link-types/lt7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("lt7"));
    }

    @Test
    void get_notFound() throws Exception {
        mockMvc.perform(get("/api/ontologies/default/link-types/nonexistent"))
                .andExpect(status().isNotFound());
    }

    @Test
    void update_success() throws Exception {
        createObjectType("src");
        createObjectType("tgt");

        mockMvc.perform(post("/api/ontologies/default/link-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"lt8\",\"name\":\"OldName\",\"sourceObjectTypeId\":\"src\",\"targetObjectTypeId\":\"tgt\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/api/ontologies/default/link-types/lt8")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"NewName\",\"cardinality\":\"MANY_TO_MANY\","
                                + "\"reverseName\":\"updatedRev\",\"semantic\":\"AGGREGATION\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("NewName"))
                .andExpect(jsonPath("$.cardinality").value("MANY_TO_MANY"))
                .andExpect(jsonPath("$.reverseName").value("updatedRev"))
                .andExpect(jsonPath("$.semantic").value("AGGREGATION"));
    }

    @Test
    void update_withPropertyBindings() throws Exception {
        createObjectType("src");
        createObjectType("tgt");
        createProperty("email");
        createProperty("phone");

        mockMvc.perform(post("/api/ontologies/default/link-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"lt9\",\"name\":\"Old\",\"sourceObjectTypeId\":\"src\","
                                + "\"targetObjectTypeId\":\"tgt\",\"propertyBindings\":[{\"propertyId\":\"email\"}]}"))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/api/ontologies/default/link-types/lt9")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"New\",\"sourceObjectTypeId\":\"src\",\"targetObjectTypeId\":\"tgt\","
                                + "\"propertyBindings\":[{\"propertyId\":\"phone\"}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.propertyBindings[0].propertyId").value("phone"));
    }

    @Test
    void delete_success() throws Exception {
        createObjectType("src");
        createObjectType("tgt");

        mockMvc.perform(post("/api/ontologies/default/link-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"temp\",\"name\":\"Temp\",\"sourceObjectTypeId\":\"src\",\"targetObjectTypeId\":\"tgt\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/ontologies/default/link-types/temp"))
                .andExpect(status().isNoContent());
    }

    @Test
    void list_returnsPage() throws Exception {
        createObjectType("src");
        createObjectType("tgt");

        mockMvc.perform(post("/api/ontologies/default/link-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"a\",\"name\":\"A\",\"sourceObjectTypeId\":\"src\",\"targetObjectTypeId\":\"tgt\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/ontologies/default/link-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"b\",\"name\":\"B\",\"sourceObjectTypeId\":\"src\",\"targetObjectTypeId\":\"tgt\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/ontologies/default/link-types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void list_sourceFilter() throws Exception {
        createObjectType("srcA");
        createObjectType("srcB");
        createObjectType("tgt");

        mockMvc.perform(post("/api/ontologies/default/link-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"x\",\"name\":\"X\",\"sourceObjectTypeId\":\"srcA\",\"targetObjectTypeId\":\"tgt\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/ontologies/default/link-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"y\",\"name\":\"Y\",\"sourceObjectTypeId\":\"srcB\",\"targetObjectTypeId\":\"tgt\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/ontologies/default/link-types?sourceObjectTypeId=srcA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value("x"));
    }
}
