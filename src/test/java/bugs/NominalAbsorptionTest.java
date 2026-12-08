package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * A GCI ({a} or {b} or ...) and C [= D is split and absorbed into the nominals, a -> (not C or
 * D), instead of into C, where it would apply to every C. E.g. Country = DomainConcept and
 * {America ... Italy} in the pizza ontology gave every pizza, topping and base a choice among
 * the countries.
 */
class NominalAbsorptionTest {

    private static final String NS = "urn:test#";

    @Test
    void shouldGiveTheTypesOfAUnionOfNominalsInAGCI() throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<" + NS + ">)", "Ontology(<urn:test>",
                "SubClassOf(ObjectIntersectionOf(:DomainConcept ObjectOneOf(:America :Italy)) "
                    + ":Country)",
                "ClassAssertion(:DomainConcept :America)", "ClassAssertion(:Pizza :Italy)",
                "ClassAssertion(:DomainConcept :p1)", ")")));
        OWLReasoner r = new JFactFactory().createReasoner(o);
        r.precomputeInferences(InferenceType.CLASS_ASSERTIONS);
        assertEquals(Set.of("America"),
            r.getInstances(OWLManager.getOWLDataFactory().getOWLClass(IRI.create(NS + "Country")),
                false).entities().map(i -> i.getIRI().getShortForm()).collect(Collectors.toSet()));
    }
}
