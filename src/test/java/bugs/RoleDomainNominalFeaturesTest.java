package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLClass;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLObjectProperty;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * The domains and ranges of the roles count for the features of every test, as they apply to
 * every edge. Here the domain of the reflexive s leads to the individuals only through a
 * disjunction; the tests of property characteristics ran in the reasoner without the nominal
 * cloud, merged their root into the node of an individual of the other reasoner's graph, where
 * the change outlived the test, and a later model cache read concepts of a removed query
 * (IndexOutOfBoundsException).
 */
class RoleDomainNominalFeaturesTest {

    private static OWLOntology load(List<String> axioms) throws OWLOntologyCreationException {
        List<String> lines = new ArrayList<>(Arrays.asList("Prefix(:=<urn:f#>)", "Ontology(<urn:test>"));
        lines.addAll(axioms);
        lines.add(")");
        return OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n", lines)));
    }

    @Test
    void shouldTestCharacteristicsWithTheNominalCloud() throws OWLOntologyCreationException {
        OWLOntology o = load(Arrays.asList(
            "Declaration(Class(:C0))",
            "Declaration(Class(:C1))",
            "Declaration(Class(:C2))",
            "Declaration(Class(:C3))",
            "Declaration(Class(:C4))",
            "Declaration(Class(:C5))",
            "Declaration(Class(:C6))",
            "Declaration(Class(:C7))",
            "Declaration(Class(:C8))",
            "Declaration(Class(:C9))",
            "Declaration(ObjectProperty(:p))",
            "Declaration(ObjectProperty(:q))",
            "Declaration(ObjectProperty(:r))",
            "Declaration(ObjectProperty(:s))",
            "Declaration(ObjectProperty(:t))",
            "Declaration(NamedIndividual(:i0))",
            "Declaration(NamedIndividual(:i1))",
            "Declaration(NamedIndividual(:i2))",
            "Declaration(NamedIndividual(:i3))",
            "Declaration(NamedIndividual(:i4))",
            "Declaration(NamedIndividual(:i5))",
            "Declaration(NamedIndividual(:i6))",
            "Declaration(NamedIndividual(:i7))",
            "ReflexiveObjectProperty(:s)",
            "ObjectPropertyDomain(:s :C0)",
            "SubClassOf(:C0 ObjectOneOf(:i5 :i1 :i2))"));
        OWLDataFactory df = o.getOWLOntologyManager().getOWLDataFactory();
        assertTimeoutPreemptively(Duration.ofSeconds(30), () -> {
            OWLReasoner r = new JFactFactory().createReasoner(o);
            for (String name : new String[] { "p", "q", "r", "s" }) {
                OWLObjectProperty p = df.getOWLObjectProperty(IRI.create("urn:f#" + name));
                for (org.semanticweb.owlapi.model.OWLObjectPropertyExpression e : Arrays.asList(p, p.getInverseProperty())) {
                    r.isEntailed(df.getOWLFunctionalObjectPropertyAxiom(e));
                    r.isEntailed(df.getOWLInverseFunctionalObjectPropertyAxiom(e));
                    r.isEntailed(df.getOWLSymmetricObjectPropertyAxiom(e));
                    r.isEntailed(df.getOWLAsymmetricObjectPropertyAxiom(e));
                    r.isEntailed(df.getOWLReflexiveObjectPropertyAxiom(e));
                    r.isEntailed(df.getOWLIrreflexiveObjectPropertyAxiom(e));
                    r.isEntailed(df.getOWLTransitiveObjectPropertyAxiom(e));
                }
            }
            assertTrue(r.isEntailed(df.getOWLReflexiveObjectPropertyAxiom(df.getOWLObjectProperty(IRI.create("urn:f#s")))));
        });
    }
}
