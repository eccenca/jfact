package bugs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLClass;
import org.semanticweb.owlapi.model.OWLClassExpression;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * Two classes with the same definition are equivalent (#16). Each class being classified was
 * given TOP as a parent before its parents were searched, so it kept TOP as a parent besides its
 * direct ones, and the bottom-up search for its subclasses could stop early.
 */
class EquivalentDefinitionsTest {

    @Test
    void shouldFindClassesWithTheSameDefinitionEquivalent() throws OWLOntologyCreationException {
        OWLOntologyManager m = OWLManager.createOWLOntologyManager();
        OWLDataFactory df = m.getOWLDataFactory();
        String ns = "http://owl.api.tutorial#";
        OWLClass pizza = df.getOWLClass(IRI.create(ns + "Pizza"));
        OWLClass meatTopping = df.getOWLClass(IRI.create(ns + "MeatTopping"));
        OWLClass meatPizza1 = df.getOWLClass(IRI.create(ns + "MeatPizza1"));
        OWLClass meatPizza2 = df.getOWLClass(IRI.create(ns + "MeatPizza2"));
        OWLClassExpression definition = df.getOWLObjectIntersectionOf(pizza, df
            .getOWLObjectSomeValuesFrom(df.getOWLObjectProperty(IRI.create(ns + "hasTopping")), meatTopping));
        OWLOntology o = m.createOntology();
        m.addAxiom(o, df.getOWLEquivalentClassesAxiom(meatPizza1, definition));
        m.addAxiom(o, df.getOWLEquivalentClassesAxiom(meatPizza2, definition));
        OWLReasoner r = new JFactFactory().createReasoner(o);
        r.precomputeInferences(InferenceType.CLASS_HIERARCHY);
        assertTrue(r.getEquivalentClasses(meatPizza1).contains(meatPizza2));
        assertTrue(r.getEquivalentClasses(meatPizza2).contains(meatPizza1));
        // only the direct superclass, not owl:Thing besides it
        assertEquals(1, r.getSuperClasses(meatPizza1, true).nodes().count());
        assertTrue(r.getSuperClasses(meatPizza1, true).containsEntity(pizza));
    }
}
