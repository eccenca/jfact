package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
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
