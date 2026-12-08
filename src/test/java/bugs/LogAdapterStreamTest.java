package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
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
