package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * The subclasses of a class equivalent to owl:Nothing were the bottom node, i.e. the class itself;
 * OWLReasoner.getSubClasses() says the result is empty then.
 */
class SubClassesOfNothingTest {

    @Test
    void shouldGiveNoSubclassesOfAnUnsatisfiableClass() throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<urn:test#>)", "Prefix(owl:=<http://www.w3.org/2002/07/owl#>)",
                "Ontology(<urn:test>", "SubClassOf(:U owl:Nothing)", "SubClassOf(:A :B)", ")")));
        OWLDataFactory df = OWLManager.getOWLDataFactory();
        OWLReasoner r = new JFactFactory().createReasoner(o);
        for (boolean direct : new boolean[] {true, false}) {
            assertTrue(r.getSubClasses(df.getOWLClass(IRI.create("urn:test#U")), direct).isEmpty());
            assertTrue(r.getSubClasses(df.getOWLNothing(), direct).isEmpty());
            // a satisfiable class without subclasses still has the bottom node
            Set<String> subs = r.getSubClasses(df.getOWLClass(IRI.create("urn:test#A")), direct)
                .entities().map(c -> c.getIRI().getShortForm()).collect(Collectors.toSet());
            assertEquals(Set.of("Nothing", "U"), subs);
        }
    }
}
