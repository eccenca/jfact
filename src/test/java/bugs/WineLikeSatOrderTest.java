package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLNamedIndividual;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import org.semanticweb.owlapi.reasoner.InferenceType;

import uk.ac.manchester.cs.jfact.JFactFactory;
import uk.ac.manchester.cs.jfact.JFactReasoner;

/**
 * For an ontology like wine (more than 100 individuals, more references to them in class
 * expressions than individuals), the alternatives of a disjunction are tried smallest first, as
 * for other ontologies. Largest first, as FaCT++ chooses for them, made the consistency check of
 * wine take between 5 seconds and many minutes, depending on the order of the axioms.
 */
class WineLikeSatOrderTest {

    @Test
    void shouldTryTheSmallestAlternativesFirstForAnOntologyLikeWine()
        throws OWLOntologyCreationException {
        OWLOntologyManager m = OWLManager.createOWLOntologyManager();
        OWLDataFactory df = m.getOWLDataFactory();
        OWLOntology o = m.createOntology();
        List<OWLNamedIndividual> individuals = new ArrayList<>();
        for (int i = 0; i < 110; i++) {
            individuals.add(df.getOWLNamedIndividual(IRI.create("urn:test#i" + i)));
        }
        // two enumerations of all individuals: 220 references to 110 individuals
        m.addAxiom(o, df.getOWLEquivalentClassesAxiom(df.getOWLClass(IRI.create("urn:test#A")),
            df.getOWLObjectOneOf(individuals)));
        m.addAxiom(o, df.getOWLEquivalentClassesAxiom(df.getOWLClass(IRI.create("urn:test#B")),
            df.getOWLObjectOneOf(individuals)));
        JFactReasoner r = (JFactReasoner) new JFactFactory().createReasoner(o);
        r.precomputeInferences(InferenceType.CLASS_HIERARCHY);
        assertEquals("Sap", r.getConfiguration().getORSortSat());
    }
}
