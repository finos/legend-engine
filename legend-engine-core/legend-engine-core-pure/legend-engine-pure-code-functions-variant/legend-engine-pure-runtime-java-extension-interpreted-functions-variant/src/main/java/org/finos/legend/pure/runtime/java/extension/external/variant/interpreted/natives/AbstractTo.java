// Copyright 2025 Goldman Sachs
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


package org.finos.legend.pure.runtime.java.extension.external.variant.interpreted.natives;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.Stack;
import org.eclipse.collections.api.RichIterable;
import org.eclipse.collections.api.list.ListIterable;
import org.eclipse.collections.api.map.MutableMap;
import org.eclipse.collections.api.stack.MutableStack;
import org.eclipse.collections.impl.factory.Lists;
import org.eclipse.collections.impl.utility.Iterate;
import org.finos.legend.pure.m3.compiler.Context;
import org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.function.FunctionCoreInstanceWrapper;
import org.finos.legend.pure.m3.exception.PureExecutionException;
import org.finos.legend.pure.m3.navigation.*;
import org.finos.legend.pure.m3.navigation.PackageableElement.PackageableElement;
import org.finos.legend.pure.m3.navigation.generictype.GenericType;
import org.finos.legend.pure.m4.ModelRepository;
import org.finos.legend.pure.m4.coreinstance.CoreInstance;
import org.finos.legend.pure.runtime.java.extension.external.variant.VariantConversion;
import org.finos.legend.pure.runtime.java.extension.external.variant.VariantInstanceImpl;
import org.finos.legend.pure.runtime.java.interpreted.ExecutionSupport;
import org.finos.legend.pure.runtime.java.interpreted.FunctionExecutionInterpreted;
import org.finos.legend.pure.runtime.java.interpreted.VariableContext;
import org.finos.legend.pure.runtime.java.interpreted.natives.InstantiationContext;
import org.finos.legend.pure.runtime.java.interpreted.natives.MapCoreInstance;
import org.finos.legend.pure.runtime.java.interpreted.natives.NativeFunction;
import org.finos.legend.pure.runtime.java.interpreted.profiler.Profiler;
import org.finos.legend.pure.runtime.java.interpreted.profiler.VoidProfiler;

public abstract class AbstractTo extends NativeFunction
{
    private final FunctionExecutionInterpreted exec;
    private final ModelRepository repository;

    public AbstractTo(FunctionExecutionInterpreted exec, ModelRepository repository)
    {
        this.exec = exec;
        this.repository = repository;
    }

    @Override
    public CoreInstance execute(ListIterable<? extends CoreInstance> params, Stack<MutableMap<String, CoreInstance>> resolvedTypeParameters, Stack<MutableMap<String, CoreInstance>> resolvedMultiplicityParameters, VariableContext variableContext, MutableStack<CoreInstance> functionExpressionCallStack, Profiler profiler, InstantiationContext instantiationContext, ExecutionSupport executionSupport, Context context, ProcessorSupport processorSupport) throws PureExecutionException
    {
        CoreInstance variantCoreInstance = params.get(0);
        CoreInstance typeParameter = params.get(1);
        CoreInstance typeKeyName;
        ListIterable<? extends CoreInstance> typeLookup;

        if (params.size() > 2)
        {
            typeKeyName = Instance.getValueForMetaPropertyToOneResolved(params.get(2), M3Properties.values, processorSupport);
            typeLookup = Instance.getValueForMetaPropertyToManyResolved(params.get(3), M3Properties.values, processorSupport)
                    .collect(x ->
                    {
                        CoreInstance pair = processorSupport.newAnonymousCoreInstance(functionExpressionCallStack.peek().getSourceInformation(), "meta::pure::functions::collection::Pair");
                        Instance.setValueForProperty(pair, M3Properties.first, x.getValueForMetaPropertyToOne("first"), processorSupport);
                        Instance.setValueForProperty(pair, M3Properties.second, repository.newStringCoreInstance_cached(PackageableElement.getUserPathForPackageableElement(x.getValueForMetaPropertyToOne("second"))), processorSupport);
                        return pair;
                    });
        }
        else
        {
            typeKeyName = this.repository.newStringCoreInstance_cached("_type");
            typeLookup = Lists.fixedSize.empty();
        }

        CoreInstance targetGenericType = Instance.getValueForMetaPropertyToOneResolved(typeParameter, M3Properties.genericType, processorSupport);

        RichIterable<? extends CoreInstance> values = Instance.getValueForMetaPropertyToManyResolved(variantCoreInstance, M3Properties.values, processorSupport)
                .flatCollect(x -> this.toCoreInstances((VariantInstanceImpl) x, targetGenericType, typeKeyName, typeLookup, functionExpressionCallStack, executionSupport, processorSupport))
                .select(Objects::nonNull);

        return ValueSpecificationBootstrap.wrapValueSpecification(values, true, targetGenericType, processorSupport);
    }

