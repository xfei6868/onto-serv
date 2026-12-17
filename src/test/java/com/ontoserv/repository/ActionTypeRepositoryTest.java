package com.ontoserv.repository;

import com.ontoserv.dto.ActionParameter;
import com.ontoserv.entity.ActionType;
import com.ontoserv.entity.ObjectType;
import com.ontoserv.enums.TargetType;
import com.ontoserv.testconfig.RequiresDocker;
import com.ontoserv.testconfig.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@RequiresDocker
class ActionTypeRepositoryTest {

    private static final String ONT = "test-ontology";

    @Autowired
    private ActionTypeRepository actionTypeRepository;

    @Autowired
    private ObjectTypeRepository objectTypeRepository;

    @BeforeEach
    void setUp() {
        var ot = new ObjectType();
        ot.setId("user");
        ot.setDisplayName("User");
        ot.setOntologyId(ONT);
        objectTypeRepository.save(ot);
    }

    @Test
    void saveAndFindById() {
        var at = new ActionType();
        at.setId("act1");
        at.setName("CreateUser");
        at.setDescription("Creates a new user");
        at.setTargetType(TargetType.OBJECT_TYPE);
        at.setTargetId("user");
        at.setOntologyId(ONT);
        at.setParameters(List.of(new ActionParameter("input", "email", true, null)));
        at.setPrecondition(Map.of("authenticated", true));
        at.setEffect(Map.of("write", "user"));
        at.setRequiredRoles(List.of("admin"));
        actionTypeRepository.save(at);

        var found = actionTypeRepository.findById("act1");
        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("CreateUser");
        assertThat(found.get().getDescription()).isEqualTo("Creates a new user");
        assertThat(found.get().getTargetType()).isEqualTo(TargetType.OBJECT_TYPE);
        assertThat(found.get().getTargetId()).isEqualTo("user");
        assertThat(found.get().getOntologyId()).isEqualTo(ONT);
        assertThat(found.get().getParameters()).hasSize(1);
        assertThat(found.get().getPrecondition()).containsEntry("authenticated", true);
        assertThat(found.get().getEffect()).containsEntry("write", "user");
        assertThat(found.get().getRequiredRoles()).contains("admin");
        assertThat(found.get().getCreatedAt()).isNotNull();
        assertThat(found.get().getUpdatedAt()).isNotNull();
    }

    @Test
    void findByOntologyIdAndTargetType() {
        actionTypeRepository.save(at("a", TargetType.OBJECT_TYPE, "user", ONT));
        actionTypeRepository.save(at("b", TargetType.OBJECT_TYPE, "user", ONT));
        actionTypeRepository.save(at("c", TargetType.LINK_TYPE, "lt1", ONT));
        actionTypeRepository.save(at("d", TargetType.OBJECT_TYPE, "user", "other-ontology"));

        var page = actionTypeRepository.findByOntologyIdAndTargetType(ONT, TargetType.OBJECT_TYPE, PageRequest.of(0, 10));
        assertThat(page.getTotalElements()).isEqualTo(2);
    }

    @Test
    void findByOntologyIdAndTargetId() {
        actionTypeRepository.save(at("x", TargetType.OBJECT_TYPE, "user", ONT));
        actionTypeRepository.save(at("y", TargetType.OBJECT_TYPE, "other", ONT));
        actionTypeRepository.save(at("z", TargetType.LINK_TYPE, "user", ONT));
        actionTypeRepository.save(at("w", TargetType.OBJECT_TYPE, "user", "other-ontology"));

        var page = actionTypeRepository.findByOntologyIdAndTargetId(ONT, "user", PageRequest.of(0, 10));
        assertThat(page.getTotalElements()).isEqualTo(2);
    }

    @Test
    void findByOntologyId_returnsMatching() {
        actionTypeRepository.save(at("a", TargetType.OBJECT_TYPE, "user", ONT));
        actionTypeRepository.save(at("b", TargetType.OBJECT_TYPE, "user", ONT));
        actionTypeRepository.save(at("c", TargetType.OBJECT_TYPE, "user", "other-ontology"));

        var results = actionTypeRepository.findByOntologyId(ONT);
        assertThat(results).hasSize(2);
        assertThat(results).extracting(ActionType::getId).containsExactlyInAnyOrder("a", "b");
    }

    private ActionType at(String id, TargetType targetType, String targetId, String ontologyId) {
        var at = new ActionType();
        at.setId(id);
        at.setName("Action-" + id);
        at.setTargetType(targetType);
        at.setTargetId(targetId);
        at.setOntologyId(ontologyId);
        return at;
    }
}
