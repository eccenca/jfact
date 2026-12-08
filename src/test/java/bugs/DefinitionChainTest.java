package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLClass;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLObjectProperty;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * Building the DAG translated the description of a concept inside the translation of the one
 * that refers to it, as deep as the longest chain of definitions: a long chain overflowed the
 * stack (ORE 2015 ore_ont_10621, FMA, chains of more than 400 classes).
 */
class DefinitionChainTest {

    private static final int LENGTH = 3000;
    private static final String NS = "http://example.org/";

    @Test
    void shouldBuildLongChainsOfDefinitions() throws Throwable {
        OWLOntologyManager m = OWLManager.createOWLOntologyManager();
        OWLDataFactory df = m.getOWLDataFactory();
        OWLOntology o = m.createOntology();
        OWLObjectProperty r = df.getOWLObjectProperty(IRI.create(NS + "r"));
        // C_i = A_i and some r C_{i+1}
        for (int i = 0; i < LENGTH; i++) {
            m.addAxiom(o, df.getOWLEquivalentClassesAxiom(c(df, "C", i),
                df.getOWLObjectIntersectionOf(c(df, "A", i),
                    df.getOWLObjectSomeValuesFrom(r, c(df, "C", i + 1)))));
        }
        AtomicReference<Throwable> failure = new AtomicReference<>();
        AtomicReference<Boolean> consistent = new AtomicReference<>();
        // the default stack size of a thread on 64-bit JVMs; about 400 nested definitions fit
        Thread t = new Thread(null, () -> {
            try {
                OWLReasoner reasoner = new JFactFactory().createReasoner(o);
                consistent.set(Boolean.valueOf(reasoner.isConsistent()));
                reasoner.precomputeInferences(InferenceType.CLASS_HIERARCHY);
            } catch (Throwable e) {
                failure.set(e);
            }
        }, "default stack", 1024 * 1024);
        t.start();
        t.join();
        if (failure.get() != null) {
            throw failure.get();
        }
        assertTrue(consistent.get().booleanValue());
    }

    private static OWLClass c(OWLDataFactory df, String name, int i) {
        return df.getOWLClass(IRI.create(NS + name + i));
    }
}
