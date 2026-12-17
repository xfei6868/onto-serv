package com.ontoserv.repository;

import com.ontoserv.dto.PropertyBinding;
import com.ontoserv.entity.LinkType;
import com.ontoserv.entity.ObjectType;
import com.ontoserv.enums.Cardinality;
import com.ontoserv.enums.Semantic;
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

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@RequiresDocker
class LinkTypeRepositoryTest {

    private static final String ONT = "test-ontology";

    @Autowired
    private LinkTypeRepository linkTypeRepository;

    @Autowired
    private ObjectTypeRepository objectTypeRepository;

    @BeforeEach
    void setUp() {
        // create all ObjectTypes needed for FK references
        for (String id : List.of("source", "target", "t1", "t2", "other-src", "t3",
                "s1", "s2", "s3", "other-tgt")) {
            var ot = new ObjectType();
            ot.setId(id);
            ot.setDisplayName("OT-" + id);
            ot.setOntologyId(ONT);
            objectTypeRepository.save(ot);
        }
    }

    @Test
    void saveAndFindById() {
        var lt = new LinkType();
        lt.setId("lt1");
        lt.setName("Link1");
        lt.setSourceObjectTypeId("source");
        lt.setTargetObjectTypeId("target");
        lt.setCardinality(Cardinality.ONE_TO_ONE);
        lt.setReverseName("reverse1");
        lt.setBidirectional(true);
        lt.setSemantic(Semantic.COMPOSITION);
        lt.setOntologyId(ONT);
        lt.setPropertyBindings(List.of(new PropertyBinding("email", true, null, false)));
        linkTypeRepository.save(lt);

        var found = linkTypeRepository.findById("lt1");
        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("Link1");
        assertThat(found.get().getSourceObjectTypeId()).isEqualTo("source");
        assertThat(found.get().getTargetObjectTypeId()).isEqualTo("target");
        assertThat(found.get().getCardinality()).isEqualTo(Cardinality.ONE_TO_ONE);
        assertThat(found.get().getReverseName()).isEqualTo("reverse1");
        assertThat(found.get().isBidirectional()).isTrue();
        assertThat(found.get().getSemantic()).isEqualTo(Semantic.COMPOSITION);
        assertThat(found.get().getPropertyBindings()).hasSize(1);
        assertThat(found.get().getOntologyId()).isEqualTo(ONT);
        assertThat(found.get().getCreatedAt()).isNotNull();
        assertThat(found.get().getUpdatedAt()).isNotNull();
    }

    @Test
    void findByOntologyIdAndSourceObjectTypeId() {
        linkTypeRepository.save(lt("a", "source", "t1", ONT));
        linkTypeRepository.save(lt("b", "source", "t2", ONT));
        linkTypeRepository.save(lt("c", "other-src", "t3", ONT));
        linkTypeRepository.save(lt("d", "source", "t1", "other-ontology"));

        var page = linkTypeRepository.findByOntologyIdAndSourceObjectTypeId(ONT, "source", PageRequest.of(0, 10));
        assertThat(page.getTotalElements()).isEqualTo(2);
    }

    @Test
    void findByOntologyIdAndTargetObjectTypeId() {
        linkTypeRepository.save(lt("x", "s1", "target", ONT));
        linkTypeRepository.save(lt("y", "s2", "target", ONT));
        linkTypeRepository.save(lt("z", "s3", "other-tgt", ONT));
        linkTypeRepository.save(lt("w", "s1", "target", "other-ontology"));

        var page = linkTypeRepository.findByOntologyIdAndTargetObjectTypeId(ONT, "target", PageRequest.of(0, 10));
        assertThat(page.getTotalElements()).isEqualTo(2);
    }

    @Test
    void existsBySourceAndTargetAndReverseName() {
        linkTypeRepository.save(lt("a", "source", "target", ONT));
        var lt = new LinkType();
        lt.setId("b");
        lt.setName("LinkB");
        lt.setSourceObjectTypeId("source");
        lt.setTargetObjectTypeId("target");
        lt.setReverseName("uniqueRev");
        lt.setOntologyId(ONT);
        linkTypeRepository.save(lt);

        assertThat(linkTypeRepository.existsBySourceObjectTypeIdAndTargetObjectTypeIdAndReverseName(
                "source", "target", "uniqueRev")).isTrue();
        assertThat(linkTypeRepository.existsBySourceObjectTypeIdAndTargetObjectTypeIdAndReverseName(
                "source", "target", "nonexistent")).isFalse();
    }

    @Test
    void findByOntologyId_returnsMatching() {
        linkTypeRepository.save(lt("a", "source", "t1", ONT));
        linkTypeRepository.save(lt("b", "source", "t2", ONT));
        linkTypeRepository.save(lt("c", "source", "t3", "other-ontology"));

        var results = linkTypeRepository.findByOntologyId(ONT);
        assertThat(results).hasSize(2);
        assertThat(results).extracting(LinkType::getId).containsExactlyInAnyOrder("a", "b");
    }

    private LinkType lt(String id, String src, String tgt, String ontologyId) {
        var lt = new LinkType();
        lt.setId(id);
        lt.setName("Link-" + id);
        lt.setSourceObjectTypeId(src);
        lt.setTargetObjectTypeId(tgt);
        lt.setOntologyId(ontologyId);
        return lt;
    }
}
