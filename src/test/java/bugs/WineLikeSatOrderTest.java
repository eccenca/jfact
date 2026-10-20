package bugs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLNamedIndividual;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import org.semanticweb.owlapi.reasoner.InferenceType;

import uk.ac.manchester.cs.jfact.JFactFactory;
import uk.ac.manchester.cs.jfact.JFactReasoner;

/**
 * For an ontology like wine (more than 100 individuals, more references to them in class
 * expressions than individuals), the alternatives of a disjunction are tried smallest first, as
 * for other ontologies. Largest first, as FaCT++ chooses for them, made the consistency check of
 * wine take between 5 seconds and many minutes, depending on the order of the axioms.
 */
class WineLikeSatOrderTest {

    @Test
    void shouldTryTheSmallestAlternativesFirstForAnOntologyLikeWine()
        throws OWLOntologyCreationException {
        OWLOntologyManager m = OWLManager.createOWLOntologyManager();
        OWLDataFactory df = m.getOWLDataFactory();
        OWLOntology o = m.createOntology();
        List<OWLNamedIndividual> individuals = new ArrayList<>();
        for (int i = 0; i < 110; i++) {
            individuals.add(df.getOWLNamedIndividual(IRI.create("urn:test#i" + i)));
        }
        // two enumerations of all individuals: 220 references to 110 individuals
        m.addAxiom(o, df.getOWLEquivalentClassesAxiom(df.getOWLClass(IRI.create("urn:test#A")),
            df.getOWLObjectOneOf(individuals)));
        m.addAxiom(o, df.getOWLEquivalentClassesAxiom(df.getOWLClass(IRI.create("urn:test#B")),
            df.getOWLObjectOneOf(individuals)));
        JFactReasoner r = (JFactReasoner) new JFactFactory().createReasoner(o);
        r.precomputeInferences(InferenceType.CLASS_HIERARCHY);
        assertEquals("Sap", r.getConfiguration().getORSortSat());
    }
}
