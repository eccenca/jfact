package bugs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import java.util.TreeSet;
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
 * Tests start from the model of the nominal cloud with its choices. A test whose clash depends on
 * one of these choices is repeated without them, as before.
 */
class NominalCloudChoicesTest {

    private static final String NS = "urn:test#";

    private static OWLReasoner reasoner(String axioms) throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(
                "Prefix(:=<" + NS + ">)\nOntology(<urn:test>\n" + axioms + "\n)"));
        OWLReasoner r = new JFactFactory().createReasoner(o);
        r.precomputeInferences(InferenceType.CLASS_HIERARCHY, InferenceType.CLASS_ASSERTIONS);
        return r;
    }

    private static Set<String> types(OWLReasoner r, String individual) {
        return r
            .getTypes(OWLManager.getOWLDataFactory()
                .getOWLNamedIndividual(IRI.create(NS + individual)), true)
            .entities().map(c -> c.getIRI().getShortForm())
            .collect(Collectors.toCollection(TreeSet::new));
    }

    @Test
    void shouldRealiseIndividualsThatDependOnAChoice() throws OWLOntologyCreationException {
        // as in the pizza ontology: every pizza is either not Italian or has a thin and crispy
        // base, a choice in the model of every pizza
        StringBuilder axioms = new StringBuilder(String.join("\n",
            "SubClassOf(:Pizza ObjectSomeValuesFrom(:hasBase :PizzaBase))",
            "SubClassOf(:ThinAndCrispyBase :PizzaBase)",
            "EquivalentClasses(:ThinAndCrispyPizza ObjectIntersectionOf(:Pizza "
                + "ObjectAllValuesFrom(:hasBase :ThinAndCrispyBase)))",
            "EquivalentClasses(:RealItalianPizza ObjectIntersectionOf(:Pizza "
                + "ObjectHasValue(:hasCountryOfOrigin :Italy)))",
            "SubClassOf(:RealItalianPizza ObjectAllValuesFrom(:hasBase :ThinAndCrispyBase))",
            "ObjectPropertyAssertion(:hasCountryOfOrigin :p0 :Italy)"));
        for (int i = 0; i < 10; i++) {
            axioms.append("\nClassAssertion(:Pizza :p").append(i).append(')');
        }
        OWLReasoner r = reasoner(axioms.toString());
        assertEquals(Set.of("RealItalianPizza"), types(r, "p0"));
        for (int i = 1; i < 10; i++) {
            assertEquals(Set.of("Pizza"), types(r, "p" + i));
        }
    }

    @Test
    void shouldRepeatATestThatClashesWithAChoice() throws OWLOntologyCreationException {
        // i3 is i4 (r is functional), C2 is empty, so i3 is a C3; C8 makes i0 i4 or i2, a choice
        OWLReasoner r = reasoner(String.join("\n", "SubClassOf(:C4 ObjectComplementOf(:C0))",
            "SubClassOf(:C4 :C9)", "SubClassOf(:C6 :C1)",
            "SubClassOf(:C9 ObjectComplementOf(:C3))", "SubClassOf(:C8 ObjectOneOf(:i4 :i2))",
            "SubClassOf(:C2 ObjectIntersectionOf(ObjectIntersectionOf(:C10 :C9) "
                + "ObjectIntersectionOf(:C3 :C9)))",
            "SubClassOf(:C7 :C6)", "DisjointClasses(:C10 :C2)", "DisjointClasses(:C11 :C0)",
            "FunctionalObjectProperty(:r)", "ClassAssertion(ObjectIntersectionOf(:C8 :C7) :i0)",
            "ObjectPropertyAssertion(:r :i0 :i3)", "ObjectPropertyAssertion(:q :i0 :i0)",
            "ClassAssertion(ObjectAllValuesFrom(:q :C0) :i1)",
            "ObjectPropertyAssertion(:q :i1 :i3)", "ClassAssertion(:C3 :i2)",
            "ObjectPropertyAssertion(:r :i2 :i4)", "ClassAssertion(ObjectUnionOf(:C2 :C3) :i3)",
            "ObjectPropertyAssertion(:p :i3 :i1)",
            "ClassAssertion(ObjectAllValuesFrom(:q :C10) :i4)",
            "ObjectPropertyAssertion(:r :i4 :i4)", "ObjectPropertyAssertion(:r :i4 :i3)"));
        assertEquals(Set.of("C0", "C3"), types(r, "i3"));
        assertEquals(Set.of("C0", "C3"), types(r, "i4"));
    }
}
