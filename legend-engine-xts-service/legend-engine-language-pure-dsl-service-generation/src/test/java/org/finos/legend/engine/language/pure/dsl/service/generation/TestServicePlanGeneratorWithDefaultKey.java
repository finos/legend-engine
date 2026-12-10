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

package org.finos.legend.engine.language.pure.dsl.service.generation;

import org.eclipse.collections.api.RichIterable;
import org.eclipse.collections.api.factory.Lists;
import org.finos.legend.engine.language.pure.compiler.toPureGraph.PureModel;
import org.finos.legend.engine.plan.generation.transformers.LegendPlanTransformers;
import org.finos.legend.engine.plan.platform.PlanPlatform;
import org.finos.legend.engine.protocol.pure.v1.model.context.PureModelContextData;
import org.finos.legend.engine.protocol.pure.v1.model.executionPlan.CompositeExecutionPlan;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.KeyedExecutionParameter;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.PureMultiExecution;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.PureSingleExecution;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.Service;
import org.finos.legend.engine.shared.core.ObjectMapperFactory;
import org.finos.legend.engine.shared.core.deployment.DeploymentMode;
import org.finos.legend.engine.shared.core.identity.Identity;
import org.finos.legend.pure.generated.Root_meta_pure_extension_Extension;
import org.finos.legend.pure.generated.core_java_platform_binding_legendJavaPlatformBinding_store_m2m_m2mLegendJavaPlatformBindingExtension;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.Objects;
import java.util.concurrent.ForkJoinPool;

public class TestServicePlanGeneratorWithDefaultKey
{
    @Test
    public void testMultiExecutionPlanCarriesDefaultKey() throws Exception
    {
        PureModelContextData data = loadModelData();
        PureModel pureModel = new PureModel(data, Identity.getAnonymousIdentity().getName(), DeploymentMode.TEST);
        RichIterable<? extends Root_meta_pure_extension_Extension> extensions = extensions(pureModel);
        Service service = multiExecutionService(data, "second");

        CompositeExecutionPlan single = (CompositeExecutionPlan) ServicePlanGenerator.generateServiceExecutionPlan(service, null, pureModel, "vX_X_X", PlanPlatform.JAVA, extensions, LegendPlanTransformers.transformers);
        Assertions.assertEquals("second", single.defaultKey);
        Assertions.assertEquals("executionKey", single.executionKeyName);

        ServicePlanGenerator.ServicePlanBatchResult batch = ServicePlanGenerator.generateServiceExecutionPlanBatch(Lists.mutable.with(service), pureModel, "vX_X_X", PlanPlatform.JAVA, "test", extensions, LegendPlanTransformers.transformers, 1);
        Assertions.assertEquals("second", ((CompositeExecutionPlan) batch.perServicePlans.get(0)).defaultKey);

        ForkJoinPool pool = new ForkJoinPool(2);
        try
        {
            CompositeExecutionPlan pooled = (CompositeExecutionPlan) ServicePlanGenerator.generateServiceExecutionPlan(service, null, pureModel, "vX_X_X", PlanPlatform.JAVA, null, extensions, LegendPlanTransformers.transformers, pool);
            Assertions.assertEquals("second", pooled.defaultKey);
            Assertions.assertEquals("executionKey", pooled.executionKeyName);
        }
        finally
        {
            pool.shutdown();
        }
    }

    @Test
    public void testMultiExecutionPlanWithoutDefaultKeyHasNone() throws Exception
    {
        PureModelContextData data = loadModelData();
        PureModel pureModel = new PureModel(data, Identity.getAnonymousIdentity().getName(), DeploymentMode.TEST);

        CompositeExecutionPlan plan = (CompositeExecutionPlan) ServicePlanGenerator.generateServiceExecutionPlan(multiExecutionService(data, null), null, pureModel, "vX_X_X", PlanPlatform.JAVA, extensions(pureModel), LegendPlanTransformers.transformers);
        Assertions.assertNull(plan.defaultKey);
    }

    private static PureModelContextData loadModelData() throws Exception
    {
        return ObjectMapperFactory.getNewStandardObjectMapperWithPureProtocolExtensionSupports().readValue(Objects.requireNonNull(TestServicePlanGeneratorWithDefaultKey.class.getClassLoader().getResource("simpleJsonService.json")), PureModelContextData.class);
    }

    private static RichIterable<? extends Root_meta_pure_extension_Extension> extensions(PureModel pureModel)
    {
        return core_java_platform_binding_legendJavaPlatformBinding_store_m2m_m2mLegendJavaPlatformBindingExtension.Root_meta_pure_mapping_modelToModel_executionPlan_platformBinding_legendJava_inMemoryExtensionsWithLegendJavaPlatformBinding__Extension_MANY_(pureModel.getExecutionSupport());
    }

    private static Service multiExecutionService(PureModelContextData data, String defaultKey)
    {
        Service service = data.getElementsOfType(Service.class).get(0);
        PureSingleExecution single = (PureSingleExecution) service.execution;
        PureMultiExecution multi = new PureMultiExecution();
        multi.func = single.func;
        multi.executionKey = "executionKey";
        multi.defaultKey = defaultKey;
        multi.executionParameters = Lists.mutable.empty();
        for (String key : Lists.mutable.with("first", "second"))
        {
            KeyedExecutionParameter parameter = new KeyedExecutionParameter();
            parameter.key = key;
            parameter.mapping = single.mapping;
            parameter.runtime = single.runtime;
            multi.executionParameters.add(parameter);
        }
        service.execution = multi;
        return service;
    }
}
