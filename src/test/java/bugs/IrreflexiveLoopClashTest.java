package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLClass;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLObjectProperty;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * The clash of an irreflexivity with a loop that a merge brings depends on the irreflexivity too.
 * Here the test of not C3 merges its root (irreflexive in q) into the node of i7 by a choice, and
 * i4, with a q-loop, is i7: the clash had no dependency on that choice, not C3 was found
 * unsatisfiable, Thing a subclass of C3, and the taxonomy a cycle (StackOverflowError).
 */
class IrreflexiveLoopClashTest {

    private static OWLOntology load(List<String> axioms) throws OWLOntologyCreationException {
        List<String> lines = new ArrayList<>(Arrays.asList("Prefix(:=<urn:f#>)", "Ontology(<urn:test>"));
        lines.addAll(axioms);
        lines.add(")");
        return OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n", lines)));
    }

    @Test
    void shouldNotMakeThingASubclassOfASelfRestriction() throws OWLOntologyCreationException {
        OWLOntology o = load(Arrays.asList(
            "Declaration(Class(:C0))",
            "Declaration(Class(:C1))",
            "Declaration(Class(:C2))",
            "Declaration(Class(:C3))",
            "Declaration(Class(:C4))",
            "Declaration(Class(:C5))",
            "Declaration(Class(:C6))",
            "Declaration(ObjectProperty(:p))",
            "Declaration(ObjectProperty(:q))",
            "Declaration(ObjectProperty(:r))",
            "Declaration(NamedIndividual(:i0))",
            "Declaration(NamedIndividual(:i1))",
            "Declaration(NamedIndividual(:i2))",
            "Declaration(NamedIndividual(:i3))",
            "Declaration(NamedIndividual(:i4))",
            "Declaration(NamedIndividual(:i5))",
            "Declaration(NamedIndividual(:i6))",
            "Declaration(NamedIndividual(:i7))",
            "Declaration(NamedIndividual(:i8))",
            "SubClassOf(:C3 ObjectOneOf(:i7))",
            "EquivalentClasses(:C3 ObjectHasSelf(:q))",
            "ClassAssertion(ObjectIntersectionOf(ObjectHasSelf(:q) ObjectOneOf(:i0 :i1)) :i4)"));
        OWLDataFactory df = o.getOWLOntologyManager().getOWLDataFactory();
        assertTimeoutPreemptively(Duration.ofSeconds(30), () -> {
            OWLReasoner r = new JFactFactory().createReasoner(o);
            OWLClass c3 = df.getOWLClass(IRI.create("urn:f#C3"));
            r.getDisjointClasses(c3);
            assertFalse(r.getEquivalentClasses(df.getOWLThing()).contains(c3));
        });
    }
}
