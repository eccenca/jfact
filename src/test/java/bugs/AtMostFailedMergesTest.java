package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLClass;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * When a merge of the at-most rule fails, its nodes are made different before the next pair is
 * tried. Before, the rule tried the same merges in every order: with many neighbours (here p is
 * symmetric, as p is a sub-property of its inverse q, or there are nominals with inverse roles),
 * the search didn't finish in 30 minutes. Both ontologies are reduced from random ones; HermiT
 * finds the same results within seconds.
 */
class AtMostFailedMergesTest {

    private static OWLOntology load(List<String> axioms) throws OWLOntologyCreationException {
        List<String> lines = new ArrayList<>(Arrays.asList("Prefix(:=<urn:f#>)", "Ontology(<urn:test>"));
        lines.addAll(axioms);
        lines.add(")");
        return OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n", lines)));
    }

    @Test
    void shouldClassifyWithMergesOfSymmetricNeighbours() throws OWLOntologyCreationException {
        OWLOntology o = load(Arrays.asList(
            "SubClassOf(:C9 ObjectSomeValuesFrom(:q ObjectAllValuesFrom(:q ObjectMinCardinality(2 :p))))",
            "SubClassOf(:C6 ObjectAllValuesFrom(:p ObjectHasValue(:q :i4)))",
            "SubClassOf(:C8 ObjectSomeValuesFrom(:p ObjectIntersectionOf(ObjectSomeValuesFrom(:p :C1) :C6)))",
            "EquivalentClasses(:C12 ObjectUnionOf(ObjectMaxCardinality(2 :q) ObjectHasValue(:p :i0)))",
            "SubClassOf(:C12 ObjectIntersectionOf(ObjectUnionOf(:C1 ObjectIntersectionOf(:C12 :C8)) :C5))",
            "InverseObjectProperties(:q :p)",
            "SubObjectPropertyOf(:p :q)",
            "ClassAssertion(ObjectUnionOf(ObjectIntersectionOf(:C9 :C8) ObjectComplementOf(:C12)) :i0)"));
        OWLDataFactory df = o.getOWLOntologyManager().getOWLDataFactory();
        assertTimeoutPreemptively(Duration.ofSeconds(30), () -> {
            OWLReasoner r = new JFactFactory().createReasoner(o);
            r.precomputeInferences(InferenceType.CLASS_HIERARCHY);
            assertEquals(Collections.singleton(df.getOWLThing()), r
                .getTypes(df.getOWLNamedIndividual(IRI.create("urn:f#i4")), false).getFlattened());
            OWLClass c12 = df.getOWLClass(IRI.create("urn:f#C12"));
            assertEquals(new HashSet<>(Arrays.asList(df.getOWLClass(IRI.create("urn:f#C5")), df.getOWLThing())),
                r.getSuperClasses(c12, false).getFlattened());
        });
    }

    @Test
    void shouldFindTheInconsistencyWithMergesOfNominals() throws OWLOntologyCreationException {
        OWLOntology o = load(Arrays.asList(
            "SubClassOf(:C5 :C1)",
            "SubClassOf(:C0 :C4)",
            "SubClassOf(:C0 ObjectOneOf(:i2 :i6 :i3))",
            "SubClassOf(:C1 ObjectHasValue(:q :i4))",
            "SubClassOf(:C0 ObjectMaxCardinality(2 :p))",
            "SubClassOf(:C1 :C2)",
            "EquivalentClasses(:C2 :C3)",
            "SubClassOf(:C1 ObjectSomeValuesFrom(:p ObjectSomeValuesFrom(:p ObjectAllValuesFrom(:q :C0))))",
            "DisjointClasses(:C0 :C5)",
            "SubClassOf(:C4 ObjectIntersectionOf(:C4 ObjectIntersectionOf(:C1 ObjectUnionOf(:C1 :C3))))",
            "InverseObjectProperties(:q :p)",
            "ClassAssertion(ObjectUnionOf(:C5 ObjectAllValuesFrom(:q :C0)) :i4)",
            "ClassAssertion(ObjectSomeValuesFrom(:p :C5) :i2)",
            "ClassAssertion(ObjectComplementOf(:C3) :i3)",
            "ClassAssertion(ObjectOneOf(:i6) :i4)",
            "SubClassOf(:C1 ObjectHasValue(:p :i5))",
            "EquivalentClasses(:C3 ObjectSomeValuesFrom(:q ObjectSomeValuesFrom(:q ObjectIntersectionOf(:C1 :C0))))",
            "ClassAssertion(:C1 :i4)",
            "ClassAssertion(:C2 :i0)"));
        assertTimeoutPreemptively(Duration.ofSeconds(30),
            () -> assertFalse(new JFactFactory().createReasoner(o).isConsistent()));
    }
}
