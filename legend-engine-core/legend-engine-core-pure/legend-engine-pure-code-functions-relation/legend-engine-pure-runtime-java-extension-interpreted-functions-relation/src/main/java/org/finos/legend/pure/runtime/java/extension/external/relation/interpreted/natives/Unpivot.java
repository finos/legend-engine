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

package org.finos.legend.pure.runtime.java.extension.external.relation.interpreted.natives;

import org.eclipse.collections.api.list.ListIterable;
import org.eclipse.collections.api.list.MutableList;
import org.eclipse.collections.api.map.MutableMap;
import org.eclipse.collections.api.set.primitive.MutableIntSet;
import org.eclipse.collections.api.stack.MutableStack;
import org.eclipse.collections.impl.factory.Lists;
import org.eclipse.collections.impl.set.mutable.primitive.IntHashSet;
import org.finos.legend.pure.m3.compiler.Context;
import org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.multiplicity.Multiplicity;
import org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.relation.ColSpec;
import org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.relation.ColSpecArray;
import org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.relation.Column;
import org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.type.generics.GenericType;
import org.finos.legend.pure.m3.exception.PureExecutionException;
import org.finos.legend.pure.m3.navigation.Instance;
import org.finos.legend.pure.m3.navigation.M3Paths;
import org.finos.legend.pure.m3.navigation.M3Properties;
import org.finos.legend.pure.m3.navigation.PrimitiveUtilities;
import org.finos.legend.pure.m3.navigation.ProcessorSupport;
import org.finos.legend.pure.m3.navigation.ValueSpecificationBootstrap;
import org.finos.legend.pure.m3.navigation._package._Package;
import org.finos.legend.pure.m3.navigation.relation._Column;
import org.finos.legend.pure.m3.navigation.relation._RelationType;
import org.finos.legend.pure.m4.ModelRepository;
import org.finos.legend.pure.m4.coreinstance.CoreInstance;
import org.finos.legend.pure.m4.coreinstance.SourceInformation;
import org.finos.legend.pure.runtime.java.extension.external.relation.interpreted.natives.shared.Shared;
import org.finos.legend.pure.runtime.java.extension.external.relation.interpreted.natives.shared.TDSCoreInstance;
import org.finos.legend.pure.runtime.java.extension.external.relation.shared.TestTDS;
import org.finos.legend.pure.runtime.java.interpreted.ExecutionSupport;
import org.finos.legend.pure.runtime.java.interpreted.FunctionExecutionInterpreted;
import org.finos.legend.pure.runtime.java.interpreted.VariableContext;
import org.finos.legend.pure.runtime.java.interpreted.natives.InstantiationContext;
import org.finos.legend.pure.runtime.java.interpreted.profiler.Profiler;

import java.util.Stack;

public class Unpivot extends Shared
{
    public Unpivot(FunctionExecutionInterpreted functionExecution, ModelRepository repository)
    {
        super(functionExecution, repository);
    }

