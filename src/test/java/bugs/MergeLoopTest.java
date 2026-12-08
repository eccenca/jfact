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
 * Merging a node into its r-neighbour makes the r-edge a loop; applying the node's universal
 * restrictions to it adds concepts to the label they are read from, which threw a
 * ConcurrentModificationException.
 */
class MergeLoopTest {

    private static final String NS = "urn:test#";

    @Test
    void shouldMergeANodeIntoItsNeighbour() throws OWLOntologyCreationException {
        OWLOntologyManager m = OWLManager.createOWLOntologyManager();
        OWLDataFactory df = m.getOWLDataFactory();
        OWLOntology o = m.createOntology(IRI.create("urn:test"));
        OWLObjectProperty r = df.getOWLObjectProperty(IRI.create(NS + "r"));
        OWLObjectProperty s = df.getOWLObjectProperty(IRI.create(NS + "s"));
        OWLObjectProperty t = df.getOWLObjectProperty(IRI.create(NS + "t"));
        OWLClass a = df.getOWLClass(IRI.create(NS + "A"));
        OWLClass d = df.getOWLClass(IRI.create(NS + "D"));
        OWLClass e = df.getOWLClass(IRI.create(NS + "E"));
        OWLClass f = df.getOWLClass(IRI.create(NS + "F"));
        OWLClass g = df.getOWLClass(IRI.create(NS + "G"));
        OWLNamedIndividual ia = df.getOWLNamedIndividual(IRI.create(NS + "a"));
        OWLNamedIndividual ib = df.getOWLNamedIndividual(IRI.create(NS + "b"));
        m.addAxiom(o, df.getOWLSubClassOfAxiom(a,
            df.getOWLObjectAllValuesFrom(r, df.getOWLObjectAllValuesFrom(s, d))));
        m.addAxiom(o, df.getOWLSubClassOfAxiom(a,
            df.getOWLObjectAllValuesFrom(r, df.getOWLObjectAllValuesFrom(t, e))));
        m.addAxiom(o, df.getOWLSubClassOfAxiom(a,
            df.getOWLObjectAllValuesFrom(r, df.getOWLObjectSomeValuesFrom(s, f))));
        m.addAxiom(o, df.getOWLClassAssertionAxiom(a, ib));
        // a is b (a is no G), which makes the r-edge from a to b a loop
        m.addAxiom(o, df.getOWLClassAssertionAxiom(
            df.getOWLObjectUnionOf(df.getOWLObjectOneOf(ib), g), ia));
        m.addAxiom(o, df.getOWLClassAssertionAxiom(df.getOWLObjectComplementOf(g), ia));
        m.addAxiom(o, df.getOWLObjectPropertyAssertionAxiom(r, ia, ib));
        OWLReasoner reasoner = new JFactFactory().createReasoner(o);
        reasoner.precomputeInferences(InferenceType.CLASS_ASSERTIONS);
        Set<String> same = reasoner.getSameIndividuals(ia).entities()
            .map(i -> i.getIRI().getShortForm()).collect(Collectors.toCollection(TreeSet::new));
        assertEquals(Set.of("a", "b"), same);
    }
}
