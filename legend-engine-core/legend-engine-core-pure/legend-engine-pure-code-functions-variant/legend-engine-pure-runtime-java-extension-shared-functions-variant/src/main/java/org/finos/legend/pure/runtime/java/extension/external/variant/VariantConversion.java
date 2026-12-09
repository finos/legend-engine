// Copyright 2026 Goldman Sachs
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//      http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package org.finos.legend.pure.runtime.java.extension.external.variant;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Locale;

public class VariantConversion
{
    private VariantConversion()
    {
        // Utility class
    }

    /**
     * Get the message for the error raised when a JSON value cannot be converted to a Pure type. The message includes
     * the value, unless it is an array or an object.
     *
     * @param jsonNode   JSON value
     * @param targetType name of the Pure type
     * @return error message
     */
    public static String getCannotConvertMessage(JsonNode jsonNode, String targetType)
    {
        StringBuilder builder = new StringBuilder("Cannot convert JSON ").append(jsonNode.getNodeType().name().toLowerCase(Locale.ROOT));
        if (jsonNode.isValueNode())
        {
            builder.append(' ').append(jsonNode);
        }
        return builder.append(" to ").append(targetType).toString();
    }
}
