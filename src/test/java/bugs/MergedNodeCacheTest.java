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
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * The model cache of a node merged into another one took the other's label as deterministic,
 * although the merge depended on a choice; classification then took a concept of that label for
 * a subsumer.
 */
class MergedNodeCacheTest {

    private static final String NS = "urn:f#";

    @Test
    void shouldNotTakeTypesOfANodeMergedIntoByAChoice() throws OWLOntologyCreationException {
        // i0 is i3, i2 or i5; only i3 is a C1 (C4 is unsatisfiable), so i0 is not a C1
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<" + NS + ">)", "Ontology(<urn:test>",
                // the declarations decide the order, and so the merges, of the model
                "Declaration(Class(:C0))", "Declaration(Class(:C1))", "Declaration(Class(:C2))",
                "Declaration(Class(:C3))", "Declaration(Class(:C4))", "Declaration(Class(:C5))",
                "Declaration(Class(:C6))", "Declaration(Class(:C7))", "Declaration(Class(:C8))",
                "Declaration(Class(:C9))", "Declaration(Class(:C10))", "Declaration(Class(:C11))",
                "Declaration(ObjectProperty(:p))", "Declaration(ObjectProperty(:q))",
                "Declaration(ObjectProperty(:r))", "Declaration(ObjectProperty(:s))",
                "Declaration(NamedIndividual(:i0))", "Declaration(NamedIndividual(:i1))",
                "Declaration(NamedIndividual(:i2))", "Declaration(NamedIndividual(:i3))",
                "Declaration(NamedIndividual(:i4))", "Declaration(NamedIndividual(:i5))",
                "SubClassOf(:C4 ObjectIntersectionOf(:C11 ObjectComplementOf(:C4)))",
                "EquivalentClasses(:C6 ObjectIntersectionOf(:C1 ObjectOneOf(:i4 :i2)))",
                "ClassAssertion(ObjectIntersectionOf(ObjectUnionOf(:C1 :C4) "
                    + "ObjectUnionOf(:C5 :C1)) :i3)",
                "ClassAssertion(ObjectOneOf(:i3 :i2 :i5) :i0)", "SameIndividual(:i4 :i5)",
                ")")));
        OWLReasoner r = new JFactFactory().createReasoner(o);
        r.precomputeInferences(InferenceType.CLASS_HIERARCHY, InferenceType.CLASS_ASSERTIONS);
        OWLDataFactory df = OWLManager.getOWLDataFactory();
        assertFalse(r.getTypes(df.getOWLNamedIndividual(IRI.create(NS + "i0")), false)
            .containsEntity(df.getOWLClass(IRI.create(NS + "C1"))));
    }
}