    @Override
    public CoreInstance execute(ListIterable<? extends CoreInstance> params, Stack<MutableMap<String, CoreInstance>> resolvedTypeParameters, Stack<MutableMap<String, CoreInstance>> resolvedMultiplicityParameters, VariableContext variableContext, MutableStack<CoreInstance> functionExpressionCallStack, Profiler profiler, InstantiationContext instantiationContext, ExecutionSupport executionSupport, Context context, ProcessorSupport processorSupport) throws PureExecutionException
    {
        TestTDS tds = getTDS(params, 0, processorSupport);
        SourceInformation sourceInformation = functionExpressionCallStack.peek().getSourceInformation();

        CoreInstance measureColSpec = Instance.getValueForMetaPropertyToOneResolved(params.get(1), M3Properties.values, processorSupport);
        MutableList<String> measureCols;
        if (measureColSpec instanceof ColSpec)
        {
            measureCols = Lists.mutable.with(((ColSpec) measureColSpec)._name());
        }
        else if (measureColSpec instanceof ColSpecArray)
        {
            measureCols = ((ColSpecArray) measureColSpec)._names().toList();
        }
        else
        {
            throw new RuntimeException("Not Possible");
        }

        // The Alloy compiler (ValueSpecificationBuilder.processColSpecArray) rejects an empty `~[]`
        // literal at compile time, but that guard is legend-engine-side only -- legend-pure's own M3
        // grammar (AntlrContextToM3CoreInstance) parses `~[]` into a zero-column colSpecArray() call with
        // no error, so a .pure source file compiled by M3 (PCT tests, the Pure IDE) can still reach this
        // native with an empty measureCols. Fail clearly here rather than NPE below.
        if (measureCols.isEmpty())
        {
            throw new PureExecutionException(sourceInformation, "unpivot() requires at least one measure column");
        }

        String valueColName = colSpecName(params.get(2), processorSupport);
        String nameColName = colSpecName(params.get(3), processorSupport);

        boolean includeNulls = params.size() == 5 && PrimitiveUtilities.getBooleanValue(Instance.getValueForMetaPropertyToOneResolved(params.get(4), M3Properties.values, processorSupport));

        MutableList<String> passThroughColumns = tds.getColumnNames().reject(measureCols::contains);

        // Mirrors the compiler's own MostCommonType.mostCommon (Handlers.java's UnpivotReturnInference),
        // which widens across ALL measure columns, not just the first -- findBestCommonGenericType is the
        // shared legend-pure m3 utility that call delegates to, so this stays consistent with the
        // compile-time-advertised type without taking a dependency on the compiler module.
        MutableList<GenericType> measureColumnTypes = measureCols.collect(tds.getPureTypesByColumnName()::get);
        GenericType valueColumnType = (GenericType) org.finos.legend.pure.m3.navigation.generictype.GenericType.findBestCommonGenericType(measureColumnTypes.collect(t -> t), true, false, processorSupport);
        Multiplicity valueColumnMultiplicity = (Multiplicity) org.finos.legend.pure.m3.navigation.multiplicity.Multiplicity.newMultiplicity(0, 1, processorSupport);

        // Integer and Float/Decimal measures only unify at Number (they aren't subtypes of one another --
        // see m3.pure's primitive type hierarchy), so widening the declared type alone isn't enough: a
        // Number-typed column must also hold a uniform Java representation (Double, matching TestTDS's own
        // CSV-reading precedent for Number columns), or row-by-row comparisons downstream (e.g.
        // tdsEquivalent.pure) hit a raw Long where they expect a Double.
        boolean valueNeedsNumberWidening = valueColumnType._rawType() == _Package.getByUserPath(M3Paths.Number, processorSupport);

        Column<?, ?> nameTypeColumn = _Column.getColumnInstance(nameColName, false, "String", (Multiplicity) org.finos.legend.pure.m3.navigation.multiplicity.Multiplicity.newMultiplicity(1, 1, processorSupport), sourceInformation, processorSupport);
        GenericType nameColumnType = _Column.getColumnType(nameTypeColumn);
        Multiplicity nameColumnMultiplicity = _Column.getColumnMultiplicity(nameTypeColumn);

        long rowCount = tds.getRowCount();
        TestTDS result = null;
        for (String measureCol : measureCols)
        {
            TestTDS measureTds = tds.select(passThroughColumns);

            Object[] valueData = new Object[(int) rowCount];
            Object[] nameData = new Object[(int) rowCount];
            for (int i = 0; i < rowCount; i++)
            {
                Object rawValue = tds.getValue(measureCol, i);
                valueData[i] = (valueNeedsNumberWidening && rawValue instanceof Number) ? ((Number) rawValue).doubleValue() : rawValue;
                nameData[i] = measureCol;
            }

            measureTds.addColumn(valueColName, valueColumnType, valueColumnMultiplicity, valueData);
            measureTds.addColumn(nameColName, nameColumnType, nameColumnMultiplicity, nameData);

            result = (result == null) ? measureTds : result.concatenate(measureTds);
        }

        if (!includeNulls && result != null)
        {
            MutableIntSet rowsToDrop = new IntHashSet();
            for (int i = 0; i < result.getRowCount(); i++)
            {
                if (result.getValue(valueColName, i) == null)
                {
                    rowsToDrop.add(i);
                }
            }
            if (!rowsToDrop.isEmpty())
            {
                result = result.drop(rowsToDrop);
            }
        }

        // unpivot's declared native signature returns Relation<Any> (Step 1) -- the real column types are
        // only known via Handlers.java's UnpivotReturnInference at compile time, which the interpreter does
        // not thread back through functionExpressionCallStack's genericType at execution time. So, same as
        // Pivot.java, the real RelationType is (re)built here from the TDS this native actually produced.
        GenericType returnGenericType = (GenericType) getReturnGenericType(resolvedTypeParameters, resolvedMultiplicityParameters, functionExpressionCallStack, processorSupport);
        MutableList<String> finalColumnOrder = Lists.mutable.withAll(passThroughColumns).with(valueColName).with(nameColName);
        TestTDS finalResult = result;
        returnGenericType._typeArguments(Lists.mutable.with(
                ((GenericType) processorSupport.newGenericType(null, returnGenericType, true))._rawType(_RelationType.build(finalColumnOrder.collect(colName ->
                {
                    return _Column.getColumnInstance(colName, false, (GenericType) processorSupport.newGenericType(null, finalResult.getPureTypesByColumnName().get(colName), true), (Multiplicity) org.finos.legend.pure.m3.navigation.multiplicity.Multiplicity.newMultiplicity(0, 1, processorSupport), null, processorSupport);
                }).toList(), sourceInformation, processorSupport))
        ));
        return ValueSpecificationBootstrap.wrapValueSpecification(new TDSCoreInstance(result, returnGenericType, repository, processorSupport), false, processorSupport);
    }

    private static String colSpecName(CoreInstance param, ProcessorSupport processorSupport)
    {
        return ((ColSpec) Instance.getValueForMetaPropertyToOneResolved(param, M3Properties.values, processorSupport))._name();
    }
}
