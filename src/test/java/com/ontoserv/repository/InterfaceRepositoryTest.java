package com.ontoserv.repository;

import com.ontoserv.entity.InterfaceDef;
import com.ontoserv.testconfig.RequiresDocker;
import com.ontoserv.testconfig.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@RequiresDocker
class InterfaceRepositoryTest {

    private static final String ONT = "test-ontology";

    @Autowired
    private InterfaceRepository repository;

    @Test
    void saveAndFindById() {
        var def = new InterfaceDef("iface1", "My Interface", "A test interface", null, List.of("prop1", "prop2"), ONT);
        repository.save(def);

        var found = repository.findById("iface1");
        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("My Interface");
        assertThat(found.get().getRequiredPropertyIds()).containsExactly("prop1", "prop2");
        assertThat(found.get().getRefCount()).isZero();
        assertThat(found.get().getCreatedAt()).isNotNull();
        assertThat(found.get().getOntologyId()).isEqualTo(ONT);
    }

    @Test
    void existsById() {
        repository.save(new InterfaceDef("iface1", "Name", null, null, List.of(), ONT));
        assertThat(repository.existsById("iface1")).isTrue();
        assertThat(repository.existsById("nonexistent")).isFalse();
    }

    @Test
    void findById_notFound() {
        assertThat(repository.findById("nonexistent")).isEmpty();
    }

    @Test
    void saveParentChild() {
        var parent = new InterfaceDef("parent", "Parent", null, null, List.of("propA"), ONT);
        repository.save(parent);
        var child = new InterfaceDef("child", "Child", null, "parent", List.of("propB"), ONT);
        repository.save(child);

        var found = repository.findById("child");
        assertThat(found).isPresent();
        assertThat(found.get().getParentInterfaceId()).isEqualTo("parent");
    }

    @Test
    void findByOntologyId_returnsMatching() {
        var i1 = new InterfaceDef("if1", "Interface 1", null, null, List.of(), ONT);
        var i2 = new InterfaceDef("if2", "Interface 2", null, null, List.of(), ONT);
        var i3 = new InterfaceDef("if3", "Interface 3", null, null, List.of(), "other-ontology");
        repository.save(i1);
        repository.save(i2);
        repository.save(i3);

        var results = repository.findByOntologyId(ONT);
        assertThat(results).hasSize(2);
        assertThat(results).extracting(InterfaceDef::getId).containsExactlyInAnyOrder("if1", "if2");
    }
}
