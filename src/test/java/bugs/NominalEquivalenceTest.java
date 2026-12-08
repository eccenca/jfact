package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;
import uk.ac.manchester.cs.jfact.kernel.options.JFactReasonerConfiguration;

/**
 * With C9 = {i7} and C9 = ((q value i1) and (p some C3)), the complex one became the definition
 * in these orders of the axioms, and C9 [= {i7} a GCI that could only be absorbed into
 * disjunctions; the test of C9 and not {i7} didn't finish in 5 minutes. Now C9 = {i7} is the
 * definition. Reduced from a random ontology; HermiT classifies it in 0.1 seconds.
 */
class NominalEquivalenceTest {

    @ParameterizedTest
    @ValueSource(longs = { 1, 2 })
    void shouldPreferTheNominalAsDefinition(long seed) throws OWLOntologyCreationException {
        List<String> lines = new ArrayList<>(Arrays.asList("Prefix(:=<urn:f#>)", "Ontology(<urn:test>"));
        // the individuals that no axiom refers to are in the nominal cloud, too
        lines.add("Declaration(NamedIndividual(:i0)) Declaration(NamedIndividual(:i1)) Declaration(NamedIndividual(:i2)) Declaration(NamedIndividual(:i3)) Declaration(NamedIndividual(:i4)) Declaration(NamedIndividual(:i5)) Declaration(NamedIndividual(:i6)) Declaration(NamedIndividual(:i7)) Declaration(NamedIndividual(:i8)) Declaration(NamedIndividual(:i9)) Declaration(NamedIndividual(:i10)) Declaration(NamedIndividual(:i11))");
        lines.addAll(Arrays.asList(
                "EquivalentClasses(:C7 :C3)",
                "EquivalentClasses(:C3 ObjectAllValuesFrom(:p ObjectOneOf(:i4 :i11 :i8)))",
                "EquivalentClasses(:C9 ObjectIntersectionOf(ObjectHasValue(:q :i1) ObjectSomeValuesFrom(:p :C3)))",
                "SubClassOf(:C3 ObjectSomeValuesFrom(:p :C2))",
                "EquivalentClasses(:C5 :C6)",
                "SubClassOf(:C0 :C5)",
                "EquivalentClasses(:C9 ObjectOneOf(:i7))",
                "EquivalentClasses(:C0 ObjectIntersectionOf(:C7 ObjectSomeValuesFrom(:p :C10)))",
                "EquivalentClasses(:C0 ObjectAllValuesFrom(:q :C2))",
                "SubClassOf(:C7 ObjectAllValuesFrom(:q ObjectComplementOf(:C10)))",
                "SubClassOf(:C6 :C7)",
                "EquivalentClasses(:C8 :C10)",
                "InverseObjectProperties(:p :q)",
                "ClassAssertion(ObjectMaxCardinality(2 :q) :i7)",
                "ClassAssertion(ObjectSomeValuesFrom(:p ObjectMinCardinality(2 :q)) :i11)",
                "ClassAssertion(ObjectComplementOf(:C8) :i4)"));
        lines.add(")");
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n", lines)));
        OWLDataFactory df = o.getOWLOntologyManager().getOWLDataFactory();
        assertTimeoutPreemptively(Duration.ofSeconds(30), () -> {
            OWLReasoner r = new JFactFactory().createReasoner(o,
                new JFactReasonerConfiguration().setAxiomOrderSeed(Long.valueOf(seed)));
            r.precomputeInferences(InferenceType.CLASS_HIERARCHY);
            assertTrue(r.getTypes(df.getOWLNamedIndividual(IRI.create("urn:f#i7")), false)
                .containsEntity(df.getOWLClass(IRI.create("urn:f#C9"))));
        });
    }
}
