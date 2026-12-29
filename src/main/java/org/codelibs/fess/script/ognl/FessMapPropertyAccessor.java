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

import java.util.Map;

import ognl.MapPropertyAccessor;
import ognl.OgnlContext;
import ognl.OgnlException;

/**
 * Reads the key of a map before OGNL's own properties of a map.
 * <p>
 * OGNL reads {@code size}, {@code keys}, {@code keySet}, {@code values} and {@code isEmpty} as
 * questions about the map itself, even when the map has such a key. The values of a data store are
 * handed to scripts as maps, so {@code file.size} would be the number of entries instead of the size
 * of the file.
 */
public class FessMapPropertyAccessor extends MapPropertyAccessor {

    /**
     * Creates a new accessor.
     */
    public FessMapPropertyAccessor() {
        super();
    }

    @Override
    public Object getProperty(final OgnlContext context, final Object target, final Object name) throws OgnlException {
        if (name instanceof String && target instanceof final Map<?, ?> map && hasKey(map, name)) {
            return map.get(name);
        }
        return super.getProperty(context, target, name);
    }

    private static boolean hasKey(final Map<?, ?> map, final Object name) {
        try {
            return map.containsKey(name);
        } catch (final ClassCastException e) {
            // a sorted map with keys of another type, which cannot hold the name
            return false;
        }
    }
}
