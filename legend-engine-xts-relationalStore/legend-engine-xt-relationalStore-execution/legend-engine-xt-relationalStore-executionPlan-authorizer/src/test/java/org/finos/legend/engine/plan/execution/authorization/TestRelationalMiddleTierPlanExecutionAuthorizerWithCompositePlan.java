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

package org.finos.legend.engine.plan.execution.authorization;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.javacrumbs.jsonunit.JsonAssert;
import org.eclipse.collections.api.factory.Lists;
import org.eclipse.collections.api.factory.Maps;
import org.finos.legend.engine.protocol.pure.v1.model.executionPlan.CompositeExecutionPlan;
import org.finos.legend.engine.protocol.pure.v1.model.executionPlan.SingleExecutionPlan;
import org.finos.legend.engine.shared.core.ObjectMapperFactory;
import org.finos.legend.engine.shared.core.identity.Identity;
import org.finos.legend.engine.shared.core.identity.credential.middletier.MiddleTierUserPasswordCredential;
import org.finos.legend.engine.shared.core.vault.TestVaultImplementation;
import org.finos.legend.engine.shared.core.vault.Vault;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Scanner;

import static org.finos.legend.engine.plan.execution.authorization.PlanExecutionAuthorizerInput.ExecutionMode.SERVICE_EXECUTION;

public class TestRelationalMiddleTierPlanExecutionAuthorizerWithCompositePlan
{
    private final RelationalMiddleTierPlanExecutionAuthorizer authorizer = new RelationalMiddleTierPlanExecutionAuthorizer(new TestRelationalMiddleTierPlanExecutionAuthorizer.AlwaysAllowRelationalMiddleTierConnectionCredentialAuthorizer());
    private final PlanExecutionAuthorizerInput serviceInput = PlanExecutionAuthorizerInput.with(SERVICE_EXECUTION)
            .withResourceContext("legend.servicePath", "/api/foobar")
            .withResourceContext("legend.serviceUniqueId", "v1:1234")
            .build();
    private TestVaultImplementation testVaultImplementation;

    @BeforeEach
    public void setup() throws Exception
    {
        this.testVaultImplementation = new TestVaultImplementation();
        Vault.INSTANCE.registerImplementation(this.testVaultImplementation);
        this.testVaultImplementation.setValue("reference1", new ObjectMapper().writeValueAsString(new MiddleTierUserPasswordCredential("x", "y", "policy1")));
    }

    @AfterEach
    public void shutdown()
    {
        Vault.INSTANCE.unregisterImplementation(this.testVaultImplementation);
    }

    @Test
    public void testCompositePlanWithDefaultKeyIsJudgedByItsDefaultExecution() throws Exception
    {
        Assertions.assertTrue(this.authorizer.isMiddleTierPlan(compositePlan("lake")));
        Assertions.assertFalse(this.authorizer.isMiddleTierPlan(compositePlan("lakehouse")));
    }

    @Test
    public void testCompositePlanWithDefaultKeyIsAuthorizedAsItsDefaultExecution() throws Exception
    {
        PlanExecutionAuthorizerOutput output = this.authorizer.evaluate(new Identity("alice"), compositePlan("lake"), this.serviceInput);
        JsonAssert.assertJsonEquals(resource("/plans/planWithSingleMiddleTierAuthNode_expected_authz_allow_service_execution.json"), output.toJSON());
    }

    @Test
    public void testCompositePlanWithoutDefaultKeyIsMiddleTierWhenAnyExecutionIs() throws Exception
    {
        Assertions.assertTrue(this.authorizer.isMiddleTierPlan(compositePlan(null)));
        Assertions.assertFalse(this.authorizer.isMiddleTierPlan(new CompositeExecutionPlan(Maps.mutable.with("lakehouse", plan("/plans/planWithoutMiddleTierAuthNode.json")), "env", Lists.mutable.with("lakehouse"))));
    }

    @Test
    public void testCompositePlanWithoutDefaultKeyAsksForTheSelectedPlan()
    {
        IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class, () -> this.authorizer.evaluate(new Identity("alice"), compositePlan(null), this.serviceInput));
        Assertions.assertEquals("Cannot authorize a composite execution plan without a default key: authorize the single execution plan selected by 'env'", e.getMessage());
    }

    private static CompositeExecutionPlan compositePlan(String defaultKey) throws Exception
    {
        return new CompositeExecutionPlan(
                Maps.mutable.with("lake", plan("/plans/planWithSingleMiddleTierAuthNode.json"), "lakehouse", plan("/plans/planWithoutMiddleTierAuthNode.json")),
                "env",
                Lists.mutable.with("lake", "lakehouse"),
                defaultKey);
    }

    private static SingleExecutionPlan plan(String resourceName) throws Exception
    {
        return ObjectMapperFactory.getNewStandardObjectMapperWithPureProtocolExtensionSupports().readValue(resource(resourceName), SingleExecutionPlan.class);
    }

    private static String resource(String resourceName) throws Exception
    {
        try (Scanner scanner = new Scanner(Objects.requireNonNull(TestRelationalMiddleTierPlanExecutionAuthorizerWithCompositePlan.class.getResourceAsStream(resourceName)), StandardCharsets.UTF_8.name()))
        {
            return scanner.useDelimiter("\\A").next();
        }
    }
}
