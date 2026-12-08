package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLClass;
import org.semanticweb.owlapi.model.OWLClassExpression;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * Two classes with the same definition are equivalent (#16). Each class being classified was
 * given TOP as a parent before its parents were searched, so it kept TOP as a parent besides its
 * direct ones, and the bottom-up search for its subclasses could stop early.
 */
class EquivalentDefinitionsTest {

    @Test
    void shouldFindClassesWithTheSameDefinitionEquivalent() throws OWLOntologyCreationException {
        OWLOntologyManager m = OWLManager.createOWLOntologyManager();
        OWLDataFactory df = m.getOWLDataFactory();
        String ns = "http://owl.api.tutorial#";
        OWLClass pizza = df.getOWLClass(IRI.create(ns + "Pizza"));
        OWLClass meatTopping = df.getOWLClass(IRI.create(ns + "MeatTopping"));
        OWLClass meatPizza1 = df.getOWLClass(IRI.create(ns + "MeatPizza1"));
        OWLClass meatPizza2 = df.getOWLClass(IRI.create(ns + "MeatPizza2"));
        OWLClassExpression definition = df.getOWLObjectIntersectionOf(pizza, df
            .getOWLObjectSomeValuesFrom(df.getOWLObjectProperty(IRI.create(ns + "hasTopping")), meatTopping));
        OWLOntology o = m.createOntology();
        m.addAxiom(o, df.getOWLEquivalentClassesAxiom(meatPizza1, definition));
        m.addAxiom(o, df.getOWLEquivalentClassesAxiom(meatPizza2, definition));
        OWLReasoner r = new JFactFactory().createReasoner(o);
        r.precomputeInferences(InferenceType.CLASS_HIERARCHY);
        assertTrue(r.getEquivalentClasses(meatPizza1).contains(meatPizza2));
        assertTrue(r.getEquivalentClasses(meatPizza2).contains(meatPizza1));
        // only the direct superclass, not owl:Thing besides it
        assertEquals(1, r.getSuperClasses(meatPizza1, true).nodes().count());
        assertTrue(r.getSuperClasses(meatPizza1, true).containsEntity(pizza));
    }
}
