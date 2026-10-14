package bugs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLClass;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLObjectProperty;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;
import uk.ac.manchester.cs.jfact.kernel.options.JFactReasonerConfiguration;

/** Logging to a stream (#13). */
class LogAdapterStreamTest {

    @Test
    void shouldPrintBytesCharsAndShorts() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        JFactReasonerConfiguration config =
            new JFactReasonerConfiguration().setLoggingActive(true).setRegularLogOutputStream(out);
        config.getLog().print('a').print((byte) 1).print((short) 2).println().print("");
        assertEquals("a12\n", new String(out.toByteArray(), StandardCharsets.UTF_8));
    }

    @Test
    void shouldReasonWithLoggingActive() throws OWLOntologyCreationException {
        OWLOntologyManager m = OWLManager.createOWLOntologyManager();
        OWLDataFactory df = m.getOWLDataFactory();
        OWLClass a = df.getOWLClass(IRI.create("urn:test#A"));
        OWLClass b = df.getOWLClass(IRI.create("urn:test#B"));
        OWLObjectProperty p = df.getOWLObjectProperty(IRI.create("urn:test#p"));
        OWLOntology o = m.createOntology();
        m.addAxiom(o, df.getOWLSubClassOfAxiom(a, df.getOWLObjectSomeValuesFrom(p, b)));
        m.addAxiom(o, df.getOWLSubClassOfAxiom(b, df.getOWLObjectComplementOf(a)));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        JFactReasonerConfiguration config =
            new JFactReasonerConfiguration().setLoggingActive(true).setRegularLogOutputStream(out);
        OWLReasoner r = new JFactFactory().createReasoner(o, config);
        assertTrue(r.isSatisfiable(a));
        assertFalse(r.isEntailed(df.getOWLSubClassOfAxiom(a, b)));
        assertTrue(out.size() > 0);
    }
}
