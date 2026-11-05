package uk.ac.manchester.cs.jfact.datatypes;

/* This file is part of the JFact DL reasoner
 Copyright 2011-2013 by Ignazio Palmisano, Dmitry Tsarkov, University of Manchester
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import java.io.Serializable;
import java.math.BigDecimal;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import org.semanticweb.owlapi.model.IRI;

import uk.ac.manchester.cs.jfact.visitors.DLExpressionVisitor;
import uk.ac.manchester.cs.jfact.visitors.DLExpressionVisitorEx;

class LiteralImpl<T extends Comparable<T>> implements Literal<T>, Serializable {

    @Nonnull
    private final Datatype<T> type;
    @Nonnull
    private final String value;

    public LiteralImpl(Datatype<T> type, String value) {
        this.type = type;
        this.value = value;
    }

    @Override
    public Datatype<T> getDatatypeExpression() {
        return this.type;
    }

    @Override
    public String value() {
        return this.value;
    }

    @Override
    public T typedValue() {
        return this.type.parseValue(this.value);
    }

    @Override
    public void accept(DLExpressionVisitor visitor) {
        visitor.visit(this);
    }

    @Override
    public <O> O accept(DLExpressionVisitorEx<O> visitor) {
        return visitor.visit(this);
    }

    @Override
    public int compareTo(@Nullable Literal<T> arg0) {
        if (arg0 == null) {
            // nulls at end
            return -1;
        }
        return this.type.parseValue(this.value).compareTo(arg0.typedValue());
    }

    @Nonnull
    @Override
    public String toString() {
        return '"' + this.value + "\"^^" + this.type;
    }

    @Override
    public IRI getIRI() {
        return IRI.create(toString());
    }

    @Override
    public boolean equals(@Nullable Object obj) {
        if (super.equals(obj)) {
            return true;
        }
        if (obj instanceof Literal) {
            Literal<?> other = (Literal<?>) obj;
            if (plainLiterals(other)) {
                return plainValue(this).equals(plainValue(other));
            }
            BigDecimal real = realValue(this);
            BigDecimal otherReal = realValue(other);
            if (real != null && otherReal != null) {
                // e.g. "3"^^xsd:int and "3.0"^^xsd:decimal are the same value
                return real.compareTo(otherReal) == 0;
            }
            return this.type.equals(other.getDatatypeExpression())
                && this.typedValue().equals(other.typedValue());
        }
        return false;
    }

    protected boolean plainLiterals(Literal<?> other) {
        return isPlain(type) && isPlain(other.getDatatypeExpression());
    }

    private static boolean isPlain(Datatype<?> t) {
        return t.equals(DatatypeFactory.PLAINLITERAL) || t.equals(DatatypeFactory.STRING);
    }

    /**
     * @param l an rdf:PlainLiteral or xsd:string literal
     * @return its value as rdf:PlainLiteral writes it, "text@tag", with an empty tag for a string
     *         without one; the text itself may contain '@', so it is not removed
     */
    private static String plainValue(Literal<?> l) {
        String v = l.value();
        return l.getDatatypeExpression().equals(DatatypeFactory.PLAINLITERAL) && v.indexOf('@') >= 0
            ? v : v + '@';
    }

    /**
     * @param l literal
     * @return true if l is an rdf:PlainLiteral with a language tag; xsd:string and the datatypes
     *         derived from it have no such values
     */
    static boolean hasLanguageTag(Literal<?> l) {
        return l.getDatatypeExpression().equals(DatatypeFactory.PLAINLITERAL)
            && !plainValue(l).endsWith("@");
    }

    @Override
    public int hashCode() {
        if (isPlain(type)) {
            return DatatypeFactory.PLAINLITERAL.hashCode() + plainValue(this).hashCode();
        }
        BigDecimal real = realValue(this);
        if (real != null) {
            // consistent with equals(): the same for equal values of different datatypes
            return real.signum() == 0 ? 0 : real.stripTrailingZeros().hashCode();
        }
        return this.type.hashCode() + this.typedValue().hashCode();
    }

    /**
     * The datatypes derived from owl:real (owl:rational, xsd:decimal, xsd:integer, xsd:int etc.)
     * share one value space, so their literals are compared by value; xsd:float and xsd:double
     * have value spaces of their own.
     *
     * @param l literal
     * @return the value of l if its datatype is owl:real or derived from it, else null
     */
    @Nullable
    static BigDecimal realValue(Literal<?> l) {
        Datatype<?> t = l.getDatatypeExpression();
        if (!t.equals(DatatypeFactory.REAL) && !t.isSubType(DatatypeFactory.REAL)) {
            return null;
        }
        try {
            Object v = l.typedValue();
            return v instanceof Number ? new BigDecimal(v.toString()) : null;
        } catch (@SuppressWarnings("unused") RuntimeException e) {
            // not a valid lexical form: no value to compare
            return null;
        }
    }
}
