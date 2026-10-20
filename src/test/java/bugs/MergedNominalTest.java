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
 * Classifying C13 classifies its told subsumer {i1} first, and so before the individual that i1
 * was merged into in the ABox model (i5 or i6), which the check whether i1 is the same as it
 * needs: this crashed once i1, as a nominal of the TBox, was no longer completely defined.
 */
class MergedNominalTest {

    @Test
    void shouldClassifyANominalMergedIntoAnotherIndividual() throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<urn:test#>)", "Ontology(<urn:test>",
                "SubClassOf(:C13 ObjectOneOf(:i1))",
                "ClassAssertion(ObjectOneOf(:i5 :i6) :i1)", ")")));
        OWLReasoner r = new JFactFactory().createReasoner(o);
        r.precomputeInferences(InferenceType.CLASS_HIERARCHY, InferenceType.CLASS_ASSERTIONS);
        Set<String> same = r
            .getSameIndividuals(OWLManager.getOWLDataFactory().getOWLNamedIndividual(IRI.create("urn:test#i1")))
            .entities().map(i -> i.getIRI().getShortForm()).collect(Collectors.toCollection(TreeSet::new));
        assertEquals(Set.of("i1"), same);
    }
}
