package com.ontoserv;

import com.ontoserv.config.SharedDbProperties;
import com.ontoserv.entity.ActionType;
import com.ontoserv.entity.InterfaceDef;
import com.ontoserv.entity.LinkType;
import com.ontoserv.entity.ObjectType;
import com.ontoserv.entity.Ontology;
import com.ontoserv.entity.OntologySnapshot;
import com.ontoserv.entity.Property;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@EnableConfigurationProperties(SharedDbProperties.class)
@EntityScan(basePackageClasses = {
        Property.class,
        InterfaceDef.class,
        ObjectType.class,
        LinkType.class,
        ActionType.class,
        Ontology.class,
        OntologySnapshot.class
})
@EnableJpaRepositories(
        basePackages = "com.ontoserv.repository",
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.REGEX,
                pattern = "com\\.ontoserv\\.repository\\.shared\\..*"
        )
)
public class OntoServApplication {
    public static void main(String[] args) {
        SpringApplication.run(OntoServApplication.class, args);
    }
}