    abstract Iterable<? extends CoreInstance> toCoreInstances(VariantInstanceImpl variantCoreInstance, CoreInstance targetGenericType, CoreInstance typeKeyName, ListIterable<? extends CoreInstance> typeLookup, MutableStack<CoreInstance> functionExpressionCallStack, ExecutionSupport executionSupport, ProcessorSupport processorSupport);

    CoreInstance toCoreInstance(JsonNode jsonNode, CoreInstance targetGenericType, CoreInstance typeKeyName, ListIterable<? extends CoreInstance> typeLookup, MutableStack<CoreInstance> functionExpressionCallStack, ExecutionSupport executionSupport, ProcessorSupport processorSupport)
    {
        CoreInstance targetRawType = Instance.getValueForMetaPropertyToOneResolved(targetGenericType, M3Properties.rawType, processorSupport);

        if (targetRawType == processorSupport.package_getByUserPath(M3Paths.Variant))
        {
            return VariantInstanceImpl.newVariant(jsonNode, functionExpressionCallStack.peek().getSourceInformation(), processorSupport);
        }

        if (jsonNode.isNull())
        {
            return null;
        }

        if (targetRawType == processorSupport.package_getByUserPath(M3Paths.List))
        {
            if (jsonNode.isArray())
            {
                CoreInstance listValueGenericType = Instance.getValueForMetaPropertyToOneResolved(targetGenericType, M3Properties.typeArguments, processorSupport);

                Iterable<CoreInstance> values = Iterate.collect(jsonNode, x -> this.toCoreInstance(x, listValueGenericType, typeKeyName, typeLookup, functionExpressionCallStack, executionSupport, processorSupport));

                CoreInstance listCoreInstance = processorSupport.newEphemeralAnonymousCoreInstance(M3Paths.List);
                Instance.addValueToProperty(listCoreInstance, M3Properties.values, values, processorSupport);
                Instance.setValueForProperty(listCoreInstance, M3Properties.classifierGenericType, targetGenericType, processorSupport);

                return listCoreInstance;
            }
            throw cannotConvert(jsonNode, targetGenericType, null, functionExpressionCallStack, processorSupport);
        }
        else if (targetRawType == processorSupport.package_getByUserPath(M3Paths.Map))
        {
            if (Instance.getValueForMetaPropertyToOneResolved(Instance.getValueForMetaPropertyToManyResolved(targetGenericType, M3Properties.typeArguments, processorSupport).get(0), M3Properties.rawType, processorSupport) == processorSupport.package_getByUserPath(M3Paths.String))
            {
                if (jsonNode.isObject())
                {
                    CoreInstance mapValueGenericType = Instance.getValueForMetaPropertyToManyResolved(targetGenericType, M3Properties.typeArguments, processorSupport).get(1);

                    MapCoreInstance mapCoreInstance = new MapCoreInstance(Lists.immutable.empty(), "", null, processorSupport.package_getByUserPath(M3Paths.Map), -1, this.repository, false, processorSupport);
                    Instance.setValueForProperty(mapCoreInstance, M3Properties.classifierGenericType, targetGenericType, processorSupport);

                    MutableMap<CoreInstance, CoreInstance> internalMap = mapCoreInstance.getMap();
                    for (Iterator<Map.Entry<String, JsonNode>> it = jsonNode.fields(); it.hasNext(); )
                    {
                        Map.Entry<String, JsonNode> entry = it.next();
                        internalMap.put(
                                this.repository.newStringCoreInstance(entry.getKey()),
                                this.toCoreInstance(entry.getValue(), mapValueGenericType, typeKeyName, typeLookup, functionExpressionCallStack, executionSupport, processorSupport)
                        );
                    }

                    return mapCoreInstance;
                }
                throw cannotConvert(jsonNode, targetGenericType, null, functionExpressionCallStack, processorSupport);
            }
        }
        else if (targetRawType == processorSupport.package_getByUserPath(M3Paths.Integer))
        {
            if (jsonNode.isIntegralNumber())
            {
                return this.repository.newIntegerCoreInstance(jsonNode.bigIntegerValue());
            }
            else if (jsonNode.isTextual())
            {
                try
                {
                    return this.repository.newIntegerCoreInstance(jsonNode.textValue());
                }
                catch (NumberFormatException e)
                {
                    throw cannotConvert(jsonNode, targetGenericType, e, functionExpressionCallStack, processorSupport);
                }
            }
            throw cannotConvert(jsonNode, targetGenericType, null, functionExpressionCallStack, processorSupport);
        }
        else if (targetRawType == processorSupport.package_getByUserPath(M3Paths.Float))
        {
            if (jsonNode.isNumber())
            {
                return this.repository.newFloatCoreInstance(jsonNode.decimalValue());
            }
            else if (jsonNode.isTextual())
            {
                try
                {
                    return this.repository.newFloatCoreInstance(jsonNode.textValue());
                }
                catch (NumberFormatException e)
                {
                    throw cannotConvert(jsonNode, targetGenericType, e, functionExpressionCallStack, processorSupport);
                }
            }
            throw cannotConvert(jsonNode, targetGenericType, null, functionExpressionCallStack, processorSupport);
        }
        else if (targetRawType == processorSupport.package_getByUserPath(M3Paths.StrictDate))
        {
            if (jsonNode.isTextual())
            {
                return this.repository.newStrictDateCoreInstance(jsonNode.textValue());
            }
        }
        else if (targetRawType == processorSupport.package_getByUserPath(M3Paths.DateTime))
        {
            if (jsonNode.isTextual())
            {
                return this.repository.newDateTimeCoreInstance(jsonNode.textValue());
            }
        }
        else if (targetRawType == processorSupport.package_getByUserPath(M3Paths.String))
        {
            if (jsonNode.isValueNode())
            {
                return this.repository.newStringCoreInstance(jsonNode.asText());
            }
        }
        else if (targetRawType == processorSupport.package_getByUserPath(M3Paths.Boolean))
        {
            if (jsonNode.isBoolean())
            {
                return this.repository.newBooleanCoreInstance(jsonNode.booleanValue());
            }
            else if (jsonNode.isTextual())
            {
                boolean value;
                try
                {
                    value = ModelRepository.getBooleanValue(jsonNode.textValue());
                }
                catch (IllegalArgumentException e)
                {
                    throw cannotConvert(jsonNode, targetGenericType, e, functionExpressionCallStack, processorSupport);
                }
                return this.repository.newBooleanCoreInstance(value);
            }
            throw cannotConvert(jsonNode, targetGenericType, null, functionExpressionCallStack, processorSupport);
        }
        else if (processorSupport.instance_instanceOf(targetRawType, M3Paths.Class))
        {
            if (jsonNode.isObject())
            {
                CoreInstance desConfig = processorSupport.newAnonymousCoreInstance(functionExpressionCallStack.peek().getSourceInformation(), "meta::json::JSONDeserializationConfig");
                Instance.setValueForProperty(desConfig, "typeKeyName", typeKeyName, processorSupport);
                Instance.setValuesForProperty(desConfig, "typeLookup", typeLookup, processorSupport);
                Instance.setValueForProperty(desConfig, "failOnUnknownProperties", this.repository.newBooleanCoreInstance(false), processorSupport);

                CoreInstance fromJsonToClassFunc = processorSupport.package_getByUserPath("meta::json::fromJsonNative_String_1__Class_1__JSONDeserializationConfig_1__T_1_");
                ListIterable<CoreInstance> arguments = Lists.fixedSize.of(
                        ValueSpecificationBootstrap.wrapValueSpecification(this.repository.newStringCoreInstance(jsonNode.toString()), true, processorSupport),
                        ValueSpecificationBootstrap.wrapValueSpecification(targetRawType, true, processorSupport),
                        ValueSpecificationBootstrap.wrapValueSpecification(desConfig, true, processorSupport)
                );
                CoreInstance resultValue = this.exec.executeFunction(false, FunctionCoreInstanceWrapper.toFunction(fromJsonToClassFunc), arguments, new Stack<>(), new Stack<>(), VariableContext.newVariableContext(), functionExpressionCallStack, VoidProfiler.VOID_PROFILER, new InstantiationContext(), executionSupport);
                return Instance.getValueForMetaPropertyToOneResolved(resultValue, M3Properties.values, processorSupport);
            }
        }

        throw new PureExecutionException(functionExpressionCallStack.peek().getSourceInformation(), GenericType.print(targetGenericType, processorSupport) + " is not managed yet!", functionExpressionCallStack);
    }

    private static PureExecutionException cannotConvert(JsonNode jsonNode, CoreInstance targetGenericType, Throwable cause, MutableStack<CoreInstance> functionExpressionCallStack, ProcessorSupport processorSupport)
    {
        return new PureExecutionException(functionExpressionCallStack.peek().getSourceInformation(), VariantConversion.getCannotConvertMessage(jsonNode, GenericType.print(targetGenericType, processorSupport)), cause, functionExpressionCallStack);
    }
}
