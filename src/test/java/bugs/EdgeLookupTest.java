package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLEntity;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * Whether an edge between two nodes of the completion graph already has a role is looked up in the
 * shorter of the two nodes' lists of arcs, through the reverse arcs: an individual related to n
 * others took O(n) for each edge added to it, O(n^2) in all.
 */
class EdgeLookupTest {

    private static final String NS = "urn:test#";
    private static final OWLDataFactory DF = OWLManager.getOWLDataFactory();

    private static Set<String> names(Stream<? extends OWLEntity> entities) {
        return entities.map(e -> e.getIRI().getShortForm())
            .collect(Collectors.toCollection(TreeSet::new));
    }

    private static Set<String> set(String... names) {
        return new TreeSet<>(Set.of(names));
    }

    private static OWLReasoner reasoner(CharSequence axioms) throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager().loadOntologyFromOntologyDocument(
            new StringDocumentSource("Prefix(:=<" + NS + ">)\nOntology(<urn:test>\n" + axioms + "\n)"));
        return new JFactFactory().createReasoner(o);
    }

    private static Set<String> types(OWLReasoner r, String individual) {
        return names(r.getTypes(DF.getOWLNamedIndividual(IRI.create(NS + individual)), true)
            .entities());
    }

    @Test
    void shouldReasonAboutAnIndividualRelatedToManyOthers() throws Exception {
        StringBuilder axioms = new StringBuilder(String.join("\n",
            "InverseObjectProperties(:p :invP)", "SubObjectPropertyOf(:q :p)",
            "SubClassOf(:Hub ObjectAllValuesFrom(:p :B))",
            "SubClassOf(ObjectSomeValuesFrom(:invP :Hub) :Spoke)",
            "FunctionalObjectProperty(:f)", "ClassAssertion(:Hub :h)",
            "ObjectPropertyAssertion(:f :h :x)", "ObjectPropertyAssertion(:f :h :y)",
            "ClassAssertion(:X :x)", "ClassAssertion(:Y :y)"));
        for (int k = 0; k < 200; k++) {
            // the same pair with a sub-property and its super-property, and with the inverse
            axioms.append("\nObjectPropertyAssertion(:q :h :i").append(k).append(')');
            axioms.append("\nObjectPropertyAssertion(:p :h :i").append(k).append(')');
            axioms.append("\nObjectPropertyAssertion(:invP :i").append(k).append(" :h)");
        }
        OWLReasoner r = reasoner(axioms);
        r.precomputeInferences(InferenceType.CLASS_ASSERTIONS);
        assertTrue(r.isConsistent());
        assertEquals(set("B", "Spoke"), types(r, "i7"));
        assertEquals(set("Hub"), types(r, "h"));
        // f is functional, so x and y are the same and have each other's types
        assertEquals(set("X", "Y"), types(r, "x"));
        assertEquals(set("x", "y"),
            names(r.getSameIndividuals(DF.getOWLNamedIndividual(IRI.create(NS + "y"))).entities()));
        assertEquals(200, r.getInstances(DF.getOWLClass(IRI.create(NS + "Spoke")), false)
            .entities().count());
    }

    @Test
    void shouldFindTheClashOfTooManyDistinctSuccessors() throws Exception {
        StringBuilder axioms = new StringBuilder(String.join("\n",
            "SubClassOf(:Hub ObjectMaxCardinality(150 :p))", "ClassAssertion(:Hub :h)"));
        StringBuilder distinct = new StringBuilder("DifferentIndividuals(");
        for (int k = 0; k < 151; k++) {
            axioms.append("\nObjectPropertyAssertion(:p :h :i").append(k).append(')');
            distinct.append(" :i").append(k);
        }
        assertTrue(reasoner(axioms).isConsistent());
        assertFalse(reasoner(axioms + "\n" + distinct + ")").isConsistent());
    }
}
