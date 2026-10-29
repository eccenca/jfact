package bugs;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * Deserializing a reasoner failed with a NullPointerException: the default serialization reads all
 * fields of an entry before setting any, and an entry reached again through its entity was put into
 * a hash set while its name, which its hash code is made from, was still null.
 */
class SerializationRoundtripTest {

    @Test
    void shouldDeserializeAReasoner() throws OWLOntologyCreationException, IOException,
        ClassNotFoundException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<urn:test#>)", "Ontology(<urn:test>",
                "EquivalentClasses(:A ObjectOneOf(:a :b))", "SubClassOf(:B :A)",
                "ClassAssertion(:B :c)", ")")));
        OWLReasoner r = new JFactFactory().createReasoner(o);
        assertTrue(r.isConsistent());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ObjectOutputStream stream = new ObjectOutputStream(out)) {
            stream.writeObject(r);
        }
        try (ObjectInputStream in =
            new ObjectInputStream(new ByteArrayInputStream(out.toByteArray()))) {
            OWLReasoner copy = (OWLReasoner) in.readObject();
            assertTrue(copy.isConsistent());
        }
    }
}
