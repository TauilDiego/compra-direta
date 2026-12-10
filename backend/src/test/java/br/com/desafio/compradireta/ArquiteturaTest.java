package br.com.desafio.compradireta;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

import br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor.IApurarVencedorStrategy;

/**
 * Versão executável das regras de .agents/rules/. Cada regra cita o ID correspondente no
 * "because", para que a falha aponte direto para o arquivo de regra.
 */
@AnalyzeClasses(packages = "br.com.desafio.compradireta", importOptions = ImportOption.DoNotIncludeTests.class)
class ArquiteturaTest {

    @ArchTest
    static final ArchRule dominioNaoDependeDeAdapterNemApplication = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage("..adapter..", "..application..")
            .because("ARQ-02: o domínio não conhece as camadas de fora (arquitetura.md)");

    @ArchTest
    static final ArchRule dominioNaoDependeDeSpring = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAPackage("org.springframework..")
            .because("ARQ-03: o domínio não usa Spring (arquitetura.md)");

    @ArchTest
    static final ArchRule jpaSomenteNasEntidades = noClasses()
            .that().resideOutsideOfPackage("..domain.entity..")
            .should().dependOnClassesThat().resideInAPackage("jakarta.persistence..")
            .because("ARQ-04: anotações JPA só nas entidades de domain/entity (arquitetura.md)");

    @ArchTest
    static final ArchRule adapterNaoDependeDeApplication = noClasses()
            .that().resideInAPackage("..adapter..")
            .should().dependOnClassesThat().resideInAPackage("..application..")
            .because("ARQ-05: quem monta é a application; o adapter não a conhece (arquitetura.md)");

    @ArchTest
    static final ArchRule semComponenteSpringNoDominioNemNoGateway = noClasses()
            .that().resideInAnyPackage("..domain..", "..adapter.gateway..")
            .should().beMetaAnnotatedWith(Component.class)
            .because("DI-01: use cases e implementações de portas são montados nas factories (injecao-dependencia.md)");

    @ArchTest
    static final ArchRule factoriesSaoConfiguration = classes()
            .that().resideInAPackage("..application.factory..")
            .should().beAnnotatedWith(Configuration.class)
            .because("DI-02: toda factory é uma classe @Configuration (injecao-dependencia.md)");

    @ArchTest
    static final ArchRule useCasesMoramNoPacoteDeUseCase = classes()
            .that().haveSimpleNameEndingWith("UseCase").and().areNotInterfaces()
            .should().resideInAPackage("..domain.usecase..")
            .because("UC-01: use cases ficam em domain/usecase/<agregado>/<acao> (use-case.md)");

    @ArchTest
    static final ArchRule useCasesExpoemExecutar = classes()
            .that().haveSimpleNameEndingWith("UseCase").and().areNotInterfaces()
            .should(terMetodoPublicoChamado("executar"))
            .because("UC-03: o ponto de entrada do use case é executar(...) (use-case.md)");

    @ArchTest
    static final ArchRule portasDeDadosSaoInterfacesComPrefixoI = classes()
            .that().resideInAPackage("..domain.interfaces.dataprovider..")
            .should().beInterfaces()
            .andShould().haveNameMatching(".*\\.I[A-Z][A-Za-z]*DataProvider")
            .because("PA-01: portas de dados são interfaces I<Entidade>DataProvider (portas-e-adapters.md)");

    @ArchTest
    static final ArchRule implementacoesDePortaNoGateway = classes()
            .that().haveSimpleNameEndingWith("DataProviderImpl")
            .should().resideInAPackage("..adapter.gateway.dataprovider..")
            .because("PA-03: implementações de porta ficam em adapter/gateway/dataprovider (portas-e-adapters.md)");

    @ArchTest
    static final ArchRule portasDeIntegracaoSaoInterfacesComPrefixoI = classes()
            .that().resideInAPackage("..domain.interfaces.integration..")
            .should().beInterfaces()
            .andShould().haveNameMatching(".*\\.I[A-Z][A-Za-z]*Integration")
            .because("PA-05: portas de integração são interfaces I<Assunto>Integration (portas-e-adapters.md)");

    @ArchTest
    static final ArchRule implementacoesDeIntegracaoNoGateway = classes()
            .that().haveSimpleNameEndingWith("IntegrationImpl")
            .should().resideInAPackage("..adapter.gateway.integration..")
            .because("PA-05: implementações de integração ficam em adapter/gateway/integration (portas-e-adapters.md)");

    @ArchTest
    static final ArchRule rabbitTemplateSoNoGatewayDeIntegracao = noClasses()
            .that().resideOutsideOfPackages("..adapter.gateway.integration..", "..application..")
            .should().dependOnClassesThat().haveFullyQualifiedName("org.springframework.amqp.rabbit.core.RabbitTemplate")
            .because("MSG-02: só o adapter de integração publica na fila; a factory apenas o monta (mensageria.md)");

    @ArchTest
    static final ArchRule useCaseNaoConheceEstrategiaConcreta = noClasses()
            .that().resideInAPackage("..domain.usecase..")
            .and().resideOutsideOfPackage("..domain.usecase.extended..")
            .should().dependOnClassesThat(JavaClass.Predicates.assignableTo(IApurarVencedorStrategy.class)
                    .and(DescribedPredicate.not(JavaClass.Predicates.INTERFACES)))
            .because("UC-11: o use case escolhe a estratégia pelo resolvedor, nunca por classe concreta (use-case.md)");

    private static ArchCondition<JavaClass> terMetodoPublicoChamado(String nome) {
        return new ArchCondition<>("ter um método público chamado " + nome) {
            @Override
            public void check(JavaClass javaClass, ConditionEvents events) {
                boolean possui = javaClass.getMethods().stream()
                        .anyMatch(metodo -> metodo.getName().equals(nome)
                                && metodo.getModifiers().contains(JavaModifier.PUBLIC));
                if (!possui) {
                    events.add(SimpleConditionEvent.violated(javaClass,
                            javaClass.getName() + " não possui método público " + nome));
                }
            }
        };
    }
}
