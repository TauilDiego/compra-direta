package br.com.desafio.compradireta;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;

import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Versão executável da convenção de nomes de testes (TST-03 em .agents/rules/testes.md).
 */
@AnalyzeClasses(packages = "br.com.desafio.compradireta", importOptions = ImportOption.OnlyIncludeTests.class)
class ConvencaoDeTestesTest {

    @ArchTest
    static final ArchRule metodosDeTesteSeguemDeveQuandoTest = methods()
            .that().areAnnotatedWith(Test.class)
            .should().haveNameMatching("deve[A-Z][A-Za-z0-9]*Quando[A-Z][A-Za-z0-9]*Test")
            .because("TST-03: métodos de teste seguem deve<Comportamento>Quando<Cenario>Test (testes.md)");
}
