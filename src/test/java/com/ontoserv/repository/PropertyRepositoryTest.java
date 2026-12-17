package com.ontoserv.repository;

import com.ontoserv.entity.Property;
import com.ontoserv.enums.DataType;
import com.ontoserv.testconfig.RequiresDocker;
import com.ontoserv.testconfig.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@RequiresDocker
class PropertyRepositoryTest {

    private static final String ONT = "test-ontology";

    @Autowired
    private PropertyRepository repository;

    @Test
    void saveAndFindById_success() {
        var property = new Property("email", "Email", DataType.STRING, Map.of("regex", ".+@.+"), ONT);
        repository.save(property);

        Optional<Property> found = repository.findById("email");

        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("Email");
        assertThat(found.get().getDataType()).isEqualTo(DataType.STRING);
        assertThat(found.get().getValidationRules()).containsEntry("regex", ".+@.+");
        assertThat(found.get().getCreatedAt()).isNotNull();
        assertThat(found.get().getUpdatedAt()).isNotNull();
        assertThat(found.get().getRefCount()).isZero();
    }

    @Test
    void existsById_true() {
        var property = new Property("email", "Email", DataType.STRING, Map.of(), ONT);
        repository.save(property);
        assertThat(repository.existsById("email")).isTrue();
    }

    @Test
    void existsById_false() {
        assertThat(repository.existsById("nonexistent")).isFalse();
    }

    @Test
    void findById_notFound() {
        assertThat(repository.findById("nonexistent")).isEmpty();
    }

    @Test
    void findByOntologyId_returnsMatching() {
        var p1 = new Property("email", "Email", DataType.STRING, Map.of(), ONT);
        var p2 = new Property("age", "Age", DataType.INT, Map.of(), ONT);
        var p3 = new Property("name", "Name", DataType.STRING, Map.of(), "other-ontology");
        repository.save(p1);
        repository.save(p2);
        repository.save(p3);

        var results = repository.findByOntologyId(ONT);
        assertThat(results).hasSize(2);
        assertThat(results).extracting(Property::getId).containsExactlyInAnyOrder("email", "age");
    }

    @Test
    void findByOntologyIdAndDataType_returnsMatching() {
        var p1 = new Property("email", "Email", DataType.STRING, Map.of(), ONT);
        var p2 = new Property("age", "Age", DataType.INT, Map.of(), ONT);
        var p3 = new Property("name", "Name", DataType.STRING, Map.of(), ONT);
        var p4 = new Property("phone", "Phone", DataType.STRING, Map.of(), "other-ontology");
        repository.save(p1);
        repository.save(p2);
        repository.save(p3);
        repository.save(p4);

        var page = repository.findByOntologyIdAndDataType(ONT, DataType.STRING, PageRequest.of(0, 10));
        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getContent()).extracting(Property::getId).containsExactlyInAnyOrder("email", "name");
    }

    @Test
    void findByOntologyIdAndDataType_noMatch() {
        var p1 = new Property("email", "Email", DataType.STRING, Map.of(), ONT);
        repository.save(p1);
        var page = repository.findByOntologyIdAndDataType(ONT, DataType.INT, PageRequest.of(0, 10));
        assertThat(page.getTotalElements()).isZero();
    }
}
