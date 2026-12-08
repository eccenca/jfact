package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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

/** isEntailed(SubClassOf(C D)) for named classes, once the class hierarchy is computed. */
class SubsumptionAfterClassificationTest {

    @Test
    void shouldAnswerSubsumptionFromTheHierarchy() throws OWLOntologyCreationException {
        OWLOntologyManager m = OWLManager.createOWLOntologyManager();
        OWLDataFactory df = m.getOWLDataFactory();
        OWLClass a = df.getOWLClass(IRI.create("urn:test#A"));
        OWLClass b = df.getOWLClass(IRI.create("urn:test#B"));
        OWLClass sub = df.getOWLClass(IRI.create("urn:test#Sub"));
        OWLClass subSub = df.getOWLClass(IRI.create("urn:test#SubSub"));
        OWLClass equivalent = df.getOWLClass(IRI.create("urn:test#Equivalent"));
        OWLClass unsat = df.getOWLClass(IRI.create("urn:test#Unsat"));
        OWLOntology o = m.createOntology();
        m.addAxiom(o, df.getOWLSubClassOfAxiom(sub, a));
        m.addAxiom(o, df.getOWLSubClassOfAxiom(subSub, sub));
        m.addAxiom(o, df.getOWLEquivalentClassesAxiom(equivalent, a));
        m.addAxiom(o, df.getOWLDisjointClassesAxiom(a, b));
        m.addAxiom(o, df.getOWLSubClassOfAxiom(unsat, a));
        m.addAxiom(o, df.getOWLSubClassOfAxiom(unsat, b));
        List<OWLClass> classes =
            Arrays.asList(a, b, sub, subSub, equivalent, unsat, df.getOWLThing(), df.getOWLNothing());
        // C SubClassOf D, as "C D", besides C SubClassOf C, C SubClassOf Thing, and Unsat and
        // Nothing SubClassOf everything
        Set<String> expected = new HashSet<>(Arrays.asList("Sub A", "SubSub Sub", "SubSub A",
            "A Equivalent", "Equivalent A", "Sub Equivalent", "SubSub Equivalent"));
        OWLReasoner r = new JFactFactory().createReasoner(o);
        r.precomputeInferences(InferenceType.CLASS_HIERARCHY);
        for (OWLClass c : classes) {
            for (OWLClass d : classes) {
                String pair = c.getIRI().getRemainder().get() + ' ' + d.getIRI().getRemainder().get();
                boolean subsumed = c.equals(d) || d.isOWLThing() || c.equals(unsat)
                    || c.isOWLNothing() || expected.contains(pair);
                assertEquals(subsumed, r.isEntailed(df.getOWLSubClassOfAxiom(c, d)), pair);
            }
        }
    }
}
