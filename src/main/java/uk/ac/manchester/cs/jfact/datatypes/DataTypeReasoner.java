package uk.ac.manchester.cs.jfact.datatypes;

/* This file is part of the JFact DL reasoner
 Copyright 2011-2013 by Ignazio Palmisano, Dmitry Tsarkov, University of Manchester
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static uk.ac.manchester.cs.jfact.datatypes.DatatypeClashes.DT_C_IT;
import static uk.ac.manchester.cs.jfact.datatypes.DatatypeClashes.DT_C_MM;
import static uk.ac.manchester.cs.jfact.datatypes.DatatypeClashes.DT_TT;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.annotation.Nullable;

import conformance.Original;
import conformance.PortedFrom;
import uk.ac.manchester.cs.jfact.datatypes.DataTypeSituation.DepInterval;
import uk.ac.manchester.cs.jfact.dep.DepSet;
import uk.ac.manchester.cs.jfact.helpers.Templates;
import uk.ac.manchester.cs.jfact.helpers.UnreachableSituationException;
import uk.ac.manchester.cs.jfact.kernel.DagTag;
import uk.ac.manchester.cs.jfact.kernel.NamedEntry;
import uk.ac.manchester.cs.jfact.kernel.options.JFactReasonerConfiguration;

/** @author ignazio Datatype reasoner implementation */
@PortedFrom(file = "DataReasoning.h", name = "DataTypeReasoner")
public final class DataTypeReasoner implements Serializable {

    /** map Type.pName.Type appearance */
    @PortedFrom(file = "DataReasoning.h", name = "Map")
    private final Map<Datatype<?>, DataTypeSituation<?>> map = new HashMap<>();
    /** negated datatype restrictions, e.g. not xsd:integer[>= 400] */
    @Original
    private final List<Negation> negations = new ArrayList<>();
    /** dep-set for the clash for *all* the types */
    @PortedFrom(file = "DataReasoning.h", name = "clashDep")
    private Optional<DepSet> clashDep = Optional.empty();
    @Original
    private final JFactReasonerConfiguration options;

    /**
     * @param config config
     */
    public DataTypeReasoner(JFactReasonerConfiguration config) {
        options = config;
    }

    /**
     * set clash dep-set to DEP, report with given REASON
     * 
     * @param dep dep
     * @param reason reason
     */
    @PortedFrom(file = "DataReasoning.h", name = "reportClash")
    public void reportClash(DepSet dep, DatatypeClashes reason) {
        // inform about clash...
        options.getLog().print(reason);
        clashDep = Optional.ofNullable(dep);
    }

    /**
     * set clash dep-set to DEP, report with given REASON
     * 
     * @param dep1 dep1
     * @param dep2 dep2
     * @param reason reason
     */
    @PortedFrom(file = "DataReasoning.h", name = "reportClash")
    public void reportClash(DepSet dep1, DepSet dep2, DatatypeClashes reason) {
        reportClash(DepSet.plus(dep1, dep2), reason);
    }

    // managing DTR
    /*
     * add data type to the reasoner
     * 
     * @param datatype datatype
     * 
     * @return datatype situation
     */
    @SuppressWarnings("unchecked")
    @PortedFrom(file = "DataReasoning.h", name = "registerDataType")
    private <R extends Comparable<R>> DataTypeSituation<R> getType(Datatype<R> datatype) {
        DataTypeSituation<R> appearance = (DataTypeSituation<R>) map.get(datatype);
        if (appearance != null) {
            return appearance;
        }
        appearance = new DataTypeSituation<>(datatype, this);
        map.put(datatype, appearance);
        return appearance;
    }

    /**
     * get clash-set
     * 
     * @return clash set
     */
    @Nullable
    @PortedFrom(file = "DataReasoning.h", name = "getClashSet")
    public DepSet getClashSet() {
        return clashDep.orElse(null);
    }

