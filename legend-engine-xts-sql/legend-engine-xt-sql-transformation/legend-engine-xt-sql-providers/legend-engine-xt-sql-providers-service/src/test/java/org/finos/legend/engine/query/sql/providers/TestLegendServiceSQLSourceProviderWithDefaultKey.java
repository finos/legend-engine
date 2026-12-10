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

package org.finos.legend.engine.query.sql.providers;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.javacrumbs.jsonunit.JsonAssert;
import org.eclipse.collections.impl.list.mutable.FastList;
import org.eclipse.collections.impl.utility.ListIterate;
import org.finos.legend.engine.protocol.pure.v1.PureProtocolObjectMapperFactory;
import org.finos.legend.engine.protocol.pure.v1.model.context.PureModelContextData;
import org.finos.legend.engine.protocol.pure.v1.model.context.PureModelContextPointer;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.KeyedExecutionParameter;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.PureMultiExecution;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.Service;
import org.finos.legend.engine.query.sql.providers.core.SQLSource;
import org.finos.legend.engine.query.sql.providers.core.SQLSourceArgument;
import org.finos.legend.engine.query.sql.providers.core.SQLSourceResolvedContext;
import org.finos.legend.engine.query.sql.providers.core.TableSource;
import org.finos.legend.engine.query.sql.providers.core.TableSourceArgument;
import org.finos.legend.engine.query.sql.providers.shared.project.ProjectCoordinateLoader;
import org.finos.legend.engine.query.sql.providers.shared.project.ProjectCoordinateWrapper;
import org.finos.legend.engine.query.sql.providers.shared.project.ProjectResolvedContext;
import org.finos.legend.engine.shared.core.identity.Identity;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import static org.finos.legend.engine.query.sql.providers.shared.SQLSourceProviderTestUtils.loadPureModelContextFromResource;

public class TestLegendServiceSQLSourceProviderWithDefaultKey
{
    private static final String PATTERN = "/people/{key}";
    private static final ObjectMapper MAPPER = PureProtocolObjectMapperFactory.getNewObjectMapper();

    private ProjectCoordinateLoader projectCoordinateLoader;
    private LegendServiceSQLSourceProvider provider;

    @BeforeEach
    public void setup()
    {
        projectCoordinateLoader = Mockito.mock(ProjectCoordinateLoader.class);
        provider = new LegendServiceSQLSourceProvider(projectCoordinateLoader);
    }

    @Test
    public void testMultiServiceUsesDefaultKeyWhenNoKeyIsGiven()
    {
        PureMultiExecution multi = multiServiceWithDefaultKey("k2");

        SQLSourceResolvedContext resolved = resolve(table());

        Assertions.assertEquals(1, resolved.getSources().size());
        assertSameSource(expectedSource(multi, multi.executionParameters.get(1), false), resolved.getSources().get(0));
    }

    @Test
    public void testMultiServiceUnknownKeyFailsEvenWithADefaultKey()
    {
        multiServiceWithDefaultKey("k2");
        assertResolveError("No execution found for key prd", table(new TableSourceArgument("key", null, "prd")));
    }

    @Test
    public void testMultiServiceExplicitKeyWinsOverDefaultKey()
    {
        PureMultiExecution multi = multiServiceWithDefaultKey("k2");
        KeyedExecutionParameter execution = multi.executionParameters.get(0);

        SQLSourceResolvedContext resolved = resolve(table(new TableSourceArgument("key", null, execution.key)));

        Assertions.assertEquals(1, resolved.getSources().size());
        assertSameSource(expectedSource(multi, execution, true), resolved.getSources().get(0));
    }

    @Test
    public void testMultiServiceTreatsAnEmptyKeyAsNotGivenWhenThereIsADefaultKey()
    {
        PureMultiExecution multi = multiServiceWithDefaultKey("k2");

        SQLSourceResolvedContext resolved = resolve(table(new TableSourceArgument("key", null, "")));

        assertSameSource(expectedSource(multi, multi.executionParameters.get(1), false), resolved.getSources().get(0));
    }

