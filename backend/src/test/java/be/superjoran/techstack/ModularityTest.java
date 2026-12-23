package be.superjoran.techstack;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModule;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

import static org.assertj.core.api.Assertions.assertThat;

class ModularityTest {

    private final ApplicationModules modules = ApplicationModules.of(TechStackApplication.class);

    /** No cycles, no access to another module's internals: only to its {@code events} named interface. */
    @Test
    void verifiesModularStructure() {
        modules.verify();
    }

    @Test
    void detectsExpectedModules() {
        assertThat(modules.stream().map(module -> module.getIdentifier().toString()))
                .containsExactlyInAnyOrder("api", "catalog", "orders", "storefront");
    }

    /** The business modules depend on each other in one direction only: storefront -> orders -> catalog. */
    @Test
    void pointsModuleDependenciesOneWay() {
        assertThat(dependenciesOf("catalog")).containsExactlyInAnyOrder("api");
        assertThat(dependenciesOf("orders")).containsExactlyInAnyOrder("api", "catalog");
        assertThat(dependenciesOf("storefront")).containsExactlyInAnyOrder("api", "catalog", "orders");
    }

    @Test
    void writesDocumentation() {
        new Documenter(modules)
                .writeModulesAsPlantUml()
                .writeIndividualModulesAsPlantUml()
                .writeModuleCanvases();
    }

    private Stream<String> dependenciesOf(String module) {
        ApplicationModule applicationModule = modules.getModuleByName(module).orElseThrow();
        return applicationModule.getDirectDependencies(modules).uniqueModules()
                .map(dependency -> dependency.getIdentifier().toString());
    }
}
