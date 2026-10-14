package uk.ac.manchester.cs.jfact.datatypes;

import static uk.ac.manchester.cs.jfact.datatypes.DatatypeFactory.REAL;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.util.Collections;
import java.util.Set;

import org.semanticweb.owlapi.model.HasIRI;
import org.semanticweb.owlapi.vocab.OWL2Datatype;

class RATIONALDatatype<R extends Comparable<R>> extends REALDatatype<R> {

    protected RATIONALDatatype(HasIRI uri, Set<Facet> f, Set<Datatype<?>> ancestors) {
        super(uri, f, ancestors);
        knownNonNumericFacetValues.putAll(super.getKnownNonNumericFacetValues());
        knownNumericFacetValues.putAll(super.getKnownNumericFacetValues());
    }

    protected RATIONALDatatype() {
        this(OWL2Datatype.OWL_RATIONAL);
    }

    protected RATIONALDatatype(HasIRI uri) {
        this(uri, Collections.<Facet> emptySet(), Utils.generateAncestors(REAL));
    }

    @Override
    @SuppressWarnings("unchecked")
    public R parseValue(String s) {
        return (R) parseRational(s);
    }

    /**
     * Parses an owl:rational lexical form, numerator/denominator (e.g. 5/8), and, as before,
     * decimal forms. A fraction whose decimal expansion does not terminate (e.g. 1/3) is rounded
     * to 34 significant digits, since values are represented as BigDecimal.
     *
     * @param s lexical form
     * @return the value
     */
    static BigDecimal parseRational(String s) {
        int slash = s.indexOf('/');
        if (slash < 0) {
            return new BigDecimal(s);
        }
        BigDecimal numerator = new BigDecimal(new BigInteger(s.substring(0, slash)));
        BigInteger denominator = new BigInteger(s.substring(slash + 1));
        if (denominator.signum() <= 0) {
            throw new NumberFormatException("The denominator of an owl:rational must be positive: " + s);
        }
        try {
            return numerator.divide(new BigDecimal(denominator));
        } catch (@SuppressWarnings("unused") ArithmeticException e) {
            return numerator.divide(new BigDecimal(denominator), MathContext.DECIMAL128);
        }
    }
}
