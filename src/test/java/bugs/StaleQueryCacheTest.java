package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLNamedIndividual;
import org.semanticweb.owlapi.model.OWLObjectProperty;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * The kernel kept the last query concept to answer the same query again, but the query concept is
 * removed from the DAG in between (e.g. when the taxonomy is created), and the answer was read from
 * the cache of the entry at index 0: after asking whether r(i, c) is entailed (no), i was an
 * instance of r value c.
 */
class StaleQueryCacheTest {

    @Test
    void shouldAnswerTheSameQueryAgain() throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<urn:f#>)", "Ontology(<urn:test>", "Declaration(NamedIndividual(:c))",
                "ObjectPropertyAssertion(:r :i :b)", "ClassAssertion(:A :c)", ")")));
        OWLDataFactory df = o.getOWLOntologyManager().getOWLDataFactory();
        OWLReasoner reasoner = new JFactFactory().createReasoner(o);
        OWLNamedIndividual i = df.getOWLNamedIndividual(IRI.create("urn:f#i"));
        OWLNamedIndividual b = df.getOWLNamedIndividual(IRI.create("urn:f#b"));
        OWLNamedIndividual c = df.getOWLNamedIndividual(IRI.create("urn:f#c"));
        OWLObjectProperty r = df.getOWLObjectProperty(IRI.create("urn:f#r"));
        assertFalse(reasoner.isEntailed(df.getOWLObjectPropertyAssertionAxiom(r, i, c)));
        assertFalse(reasoner.isEntailed(df.getOWLClassAssertionAxiom(df.getOWLObjectHasValue(r, c), i)));
        assertFalse(reasoner.isEntailed(df.getOWLClassAssertionAxiom(df.getOWLObjectHasValue(r, c), i)));
        assertTrue(reasoner.isEntailed(df.getOWLObjectPropertyAssertionAxiom(r, i, b)));
        assertTrue(reasoner.isEntailed(df.getOWLClassAssertionAxiom(df.getOWLObjectHasValue(r, b), i)));
    }
}
