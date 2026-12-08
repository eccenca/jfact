package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.AddImport;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLAxiom;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import org.semanticweb.owlapi.model.OWLSubClassOfAxiom;

import uk.ac.manchester.cs.jfact.JFactReasoner;

/**
 * The reasoner loads the axioms in an order that depends only on them, not on the order of
 * OWLAPI's collections, which can differ between runs: with the order, the time to classify wine
 * varied between 5 seconds and many minutes.
 */
class LoadOrderTest {

    @Test
    void shouldLoadTheAxiomsOfATypeSortedAndOnce() throws OWLOntologyCreationException {
        OWLOntologyManager m = OWLManager.createOWLOntologyManager();
        OWLDataFactory df = m.getOWLDataFactory();
        OWLOntology imported = m.createOntology(IRI.create("urn:test:imported"));
        OWLOntology o = m.createOntology(IRI.create("urn:test:main"));
        m.applyChange(new AddImport(o, df.getOWLImportsDeclaration(IRI.create("urn:test:imported"))));
        List<OWLSubClassOfAxiom> axioms = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            axioms.add(df.getOWLSubClassOfAxiom(df.getOWLClass(IRI.create("urn:test#C" + i)),
                df.getOWLClass(IRI.create("urn:test#D" + i % 7))));
        }
        // added in reverse order, half of them to both ontologies
        for (int i = axioms.size() - 1; i >= 0; i--) {
            m.addAxiom(i % 2 == 0 ? o : imported, axioms.get(i));
            if (i % 5 == 0) {
                m.addAxiom(o, axioms.get(i));
                m.addAxiom(imported, axioms.get(i));
            }
        }
        List<OWLAxiom> subClassAxioms = JFactReasoner.importsIncluded(o).stream()
            .filter(ax -> ax instanceof OWLSubClassOfAxiom).collect(Collectors.toList());
        assertEquals(axioms.stream().sorted().collect(Collectors.toList()), subClassAxioms);
    }

    @Test
    void shouldLoadTheAxiomsInTheOrderOfASeed() throws OWLOntologyCreationException {
        OWLOntologyManager m = OWLManager.createOWLOntologyManager();
        OWLDataFactory df = m.getOWLDataFactory();
        OWLOntology o = m.createOntology(IRI.create("urn:test:main"));
        for (int i = 0; i < 50; i++) {
            m.addAxiom(o, df.getOWLSubClassOfAxiom(df.getOWLClass(IRI.create("urn:test#C" + i)),
                df.getOWLClass(IRI.create("urn:test#D" + i % 7))));
        }
        List<OWLAxiom> sorted = JFactReasoner.importsIncluded(o, null);
        assertEquals(JFactReasoner.importsIncluded(o), sorted);
        List<OWLAxiom> seeded = JFactReasoner.importsIncluded(o, Long.valueOf(1));
        // another order of the same axioms, the same in every call
        assertEquals(new HashSet<>(sorted), new HashSet<>(seeded));
        assertEquals(sorted.size(), seeded.size());
        assertNotEquals(sorted, seeded);
        assertEquals(seeded, JFactReasoner.importsIncluded(o, Long.valueOf(1)));
        assertNotEquals(seeded, JFactReasoner.importsIncluded(o, Long.valueOf(2)));
    }

    @Test
    void shouldOrderChangedAxiomsAsTheFirstLoad() throws OWLOntologyCreationException {
        // flush() gives the kernel the added axioms in this order, not in that of a set
        OWLOntologyManager m = OWLManager.createOWLOntologyManager();
        OWLDataFactory df = m.getOWLDataFactory();
        OWLOntology o = m.createOntology(IRI.create("urn:test:main"));
        for (int i = 0; i < 30; i++) {
            m.addAxiom(o, df.getOWLSubClassOfAxiom(df.getOWLClass(IRI.create("urn:test#C" + i)),
                df.getOWLClass(IRI.create("urn:test#D" + i % 7))));
            m.addAxiom(o, df.getOWLDeclarationAxiom(df.getOWLClass(IRI.create("urn:test#C" + i))));
        }
        for (Long seed : new Long[] {null, Long.valueOf(1)}) {
            List<OWLAxiom> loaded = JFactReasoner.importsIncluded(o, seed);
            List<OWLAxiom> reversed = new ArrayList<>(loaded);
            Collections.reverse(reversed);
            assertEquals(loaded, JFactReasoner.ordered(new LinkedHashSet<>(reversed), seed));
            assertEquals(loaded, JFactReasoner.ordered(new HashSet<>(loaded), seed));
        }
    }
}
