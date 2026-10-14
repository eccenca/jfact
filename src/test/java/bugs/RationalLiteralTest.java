package bugs;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLClass;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLNamedIndividual;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/** owl:rational literals in their lexical form numerator/denominator (#3). */
class RationalLiteralTest {
    private static final String NS = "http://example.org/rational#";
    private static final String PREFIXES = "Prefix(:=<" + NS + ">)\n"
        + "Prefix(owl:=<http://www.w3.org/2002/07/owl#>)\n"
        + "Ontology(<http://example.org/rational>\n"
        + "Declaration(Class(:C)) Declaration(Class(:D)) Declaration(Class(:E))\n"
        + "Declaration(DataProperty(:q)) Declaration(NamedIndividual(:i))\n";

    private final OWLDataFactory df = OWLManager.getOWLDataFactory();

    private static OWLReasoner reasoner(String axioms) throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager().loadOntologyFromOntologyDocument(
            new ByteArrayInputStream((PREFIXES + axioms + ")").getBytes()));
        return new JFactFactory().createReasoner(o);
    }

    private OWLClass cls(String name) {
        return df.getOWLClass(IRI.create(NS + name));
    }

    @Test
    void shouldReasonWithFractions() throws OWLOntologyCreationException {
        OWLReasoner r = reasoner("SubClassOf(:C DataSomeValuesFrom(:q owl:rational))\n"
            + "EquivalentClasses(:D DataSomeValuesFrom(:q owl:rational))\n"
            + "ClassAssertion(:C :i)\n"
            + "DataPropertyAssertion(:q :i \"5/8\"^^owl:rational)\n"
            + "DataPropertyAssertion(:q :i \"1/3\"^^owl:rational)\n");
        assertTrue(r.isConsistent());
        OWLNamedIndividual i = df.getOWLNamedIndividual(IRI.create(NS + "i"));
        assertTrue(r.getTypes(i, false).containsEntity(cls("D")));
    }

    @Test
    void shouldTreatEqualFractionsAsTheSameValue() throws OWLOntologyCreationException {
        OWLReasoner r = reasoner("EquivalentClasses(:E DataSomeValuesFrom(:q DataOneOf(\"10/16\"^^owl:rational)))\n"
            + "DataPropertyAssertion(:q :i \"5/8\"^^owl:rational)\n");
        OWLNamedIndividual i = df.getOWLNamedIndividual(IRI.create(NS + "i"));
        assertTrue(r.getTypes(i, false).containsEntity(cls("E")));
    }

    @Test
    void shouldTellDifferentFractionsApart() throws OWLOntologyCreationException {
        String functional = "FunctionalDataProperty(:q)\n";
        assertTrue(reasoner(functional + "DataPropertyAssertion(:q :i \"1/2\"^^owl:rational)\n"
            + "DataPropertyAssertion(:q :i \"2/4\"^^owl:rational)\n").isConsistent());
        assertFalse(reasoner(functional + "DataPropertyAssertion(:q :i \"1/2\"^^owl:rational)\n"
            + "DataPropertyAssertion(:q :i \"1/3\"^^owl:rational)\n").isConsistent());
    }
}
