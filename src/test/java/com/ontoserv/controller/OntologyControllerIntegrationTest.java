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
class OntologyControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/object-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"user\",\"displayName\":\"User\",\"namespace\":\"core\",\"tags\":[\"crm\"]}"))
                .andExpect(status().isCreated());
    }

    @Test
    void graph_all() throws Exception {
        mockMvc.perform(get("/api/ontologies/default/graph"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.objectTypes").isArray())
                .andExpect(jsonPath("$.linkTypes").isArray())
                .andExpect(jsonPath("$.actionTypes").isArray())
                .andExpect(jsonPath("$.objectTypes[0].id").value("user"));
    }

    @Test
    void graph_withNamespace() throws Exception {
        mockMvc.perform(get("/api/ontologies/default/graph?namespace=core"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.objectTypes[0].id").value("user"));
    }

    @Test
    void graph_withTags() throws Exception {
        mockMvc.perform(get("/api/ontologies/default/graph?tags=crm"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.objectTypes[0].id").value("user"));
    }

    @Test
    void search_byName() throws Exception {
        mockMvc.perform(get("/api/ontologies/default/search?q=User"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results").isArray())
                .andExpect(jsonPath("$.results[0].type").value("OBJECT_TYPE"))
                .andExpect(jsonPath("$.results[0].id").value("user"));
    }

    @Test
    void search_noMatch() throws Exception {
        mockMvc.perform(get("/api/ontologies/default/search?q=zzzNotFound"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results").isEmpty());
    }

    @Test
    void search_filterByType() throws Exception {
        mockMvc.perform(get("/api/ontologies/default/search?q=User&type=object_type"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].type").value("OBJECT_TYPE"));
    }

    @Test
    void objects_byNamespace() throws Exception {
        mockMvc.perform(get("/api/ontologies/default/objects?namespace=core"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value("user"));
    }

    @Test
    void objects_byTags() throws Exception {
        mockMvc.perform(get("/api/ontologies/default/objects?tags=crm"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value("user"));
    }

    @Test
    void subgraph() throws Exception {
        mockMvc.perform(get("/api/ontologies/default/subgraph?object_type_id=user&depth=1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.objectTypes").isArray())
                .andExpect(jsonPath("$.objectTypes[0].id").value("user"));
    }

    @Test
    void cascadeDelete_referencedByLinkType_returnsConflict() throws Exception {
        // Create target ObjectType
        mockMvc.perform(post("/api/ontologies/default/object-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"team\",\"displayName\":\"Team\"}"))
                .andExpect(status().isCreated());

        // Create LinkType connecting user -> team
        mockMvc.perform(post("/api/ontologies/default/link-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"member_of\",\"name\":\"MemberOf\",\"sourceObjectTypeId\":\"user\",\"targetObjectTypeId\":\"team\"}"))
                .andExpect(status().isCreated());

        // Try to delete user — should be rejected because member_of references it
        mockMvc.perform(delete("/api/ontologies/default/object-types/user"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("ObjectType Referenced"))
                .andExpect(jsonPath("$.objectTypeId").value("user"));
    }

    @Test
    void cascadeDelete_referencedByActionType_returnsConflict() throws Exception {
        // Create ActionType bound to user
        mockMvc.perform(post("/api/ontologies/default/action-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"create_user\",\"name\":\"CreateUser\",\"targetType\":\"OBJECT_TYPE\",\"targetId\":\"user\"}"))
                .andExpect(status().isCreated());

        // Try to delete user — should be rejected
        mockMvc.perform(delete("/api/ontologies/default/object-types/user"))
                .andExpect(status().isConflict());
    }

    @Test
    void export_json() throws Exception {
        mockMvc.perform(get("/api/ontologies/default/export?format=json"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.version").value("1.0"))
                .andExpect(jsonPath("$.properties").isArray())
                .andExpect(jsonPath("$.interfaces").isArray())
                .andExpect(jsonPath("$.objectTypes").isArray())
                .andExpect(jsonPath("$.linkTypes").isArray())
                .andExpect(jsonPath("$.actionTypes").isArray())
                .andExpect(jsonPath("$.objectTypes[0].id").value("user"));
    }

    @Test
    void export_yaml() throws Exception {
        mockMvc.perform(get("/api/ontologies/default/export?format=yaml"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/yaml"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("version: \"1.0\"")));
    }

    @Test
    void import_merge_createsEntities() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/import?strategy=merge")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "version": "1.0",
                                  "properties": [
                                    {"id": "email", "name": "Email", "dataType": "STRING"}
                                  ],
                                  "interfaces": [],
                                  "objectTypes": [
                                    {"id": "customer", "displayName": "Customer", "propertyBindings": [{"propertyId": "email"}]}
                                  ],
                                  "linkTypes": [],
                                  "actionTypes": []
                                }
                                """))
                .andExpect(status().isOk());

        // Verify entities were created
        mockMvc.perform(get("/api/ontologies/default/properties/email"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Email"));
        mockMvc.perform(get("/api/ontologies/default/object-types/customer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Customer"));
    }

    @Test
    void import_merge_skipsExisting() throws Exception {
        // First import creates "email" property
        mockMvc.perform(post("/api/ontologies/default/import?strategy=merge")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "properties": [{"id": "email", "name": "Email", "dataType": "STRING"}],
                                  "interfaces": [], "objectTypes": [], "linkTypes": [], "actionTypes": []
                                }
                                """))
                .andExpect(status().isOk());

        // Second import with same property — should skip without error
        mockMvc.perform(post("/api/ontologies/default/import?strategy=merge")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "properties": [{"id": "email", "name": "Email Updated", "dataType": "STRING"}],
                                  "interfaces": [], "objectTypes": [], "linkTypes": [], "actionTypes": []
                                }
                                """))
                .andExpect(status().isOk());

        // Should still have original name (not updated)
        mockMvc.perform(get("/api/ontologies/default/properties/email"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Email"));
    }

    @Test
    void import_replace_clearsAndCreates() throws Exception {
        // First import creates "email"
        mockMvc.perform(post("/api/ontologies/default/import?strategy=merge")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "properties": [{"id": "email", "name": "Email", "dataType": "STRING"}],
                                  "interfaces": [], "objectTypes": [], "linkTypes": [], "actionTypes": []
                                }
                                """))
                .andExpect(status().isOk());

        // Replace with only "phone" property
        mockMvc.perform(post("/api/ontologies/default/import?strategy=replace")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "properties": [{"id": "phone", "name": "Phone", "dataType": "STRING"}],
                                  "interfaces": [], "objectTypes": [], "linkTypes": [], "actionTypes": []
                                }
                                """))
                .andExpect(status().isOk());

        // email should be gone
        mockMvc.perform(get("/api/ontologies/default/properties/email"))
                .andExpect(status().isNotFound());
        // phone should exist
        mockMvc.perform(get("/api/ontologies/default/properties/phone"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Phone"));
    }

    @Test
    void import_yamlPayload() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/import?strategy=merge")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                version: "1.0"
                                properties:
                                - id: "phone"
                                  name: "Phone"
                                  dataType: "STRING"
                                interfaces: []
                                objectTypes: []
                                linkTypes: []
                                actionTypes: []
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/ontologies/default/properties/phone"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Phone"));
    }

    @Test
    void import_invalidStrategy() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/import?strategy=invalid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"properties\":[],\"interfaces\":[],\"objectTypes\":[],\"linkTypes\":[],\"actionTypes\":[]}"))
                .andExpect(status().is5xxServerError());
    }

    @Test
    void importReplace_autoSnapshotCreated() throws Exception {
        // Import baseline
        mockMvc.perform(post("/api/ontologies/default/import?strategy=merge")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"properties\":[{\"id\":\"email\",\"name\":\"Email\",\"dataType\":\"STRING\"}],\"interfaces\":[],\"objectTypes\":[],\"linkTypes\":[],\"actionTypes\":[]}"))
                .andExpect(status().isOk());

        // Replace with different data — triggers auto-snapshot
        mockMvc.perform(post("/api/ontologies/default/import?strategy=replace")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"properties\":[{\"id\":\"phone\",\"name\":\"Phone\",\"dataType\":\"STRING\"}],\"interfaces\":[],\"objectTypes\":[],\"linkTypes\":[],\"actionTypes\":[]}"))
                .andExpect(status().isOk());

        // Should have auto-snapshot
        mockMvc.perform(get("/api/ontologies/default/snapshots"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].versionLabel").value(org.hamcrest.Matchers.startsWith("auto-before-replace-")));
    }

    @Test
    void snapshot_createAndRetrieve() throws Exception {
        mockMvc.perform(post("/api/ontologies/default/snapshots")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"versionLabel\":\"v1.0\",\"description\":\"Initial snapshot\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.versionLabel").value("v1.0"))
                .andExpect(jsonPath("$.description").value("Initial snapshot"))
                .andExpect(jsonPath("$.data").isMap());
    }

    @Test
    void snapshot_listAndGetById() throws Exception {
        // Create a snapshot
        var result = mockMvc.perform(post("/api/ontologies/default/snapshots")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"versionLabel\":\"v1.0\"}"))
                .andExpect(status().isCreated())
                .andReturn();

        // List should contain it
        mockMvc.perform(get("/api/ontologies/default/snapshots"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // Get by id
        int id = com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        mockMvc.perform(get("/api/ontologies/default/snapshots/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.versionLabel").value("v1.0"));
    }

    @Test
    void snapshot_notFound() throws Exception {
        mockMvc.perform(get("/api/ontologies/default/snapshots/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Snapshot Not Found"));
    }
}
