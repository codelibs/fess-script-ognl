/*
 * Copyright 2012-2025 CodeLibs Project and the Others.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND,
 * either express or implied. See the License for the specific language
 * governing permissions and limitations under the License.
 */
package org.codelibs.fess.script.ognl;

import ognl.ASTChain;
import ognl.ASTConst;
import ognl.ASTIn;
import ognl.ASTProperty;
import ognl.Node;
import ognl.OgnlContext;
import ognl.OgnlException;
import ognl.OgnlParserTreeConstants;
import ognl.OgnlRuntime;

/**
 * Keeps property navigation over {@code null} answering {@code null}.
 * <p>
 * Up to OGNL 3.4.8 a chain such as {@code file.description} evaluated to {@code null} when
 * {@code file} was {@code null}. OGNL 3.4.9 removed that and throws instead. Crawled data has
 * missing values all the time, so the parsed tree is rewritten to keep the old answer. Only a
 * property (or index) access inside a chain is affected: a method call on {@code null} and every
 * other error still fail, and assigning through {@code null} still fails.
 */
public final class NullSafeNavigation {

    private NullSafeNavigation() {
    }

    /**
     * Rewrites a parsed expression in place. Call it once, before the tree is shared or evaluated.
     *
     * @param tree the tree returned by {@link ognl.Ognl#parseExpression(String)}
     * @return the tree to evaluate, which is not the given one when its root was replaced
     */
    public static Object apply(final Object tree) {
        return rewrite((Node) tree);
    }

    private static Node rewrite(final Node node) {
        final Node target;
        if (node.getClass() == ASTChain.class) {
            final Chain chain = new Chain();
            chain.setNullSafe(((ASTChain) node).isNullSafe()); // "?." keeps its meaning
            target = chain;
        } else if (node.getClass() == ASTProperty.class) {
            target = new Property(((ASTProperty) node).isIndexedAccess());
        } else {
            target = node;
        }
        for (int i = node.jjtGetNumChildren() - 1; i >= 0; i--) {
            final Node child = rewrite(node.jjtGetChild(i));
            target.jjtAddChild(child, i);
            child.jjtSetParent(target);
        }
        // a lambda, :[ ... ], holds its body both as its child and as its value
        if (node instanceof final ASTConst constant && constant.getValue() instanceof Node) {
            constant.setValue(constant.jjtGetChild(0));
        }
        return target;
    }

    /** A chain that evaluates to null when one of its own properties has nothing to read from. */
    private static final class Chain extends ASTChain {

        private static final long serialVersionUID = 1L;

        Chain() {
            super(OgnlParserTreeConstants.JJTCHAIN);
        }

        @Override
        protected Object getValueBody(final OgnlContext context, final Object source) throws OgnlException {
            // "null in ..." has to evaluate its own children
            if (source == null && !(parent instanceof ASTIn)) {
                return null;
            }
            try {
                return super.getValueBody(context, source);
            } catch (final NullSourceException e) {
                if (e.chain == this) {
                    return null;
                }
                throw e;
            }
        }
    }

    /** A property that tells its chain, rather than failing, that there is nothing to read from. */
    private static final class Property extends ASTProperty {

        private static final long serialVersionUID = 1L;

        Property(final boolean indexedAccess) {
            super(OgnlParserTreeConstants.JJTPROPERTY);
            setIndexedAccess(indexedAccess);
        }

        @Override
        public int getIndexedPropertyType(final OgnlContext context, final Object source) throws OgnlException {
            if (source == null && parent instanceof Chain) {
                return OgnlRuntime.INDEXED_PROPERTY_NONE;
            }
            return super.getIndexedPropertyType(context, source);
        }

        // overridden here rather than in getValueBody so that the context is left untouched and an
        // index expression is not evaluated, as before
        @Override
        protected Object evaluateGetValueBody(final OgnlContext context, final Object source) throws OgnlException {
            if (source == null && parent instanceof final Chain chain) {
                throw new NullSourceException(chain, toString());
            }
            return super.evaluateGetValueBody(context, source);
        }
    }

    /**
     * Raised by a {@link Property} and caught by its {@link Chain}. An assignment does not catch it,
     * so it then reads as the failure OGNL itself would report.
     */
    private static final class NullSourceException extends OgnlException {

        private static final long serialVersionUID = 1L;

        private final transient Chain chain;

        NullSourceException(final Chain chain, final String property) {
            super("source is null for getProperty(null, \"" + property + "\")");
            this.chain = chain;
        }

        @Override
        public synchronized Throwable fillInStackTrace() {
            // control flow on the common path: a missing value per document per field
            return this;
        }
    }
}
