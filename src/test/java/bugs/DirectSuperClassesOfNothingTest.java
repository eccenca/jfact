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
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * The direct superclasses of owl:Nothing included C4, although C0 is below it: going up from
 * owl:Nothing through the individuals, the search reached C4 = C8 (through i) before C0 (through
 * j), and C0 then took out only C8, the primer of C4's node, leaving C4 as a node of its own. A
 * node all of whose classes were taken out remained as an empty node.
 */
class DirectSuperClassesOfNothingTest {

    @Test
    void shouldGiveOnlyTheLowestClasses() throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<urn:test#>)", "Ontology(<urn:test>",
                "EquivalentClasses(:C4 :C8)",
                "SubClassOf(:C0 :C4)",
                "ClassAssertion(:C4 :i)",
                "ClassAssertion(:C0 :j)", ")")));
        OWLReasoner r = new JFactFactory().createReasoner(o);
        r.precomputeInferences(InferenceType.CLASS_HIERARCHY);
        Set<Set<String>> supers = r.getSuperClasses(OWLManager.getOWLDataFactory().getOWLNothing(), true)
            .nodes().map(n -> n.entities().map(c -> c.getIRI().getShortForm()).collect(Collectors.toSet()))
            .collect(Collectors.toSet());
        assertEquals(Set.of(Set.of("C0")), supers);
    }
}
