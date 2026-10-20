package bugs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLClass;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLNamedIndividual;
import org.semanticweb.owlapi.model.OWLObjectProperty;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * After every test, the d-blocked nodes are checked again; only the nodes that have a blocker are
 * gone through, instead of every node of the completion graph, which has one per individual. The
 * models here need blocking (an infinite r-chain) with inverse roles, where every d-blocked node
 * is checked.
 */
class BlockedRetestTest {

    private static final String NS = "urn:test#";

    @Test
    void shouldReasonWithBlockedNodesAndIndividuals() throws OWLOntologyCreationException {
        OWLOntologyManager m = OWLManager.createOWLOntologyManager();
        OWLDataFactory df = m.getOWLDataFactory();
        OWLOntology o = m.createOntology(IRI.create("urn:test"));
        OWLObjectProperty r = df.getOWLObjectProperty(IRI.create(NS + "r"));
        OWLObjectProperty s = df.getOWLObjectProperty(IRI.create(NS + "s"));
        OWLClass a = df.getOWLClass(IRI.create(NS + "A"));
        OWLClass b = df.getOWLClass(IRI.create(NS + "B"));
        OWLClass c = df.getOWLClass(IRI.create(NS + "C"));
        m.addAxiom(o, df.getOWLInverseObjectPropertiesAxiom(r, s));
        m.addAxiom(o, df.getOWLSubClassOfAxiom(a, df.getOWLObjectSomeValuesFrom(r, a)));
        m.addAxiom(o, df.getOWLSubClassOfAxiom(a, df.getOWLObjectAllValuesFrom(r, b)));
        // every B's s-predecessor, i.e. every A, is a C
        m.addAxiom(o, df.getOWLSubClassOfAxiom(b, df.getOWLObjectAllValuesFrom(s, c)));
        for (int i = 0; i < 20; i++) {
            m.addAxiom(o, df.getOWLClassAssertionAxiom(a,
                df.getOWLNamedIndividual(IRI.create(NS + "i" + i))));
        }
        OWLReasoner reasoner = new JFactFactory().createReasoner(o);
        reasoner.precomputeInferences(InferenceType.CLASS_HIERARCHY,
            InferenceType.CLASS_ASSERTIONS);
        assertEquals(Set.of("C", "Thing"), reasoner.getSuperClasses(a, false).entities()
            .map(e -> e.getIRI().getShortForm()).collect(Collectors.toCollection(TreeSet::new)));
        for (int i = 0; i < 20; i++) {
            OWLNamedIndividual ind = df.getOWLNamedIndividual(IRI.create(NS + "i" + i));
            Set<String> types = reasoner.getTypes(ind, false).entities()
                .map(e -> e.getIRI().getShortForm()).collect(Collectors.toCollection(TreeSet::new));
            assertEquals(Set.of("A", "C", "Thing"), types);
        }
    }
}
