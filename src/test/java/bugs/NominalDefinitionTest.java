package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * C5 = {i6} makes C5 a synonym of i6; C5 = D for a complex D then made D the definition of the
 * nominal i6, which is unfolded only where {i6} is in a label, so D [= {i6} was lost.
 */
class NominalDefinitionTest {

    private static final String NS = "urn:test#";

    @Test
    void shouldKeepBothDirectionsOfAnEquivalenceWithANominal()
        throws OWLOntologyCreationException {
        // only i6 has at most 2 r-successors; i3 is a C0, not a C2, so it has at most 1: i3 is
        // i6, and C5 = {i6} is below C0
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<" + NS + ">)", "Ontology(<urn:test>", "DisjointClasses(:C0 :C2)",
                "SubClassOf(:C10 :C0)", "EquivalentClasses(:C2 ObjectMinCardinality(2 :r))",
                "EquivalentClasses(:C5 ObjectOneOf(:i6))",
                "EquivalentClasses(:C5 ObjectMaxCardinality(2 :r))",
                "ClassAssertion(:C10 :i3)", ")")));
        OWLDataFactory df = OWLManager.getOWLDataFactory();
        assertTrue(new JFactFactory().createReasoner(o)
            .isEntailed(df.getOWLSubClassOfAxiom(df.getOWLClass(IRI.create(NS + "C5")),
                df.getOWLClass(IRI.create(NS + "C0")))));
    }

    @Test
    void shouldNotMakeAnIndividualASynonymOfItself() {
        // C3 = C7 and C3 = {i8} make C7 a synonym of i8, and i8 : C3 makes i8 its own told
        // subsumer; with the singleton hierarchy transformed, i8 became a synonym of itself and
        // resolving it overflowed the stack
        assertTimeoutPreemptively(Duration.ofSeconds(20), () -> {
            OWLOntology o = OWLManager.createOWLOntologyManager()
                .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                    "Prefix(:=<urn:f#>)", "Ontology(<urn:test>",
                    "EquivalentClasses(:C7 ObjectUnionOf(ObjectIntersectionOf(:C4 :C6) :C1))",
                    "SubClassOf(:C0 :C2)",
                    "EquivalentClasses(:C3 :C7)",
                    "SubClassOf(:C5 :C4)",
                    "SubClassOf(:C5 ObjectIntersectionOf(ObjectIntersectionOf(ObjectOneOf(:i8 :i0) "
                        + "ObjectAllValuesFrom(:q :C1)) ObjectMaxCardinality(1 :q)))",
                    "EquivalentClasses(:C3 ObjectOneOf(:i8))",
                    "SubClassOf(:C4 ObjectMaxCardinality(2 :p))",
                    "SubClassOf(:C7 ObjectMaxCardinality(1 :r))",
                    "SubClassOf(:C7 ObjectSomeValuesFrom(:p ObjectAllValuesFrom(:p "
                        + "ObjectMinCardinality(2 :q))))",
                    "SubClassOf(:C4 ObjectSomeValuesFrom(:q ObjectComplementOf(:C6)))",
                    "SubClassOf(:C4 ObjectAllValuesFrom(:r ObjectHasValue(:r :i1)))",
                    "SubClassOf(:C7 :C1)",
                    "SubClassOf(:C5 :C3)",
                    "ObjectPropertyAssertion(:q :i1 :i2)",
                    "ClassAssertion(ObjectIntersectionOf(:C5 :C3) :i3)",
                    "ClassAssertion(ObjectSomeValuesFrom(:p ObjectIntersectionOf(:C1 :C2)) :i5)",
                    "ClassAssertion(ObjectUnionOf(ObjectComplementOf(:C0) "
                        + "ObjectUnionOf(:C2 :C3)) :i5)",
                    "ObjectPropertyAssertion(:r :i0 :i6)",
                    "DifferentIndividuals(:i2 :i6)",
                    "ObjectPropertyAssertion(:r :i0 :i1)",
                    "ObjectPropertyAssertion(:p :i0 :i6)",
                    "ObjectPropertyAssertion(:p :i5 :i6)",
                    "ClassAssertion(ObjectHasValue(:p :i0) :i3)",
                    "ObjectPropertyAssertion(:q :i2 :i5)",
                    "ClassAssertion(ObjectOneOf(:i3) :i0)",
                    "ClassAssertion(ObjectMinCardinality(3 :r) :i4)",
                    "ObjectPropertyAssertion(:q :i0 :i3)",
                    "ClassAssertion(ObjectAllValuesFrom(:r ObjectSomeValuesFrom(:q :C4)) :i4)",
                    "ClassAssertion(ObjectSomeValuesFrom(:p :C4) :i4)",
                    ")")));
            assertTrue(new JFactFactory().createReasoner(o).isConsistent());
        });
    }
}