    /**
     * @param positive positive
     * @param dagtag type
     * @param entry entry
     * @param dep dep
     * @return false if datatype, true otherwise
     */
    @PortedFrom(file = "DataReasoning.h", name = "addDataEntry")
    public boolean addDataEntry(boolean positive, DagTag dagtag, NamedEntry entry, DepSet dep) {
        switch (dagtag) {
            case DATATYPE:
                return dataType(positive, ((DatatypeEntry) entry).getDatatype(), dep);
            case DATAVALUE:
                return dataValue(positive, ((LiteralEntry) entry).getLiteral(), dep);
            case DATAEXPR:
                DatatypeExpression<?> expression =
                    ((DatatypeEntry) entry).getDatatype().asExpression();
                if (!positive && isRestriction(expression)) {
                    // not D[facets] is not "not D": the value can still be a D outside the
                    // facets. Checked against the positive types in checkClash().
                    negations.add(new Negation(expression, dep));
                    return false;
                }
                return dataExpression(positive, expression, dep);
            case AND:
                return false;
            case BAD:
            case CHOOSE:
            case COLLECTION:
            case FORALL:
            case IRR:
            case LE:
            case NCONCEPT:
            case NN:
            case NSINGLETON:
            case PCONCEPT:
            case PROJ:
            case PSINGLETON:
            case TOP:
            default:
                throw new UnreachableSituationException(dagtag.toString());
        }
    }

    @Original
    private <R extends Comparable<R>> boolean dataExpression(boolean positive,
        DatatypeExpression<R> c, DepSet dep) {
        Datatype<R> typeToIndex = c.getHostType();
        if (c instanceof DatatypeEnumeration) {
            typeToIndex = c;
        }
        DataTypeSituation<R> type = this.getType(typeToIndex);
        if (positive) {
            type.setPType(dep);
        } else {
            type.setNType(dep);
        }
        if (options.isLoggingActive()) {
            options.getLog().printTemplate(Templates.INTERVAL, positive ? "+" : "-", c, "", "", "");
        }
        return type.addInterval(c, dep);
    }

    @Original
    private <R extends Comparable<R>> boolean dataType(boolean positive, Datatype<R> c,
        DepSet dep) {
        if (options.isLoggingActive()) {
            options.getLog().printTemplate(Templates.INTERVAL, positive ? "+" : "-", c, "", "", "");
        }
        if (positive) {
            this.getType(c).setPType(dep);
        } else {
            this.getType(c).setNType(dep);
        }
        return false;
    }

    @PortedFrom(file = "DataReasoning.h", name = "dataValue")
    private <R extends Comparable<R>> boolean dataValue(boolean positive, Literal<R> c1,
        DepSet dep) {
        Datatype<R> d = c1.getDatatypeExpression();
        DatatypeExpression<R> interval =
            d.isNumericDatatype() ? new DatatypeNumericEnumeration<>(d.asNumericDatatype(), c1)
                : new DatatypeEnumeration<>(d, c1);
        options.getLog().printTemplate(Templates.INTERVAL, positive ? "+" : "-", interval, "", "",
            "");
        return dataExpression(positive, interval, dep);
    }

    // try to find contradiction:
    // -- if we have 2 same elements or direct contradiction (like "p" and
    // "(not p)") then addConcept() will eliminate this.
    // => negations are not interesting also (p & ~p are eliminated; ~p means
    // "all except p").
    // -- all cases with 2 different values of the same class are found in
    // previous search.
    // -- The remaining problems are
    // - check if there are 2 different positive classes
    // - check if some value is present together with negation of its class
    // - check if some value is present together with the other class
    // - check if two values of different classes are present at the same time
    /** @return true if clash */
    @PortedFrom(file = "DataReasoning.h", name = "checkClash")
    public boolean checkClash() {
        return checkTypeClash() || checkNegationClash();
    }

