package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLClass;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLEntity;
import org.semanticweb.owlapi.model.OWLNamedIndividual;
import org.semanticweb.owlapi.model.OWLObjectProperty;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import org.semanticweb.owlapi.reasoner.FreshEntitiesException;
import org.semanticweb.owlapi.reasoner.FreshEntityPolicy;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;
import org.semanticweb.owlapi.reasoner.SimpleConfiguration;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * Queries about an individual or property that the ontology doesn't mention: nothing is known
 * about it, so e.g. an unknown individual u is an instance of C iff owl:Thing SubClassOf C. The
 * kernel registered such an individual without a node in the completion graph, which the tableau
 * took for a clash ({u} unsatisfiable, getTypes gave owl:Nothing) or crashed on; an unknown
 * property couldn't be registered at all.
 */
class FreshIndividualTest {

    private static final String NS = "urn:test#";
    private OWLOntologyManager m;
    private OWLDataFactory df;
    private OWLOntology o;
    private final OWLNamedIndividual x = ind("x");
    private final OWLNamedIndividual u = ind("unknown");
    private final OWLObjectProperty p = prop("p");
    private final OWLClass a = cls("A");

    @BeforeEach
    void setUp() throws OWLOntologyCreationException {
        m = OWLManager.createOWLOntologyManager();
        df = m.getOWLDataFactory();
        o = m.createOntology(IRI.create("urn:test"));
        m.addAxiom(o, df.getOWLClassAssertionAxiom(a, x));
        m.addAxiom(o, df.getOWLObjectPropertyAssertionAxiom(p, x, x));
        m.addAxiom(o, df.getOWLSubClassOfAxiom(a, cls("B")));
    }

    private static OWLClass cls(String name) {
        return OWLManager.getOWLDataFactory().getOWLClass(IRI.create(NS + name));
    }

    private static OWLNamedIndividual ind(String name) {
        return OWLManager.getOWLDataFactory().getOWLNamedIndividual(IRI.create(NS + name));
    }

    private static OWLObjectProperty prop(String name) {
        return OWLManager.getOWLDataFactory().getOWLObjectProperty(IRI.create(NS + name));
    }

    private static Set<String> names(Stream<? extends OWLEntity> entities) {
        return entities.map(e -> e.getIRI().getShortForm())
            .collect(Collectors.toCollection(TreeSet::new));
    }

    private OWLReasoner reasoner() {
        OWLReasoner r = new JFactFactory().createReasoner(o);
        r.precomputeInferences(InferenceType.CLASS_ASSERTIONS);
        return r;
    }

    @Test
    void shouldAnswerQueriesAboutAnUnknownIndividual() {
        OWLReasoner r = reasoner();
        assertEquals(Set.of("Thing"), names(r.getTypes(u, true).entities()));
        assertEquals(Set.of("Thing"), names(r.getTypes(u, false).entities()));
        assertTrue(r.isSatisfiable(df.getOWLObjectOneOf(u)));
        assertEquals(Set.of("unknown"), names(r.getSameIndividuals(u).entities()));
        assertEquals(Set.of(), names(r.getDifferentIndividuals(u).entities()));
        assertEquals(Set.of(), names(r.getObjectPropertyValues(u, p).entities()));
        assertEquals(Set.of(), names(r.getInstances(df.getOWLObjectHasValue(p, u)).entities()));
        assertFalse(r.isEntailed(df.getOWLObjectPropertyAssertionAxiom(p, u, x)));
        assertFalse(r.isEntailed(df.getOWLClassAssertionAxiom(a, u)));
        assertFalse(r.isEntailed(df.getOWLDifferentIndividualsAxiom(u, x)));
        // the known individual is unaffected
        assertEquals(Set.of("A"), names(r.getTypes(x, true).entities()));
        assertEquals(Set.of("x"), names(r.getObjectPropertyValues(x, p).entities()));
    }

    @Test
    void shouldInferWhatHoldsForEveryIndividual() {
        // every individual has a p-successor x, so an unknown one too
        m.addAxiom(o, df.getOWLSubClassOfAxiom(df.getOWLThing(), df.getOWLObjectHasValue(p, x)));
        OWLReasoner r = reasoner();
        assertTrue(r.isEntailed(df.getOWLObjectPropertyAssertionAxiom(p, u, x)));
        assertEquals(Set.of("x"), names(r.getObjectPropertyValues(u, p).entities()));
    }

    @Test
    void shouldAnswerQueriesAboutAnUnknownProperty() {
        OWLReasoner r = reasoner();
        OWLObjectProperty q = prop("q");
        assertEquals(Set.of(), names(r.getObjectPropertyValues(x, q).entities()));
        assertTrue(r.isSatisfiable(df.getOWLObjectSomeValuesFrom(q, a)));
        assertEquals(Set.of("A"), names(r.getTypes(x, true).entities()));
    }

    @Test
    void shouldRejectAnUnknownIndividualIfFreshEntitiesAreDisallowed() {
        OWLReasoner r = new JFactFactory().createReasoner(o,
            new SimpleConfiguration(FreshEntityPolicy.DISALLOW, Long.MAX_VALUE));
        assertThrows(FreshEntitiesException.class, () -> r.getTypes(u, true));
    }
}
