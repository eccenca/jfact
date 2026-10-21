package bugs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * The direct superclasses of owl:Nothing included C4, although C0 is below it: going up from
 * owl:Nothing through the individuals, the search reached C4 = C8 (through i) before C0 (through
 * j), and C0 then took out only C8, the primer of C4's node, leaving C4 as a node of its own. A
 * node all of whose classes were taken out remained as an empty node.
 */
class DirectSuperClassesOfNothingTest {

    @Test
    void shouldGiveOnlyTheLowestClasses() throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<urn:test#>)", "Ontology(<urn:test>",
                "EquivalentClasses(:C4 :C8)",
                "SubClassOf(:C0 :C4)",
                "ClassAssertion(:C4 :i)",
                "ClassAssertion(:C0 :j)", ")")));
        OWLReasoner r = new JFactFactory().createReasoner(o);
        r.precomputeInferences(InferenceType.CLASS_HIERARCHY);
        Set<Set<String>> supers = r.getSuperClasses(OWLManager.getOWLDataFactory().getOWLNothing(), true)
            .nodes().map(n -> n.entities().map(c -> c.getIRI().getShortForm()).collect(Collectors.toSet()))
            .collect(Collectors.toSet());
        assertEquals(Set.of(Set.of("C0")), supers);
    }
}
