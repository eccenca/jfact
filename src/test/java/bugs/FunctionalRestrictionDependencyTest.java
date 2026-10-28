package bugs;

import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * For (some R C) with (<= 1 Q) in the label, R [= Q, the existing Q-neighbour gets C instead
 * of a new node. The new facts didn't depend on (<= 1 Q), so a clash with them looked like it
 * depended on no choice even where (<= 1 Q) was one.
 */
class FunctionalRestrictionDependencyTest {

    private static final String NS = "urn:test#";

    @Test
    void shouldNotEntailATypeThatOnlyAChoiceOfAtMostOneGives()
        throws OWLOntologyCreationException {
        // nothing has 3 q-successors, so the domain of q is (<= 1 q) or (<= 2 q): i2 can have
        // an r-successor besides i7, outside {i0 i2 i7}, so it is not a C0
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<" + NS + ">)", "Ontology(<urn:test>", "SubObjectPropertyOf(:r :q)",
                "EquivalentClasses(:C0 ObjectAllValuesFrom(:r ObjectOneOf(:i0 :i2 :i7)))",
                "EquivalentClasses(:C6 ObjectMinCardinality(3 :q))",
                "SubClassOf(:C6 ObjectMaxCardinality(1 :q))",
                "ObjectPropertyAssertion(:q :i2 :i7)", ")")));
        OWLDataFactory df = OWLManager.getOWLDataFactory();
        assertFalse(new JFactFactory().createReasoner(o)
            .isEntailed(df.getOWLClassAssertionAxiom(df.getOWLClass(IRI.create(NS + "C0")),
                df.getOWLNamedIndividual(IRI.create(NS + "i2")))));
    }
}
