package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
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
 * With anywhere blocking, a node can be blocked by a node that isn't its ancestor. When the
 * blocker was merged into another node, the blocked node stayed blocked and its existentials were
 * never expanded: here, the successor of i5 that closes a cycle of the transitive t through i5,
 * so that i5 was found an instance of r some {i5} but not of inverse(r) some {i5}, which means the
 * same (reduced from a random ontology).
 */
class PurgedBlockerTest {

    private static final String[] AXIOMS = { "Prefix(:=<urn:f#>)", "Ontology(<urn:test>",
                "TransitiveObjectProperty(:t)",
                "SubObjectPropertyOf(:p :t)",
                "SubObjectPropertyOf(:t :r)",
                "ObjectPropertyDomain(:t :C0)",
                "SubClassOf(:C1 ObjectAllValuesFrom(:r ObjectMinCardinality(1 :p)))",
                "SubClassOf(:C0 ObjectOneOf(:i2 :i4 :i7))",
                "ClassAssertion(ObjectMinCardinality(3 :p) :i3)",
                "NegativeObjectPropertyAssertion(:p :i6 :i4)",
                "ClassAssertion(ObjectHasValue(:p :i5) :i6)",
                "ObjectPropertyAssertion(:r :i5 :i7)",
                "ObjectPropertyAssertion(:t :i1 :i2)",
                "ClassAssertion(ObjectIntersectionOf(ObjectOneOf(:i3) :C1) :i3)",
                ")" };

    private static boolean entailed(boolean inverse) throws OWLOntologyCreationException {
        // a fresh reasoner for each question, so that no cached query is reused
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n", AXIOMS)));
        OWLDataFactory df = o.getOWLOntologyManager().getOWLDataFactory();
        OWLReasoner reasoner = new JFactFactory().createReasoner(o);
        OWLNamedIndividual i5 = df.getOWLNamedIndividual(IRI.create("urn:f#i5"));
        OWLObjectProperty r = df.getOWLObjectProperty(IRI.create("urn:f#r"));
        return reasoner.isEntailed(df.getOWLClassAssertionAxiom(
            df.getOWLObjectHasValue(inverse ? df.getOWLObjectInverseOf(r) : r, i5), i5));
    }

    @Test
    void shouldFindTheSelfRelationInBothDirections() throws OWLOntologyCreationException {
        assertTrue(entailed(false));
        assertTrue(entailed(true));
    }
}
