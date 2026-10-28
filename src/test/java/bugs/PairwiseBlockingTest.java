package bugs;

import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * The optimised SHIQ blocking conditions can fail for nodes that repeat their ancestors exactly;
 * nothing else blocked them, and the tree grew until the heap ran out. Pairwise blocking now
 * applies there.
 */
class PairwiseBlockingTest {

    @Test
    void shouldBlockRepeatingNodesWithInverseRolesAndNumberRestrictions() {
        // every q-successor of a C6 is a C4 and C6 with at least 2 q-successors; p = q- and
        // p [= q, so every C4 has at most 2 neighbours in both directions
        assertTimeoutPreemptively(Duration.ofSeconds(20), () -> {
            OWLOntology o = OWLManager.createOWLOntologyManager()
                .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                    "Prefix(:=<urn:test#>)", "Ontology(<urn:test>",
                    "SubObjectPropertyOf(:p :q)", "InverseObjectProperties(:p :q)",
                    "SubClassOf(:C4 ObjectMaxCardinality(2 :p))",
                    "SubClassOf(:C6 ObjectAllValuesFrom(:q ObjectIntersectionOf("
                        + "ObjectIntersectionOf(:C4 :C6) ObjectMinCardinality(2 :q))))",
                    "ObjectPropertyAssertion(:q :i5 :i4)", "ObjectPropertyAssertion(:q :i7 :i8)",
                    "ObjectPropertyAssertion(:p :i8 :i2)", ")")));
            OWLReasoner r = new JFactFactory().createReasoner(o);
            assertTrue(r.isConsistent());
            r.precomputeInferences(InferenceType.CLASS_HIERARCHY);
        });
    }
}
