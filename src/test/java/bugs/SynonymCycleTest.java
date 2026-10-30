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
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * The check against cycles of synonyms missed that the new synonym of a concept can be the concept
 * itself, or lead back to it: with three classes equivalent through equivalences and a told cycle,
 * a concept became its own synonym, and resolving it overflowed the stack (reduced from a random
 * ontology).
 */
class SynonymCycleTest {

    @Test
    void shouldClassifyEquivalentClassesInACycle() throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<urn:f#>)", "Ontology(<urn:test>", "EquivalentClasses(:C7 :C6)",
                "SubClassOf(:C7 :C4)", "SubClassOf(:C4 :C7)", "EquivalentClasses(:C6 :C4)", ")")));
        OWLReasoner reasoner = new JFactFactory().createReasoner(o);
        Set<String> equivalents = reasoner
            .getEquivalentClasses(o.getOWLOntologyManager().getOWLDataFactory()
                .getOWLClass(IRI.create("urn:f#C4")))
            .entities().map(c -> c.getIRI().getShortForm()).collect(Collectors.toSet());
        assertEquals(Set.of("C4", "C6", "C7"), equivalents);
    }
}
