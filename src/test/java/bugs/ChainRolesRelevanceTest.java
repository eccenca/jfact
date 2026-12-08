package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * A universal over the inverse of t, with r o r [= t, reaches back along r: the r-successor of an
 * r-successor gives D to the start. The roles of the chain weren't counted as used, so JFact
 * thought there was no inverse role and blocked the first r-successor by its predecessor (subset
 * blocking) before the path was built (properties corpus p22_0802).
 */
class ChainRolesRelevanceTest {

    @ParameterizedTest
    @ValueSource(strings = {
        "SubObjectPropertyOf(ObjectPropertyChain(:r :r) :t) ObjectPropertyDomain(:t :D) "
            + "SubClassOf(owl:Thing ObjectSomeValuesFrom(:r owl:Thing))",
        "SubObjectPropertyOf(ObjectPropertyChain(:r :r) :u) SubObjectPropertyOf(:u :t) "
            + "ObjectPropertyDomain(:t :D) SubClassOf(owl:Thing ObjectSomeValuesFrom(:r owl:Thing))",
        "SubObjectPropertyOf(ObjectPropertyChain(:r :r) :t) ObjectPropertyRange(:t :D) "
            + "SubClassOf(owl:Thing ObjectSomeValuesFrom(ObjectInverseOf(:r) owl:Thing))",
        "SubObjectPropertyOf(ObjectPropertyChain(:r :s) :t) ObjectPropertyDomain(:t :D) "
            + "SubClassOf(owl:Thing ObjectSomeValuesFrom(:r owl:Thing)) "
            + "SubClassOf(owl:Thing ObjectSomeValuesFrom(:s owl:Thing))",
        "SubObjectPropertyOf(ObjectPropertyChain(:r :r) :t) "
            + "SubClassOf(owl:Thing ObjectSomeValuesFrom(:r owl:Thing)) "
            + "SubClassOf(owl:Thing ObjectAllValuesFrom(ObjectInverseOf(:t) :D))"})
    void shouldFollowChainBackwards(String axioms) throws OWLOntologyCreationException {
        String ontology = "Prefix(:=<http://example.org/>)\n" + "Ontology(\n"
            + "Declaration(Class(:D)) Declaration(ObjectProperty(:r)) Declaration(ObjectProperty(:s))\n"
            + "Declaration(ObjectProperty(:t)) Declaration(ObjectProperty(:u))\n" + axioms + "\n)";
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new ByteArrayInputStream(ontology.getBytes()));
        OWLDataFactory df = o.getOWLOntologyManager().getOWLDataFactory();
        OWLReasoner r = new JFactFactory().createReasoner(o);
        assertTrue(r.isEntailed(df.getOWLSubClassOfAxiom(df.getOWLThing(),
            df.getOWLClass(IRI.create("http://example.org/D")))));
    }
}
