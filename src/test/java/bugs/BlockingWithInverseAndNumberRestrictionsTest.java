package bugs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * Blocking with inverse roles and number restrictions: a node is only blocked if the blocker has
 * enough successors for its at-least restrictions (condition B4). Checking the blocked node's
 * successors instead let nodes be blocked wrongly, depending on the order of expansion, so the
 * classes of this ontology were found satisfiable in about half of the runs.
 */
class BlockingWithInverseAndNumberRestrictionsTest {

    @Test
    void shouldFindAllClassesUnsatisfiableInEveryRun() throws Exception {
        for (int run = 0; run < 20; run++) {
            OWLOntologyManager m = OWLManager.createOWLOntologyManager();
            OWLDataFactory df = m.getOWLDataFactory();
            OWLOntology o;
            try (InputStream in = getClass().getResourceAsStream("/consistent_but_all_unsat.ofn")) {
                o = m.loadOntologyFromOntologyDocument(in);
            }
            OWLReasoner r = new JFactFactory().createReasoner(o);
            assertTrue(r.isConsistent());
            for (String c : new String[] {"a", "b", "c", "d", "e"}) {
                assertFalse(r.isSatisfiable(df.getOWLClass(IRI.create("http://example.com/" + c))),
                    c + " in run " + run);
            }
            // the five classes and owl:Nothing
            assertEquals(6, r.getUnsatisfiableClasses().getSize(), "run " + run);
        }
    }
}