    private boolean checkTypeClash() {
        int size = map.size();
        if (size == 0) {
            // empty, nothing to do
            return false;
        }
        if (size == 1) {
            // only one, positive or negative - just check it
            return map.values().iterator().next().checkPNTypeClash();
        }
        // check if any value is already clashing with itself
        List<DataTypeSituation<?>> types = new ArrayList<>(map.values());
        if (findClash(types)) {
            return true;
        }
        // for every two datatypes, they must either be disjoint and
        // opposite, or one subdatatype of the other
        // if a subtype b, then (b and a), (b and not a), (not b and not a) are
        // acceptable.
        // otherwise clash: only combination forbidden is (not b and a)
        // a subtype b => b compatible a (all a are b) but not a compatible
        // b (some b might not be a)
        for (int i = 0; i < size; i++) {
            DataTypeSituation<?> a = types.get(i);
            DepSet aPType = a.getPType();
            boolean p1 = a.hasPType();
            boolean n1 = a.hasNType();
            for (int j = i + 1; j < size; j++) {
                DataTypeSituation<?> b = types.get(j);
                DepSet bNType = b.getNType();
                boolean p2 = b.hasPType();
                boolean n2 = b.hasNType();
                boolean aSubtypeB = a.isSubType(b);
                boolean bSubtypeA = b.isSubType(a);
                // the clash depends on the positive type of the subtype and the negative type of
                // the supertype, whichever of the two is a: the order of the types is arbitrary
                if (findClash(aSubtypeB, p1, n2, aPType, bNType)
                    || findClash(bSubtypeA, p2, n1, b.getPType(), a.getNType())) {
                    return true;
                }
                // what if the supertype is an enum?
                // check that values in the supertype are acceptable for
                // the subtype
                boolean notBCompatibleA = !b.checkCompatibleValue(a);
                boolean notACompatibleB = !a.checkCompatibleValue(b);
                // which values are acceptable depends on everything known about both types
                DepSet abDep = DepSet.plus(a.getAllDeps(), b.getAllDeps());
                if (aSubtypeB && findClash(aSubtypeB, abDep, notBCompatibleA)
                    || bSubtypeA && findClash(bSubtypeA, abDep, notACompatibleB)) {
                    return true;
                }
                if (findClash(p1, p2, a.getType(), b.getType(), abDep, notBCompatibleA,
                    notACompatibleB)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean findClash(boolean p1, boolean p2, Datatype<?> t1, Datatype<?> t2, DepSet dep,
        boolean not12, boolean not21) {
        // they're disjoint: they can't be both positive (but can be
        // both negative)
        if (p1 && p2) {
            // special case: disjoint datatypes with overlapping
            // value spaces, e.g., nonneginteger, and nonposinteger
            // and value = 0
            if (not12 || not21) {
                reportClash(dep, DT_TT);
                return true;
            } else {
                // in this case, disjoint datatypes which have some
                // common values do not rise a clash, but they are
                // determining a new interval that should be added
                // to the reasoner.
                // XXX need to design a proper general solution
                if (t1.equals(DatatypeFactory.NONNEGATIVEINTEGER)
                    && t2.equals(DatatypeFactory.NONPOSITIVEINTEGER)
                    || t2.equals(DatatypeFactory.NONNEGATIVEINTEGER)
                        && t1.equals(DatatypeFactory.NONPOSITIVEINTEGER)) {
                    map.remove(t1);
                    map.remove(t2);
                    DatatypeEnumeration<BigInteger> enumeration =
                        new DatatypeEnumeration<>(DatatypeFactory.INTEGER,
                            Collections.singletonList(DatatypeFactory.INTEGER.buildLiteral("0")));
                    this.dataExpression(true, enumeration, dep);
                    return checkClash();
                }
            }
        }
        return false;
    }

    /**
     * @param subType true if the first type is a subtype of the second
     * @param p1 true if the first type is positive
     * @param n2 true if the second type is negative
     * @param pType1 dep-set of the first type's positive occurrence
     * @param nType2 dep-set of the second type's negative occurrence
     * @return true if clash
     */
    private boolean findClash(boolean subType, boolean p1, boolean n2, @Nullable DepSet pType1,
        @Nullable DepSet nType2) {
        if (subType && p1 && n2) {
            // cannot be NOT supertype AND subtype
            reportClash(pType1, nType2, DT_TT);
            return true;
        }
        return false;
    }

    /**
     * @param t2subTypet1 t2subTypet1
     * @param dep dep-set of both types
     * @param not12 not12
     * @return true if clash happens
     */
    private boolean findClash(boolean t2subTypet1, DepSet dep, boolean not12) {
        // check that values in the supertype are acceptable for
        // the subtype
        if (t2subTypet1 && not12) {
            reportClash(dep, DT_TT);
            return true;
        }
        return false;
    }

    /**
     * @param types types
     * @return true if a clash is found
     */
    private boolean findClash(List<DataTypeSituation<?>> types) {
        Optional<DataTypeSituation<?>> clash =
            types.stream().filter(DataTypeSituation::checkPNTypeClash).findAny();
        if (clash.isPresent()) {
            reportClash(clash.get().getPType(), clash.get().getNType(), DT_TT);
            return true;
        }
        return false;
    }

    /**
     * @param e datatype expression
     * @return true if e restricts its host type with facets, so that its negation is not the
     *         negation of the host type
     */
    private static boolean isRestriction(DatatypeExpression<?> e) {
        return !(e instanceof DatatypeEnumeration) && !(e instanceof DatatypeNegation)
            && (!e.getKnownNumericFacetValues().isEmpty()
                || !e.getKnownNonNumericFacetValues().isEmpty());
    }

    /**
     * Check the negated restrictions against the types the value has: a clash if no value of such
     * a type is left outside the negated restrictions. Where this can't be decided (e.g. for
     * string facets), there is no clash: a missed clash only makes the reasoner incomplete.
     *
     * @return true if clash
     */
    @Original
    private boolean checkNegationClash() {
        if (negations.isEmpty()) {
            return false;
        }
        for (DataTypeSituation<?> s : map.values()) {
            if (s.hasPType() && (s.getType() instanceof DatatypeEnumeration
                ? allLiteralsNegated(s) : intervalNegated(s))) {
                return true;
            }
        }
        return false;
    }

    /**
     * @param s an enumeration the value is one of
     * @return true if every literal of the enumeration is in a negated restriction
     */
    private boolean allLiteralsNegated(DataTypeSituation<?> s) {
        if (s.getLiterals().isEmpty()) {
            return false;
        }
        DepSet dep = s.getPType();
        for (Literal<?> l : s.getLiterals()) {
            Optional<Negation> n =
                negations.stream().filter(x -> x.expression.isCompatible(l)).findAny();
            if (!n.isPresent()) {
                return false;
            }
            dep = DepSet.plus(dep, n.get().dep);
        }
        reportClash(dep, DT_C_IT);
        return true;
    }

    /**
     * @param s a type the value has, with its constraints
     * @return true if nothing of the type's constraints is left outside the negated restrictions
     */
    private boolean intervalNegated(DataTypeSituation<?> s) {
        Datatype<?> type = s.getType();
        DepSet dep = s.getPType();
        if (!type.isNumericDatatype()) {
            // only the same restriction, negated, can be decided
            for (DepInterval<?> c : s.getConstraints()) {
                for (Negation n : negations) {
                    if (c.e != null && c.e.equals(n.expression)) {
                        reportClash(DepSet.plus(DepSet.plus(dep, c.locDep), n.dep), DT_C_MM);
                        return true;
                    }
                }
            }
            return false;
        }
        List<Interval> left = new ArrayList<>();
        Interval positive = Interval.of(type.getKnownNumericFacetValues());
        if (positive == null) {
            return false;
        }
        for (DepInterval<?> c : s.getConstraints()) {
            if (c.e == null) {
                continue;
            }
            Interval i = c.e instanceof DatatypeEnumeration || c.e instanceof DatatypeNegation
                ? null : Interval.of(c.e.getKnownNumericFacetValues());
            if (i == null) {
                return false;
            }
            positive = positive.intersect(i);
            dep = DepSet.plus(dep, c.locDep);
        }
        left.add(positive);
        boolean integers = type.isSubType(DatatypeFactory.INTEGER);
        boolean applied = false;
        for (Negation n : negations) {
            // a negation over a supertype also excludes values of this type
            if (!n.expression.isNumericDatatype()
                || !type.isSubType(n.expression.getHostType())) {
                continue;
            }
            Interval excluded = Interval.of(n.expression.getKnownNumericFacetValues());
            if (excluded == null) {
                continue;
            }
            List<Interval> remaining = new ArrayList<>();
            for (Interval i : left) {
                i.minus(excluded).stream().filter(x -> !x.isEmpty(integers))
                    .forEach(remaining::add);
            }
            left = remaining;
            dep = DepSet.plus(dep, n.dep);
            applied = true;
        }
        if (applied && left.isEmpty()) {
            reportClash(dep, DT_C_MM);
            return true;
        }
        return false;
    }

    /** a negated datatype restriction and its dep-set */
    @Original
    private static final class Negation implements Serializable {

        final DatatypeExpression<?> expression;
        final DepSet dep;

        Negation(DatatypeExpression<?> expression, DepSet dep) {
            this.expression = expression;
            this.dep = dep;
        }
    }

    /** an interval of numbers; a null bound is unbounded */
    @Original
    private static final class Interval {

        @Nullable
        final BigDecimal min;
        final boolean minInclusive;
        @Nullable
        final BigDecimal max;
        final boolean maxInclusive;

        Interval(@Nullable BigDecimal min, boolean minInclusive, @Nullable BigDecimal max,
            boolean maxInclusive) {
            this.min = min;
            this.minInclusive = minInclusive;
            this.max = max;
            this.maxInclusive = maxInclusive;
        }

        /**
         * @param facets numeric facet values
         * @return the interval they allow, or null if a value is not a number
         */
        @SuppressWarnings("rawtypes")
        @Nullable
        static Interval of(Map<Facet, Comparable> facets) {
            BigDecimal minIn = number(facets.get(Facets.minInclusive));
            BigDecimal minEx = number(facets.get(Facets.minExclusive));
            BigDecimal maxIn = number(facets.get(Facets.maxInclusive));
            BigDecimal maxEx = number(facets.get(Facets.maxExclusive));
            if (minIn == null && facets.get(Facets.minInclusive) != null
                || minEx == null && facets.get(Facets.minExclusive) != null
                || maxIn == null && facets.get(Facets.maxInclusive) != null
                || maxEx == null && facets.get(Facets.maxExclusive) != null) {
                return null;
            }
            return new Interval(minIn, true, maxIn, true)
                .intersect(new Interval(minEx, false, maxEx, false));
        }

        @Nullable
        private static BigDecimal number(@Nullable Comparable<?> value) {
            if (value == null) {
                return null;
            }
            try {
                Comparable<?> n = Facets.minInclusive.parseNumber(value);
                return n instanceof BigDecimal ? (BigDecimal) n : null;
            } catch (@SuppressWarnings("unused") RuntimeException e) {
                return null;
            }
        }

        Interval intersect(Interval o) {
            BigDecimal lo = min;
            boolean loIn = minInclusive;
            if (o.min != null) {
                int c = lo == null ? -1 : lo.compareTo(o.min);
                if (c < 0) {
                    lo = o.min;
                    loIn = o.minInclusive;
                } else if (c == 0) {
                    loIn = loIn && o.minInclusive;
                }
            }
            BigDecimal hi = max;
            boolean hiIn = maxInclusive;
            if (o.max != null) {
                int c = hi == null ? 1 : hi.compareTo(o.max);
                if (c > 0) {
                    hi = o.max;
                    hiIn = o.maxInclusive;
                } else if (c == 0) {
                    hiIn = hiIn && o.maxInclusive;
                }
            }
            return new Interval(lo, loIn, hi, hiIn);
        }

        /**
         * @param o excluded interval
         * @return the parts of this interval below and above o
         */
        List<Interval> minus(Interval o) {
            List<Interval> parts = new ArrayList<>(2);
            if (o.min != null) {
                parts.add(intersect(new Interval(null, false, o.min, !o.minInclusive)));
            }
            if (o.max != null) {
                parts.add(intersect(new Interval(o.max, !o.maxInclusive, null, false)));
            }
            return parts;
        }

        /**
         * @param integers true if only integers are values
         * @return true if the interval contains no value
         */
        boolean isEmpty(boolean integers) {
            if (min == null || max == null) {
                return false;
            }
            if (integers) {
                BigDecimal lo = min.setScale(0, RoundingMode.CEILING);
                if (!minInclusive && lo.compareTo(min) == 0) {
                    lo = lo.add(BigDecimal.ONE);
                }
                BigDecimal hi = max.setScale(0, RoundingMode.FLOOR);
                if (!maxInclusive && hi.compareTo(max) == 0) {
                    hi = hi.subtract(BigDecimal.ONE);
                }
                return lo.compareTo(hi) > 0;
            }
            int c = min.compareTo(max);
            return c > 0 || c == 0 && !(minInclusive && maxInclusive);
        }
    }
}