    @Test
    public void testMultiServiceWithoutDefaultKeyStillRequiresKey()
    {
        multiServiceWithDefaultKey(null);
        assertResolveError("'key' parameter is required", table());
        assertResolveError("'key' parameter is required", table(new TableSourceArgument(null, 2, "k1")));
    }

    @Test
    public void testPositionalArgumentIsRejectedWhenTheKeyWouldDefault()
    {
        multiServiceWithDefaultKey("k2");
        assertResolveError("Service '/people/{key}' does not take positional argument 'k1'; pass the execution key as key => '<key>'", table(new TableSourceArgument(null, 2, "k1")));
    }

    @Test
    public void testKeyNamedInAnotherCaseIsRejectedWhenTheKeyWouldDefault()
    {
        multiServiceWithDefaultKey("k2");
        assertResolveError("Argument 'KEY' does not match the execution key 'key' of service '/people/{key}'; argument names are case sensitive", table(new TableSourceArgument("KEY", null, "k1")));
    }

    @Test
    public void testExplicitKeyIsNotCheckedForOtherArguments()
    {
        PureMultiExecution multi = multiServiceWithDefaultKey("k2");
        KeyedExecutionParameter execution = multi.executionParameters.get(0);

        SQLSourceResolvedContext resolved = resolve(table(new TableSourceArgument("key", null, execution.key), new TableSourceArgument("KEY", null, "k2")));

        assertSameSource(expectedSource(multi, execution, true), resolved.getSources().get(0));
    }

    private PureMultiExecution multiServiceWithDefaultKey(String defaultKey)
    {
        PureModelContextData pmcd = loadPureModelContextFromResource("pmcd.pure", this.getClass());
        Mockito.when(projectCoordinateLoader.resolve(ArgumentMatchers.eq(ProjectCoordinateWrapper.coordinates("group:artifact:version")), ArgumentMatchers.any())).thenReturn(new ProjectResolvedContext(new PureModelContextPointer(), pmcd));
        PureMultiExecution multi = (PureMultiExecution) ListIterate.select(pmcd.getElementsOfType(Service.class), s -> s.pattern.equals(PATTERN)).getOnly().execution;
        multi.defaultKey = defaultKey;
        return multi;
    }

    private static TableSource table(TableSourceArgument... extraArguments)
    {
        FastList<TableSourceArgument> arguments = FastList.newListWith(
                new TableSourceArgument("pattern", 0, PATTERN),
                new TableSourceArgument("coordinates", null, "group:artifact:version"));
        arguments.addAll(FastList.newListWith(extraArguments));
        return new TableSource("service", arguments);
    }

    private static SQLSource expectedSource(PureMultiExecution multi, KeyedExecutionParameter execution, boolean keyGiven)
    {
        FastList<SQLSourceArgument> keys = FastList.newListWith(
                new SQLSourceArgument("pattern", 0, PATTERN),
                new SQLSourceArgument("coordinates", null, "group:artifact:version"));
        if (keyGiven)
        {
            keys.add(new SQLSourceArgument("key", null, execution.key));
        }
        return new SQLSource("service", multi.func, execution.mapping, execution.runtime, execution.executionOptions, null, keys);
    }

    private SQLSourceResolvedContext resolve(TableSource table)
    {
        return provider.resolve(FastList.newListWith(table), null, Identity.getAnonymousIdentity());
    }

    private void assertResolveError(String message, TableSource table)
    {
        IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class, () -> resolve(table));
        Assertions.assertEquals(message, e.getMessage());
    }

    private static void assertSameSource(SQLSource expected, SQLSource actual)
    {
        try
        {
            JsonAssert.assertJsonEquals(MAPPER.writeValueAsString(expected), MAPPER.writeValueAsString(actual));
        }
        catch (Exception e)
        {
            throw new RuntimeException(e);
        }
    }
}
