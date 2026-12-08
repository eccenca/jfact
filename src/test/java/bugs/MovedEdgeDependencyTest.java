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
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.BufferingMode;

import uk.ac.manchester.cs.jfact.JFactReasoner;
import uk.ac.manchester.cs.jfact.kernel.options.JFactReasonerConfiguration;

/**
 * A merge moved an edge with the merge's dependencies only; an edge made by a choice then
 * looked deterministic, and a clash with it made an individual an instance of every class. It
 * shows only in some orders of the axioms, so the test tries several.
 */
class MovedEdgeDependencyTest {

    private static final String NS = "urn:f#";

    @Test
    void shouldKeepTheDependenciesOfAMovedEdge() throws OWLOntologyCreationException {
        StringBuilder declarations = new StringBuilder();
        for (int i = 0; i < 7; i++) {
            declarations.append("Declaration(Class(:C").append(i).append("))\n");
        }
        for (int i = 0; i < 10; i++) {
            declarations.append("Declaration(NamedIndividual(:i").append(i).append("))\n");
        }
        String text = String.join("\n", "Prefix(:=<" + NS + ">)", "Ontology(<urn:test>",
            declarations.toString(), "Declaration(ObjectProperty(:p))",
            "Declaration(ObjectProperty(:q))", "Declaration(ObjectProperty(:r))",
            "Declaration(ObjectProperty(:s))", "EquivalentClasses(:C3 ObjectHasValue(:s :i3))",
            "EquivalentClasses(:C3 ObjectAllValuesFrom(:s ObjectComplementOf(:C3)))",
            "ClassAssertion(ObjectComplementOf(:C3) :i1)", ")");
        OWLDataFactory df = OWLManager.getOWLDataFactory();
        for (long seed = 1; seed <= 10; seed++) {
            OWLOntology o = OWLManager.createOWLOntologyManager()
                .loadOntologyFromOntologyDocument(new StringDocumentSource(text));
            JFactReasoner r = new JFactReasoner(o,
                new JFactReasonerConfiguration().setAxiomOrderSeed(Long.valueOf(seed)),
                BufferingMode.BUFFERING);
            // C4 is only declared: i1 is not an instance
            assertFalse(r.isEntailed(df.getOWLClassAssertionAxiom(
                df.getOWLClass(IRI.create(NS + "C4")),
                df.getOWLNamedIndividual(IRI.create(NS + "i1")))), "seed " + seed);
        }
    }
}
