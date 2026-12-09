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

package org.finos.legend.engine.query.graphQL.api.execute;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import org.finos.legend.engine.query.graphQL.api.execute.model.Query;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.IOException;

public class TestQueryVariablesDeserialization
{
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static Query read(String json) throws IOException
    {
        return MAPPER.readValue(json, Query.class);
    }

    @Test
    public void testObjectVariablesAreKeptAsJsonText() throws IOException
    {
        Query query = read("{\"query\":\"query($n: String) { firms(name: $n) { legalName } }\",\"variables\":{\"n\":\"Firm X\",\"ids\":[1,2]}}");
        Assertions.assertEquals("{\"n\":\"Firm X\",\"ids\":[1,2]}", query.variables);
    }

    @Test
    public void testStringVariablesAreKeptAsIs() throws IOException
    {
        Query query = read("{\"query\":\"q\",\"variables\":\"{\\\"n\\\":\\\"Firm X\\\"}\"}");
        Assertions.assertEquals("{\"n\":\"Firm X\"}", query.variables);
    }

    @Test
    public void testMissingVariablesStayNull() throws IOException
    {
        Assertions.assertNull(read("{\"query\":\"q\"}").variables);
    }

    @Test
    public void testExplicitNullVariablesStayNull() throws IOException
    {
        Assertions.assertNull(read("{\"query\":\"q\",\"variables\":null}").variables);
    }

    @Test
    public void testArrayVariablesAreRejected()
    {
        Assertions.assertThrows(MismatchedInputException.class, () -> read("{\"query\":\"q\",\"variables\":[1,2]}"));
    }

    @Test
    public void testScalarVariablesAreRejected()
    {
        Assertions.assertThrows(MismatchedInputException.class, () -> read("{\"query\":\"q\",\"variables\":5}"));
    }
}
