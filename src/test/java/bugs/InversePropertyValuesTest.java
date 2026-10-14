package bugs;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.IRI;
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
 * Property values through inverse properties and super-properties. Of two properties stated to be
 * inverse, a named role must represent them: with an inverse role as representative, asking for
 * property values failed.
 */
class InversePropertyValuesTest {

    @Test
    void shouldGivePropertyValuesThroughInversesAndSuperProperties()
        throws OWLOntologyCreationException {
        OWLOntologyManager m = OWLManager.createOWLOntologyManager();
        OWLDataFactory df = m.getOWLDataFactory();
        OWLObjectProperty hasPet = df.getOWLObjectProperty(IRI.create("urn:test#has_pet"));
        OWLObjectProperty isPetOf = df.getOWLObjectProperty(IRI.create("urn:test#is_pet_of"));
        OWLObjectProperty likes = df.getOWLObjectProperty(IRI.create("urn:test#likes"));
        OWLNamedIndividual walt = df.getOWLNamedIndividual(IRI.create("urn:test#Walt"));
        OWLNamedIndividual huey = df.getOWLNamedIndividual(IRI.create("urn:test#Huey"));
        OWLOntology o = m.createOntology();
        m.addAxiom(o, df.getOWLInverseObjectPropertiesAxiom(hasPet, isPetOf));
        m.addAxiom(o, df.getOWLSubObjectPropertyOfAxiom(hasPet, likes));
        m.addAxiom(o, df.getOWLObjectPropertyAssertionAxiom(isPetOf, huey, walt));
        OWLReasoner r = new JFactFactory().createReasoner(o);
        r.precomputeInferences(InferenceType.CLASS_HIERARCHY, InferenceType.OBJECT_PROPERTY_HIERARCHY);
        assertTrue(r.getObjectPropertyValues(walt, hasPet).containsEntity(huey));
        assertTrue(r.getObjectPropertyValues(walt, likes).containsEntity(huey));
        assertTrue(r.getObjectPropertyValues(huey, isPetOf).containsEntity(walt));
        assertTrue(r.isEntailed(df.getOWLObjectPropertyAssertionAxiom(likes, walt, huey)));
    }
}
