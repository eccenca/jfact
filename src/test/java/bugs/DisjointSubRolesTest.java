package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLObjectProperty;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * Of two disjoint roles R and S, R was disjoint with S and the sub-roles of S, but the sub-roles
 * of R weren't disjoint with S or its sub-roles: with R [= T and T asymmetric (disjoint with its
 * inverse), R was neither asymmetric nor irreflexive.
 */
class DisjointSubRolesTest {

    private static final String NS = "urn:test#";

    private static OWLReasoner reasoner(String... axioms) throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<" + NS + ">)", "Ontology(<urn:test>", String.join("\n", axioms), ")")));
        return new JFactFactory().createReasoner(o);
    }

    @Test
    void shouldMakeSubRolesOfAnAsymmetricRoleAsymmetric() throws OWLOntologyCreationException {
        OWLReasoner r = reasoner("SubObjectPropertyOf(:r :t)", "AsymmetricObjectProperty(:t)",
            "Declaration(ObjectProperty(:u))");
        OWLDataFactory df = OWLManager.getOWLDataFactory();
        OWLObjectProperty sub = df.getOWLObjectProperty(IRI.create(NS + "r"));
        OWLObjectProperty other = df.getOWLObjectProperty(IRI.create(NS + "u"));
        assertTrue(r.isEntailed(df.getOWLAsymmetricObjectPropertyAxiom(sub)));
        assertTrue(r.isEntailed(df.getOWLIrreflexiveObjectPropertyAxiom(sub)));
        assertFalse(r.isEntailed(df.getOWLAsymmetricObjectPropertyAxiom(other)));
    }

    @Test
    void shouldMakeSubRolesOfDisjointRolesDisjoint() throws OWLOntologyCreationException {
        OWLDataFactory df = OWLManager.getOWLDataFactory();
        OWLReasoner r = reasoner("DisjointObjectProperties(:a :b)", "SubObjectPropertyOf(:c :a)",
            "SubObjectPropertyOf(:d :b)");
        assertTrue(r.isEntailed(df.getOWLDisjointObjectPropertiesAxiom(
            df.getOWLObjectProperty(IRI.create(NS + "c")), df.getOWLObjectProperty(IRI.create(NS + "d")))));
        assertEquals(false, reasoner("DisjointObjectProperties(:a :b)", "SubObjectPropertyOf(:c :a)",
            "SubObjectPropertyOf(:d :b)", "ObjectPropertyAssertion(:c :i :j)",
            "ObjectPropertyAssertion(:d :i :j)").isConsistent());
    }
}
