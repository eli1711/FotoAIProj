package studio.photoai;

import com.tngtech.archunit.junit.*;
import com.tngtech.archunit.lang.ArchRule;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

@AnalyzeClasses(packages="studio.photoai",importOptions=com.tngtech.archunit.core.importer.ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {
    @ArchTest static final ArchRule domainIsPure = noClasses().that().resideInAPackage("..domain..")
        .should().dependOnClassesThat().resideInAnyPackage("org.springframework..","jakarta.persistence..","..infrastructure..","..application..");
    @ArchTest static final ArchRule applicationDoesNotKnowAdapters = noClasses().that().resideInAPackage("..application..")
        .should().dependOnClassesThat().resideInAPackage("..infrastructure..");
    @ArchTest static final ArchRule modulesAreAcyclic = slices().matching("studio.photoai.(*)..").should().beFreeOfCycles();
}

