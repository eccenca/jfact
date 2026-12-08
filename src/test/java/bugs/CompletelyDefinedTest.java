package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLClass;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * A completely defined concept (primitive, with only completely defined told subsumers) was
 * classified by its told subsumers, without tests, and taken to be satisfiable, also where
 * definitions or GCIs say more about it.
 */
class CompletelyDefinedTest {

    private static final String NS = "urn:test#";

    private static OWLReasoner reasoner(String axioms) throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(
                "Prefix(:=<" + NS + ">)\nOntology(<urn:test>\n" + axioms + "\n)"));
        OWLReasoner r = new JFactFactory().createReasoner(o);
        r.precomputeInferences(InferenceType.CLASS_HIERARCHY);
        return r;
    }

    private static OWLClass c(String name) {
        return OWLManager.getOWLDataFactory().getOWLClass(IRI.create(NS + name));
    }

    @Test
    void shouldFindSuperclassesFromNegatedDefinitions() throws OWLOntologyCreationException {
        // C3 is not a C0, so it is a C1, so not a C4, so a C10
        OWLReasoner r = reasoner(String.join("\n", "SubClassOf(:C0 ObjectComplementOf(:C3))",
            "EquivalentClasses(:C1 ObjectComplementOf(:C0))",
            "SubClassOf(:C1 ObjectComplementOf(:C4))",
            "EquivalentClasses(:C4 ObjectComplementOf(:C10))"));
        Set<String> superClasses = r.getSuperClasses(c("C3"), false).entities()
            .map(x -> x.getIRI().getShortForm()).collect(Collectors.toSet());
        assertTrue(superClasses.containsAll(Set.of("C1", "C10")), superClasses.toString());
    }

    @Test
    void shouldFindAClassUnsatisfiableThroughAGCI() throws OWLOntologyCreationException {
        // everything is a C0 (not C0 [= C3 [= C0), and C7 is disjoint with C0
        OWLReasoner r = reasoner(String.join("\n",
            "SubClassOf(ObjectComplementOf(:C0) :C3)", "SubClassOf(:C3 :C0)",
            "DisjointClasses(:C0 :C7)", "Declaration(Class(:C7))"));
        assertTrue(r.getUnsatisfiableClasses().contains(c("C7")));
    }
}
