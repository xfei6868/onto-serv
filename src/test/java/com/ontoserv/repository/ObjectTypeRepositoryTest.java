package com.ontoserv.repository;

import com.ontoserv.dto.PropertyBinding;
import com.ontoserv.entity.ObjectType;
import com.ontoserv.testconfig.RequiresDocker;
import com.ontoserv.testconfig.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@RequiresDocker
class ObjectTypeRepositoryTest {

    private static final String ONT = "test-ontology";

    @Autowired
    private ObjectTypeRepository repository;

    @Test
    void saveAndFindById() {
        var ot = new ObjectType();
        ot.setId("user");
        ot.setDisplayName("User");
        ot.setNamespace("core");
        ot.setTags(List.of("crm"));
        ot.setOntologyId(ONT);
        ot.setPropertyBindings(List.of(new PropertyBinding("email", true, null, false)));
        repository.save(ot);

        var found = repository.findById("user");
        assertThat(found).isPresent();
        assertThat(found.get().getDisplayName()).isEqualTo("User");
        assertThat(found.get().getNamespace()).isEqualTo("core");
        assertThat(found.get().getTags()).contains("crm");
        assertThat(found.get().getPropertyBindings()).hasSize(1);
        assertThat(found.get().getOntologyId()).isEqualTo(ONT);
        assertThat(found.get().getCreatedAt()).isNotNull();
    }

    @Test
    void findByOntologyIdAndNamespace() {
        repository.save(ot("u1", "core", ONT));
        repository.save(ot("u2", "core", ONT));
        repository.save(ot("u3", "other", ONT));
        repository.save(ot("u4", "core", "other-ontology"));

        var page = repository.findByOntologyIdAndNamespace(ONT, "core", PageRequest.of(0, 10));
        assertThat(page.getTotalElements()).isEqualTo(2);
    }

    @Test
    void findByOntologyIdAndTagsContaining() {
        repository.save(tagged("a", ONT, "crm", "sales"));
        repository.save(tagged("b", ONT, "crm"));
        repository.save(tagged("c", ONT, "other"));
        repository.save(tagged("d", "other-ontology", "crm"));

        var page = repository.findByOntologyIdAndTagsContaining(ONT, "[\"crm\"]", PageRequest.of(0, 10));
        assertThat(page.getTotalElements()).isEqualTo(2);
    }

    @Test
    void findByOntologyId_returnsMatching() {
        repository.save(ot("u1", "core", ONT));
        repository.save(ot("u2", "core", ONT));
        repository.save(ot("u3", "core", "other-ontology"));

        var results = repository.findByOntologyId(ONT);
        assertThat(results).hasSize(2);
        assertThat(results).extracting(ObjectType::getId).containsExactlyInAnyOrder("u1", "u2");
    }

    private ObjectType ot(String id, String namespace, String ontologyId) {
        var o = new ObjectType();
        o.setId(id);
        o.setDisplayName("Name-" + id);
        o.setNamespace(namespace);
        o.setOntologyId(ontologyId);
        return o;
    }

    private ObjectType tagged(String id, String ontologyId, String... tags) {
        var o = new ObjectType();
        o.setId(id);
        o.setDisplayName("Name-" + id);
        o.setTags(List.of(tags));
        o.setOntologyId(ontologyId);
        return o;
    }
}
