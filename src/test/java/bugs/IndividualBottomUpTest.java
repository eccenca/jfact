package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLEntity;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * Realisation skips the bottom-up search for an individual that is not a nominal of the TBox:
 * nothing is subsumed by it. An individual that is a nominal of the TBox still gets it.
 */
class IndividualBottomUpTest {

    private static final String NS = "urn:test#";
    private static final OWLDataFactory DF = OWLManager.getOWLDataFactory();

    private static Set<String> names(Stream<? extends OWLEntity> entities) {
        return entities.map(e -> e.getIRI().getShortForm())
            .collect(Collectors.toCollection(TreeSet::new));
    }

    @Test
    void shouldRealiseIndividualsAndNominals() throws OWLOntologyCreationException {
        StringBuilder axioms = new StringBuilder(String.join("\n",
            "SubClassOf(:Mozzarella :Cheese)", "EquivalentClasses(:Solo ObjectOneOf(:solo))",
            "SubClassOf(:Solo :Cheese)", "ClassAssertion(:Mozzarella :solo)"));
        for (int i = 0; i < 20; i++) {
            axioms.append("\nClassAssertion(:Mozzarella :m").append(i).append(')');
        }
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(
                "Prefix(:=<" + NS + ">)\nOntology(<urn:test>\n" + axioms + "\n)"));
        OWLReasoner r = new JFactFactory().createReasoner(o);
        r.precomputeInferences(InferenceType.CLASS_ASSERTIONS);
        // Solo is {solo}, and solo is a Mozzarella, so Solo is below Mozzarella
        assertEquals(Set.of("Solo"),
            names(r.getTypes(DF.getOWLNamedIndividual(IRI.create(NS + "solo")), true).entities()));
        assertEquals(Set.of("solo"),
            names(r.getInstances(DF.getOWLClass(IRI.create(NS + "Solo")), false).entities()));
        for (int i = 0; i < 20; i++) {
            assertEquals(Set.of("Mozzarella"), names(
                r.getTypes(DF.getOWLNamedIndividual(IRI.create(NS + "m" + i)), true).entities()));
        }
        assertEquals(21,
            r.getInstances(DF.getOWLClass(IRI.create(NS + "Cheese")), false).entities().count());
    }
}
