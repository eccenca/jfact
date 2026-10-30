package bugs;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLNamedIndividual;
import org.semanticweb.owlapi.model.OWLObjectProperty;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * With anywhere blocking, a node can be blocked by a node that isn't its ancestor. When the
 * blocker was merged into another node, the blocked node stayed blocked and its existentials were
 * never expanded: here, the successor of i5 that closes a cycle of the transitive t through i5,
 * so that i5 was found an instance of r some {i5} but not of inverse(r) some {i5}, which means the
 * same (reduced from a random ontology).
 */
class PurgedBlockerTest {

    private static final String[] AXIOMS = { "Prefix(:=<urn:f#>)", "Ontology(<urn:test>",
                "TransitiveObjectProperty(:t)",
                "SubObjectPropertyOf(:p :t)",
                "SubObjectPropertyOf(:t :r)",
                "ObjectPropertyDomain(:t :C0)",
                "SubClassOf(:C1 ObjectAllValuesFrom(:r ObjectMinCardinality(1 :p)))",
                "SubClassOf(:C0 ObjectOneOf(:i2 :i4 :i7))",
                "ClassAssertion(ObjectMinCardinality(3 :p) :i3)",
                "NegativeObjectPropertyAssertion(:p :i6 :i4)",
                "ClassAssertion(ObjectHasValue(:p :i5) :i6)",
                "ObjectPropertyAssertion(:r :i5 :i7)",
                "ObjectPropertyAssertion(:t :i1 :i2)",
                "ClassAssertion(ObjectIntersectionOf(ObjectOneOf(:i3) :C1) :i3)",
                ")" };

    private static boolean entailed(boolean inverse) throws OWLOntologyCreationException {
        // a fresh reasoner for each question, so that no cached query is reused
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n", AXIOMS)));
        OWLDataFactory df = o.getOWLOntologyManager().getOWLDataFactory();
        OWLReasoner reasoner = new JFactFactory().createReasoner(o);
        OWLNamedIndividual i5 = df.getOWLNamedIndividual(IRI.create("urn:f#i5"));
        OWLObjectProperty r = df.getOWLObjectProperty(IRI.create("urn:f#r"));
        return reasoner.isEntailed(df.getOWLClassAssertionAxiom(
            df.getOWLObjectHasValue(inverse ? df.getOWLObjectInverseOf(r) : r, i5), i5));
    }

    @Test
    void shouldFindTheSelfRelationInBothDirections() throws OWLOntologyCreationException {
        assertTrue(entailed(false));
        assertTrue(entailed(true));
    }
}
