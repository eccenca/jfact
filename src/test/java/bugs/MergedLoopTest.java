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
 * A loop moved to the node a node is merged into is an edge in both directions. The universal
 * restrictions of that node were applied along one of its arcs only.
 */
class MergedLoopTest {

    @Test
    void shouldApplyUniversalRestrictionsAlongBothDirectionsOfAMergedLoop()
        throws OWLOntologyCreationException {
        // i5 is i0 or i3 and has a q-loop, i.e. a p-loop; both i0 and i3 have only C8 as
        // p-successors, so i5 is a C8, but it is a C7, disjoint with C8
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<urn:test#>)", "Ontology(<urn:test>",
                "InverseObjectProperties(:q :p)",
                "SubClassOf(ObjectOneOf(:i0) ObjectAllValuesFrom(:p :C8))",
                "SubClassOf(ObjectOneOf(:i3) ObjectAllValuesFrom(:p :C8))",
                "SubClassOf(:C7 ObjectComplementOf(:C8))",
                "ClassAssertion(ObjectIntersectionOf(ObjectOneOf(:i0 :i3) :C7) :i5)",
                "ObjectPropertyAssertion(:q :i5 :i5)", ")")));
        assertFalse(new JFactFactory().createReasoner(o).isConsistent());
    }
}
