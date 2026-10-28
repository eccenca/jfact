package bugs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * A GCI ({a} or {b} or ...) and C [= D is split and absorbed into the nominals, a -> (not C or
 * D), instead of into C, where it would apply to every C. E.g. Country = DomainConcept and
 * {America ... Italy} in the pizza ontology gave every pizza, topping and base a choice among
 * the countries.
 */
class NominalAbsorptionTest {

    private static final String NS = "urn:test#";

    @Test
    void shouldGiveTheTypesOfAUnionOfNominalsInAGCI() throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<" + NS + ">)", "Ontology(<urn:test>",
                "SubClassOf(ObjectIntersectionOf(:DomainConcept ObjectOneOf(:America :Italy)) "
                    + ":Country)",
                "ClassAssertion(:DomainConcept :America)", "ClassAssertion(:Pizza :Italy)",
                "ClassAssertion(:DomainConcept :p1)", ")")));
        OWLReasoner r = new JFactFactory().createReasoner(o);
        r.precomputeInferences(InferenceType.CLASS_ASSERTIONS);
        assertEquals(Set.of("America"),
            r.getInstances(OWLManager.getOWLDataFactory().getOWLClass(IRI.create(NS + "Country")),
                false).entities().map(i -> i.getIRI().getShortForm()).collect(Collectors.toSet()));
    }
}
