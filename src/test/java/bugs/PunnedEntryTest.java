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
 * A class and an individual with the same IRI (punning) are different entries. They were equal,
 * so the DAG gave the individual the vertex of the class, and a defined class lost its told
 * superclass when that superclass was also an individual (ORE 2015 ore_ont_2313).
 */
class PunnedEntryTest {

    @ParameterizedTest
    @ValueSource(strings = {
        "EquivalentClasses(:A ObjectUnionOf(ObjectSomeValuesFrom(:r :B) ObjectSomeValuesFrom(:r :C)))",
        "EquivalentClasses(:A ObjectUnionOf(:B :C))",
        "EquivalentClasses(:A ObjectSomeValuesFrom(:r :B))"})
    void shouldKeepToldSuperclassThatIsAlsoAnIndividual(String definition)
        throws OWLOntologyCreationException {
        String ontology = "Prefix(:=<http://example.org/>)\n" + "Ontology(\n"
            + "Declaration(Class(:A)) Declaration(Class(:B)) Declaration(Class(:C)) Declaration(Class(:D))\n"
            + "Declaration(NamedIndividual(:D)) Declaration(ObjectProperty(:r))\n" + definition
            + "\nSubClassOf(:A :D)\nClassAssertion(owl:Thing :D)\n)";
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new ByteArrayInputStream(ontology.getBytes()));
        OWLDataFactory df = o.getOWLOntologyManager().getOWLDataFactory();
        OWLReasoner r = new JFactFactory().createReasoner(o);
        assertTrue(r.getSuperClasses(df.getOWLClass(IRI.create("http://example.org/A")), true)
            .containsEntity(df.getOWLClass(IRI.create("http://example.org/D"))));
    }
}
