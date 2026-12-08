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
 * The test of disjoint roles (here for asymmetry) makes its root a nominal node and back. Here
 * the root is merged into the node of i1 in the nominal cloud, as every element is i1, so the
 * root of the tests is that node, which was then left a blockable node: the next test, of
 * transitivity, didn't finish.
 */
class DisjointRolesMergedRootTest {

    private static OWLOntology load(List<String> axioms) throws OWLOntologyCreationException {
        List<String> lines = new ArrayList<>(Arrays.asList("Prefix(:=<urn:f#>)", "Ontology(<urn:test>"));
        lines.addAll(axioms);
        lines.add(")");
        return OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n", lines)));
    }

    @Test
    void shouldKeepTheNodeOfTheIndividual() throws OWLOntologyCreationException {
        OWLOntology o = load(Arrays.asList(
            "Declaration(Class(:C0))",
            "Declaration(Class(:C1))",
            "Declaration(Class(:C2))",
            "Declaration(Class(:C3))",
            "Declaration(Class(:C4))",
            "Declaration(Class(:C5))",
            "Declaration(Class(:C6))",
            "Declaration(Class(:C7))",
            "Declaration(Class(:C8))",
            "Declaration(Class(:C9))",
            "Declaration(Class(:C10))",
            "Declaration(Class(:C11))",
            "Declaration(ObjectProperty(:p))",
            "Declaration(ObjectProperty(:q))",
            "Declaration(ObjectProperty(:r))",
            "Declaration(ObjectProperty(:s))",
            "Declaration(NamedIndividual(:i0))",
            "Declaration(NamedIndividual(:i1))",
            "Declaration(NamedIndividual(:i2))",
            "Declaration(NamedIndividual(:i3))",
            "Declaration(NamedIndividual(:i4))",
            "Declaration(NamedIndividual(:i5))",
            "Declaration(NamedIndividual(:i6))",
            "SubObjectPropertyOf(:s :r)",
            "InverseObjectProperties(:s :r)",
            "ReflexiveObjectProperty(:s)",
            "ObjectPropertyDomain(:s :C7)",
            "FunctionalObjectProperty(:s)",
            "EquivalentClasses(:C7 ObjectHasValue(:r :i5))",
            "SubClassOf(:C7 ObjectOneOf(:i1))"));
        OWLDataFactory df = o.getOWLOntologyManager().getOWLDataFactory();
        OWLObjectProperty p = df.getOWLObjectProperty(IRI.create("urn:f#p"));
        assertTimeoutPreemptively(Duration.ofSeconds(30), () -> {
            OWLReasoner r = new JFactFactory().createReasoner(o);
            assertFalse(r.isEntailed(df.getOWLAsymmetricObjectPropertyAxiom(p)));
            org.junit.jupiter.api.Assertions.assertTrue(r.isEntailed(df.getOWLTransitiveObjectPropertyAxiom(p)));
        });
    }
}
