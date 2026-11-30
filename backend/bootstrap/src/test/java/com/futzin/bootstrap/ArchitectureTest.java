package com.futzin.bootstrap;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Garante que as dependências apontem sempre para dentro. */
@AnalyzeClasses(packages = "com.futzin", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule domainDependsOnlyOnTheJdk = classes()
            .that().resideInAPackage("com.futzin.domain..")
            .should().onlyDependOnClassesThat().resideInAnyPackage("com.futzin.domain..", "java..");

    @ArchTest
    static final ArchRule applicationDependsOnlyOnTheDomain = classes()
            .that().resideInAPackage("com.futzin.application..")
            .should().onlyDependOnClassesThat()
            .resideInAnyPackage("com.futzin.application..", "com.futzin.domain..", "java..");

    @ArchTest
    static final ArchRule pushAdapterDoesNotKnowOtherAdapters = noClasses()
            .that().resideInAPackage("com.futzin.adapter.push..")
            .should().dependOnClassesThat()
            .resideInAnyPackage("com.futzin.adapter.web..", "com.futzin.adapter.persistence..");

    @ArchTest
    static final ArchRule otherAdaptersDoNotKnowPush = noClasses()
            .that().resideInAnyPackage("com.futzin.adapter.web..", "com.futzin.adapter.persistence..")
            .should().dependOnClassesThat().resideInAPackage("com.futzin.adapter.push..");

    @ArchTest
    static final ArchRule webAdapterDoesNotKnowPersistence = noClasses()
            .that().resideInAPackage("com.futzin.adapter.web..")
            .should().dependOnClassesThat().resideInAPackage("com.futzin.adapter.persistence..");

    @ArchTest
    static final ArchRule persistenceAdapterDoesNotKnowWeb = noClasses()
            .that().resideInAPackage("com.futzin.adapter.persistence..")
            .should().dependOnClassesThat().resideInAPackage("com.futzin.adapter.web..");
}
