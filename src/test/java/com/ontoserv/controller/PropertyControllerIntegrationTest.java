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
class PropertyControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private static String json(String... pairs) {
        StringBuilder sb = new StringBuilder("{");
        for (int i = 0; i < pairs.length; i += 2) {
            if (i > 0) sb.append(",");
            sb.append("\"").append(pairs[i]).append("\":").append(pairs[i + 1]);
        }
        sb.append("}");
        return sb.toString();
    }

    // ---- Create ----

    @Test
    void createProperty_returnsCreated() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/properties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("id", "\"email\"", "name", "\"Email Address\"",
                                "dataType", "\"STRING\"", "validationRules", "{\"regex\":\".+@.+\"}")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("email"))
                .andExpect(jsonPath("$.name").value("Email Address"))
                .andExpect(jsonPath("$.dataType").value("STRING"))
                .andExpect(jsonPath("$.refCount").value(0))
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    void createProperty_duplicateId_returnsConflict() throws Exception {
        String body = json("id", "\"dup\"", "name", "\"First\"", "dataType", "\"STRING\"");
        mockMvc.perform(post("/api/ontologies/default/properties").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/ontologies/default/properties").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void createProperty_missingName_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/properties").contentType(MediaType.APPLICATION_JSON)
                        .content(json("id", "\"test\"", "dataType", "\"STRING\"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Failed"));
    }

    @Test
    void createProperty_invalidId_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/properties").contentType(MediaType.APPLICATION_JSON)
                        .content(json("id", "\"INVALID\"", "name", "\"Bad ID\"", "dataType", "\"STRING\"")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createProperty_enumWithoutValues_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/properties").contentType(MediaType.APPLICATION_JSON)
                        .content(json("id", "\"status\"", "name", "\"Status\"", "dataType", "\"ENUM\"")))
                .andExpect(status().isBadRequest());
    }

    // ---- Get ----

    @Test
    void getProperty_found() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/properties").contentType(MediaType.APPLICATION_JSON)
                        .content(json("id", "\"age\"", "name", "\"Age\"", "dataType", "\"INT\"",
                                "validationRules", "{\"min\":0}")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/ontologies/default/properties/age"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("age"))
                .andExpect(jsonPath("$.name").value("Age"));
    }

    @Test
    void getProperty_notFound_returnsNotFound() throws Exception {
        mockMvc.perform(get("/api/ontologies/default/properties/nonexistent"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Property Not Found"));
    }

    // ---- Update ----

    @Test
    void updateProperty_success() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/properties").contentType(MediaType.APPLICATION_JSON)
                        .content(json("id", "\"phone\"", "name", "\"Phone\"", "dataType", "\"STRING\"")))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/api/ontologies/default/properties/phone").contentType(MediaType.APPLICATION_JSON)
                        .content(json("name", "\"Phone Number\"", "validationRules", "{\"regex\":\"^\\\\d+$\"}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Phone Number"))
                .andExpect(jsonPath("$.validationRules.regex").value("^\\d+$"));
    }

    @Test
    void updateProperty_notFound() throws Exception {
        mockMvc.perform(put("/api/ontologies/default/properties/nonexistent").contentType(MediaType.APPLICATION_JSON)
                        .content(json("name", "\"X\"")))
                .andExpect(status().isNotFound());
    }

    // ---- Delete ----

    @Test
    void deleteProperty_success() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/properties").contentType(MediaType.APPLICATION_JSON)
                        .content(json("id", "\"temp\"", "name", "\"Temp\"", "dataType", "\"STRING\"")))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/ontologies/default/properties/temp"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/ontologies/default/properties/temp"))
                .andExpect(status().isNotFound());
    }

    // refCount > 0 delete scenario tested in PropertyServiceTest.
    // Full integration test requires ObjectType/LinkType modules (later issues).

    // ---- List ----

    @Test
    void listProperties_returnsPage() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/properties").contentType(MediaType.APPLICATION_JSON)
                        .content(json("id", "\"a1\"", "name", "\"A1\"", "dataType", "\"STRING\"")))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/ontologies/default/properties").contentType(MediaType.APPLICATION_JSON)
                        .content(json("id", "\"b1\"", "name", "\"B1\"", "dataType", "\"INT\"")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/ontologies/default/properties?page=0&size=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.page").value(0));
    }

    @Test
    void listProperties_filterByDataType() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/properties").contentType(MediaType.APPLICATION_JSON)
                        .content(json("id", "\"str1\"", "name", "\"S1\"", "dataType", "\"STRING\"")))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/ontologies/default/properties").contentType(MediaType.APPLICATION_JSON)
                        .content(json("id", "\"int1\"", "name", "\"I1\"", "dataType", "\"INT\"")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/ontologies/default/properties?dataType=STRING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value("str1"));
    }
}
