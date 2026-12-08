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
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * The check against cycles of synonyms missed that the new synonym of a concept can be the concept
 * itself, or lead back to it: with three classes equivalent through equivalences and a told cycle,
 * a concept became its own synonym, and resolving it overflowed the stack (reduced from a random
 * ontology).
 */
class SynonymCycleTest {

    @Test
    void shouldClassifyEquivalentClassesInACycle() throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<urn:f#>)", "Ontology(<urn:test>", "EquivalentClasses(:C7 :C6)",
                "SubClassOf(:C7 :C4)", "SubClassOf(:C4 :C7)", "EquivalentClasses(:C6 :C4)", ")")));
        OWLReasoner reasoner = new JFactFactory().createReasoner(o);
        Set<String> equivalents = reasoner
            .getEquivalentClasses(o.getOWLOntologyManager().getOWLDataFactory()
                .getOWLClass(IRI.create("urn:f#C4")))
            .entities().map(c -> c.getIRI().getShortForm()).collect(Collectors.toSet());
        assertEquals(Set.of("C4", "C6", "C7"), equivalents);
    }
}
