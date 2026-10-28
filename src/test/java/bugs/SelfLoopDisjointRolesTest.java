package bugs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * The loop that an existential self restriction ({@code ObjectHasSelf}) or a reflexive role adds to
 * a node wasn't checked against disjoint roles, as other edges are: a loop of a role disjoint with
 * another loop's role, or of an asymmetric role (disjoint with its inverse, and a loop is its own
 * reverse), made no clash, and inconsistent ontologies were found consistent. The same for the edge
 * that a value restriction {@code \exists R.{i}} adds from the node of i to itself.
 */
class SelfLoopDisjointRolesTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        // self restriction and an asymmetric role
        "ClassAssertion(:C :i) SubClassOf(:C ObjectHasSelf(:r)) AsymmetricObjectProperty(:r)|false",
        "SubClassOf(owl:Thing ObjectHasSelf(:r)) AsymmetricObjectProperty(:r)|false",
        // self restrictions and disjoint roles
        "ClassAssertion(ObjectHasSelf(:r) :i) ClassAssertion(ObjectHasSelf(:s) :i) DisjointObjectProperties(:r :s)|false",
        "ClassAssertion(ObjectHasSelf(:r) :i) ObjectPropertyAssertion(:s :i :i) DisjointObjectProperties(:r :s)|false",
        // reflexive roles and disjoint roles
        "ReflexiveObjectProperty(:r) ReflexiveObjectProperty(:s) DisjointObjectProperties(:r :s)|false",
        "ReflexiveObjectProperty(:r) ClassAssertion(ObjectHasSelf(:s) :i) DisjointObjectProperties(:r :s)|false",
        // a value restriction with the individual itself, directly or after a merge
        "ClassAssertion(ObjectHasValue(:p :i) :i) AsymmetricObjectProperty(:p)|false",
        "InverseObjectProperties(:r :q) ObjectPropertyRange(:q :C) EquivalentClasses(:C ObjectAllValuesFrom(:r ObjectHasValue(:p :i))) AsymmetricObjectProperty(:p) ObjectPropertyAssertion(:q :i :j)|false",
        "FunctionalObjectProperty(:p) AsymmetricObjectProperty(:r) ObjectPropertyAssertion(:p :k :j) ObjectPropertyAssertion(:p :k :l) ClassAssertion(ObjectHasValue(:r :l) :j)|false",
        "ClassAssertion(ObjectHasValue(:p :i) :i) ClassAssertion(ObjectHasSelf(:s) :i) DisjointObjectProperties(:p :s)|false",
        // consistent: the loops are of roles that aren't disjoint
        "ClassAssertion(ObjectHasSelf(:r) :i) ClassAssertion(ObjectHasSelf(:s) :i) DisjointObjectProperties(:r :t)|true",
        "ReflexiveObjectProperty(:r) AsymmetricObjectProperty(:s)|true",
        "ClassAssertion(:C :i) SubClassOf(:C ObjectHasSelf(:r)) SymmetricObjectProperty(:r)|true" })
    void shouldCheckLoopsAgainstDisjointRoles(String axioms, boolean consistent)
        throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<urn:test#>)", "Prefix(owl:=<http://www.w3.org/2002/07/owl#>)",
                "Ontology(<urn:test>", "Declaration(NamedIndividual(:i))", axioms, ")")));
        assertEquals(consistent, new JFactFactory().createReasoner(o).isConsistent(), axioms);
    }
}
