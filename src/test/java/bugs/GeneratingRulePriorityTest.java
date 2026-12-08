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
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * With GE after Exists in the to-do list, every new node made its Exists successor before an
 * ancestor got to its GE, so no node could be blocked by an ancestor that still lacked the
 * successors for its GE, and the tree grew until the heap ran out.
 */
class GeneratingRulePriorityTest {

    @Test
    void shouldBlockAChainOfExistsUnderAnAtLeast() {
        // every C3 has at least 3 q-successors, all C4; every C4 has a q-successor that is a C3
        assertTimeoutPreemptively(Duration.ofSeconds(20), () -> {
            OWLOntology o = OWLManager.createOWLOntologyManager()
                .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                    "Prefix(:=<urn:test#>)", "Ontology(<urn:test>",
                    "InverseObjectProperties(:q :p)", "EquivalentClasses(:C3 :C5)",
                    "SubClassOf(:C3 ObjectAllValuesFrom(:q :C4))",
                    "SubClassOf(:C3 ObjectMinCardinality(3 :q))",
                    "SubClassOf(:C4 ObjectSomeValuesFrom(:q "
                        + "ObjectIntersectionOf(:C5 ObjectComplementOf(:C2))))",
                    "SubClassOf(ObjectAllValuesFrom(:q :C4) :C3)",
                    "ObjectPropertyAssertion(:p :i3 :i1)", "ObjectPropertyAssertion(:q :i3 :i7)",
                    "ObjectPropertyAssertion(:p :i4 :i3)", "ObjectPropertyAssertion(:q :i7 :i5)",
                    ")")));
            OWLReasoner r = new JFactFactory().createReasoner(o);
            assertTrue(r.isConsistent());
            r.precomputeInferences(InferenceType.CLASS_HIERARCHY);
        });
    }
}
