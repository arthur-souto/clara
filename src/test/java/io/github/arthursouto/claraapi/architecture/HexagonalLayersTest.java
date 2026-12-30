package io.github.arthursouto.claraapi.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

@AnalyzeClasses(packages = "io.github.arthursouto.claraapi", importOptions = ImportOption.DoNotIncludeTests.class)
class HexagonalLayersTest {

    @ArchTest
    static final ArchRule FF_LAY_01 = layeredArchitecture()
            .consideringOnlyDependenciesInLayers()
            .withOptionalLayers(true)
            .layer("Domain").definedBy("..domain..")
            .layer("Application").definedBy("..application..")
            .layer("Adapter").definedBy("..infrastructure..")
            .whereLayer("Domain").mayOnlyBeAccessedByLayers("Application", "Adapter")
            .whereLayer("Application").mayOnlyBeAccessedByLayers("Adapter")
            .whereLayer("Adapter").mayNotBeAccessedByAnyLayer()
            .as("FF-LAY-01: dependencies only go adapter -> application -> domain");

    // What each bounded context may use today. Taking a line out of here is progress towards
    // separate services; adding one is a new coupling, to be decided and not to slip in.
    // Scheduling and messaging still need each other: that is the knot to untie first.
    @ArchTest
    static final ArchRule FF_LAY_02 = layeredArchitecture()
            .consideringOnlyDependenciesInLayers()
            .layer("Shared").definedBy("io.github.arthursouto.claraapi.shared..")
            .layer("Identity").definedBy("io.github.arthursouto.claraapi.identity..")
            .layer("Customers").definedBy("io.github.arthursouto.claraapi.customers..")
            .layer("Scheduling").definedBy("io.github.arthursouto.claraapi.scheduling..")
            .layer("Messaging").definedBy("io.github.arthursouto.claraapi.messaging..")
            .layer("Reporting").definedBy("io.github.arthursouto.claraapi.reporting..")
            .whereLayer("Shared").mayNotAccessAnyLayer()
            .whereLayer("Identity").mayOnlyAccessLayers("Shared")
            .whereLayer("Customers").mayOnlyAccessLayers("Identity", "Shared")
            .whereLayer("Scheduling").mayOnlyAccessLayers("Identity", "Customers", "Messaging", "Shared")
            .whereLayer("Messaging").mayOnlyAccessLayers("Scheduling", "Customers", "Shared")
            .whereLayer("Reporting").mayOnlyAccessLayers("Scheduling", "Shared")
            .as("FF-LAY-02: a bounded context only uses the contexts listed for it");
}
