package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * An individual merged into a node that is itself merged into another one counted as merged into
 * the first node only, and was never tested for being the same as the individual of the last.
 */
class MergeChainTest {

    private static final String NS = "urn:test#";

    @Test
    void shouldFindSameIndividualsAtTheEndOfAChainOfMerges()
        throws OWLOntologyCreationException {
        // i8 (= i6) is a C9, so i5, its p-neighbour, is i0, i4 or i8, each a C9: i5 has at most
        // one q-successor, so i2 = i8
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<" + NS + ">)", "Ontology(<urn:test>",
                // the declarations decide the order of the merges
                "Declaration(Class(:C0))", "Declaration(Class(:C11))", "Declaration(Class(:C12))",
                "Declaration(Class(:C13))", "Declaration(Class(:C3))", "Declaration(Class(:C8))",
                "Declaration(Class(:C9))", "Declaration(ObjectProperty(:p))",
                "Declaration(ObjectProperty(:q))", "Declaration(NamedIndividual(:i0))",
                "Declaration(NamedIndividual(:i1))", "Declaration(NamedIndividual(:i2))",
                "Declaration(NamedIndividual(:i3))", "Declaration(NamedIndividual(:i4))",
                "Declaration(NamedIndividual(:i5))", "Declaration(NamedIndividual(:i6))",
                "Declaration(NamedIndividual(:i7))", "Declaration(NamedIndividual(:i8))",
                "InverseObjectProperties(:q :p)", "DisjointClasses(:C0 :C11)",
                "EquivalentClasses(:C12 ObjectOneOf(:i1 :i3 :i7))",
                "EquivalentClasses(:C13 :C8)", "SubClassOf(:C13 :C9)", "SubClassOf(:C3 :C12)",
                "SubClassOf(:C9 ObjectIntersectionOf(ObjectAllValuesFrom(:p "
                    + "ObjectUnionOf(:C11 :C9)) ObjectAllValuesFrom(:p ObjectOneOf(:i0 :i4 :i8))))",
                "SubClassOf(:C9 ObjectMaxCardinality(1 :q))", "ClassAssertion(:C8 :i0)",
                "ClassAssertion(:C0 :i4)", "ObjectPropertyAssertion(:q :i5 :i2)",
                "ObjectPropertyAssertion(:q :i5 :i8)", "ClassAssertion(:C13 :i6)",
                "ClassAssertion(:C3 :i6)", "SameIndividual(:i6 :i8)", ")")));
        assertEquals(Set.of("i2", "i6", "i8"),
            new JFactFactory().createReasoner(o)
                .getSameIndividuals(
                    OWLManager.getOWLDataFactory().getOWLNamedIndividual(IRI.create(NS + "i2")))
                .entities().map(i -> i.getIRI().getShortForm()).collect(Collectors.toSet()));
    }
}
