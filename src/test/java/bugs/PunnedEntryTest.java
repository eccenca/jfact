package bugs;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * A class and an individual with the same IRI (punning) are different entries. They were equal,
 * so the DAG gave the individual the vertex of the class, and a defined class lost its told
 * superclass when that superclass was also an individual (ORE 2015 ore_ont_2313).
 */
class PunnedEntryTest {

    @ParameterizedTest
    @ValueSource(strings = {
        "EquivalentClasses(:A ObjectUnionOf(ObjectSomeValuesFrom(:r :B) ObjectSomeValuesFrom(:r :C)))",
        "EquivalentClasses(:A ObjectUnionOf(:B :C))",
        "EquivalentClasses(:A ObjectSomeValuesFrom(:r :B))"})
    void shouldKeepToldSuperclassThatIsAlsoAnIndividual(String definition)
        throws OWLOntologyCreationException {
        String ontology = "Prefix(:=<http://example.org/>)\n" + "Ontology(\n"
            + "Declaration(Class(:A)) Declaration(Class(:B)) Declaration(Class(:C)) Declaration(Class(:D))\n"
            + "Declaration(NamedIndividual(:D)) Declaration(ObjectProperty(:r))\n" + definition
            + "\nSubClassOf(:A :D)\nClassAssertion(owl:Thing :D)\n)";
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new ByteArrayInputStream(ontology.getBytes()));
        OWLDataFactory df = o.getOWLOntologyManager().getOWLDataFactory();
        OWLReasoner r = new JFactFactory().createReasoner(o);
        assertTrue(r.getSuperClasses(df.getOWLClass(IRI.create("http://example.org/A")), true)
            .containsEntity(df.getOWLClass(IRI.create("http://example.org/D"))));
    }
}
