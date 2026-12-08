package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLClass;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * The cached model of a node must include every concept of its label: with only the first one, a
 * node could be considered satisfiable and a subsumption was missing from the hierarchy (#26).
 */
class NodeCacheTest {
    private static final String NS = "http://example.org/giraffe#";
    private static final String ONTOLOGY = "Prefix(:=<" + NS + ">)\n"
        + "Ontology(<http://example.org/giraffe>\n"
        + "Declaration(Class(:animal)) Declaration(Class(:plant)) Declaration(Class(:giraffe))\n"
        + "Declaration(Class(:leaf)) Declaration(Class(:tree)) Declaration(Class(:vegetarian))\n"
        + "Declaration(ObjectProperty(:eats)) Declaration(ObjectProperty(:part_of))\n"
        + "DisjointClasses(ObjectUnionOf(:animal ObjectSomeValuesFrom(:part_of :animal)) ObjectUnionOf(:plant ObjectSomeValuesFrom(:part_of :plant)))\n"
        + "SubClassOf(:giraffe :animal)\n"
        + "SubClassOf(:giraffe ObjectAllValuesFrom(:eats :leaf))\n"
        + "SubClassOf(:leaf ObjectSomeValuesFrom(:part_of :tree))\n"
        + "SubClassOf(:tree :plant)\n"
        + "EquivalentClasses(:vegetarian ObjectIntersectionOf(:animal ObjectAllValuesFrom(:eats ObjectComplementOf(:animal)) ObjectAllValuesFrom(:eats ObjectComplementOf(ObjectSomeValuesFrom(:part_of :animal)))))\n"
        + ")";

    @Test
    void shouldClassifyGiraffeAsVegetarian() throws OWLOntologyCreationException {
        OWLOntologyManager m = OWLManager.createOWLOntologyManager();
        OWLDataFactory df = m.getOWLDataFactory();
        OWLOntology o =
            m.loadOntologyFromOntologyDocument(new ByteArrayInputStream(ONTOLOGY.getBytes()));
        OWLClass giraffe = df.getOWLClass(IRI.create(NS + "giraffe"));
        OWLClass vegetarian = df.getOWLClass(IRI.create(NS + "vegetarian"));
        OWLReasoner r = new JFactFactory().createReasoner(o);
        assertTrue(r.isEntailed(df.getOWLSubClassOfAxiom(giraffe, vegetarian)));
        r.precomputeInferences(InferenceType.CLASS_HIERARCHY);
        assertTrue(r.getSuperClasses(giraffe, false).containsEntity(vegetarian));
        assertTrue(r.getSubClasses(vegetarian, false).containsEntity(giraffe));
    }
}
