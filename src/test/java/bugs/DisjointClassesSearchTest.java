package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * The classes disjoint with a named class C are found by testing pairs from the top of the
 * taxonomy down instead of classifying the complement of C, which searched through the
 * individuals in the taxonomy too (4,000 pizzas linked to their toppings: up to 38 seconds for a
 * class). The results are the same.
 */
class DisjointClassesSearchTest {

    private static String disjoint(OWLReasoner reasoner, String name) {
        return reasoner.getDisjointClasses(OWLManager.getOWLDataFactory().getOWLClass(IRI.create("urn:test#" + name)))
            .entities().filter(c -> !c.isOWLNothing()).map(c -> c.getIRI().getShortForm()).sorted()
            .collect(Collectors.joining(" "));
    }

    @Test
    void shouldFindTheDisjointClasses() throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<urn:test#>)", "Ontology(<urn:test>", "DisjointClasses(:A :B)",
                "SubClassOf(:A1 :A)", "SubClassOf(:B1 :B)", "SubClassOf(:B2 :B1)",
                "EquivalentClasses(:NotA ObjectComplementOf(:A))", "SubClassOf(:AB :A)",
                "SubClassOf(:AB :E)", "SubClassOf(:E :F)", "Declaration(Class(:G))",
                "EquivalentClasses(:Empty ObjectIntersectionOf(:A :B))", "ClassAssertion(:A1 :a)",
                "ClassAssertion(:B2 :b)", "ObjectPropertyAssertion(:p :a :b)",
                "EquivalentClasses(:FromB ObjectHasValue(:p :b))", ")")));
        OWLReasoner reasoner = new JFactFactory().createReasoner(o);
        assertEquals("B B1 B2 Empty NotA", disjoint(reasoner, "A"));
        assertEquals("B B1 B2 Empty NotA", disjoint(reasoner, "A1"));
        assertEquals("A A1 AB Empty", disjoint(reasoner, "B2"));
        assertEquals("A A1 AB Empty", disjoint(reasoner, "NotA"));
        assertEquals("Empty", disjoint(reasoner, "G"));
        assertEquals("Empty", disjoint(reasoner, "F"));
        assertEquals("B B1 B2 Empty NotA", disjoint(reasoner, "AB"));
    }
}
