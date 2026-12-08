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
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * Whether a vertex is a direct parent of the entry being classified is decided by looking up the
 * vertices known to subsume the entry among its children, rather than going through all of its
 * children: realising n individuals of one class went through up to n children for each, which
 * was quadratic (200,000 individuals of one class: 6 minutes).
 */
class DirectParentTest {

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

    @Test
    void shouldNotGiveASuperclassOfADirectTypeAsDirectTypeWhenItHasManyInstances() {
        m.addAxiom(o, df.getOWLSubClassOfAxiom(c("C0"), c("C1")));
        m.addAxiom(o, df.getOWLSubClassOfAxiom(c("C1"), c("C2")));
        // individuals of both C0 and C1, before and after many individuals of C1 only, so that
        // C1 has more children than there are known subsumers when they are realised
        m.addAxiom(o, df.getOWLClassAssertionAxiom(c("C0"), i("a")));
        m.addAxiom(o, df.getOWLClassAssertionAxiom(c("C1"), i("a")));
        for (int k = 0; k < 50; k++) {
            m.addAxiom(o, df.getOWLClassAssertionAxiom(c("C1"), i("m" + k)));
        }
        m.addAxiom(o, df.getOWLClassAssertionAxiom(c("C0"), i("z")));
        m.addAxiom(o, df.getOWLClassAssertionAxiom(c("C1"), i("z")));
        m.addAxiom(o, df.getOWLClassAssertionAxiom(c("C2"), i("z")));
        OWLReasoner r = new JFactFactory().createReasoner(o);
        r.precomputeInferences(InferenceType.CLASS_HIERARCHY, InferenceType.CLASS_ASSERTIONS);
        assertEquals(set("C0"), types(r, i("a"), true));
        assertEquals(set("C0"), types(r, i("z"), true));
        assertEquals(set("C1"), types(r, i("m7"), true));
        assertEquals(set("C0", "C1", "C2", "Thing"), types(r, i("z"), false));
        assertEquals(set("C1", "C2", "Thing"), types(r, i("m7"), false));
        assertEquals(52, r.getInstances(c("C1"), false).entities().count());
        assertEquals(50, r.getInstances(c("C1"), true).entities().count());
        assertEquals(2, r.getInstances(c("C0"), true).entities().count());
    }

    @Test
    void shouldRealiseManyIndividualsOfOneClass() {
        for (int k = 0; k < 9; k++) {
            m.addAxiom(o, df.getOWLSubClassOfAxiom(c("C" + k), c("C" + (k + 1))));
        }
        int n = 20000;
        for (int k = 0; k < n; k++) {
            m.addAxiom(o, df.getOWLClassAssertionAxiom(c("C0"), i("i" + k)));
        }
        OWLReasoner r = new JFactFactory().createReasoner(o);
        r.precomputeInferences(InferenceType.CLASS_HIERARCHY, InferenceType.CLASS_ASSERTIONS);
        assertEquals(set("C0"), types(r, i("i123"), true));
        assertEquals(n, r.getInstances(c("C9"), false).entities().count());
        assertEquals(0, r.getInstances(c("C1"), true).entities().count());
    }
}
