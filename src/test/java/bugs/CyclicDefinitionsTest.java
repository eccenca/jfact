package bugs;

import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * A definition C = D is unfolded only where C or not C is in a label. If C is referenced in D,
 * directly or through other definitions, that's not enough: e.g. C = not C has no model, but
 * no label ever has C or not C.
 */
class CyclicDefinitionsTest {

    private static final String NS = "urn:test#";

    private static OWLReasoner reasoner(String axioms) throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(
                "Prefix(:=<" + NS + ">)\nPrefix(owl:=<http://www.w3.org/2002/07/owl#>)\n"
                    + "Ontology(<urn:test>\n" + axioms + "\n)"));
        return new JFactFactory().createReasoner(o);
    }

    @Test
    void shouldFindAClassDefinedAsItsComplementInconsistent()
        throws OWLOntologyCreationException {
        assertFalse(reasoner("EquivalentClasses(:A ObjectComplementOf(:A))").isConsistent());
    }

    @Test
    void shouldFindACycleThroughAnotherDefinition() throws OWLOntologyCreationException {
        // B = A, so A = not A
        assertFalse(reasoner(String.join("\n",
            "EquivalentClasses(:A ObjectComplementOf(:B))",
            "EquivalentClasses(:B ObjectUnionOf(:A ObjectIntersectionOf(:A :C)))"))
                .isConsistent());
    }

    @Test
    void shouldFindACycleThroughARestriction() throws OWLOntologyCreationException {
        // A = not B = some r Thing and not A, so A is empty and nothing has an r-successor;
        // finding the cycle goes through the restriction in B's definition
        String axioms = String.join("\n", "EquivalentClasses(:A ObjectComplementOf(:B))",
            "EquivalentClasses(:B ObjectUnionOf(ObjectAllValuesFrom(:r owl:Nothing) :A))");
        OWLDataFactory df = OWLManager.getOWLDataFactory();
        assertFalse(reasoner(axioms).isSatisfiable(df.getOWLObjectSomeValuesFrom(
            df.getOWLObjectProperty(IRI.create(NS + "r")), df.getOWLThing())));
        assertFalse(reasoner(axioms + "\nObjectPropertyAssertion(:r :a :b)").isConsistent());
    }
}
