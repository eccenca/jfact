package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * Merging a node prunes its blockable successors, but an edge to a pruned node from a node other
 * than its parent (e.g. a nominal node, after merging a successor of the pruned node into it)
 * stayed valid: the pruned node still satisfied an existential of that node, and the at-most rule
 * merged it again. A merge into a descendant pruned the node merged into. This ontology (reduced
 * from a random one) was found consistent; HermiT finds it inconsistent, as do 15 of its axioms
 * alone.
 */
class PrunedNodeEdgesTest {

    @Test
    void shouldFindTheOntologyInconsistent() throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<urn:f#>)", "Ontology(<urn:test>",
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
                "ClassAssertion(:C2 :i0)",
                ")")));
        assertFalse(new JFactFactory().createReasoner(o).isConsistent());
    }
}
