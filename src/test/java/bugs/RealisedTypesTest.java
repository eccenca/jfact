package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLClass;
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
 * getTypes reads the types of an individual from the taxonomy that realisation built, instead of
 * classifying the query {i}, which ran a satisfiability test over a completion graph with a node
 * per individual: asking for the types of all individuals was quadratic.
 */
class RealisedTypesTest {

    private static final String NS = "urn:test#";
    private OWLOntologyManager m;
    private OWLDataFactory df;
    private OWLOntology o;

    @BeforeEach
    void setUp() throws OWLOntologyCreationException {
        m = OWLManager.createOWLOntologyManager();
        df = m.getOWLDataFactory();
        o = m.createOntology(IRI.create("urn:test"));
    }

    private OWLClass c(String name) {
        return df.getOWLClass(IRI.create(NS + name));
    }

    private OWLNamedIndividual i(String name) {
        return df.getOWLNamedIndividual(IRI.create(NS + name));
    }

    private static Set<String> types(OWLReasoner r, OWLNamedIndividual ind, boolean direct) {
        return r.getTypes(ind, direct).entities().map(cls -> cls.getIRI().getShortForm())
            .collect(Collectors.toCollection(TreeSet::new));
    }

    private static Set<String> set(String... names) {
        return new TreeSet<>(Set.of(names));
    }

    private OWLReasoner reasoner() {
        OWLReasoner r = new JFactFactory().createReasoner(o);
        r.precomputeInferences(InferenceType.CLASS_ASSERTIONS);
        return r;
    }

    @Test
    void shouldGiveTheTypesOfAssertedAndInferredIndividuals() {
        OWLObjectProperty p = df.getOWLObjectProperty(IRI.create(NS + "p"));
        m.addAxiom(o, df.getOWLSubClassOfAxiom(c("A"), c("B")));
        m.addAxiom(o, df.getOWLSubClassOfAxiom(df.getOWLObjectSomeValuesFrom(p, c("D")), c("E")));
        m.addAxiom(o, df.getOWLClassAssertionAxiom(c("A"), i("a")));
        m.addAxiom(o, df.getOWLObjectPropertyAssertionAxiom(p, i("a"), i("x")));
        m.addAxiom(o, df.getOWLClassAssertionAxiom(c("D"), i("x")));
        OWLReasoner r = reasoner();
        assertEquals(set("A", "E"), types(r, i("a"), true));
        assertEquals(set("A", "B", "E", "Thing"), types(r, i("a"), false));
        assertEquals(set("D"), types(r, i("x"), true));
    }

    @Test
    void shouldGiveTheTypesOfSameIndividualsToEach() {
        m.addAxiom(o, df.getOWLClassAssertionAxiom(c("A"), i("a")));
        m.addAxiom(o, df.getOWLClassAssertionAxiom(c("B"), i("b")));
        m.addAxiom(o, df.getOWLSameIndividualAxiom(i("a"), i("b")));
        OWLReasoner r = reasoner();
        assertEquals(set("A", "B"), types(r, i("a"), true));
        assertEquals(set("A", "B"), types(r, i("b"), true));
    }

    @Test
    void shouldGiveTheTypesOfIndividualsInferredToBeTheSameToEach() {
        // a functional property makes m1 and m2 the same, without a SameIndividual axiom
        OWLObjectProperty mother = df.getOWLObjectProperty(IRI.create(NS + "hasMother"));
        m.addAxiom(o, df.getOWLFunctionalObjectPropertyAxiom(mother));
        m.addAxiom(o, df.getOWLObjectPropertyAssertionAxiom(mother, i("x"), i("m1")));
        m.addAxiom(o, df.getOWLObjectPropertyAssertionAxiom(mother, i("x"), i("m2")));
        m.addAxiom(o, df.getOWLClassAssertionAxiom(c("A"), i("m1")));
        m.addAxiom(o, df.getOWLClassAssertionAxiom(c("B"), i("m2")));
        m.addAxiom(o, df.getOWLSubClassOfAxiom(df.getOWLObjectIntersectionOf(c("A"), c("B")), c("AB")));
        OWLReasoner r = reasoner();
        assertEquals(set("A", "AB", "B"), types(r, i("m1"), true));
        assertEquals(set("A", "AB", "B"), types(r, i("m2"), true));
    }

    @Test
    void shouldGiveAClassEquivalentToTheIndividualsNominal() {
        m.addAxiom(o, df.getOWLEquivalentClassesAxiom(c("C"), df.getOWLObjectOneOf(i("c"))));
        m.addAxiom(o, df.getOWLSubClassOfAxiom(c("C"), c("B")));
        OWLReasoner r = reasoner();
        assertEquals(set("C"), types(r, i("c"), true));
        assertEquals(set("B", "C", "Thing"), types(r, i("c"), false));
    }
}
