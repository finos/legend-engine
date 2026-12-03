// Copyright 2023 Goldman Sachs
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

package org.finos.legend.pure.runtime.java.extension.external.relation.compiled;

import static org.finos.legend.pure.runtime.java.extension.external.relation.shared.TestTDS.readCsv;

import java.math.BigDecimal;
import java.util.Objects;

import org.eclipse.collections.api.RichIterable;
import org.eclipse.collections.api.block.function.Function2;
import org.eclipse.collections.api.block.function.Function3;
import org.eclipse.collections.api.block.procedure.Procedure2;
import org.eclipse.collections.api.factory.Lists;
import org.eclipse.collections.api.list.ListIterable;
import org.eclipse.collections.api.list.MutableList;
import org.eclipse.collections.api.set.MutableSet;
import org.eclipse.collections.api.set.primitive.MutableIntSet;
import org.eclipse.collections.api.tuple.Pair;
import org.eclipse.collections.impl.tuple.Tuples;
import org.eclipse.collections.impl.set.mutable.primitive.IntHashSet;
import org.finos.legend.pure.generated.PureCompiledLambda;
import org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.function.Function;
import org.finos.legend.pure.generated.CoreGen;
import org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.function.LambdaFunction;
import org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.relation.AggColSpec;
import org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.relation.ColSpec;
import org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.relation.ColSpecArray;
import org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.relation.Column;
import org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.relation.Relation;
import org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.relation.RelationElementAccessor;
import org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.relation.RelationType;
import org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.relation.TDSRelationAccessor;
import org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.type.Enum;
import org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.type.FunctionType;
import org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.type.Type;
import org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.type.generics.GenericType;
import org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.valuespecification.InstanceValue;
import org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.valuespecification.SimpleFunctionExpression;
import org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.valuespecification.ValueSpecification;
import org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.variant.Variant;
import org.finos.legend.pure.m3.exception.PureExecutionException;
import org.finos.legend.pure.m3.execution.ExecutionSupport;
import org.finos.legend.pure.m3.navigation.M3Paths;
import org.finos.legend.pure.m3.navigation.M3Properties;
import org.finos.legend.pure.m3.navigation.PackageableElement.PackageableElement;
import org.finos.legend.pure.m3.navigation.ProcessorSupport;
import org.finos.legend.pure.m3.navigation._package._Package;
import org.finos.legend.pure.m3.navigation.multiplicity.Multiplicity;
import org.finos.legend.pure.m3.navigation.relation._Column;
import org.finos.legend.pure.m4.coreinstance.CoreInstance;
import org.finos.legend.pure.m4.coreinstance.primitive.date.DateFunctions;
import org.finos.legend.pure.m4.coreinstance.primitive.date.PureDate;
import org.finos.legend.pure.runtime.java.compiled.execution.CompiledExecutionSupport;
import org.finos.legend.pure.runtime.java.compiled.generation.processors.support.CompiledSupport;
import org.finos.legend.pure.runtime.java.compiled.generation.processors.support.function.SharedPureFunction;
import org.finos.legend.pure.runtime.java.extension.external.relation.compiled.natives.shared.CompiledPrimitiveHandler;
import org.finos.legend.pure.runtime.java.extension.external.relation.compiled.natives.shared.NullRowContainer;
import org.finos.legend.pure.runtime.java.extension.external.relation.compiled.natives.shared.RowContainer;
import org.finos.legend.pure.runtime.java.extension.external.relation.compiled.natives.shared.SingleValueTDS;
import org.finos.legend.pure.runtime.java.extension.external.relation.compiled.natives.shared.TDSContainer;
import org.finos.legend.pure.runtime.java.extension.external.relation.compiled.natives.shared.TestTDSCompiled;
import org.finos.legend.pure.runtime.java.extension.external.relation.shared.ColumnValue;
import org.finos.legend.pure.runtime.java.extension.external.relation.shared.TestTDS;
import org.finos.legend.pure.runtime.java.extension.external.relation.shared.window.Frame;
import org.finos.legend.pure.runtime.java.extension.external.relation.shared.window.Range;
import org.finos.legend.pure.runtime.java.extension.external.relation.shared.window.RangeInterval;
import org.finos.legend.pure.runtime.java.extension.external.relation.shared.window.EmptyOrder;
import org.finos.legend.pure.runtime.java.extension.external.relation.shared.window.SortDirection;
import org.finos.legend.pure.runtime.java.extension.external.relation.shared.window.SortInfo;
import org.finos.legend.pure.runtime.java.extension.external.relation.shared.window.Window;

public class RelationNativeImplementation
{
    public static Relation<?> build(Object value, GenericType genericType, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        return new TDSContainer(new SingleValueTDS(value instanceof MutableList ? ((MutableList<?>) value).getFirst() : value, genericType, (CompiledExecutionSupport) es), ps);
    }

    public static TestTDSCompiled getTDS(Object value, ExecutionSupport es)
    {
        if (value instanceof TDSRelationAccessor)
        {
            return getTDS(((TDSRelationAccessor<?>) value)._sourceElement(), es);
        }
        return value instanceof TDSContainer ?
                ((TDSContainer) value).tds :
                new TestTDSCompiled(readCsv((((CoreInstance) value).getValueForMetaPropertyToOne("csv")).getName()), ((CoreInstance) value).getValueForMetaPropertyToOne(M3Properties.classifierGenericType), ((CompiledExecutionSupport) es).getProcessorSupport());
    }


    public static <T> RichIterable<Column<?, ?>> columns(Relation<? extends T> t)
    {
        return ((RelationType) t._classifierGenericType()._typeArguments().getFirst()._rawType())._columns();
    }

    public static <T, V> RichIterable<V> map(Relation<? extends T> rel, Function2<RowContainer, ExecutionSupport, RichIterable<V>> pureFunction, ExecutionSupport es)
    {
        TestTDSCompiled tds = RelationNativeImplementation.getTDS(rel, es);
        MutableList list = Lists.mutable.empty();
        for (int i = 0; i < tds.getRowCount(); i++)
        {
            list.add(pureFunction.value(new RowContainer(tds, i), es));
        }
        return list;
    }

    public static <T> Relation<? extends T> distinct(Relation<? extends T> rel, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        return new TDSContainer((TestTDSCompiled) RelationNativeImplementation.getTDS(rel, es).distinct(RelationNativeImplementation.getTDS(rel, es).getColumnNames()), ps);
    }

    public static <T> Relation<? extends T> distinct(Relation<? extends T> rel, ColSpecArray<?> columns, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        return new TDSContainer((TestTDSCompiled) RelationNativeImplementation.getTDS(rel, es).distinct((MutableList) columns._names().toList()), ps);
    }

    public static <T> Long size(Relation<? extends T> res, ExecutionSupport es)
    {
        return RelationNativeImplementation.getTDS(res, es).getRowCount();
    }

    public static <T> Relation<? extends T> limit(Relation<? extends T> rel, long size, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        return new TDSContainer((TestTDSCompiled) RelationNativeImplementation.getTDS(rel, es).slice(0, (int) size), ps);
    }

    public static <T> Relation<? extends T> slice(Relation<? extends T> rel, long start, long stop, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        return new TDSContainer((TestTDSCompiled) RelationNativeImplementation.getTDS(rel, es).slice((int) start, (int) stop), ps);
    }

    public static <T> Relation<? extends T> drop(Relation<? extends T> relation, Long aLong, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        TestTDSCompiled tds = RelationNativeImplementation.getTDS(relation, es);
        return new TDSContainer((TestTDSCompiled) tds.slice(aLong.intValue(), (int) tds.getRowCount()), ps);
    }

    public static <T> Relation<? extends Object> rename(Relation<? extends T> r, ColSpec<?> old, ColSpec<?> aNew, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        return new TDSContainer((TestTDSCompiled) RelationNativeImplementation.getTDS(r, es).rename(old._name(), aNew._name()), ps);
    }

    public static <T> Relation<? extends Object> select(Relation<? extends T> r, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        return new TDSContainer((TestTDSCompiled) RelationNativeImplementation.getTDS(r, es).select(Lists.mutable.withAll(RelationNativeImplementation.getTDS(r, es).getColumnNames())), ps);
    }

    public static <T> Relation<? extends Object> select(Relation<? extends T> r, ColSpec<?> col, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        return new TDSContainer((TestTDSCompiled) RelationNativeImplementation.getTDS(r, es).select(Lists.mutable.with(col._name())), ps);
    }

    public static <T> Relation<? extends Object> select(Relation<? extends T> r, ColSpecArray<?> cols, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        return new TDSContainer((TestTDSCompiled) RelationNativeImplementation.getTDS(r, es).select(Lists.mutable.withAll(cols._names())), ps);
    }

    public static <T> Relation<? extends T> concatenate(Relation<? extends T> rel1, Relation<? extends T> rel2, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        return new TDSContainer((TestTDSCompiled) RelationNativeImplementation.getTDS(rel1, es).concatenate(RelationNativeImplementation.getTDS(rel2, es)), ps);
    }

    public static <T> Relation<? extends T> union(Relation<? extends T> rel1, Relation<? extends T> rel2, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        return new TDSContainer((TestTDSCompiled) RelationNativeImplementation.getTDS(rel1, es).union(RelationNativeImplementation.getTDS(rel2, es)), ps);
    }

    public static <T> Relation<? extends T> unionAll(Relation<? extends T> rel1, Relation<? extends T> rel2, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        return new TDSContainer((TestTDSCompiled) RelationNativeImplementation.getTDS(rel1, es).unionAll(RelationNativeImplementation.getTDS(rel2, es)), ps);
    }

    public static <T> Relation<? extends T> except(Relation<? extends T> rel1, Relation<? extends T> rel2, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        return new TDSContainer((TestTDSCompiled) RelationNativeImplementation.getTDS(rel1, es).except(RelationNativeImplementation.getTDS(rel2, es), false), ps);
    }

    public static <T> Relation<? extends T> exceptAll(Relation<? extends T> rel1, Relation<? extends T> rel2, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        return new TDSContainer((TestTDSCompiled) RelationNativeImplementation.getTDS(rel1, es).except(RelationNativeImplementation.getTDS(rel2, es), true), ps);
    }

    public static <T> Relation<? extends T> intersect(Relation<? extends T> rel1, Relation<? extends T> rel2, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        return new TDSContainer((TestTDSCompiled) RelationNativeImplementation.getTDS(rel1, es).intersect(RelationNativeImplementation.getTDS(rel2, es), false), ps);
    }

    public static <T> Relation<? extends T> intersectAll(Relation<? extends T> rel1, Relation<? extends T> rel2, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        return new TDSContainer((TestTDSCompiled) RelationNativeImplementation.getTDS(rel1, es).intersect(RelationNativeImplementation.getTDS(rel2, es), true), ps);
    }

    public static <T> Relation<? extends T> filter(Relation<? extends T> rel, Function2 pureFunction, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        TestTDSCompiled tds = RelationNativeImplementation.getTDS(rel, es);
        MutableIntSet list = new IntHashSet();
        for (int i = 0; i < tds.getRowCount(); i++)
        {
            if (!(boolean) pureFunction.value(new RowContainer(tds, i), es))
            {
                list.add(i);
            }
        }
        return new TDSContainer((TestTDSCompiled) tds.drop(list), ps);
    }

    public static <T> T offset(Relation<? extends T> w, T r, long offset, ExecutionSupport es)
    {
        int actualOffset = ((RowContainer) r).getRow() + (int) offset;
        if (actualOffset < 0 || actualOffset >= ((TDSContainer) w).tds.getRowCount())
        {
            return (T) null;
        }
        return (T) new RowContainer(RelationNativeImplementation.getTDS(w, es), actualOffset);
    }

    public static Relation<? extends Object> lateralJoin(Relation<?> source, Function function, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();

        TestTDSCompiled sourceTds = RelationNativeImplementation.getTDS(source, es);

        RelationType<?> lateralResult = (RelationType<?>) ((FunctionType) function._classifierGenericType()._typeArguments().getOnly()._rawType())._returnType()._typeArguments().getOnly()._rawType();

        TestTDS agg = lateralResult._columns().injectInto(sourceTds.newEmptyTDS(), (t, x) ->
                t.addColumn(x._name(), x._classifierGenericType()._typeArguments().getLast(), x._classifierGenericType()._multiplicityArguments().getFirst()));

        for (int i = 0; i < sourceTds.getRowCount(); i++)
        {
            TestTDSCompiled row = (TestTDSCompiled) sourceTds.slice(i, i + 1);
            RowContainer rowInput = new RowContainer(row, 0);
            SharedPureFunction pureFunction = PureCompiledLambda.getPureFunction(function, es);
            TestTDSCompiled resultTds = RelationNativeImplementation.getTDS(pureFunction.execute(Lists.fixedSize.of(rowInput), es), es);
            TestTDS lateralJoined = row.join(resultTds);
            agg = agg.concatenate(lateralJoined);
        }

        return new TDSContainer((TestTDSCompiled) agg, ps);
    }

    public static <T, Z> Relation<? extends Z> flatten(RichIterable<T> toFlatten, String colName, GenericType colType, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();

        Column<?, ?> columnInstance = _Column.getColumnInstance(
                colName,
                false,
                colType,
                (org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.multiplicity.Multiplicity) Multiplicity.newMultiplicity(0, 1, ps),
                null,
                ps
        );
        Object colRes;
        colRes = toFlatten.toArray(new Object[0]);
        TestTDSCompiled tds = new TestTDSCompiled(ps);
        tds.addColumn(columnInstance._name(), colType, (org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.multiplicity.Multiplicity) Multiplicity.newMultiplicity(0, 1, ps), colRes);
        return new TDSContainer(tds, ps);
    }

    public static <T, V> Relation<? extends Object> asOfJoin(Relation<? extends T> rel1, Relation<? extends V> rel2, Function3 pureFunction, LambdaFunction<?> _func, ExecutionSupport es)
    {
        return asOfJoin(rel1, rel2, pureFunction, _func, null, es);
    }

    public static <T, V> Relation<? extends Object> asOfJoin(Relation<? extends T> rel1, Relation<? extends V> rel2, Function3 matchFunction, LambdaFunction<?> _func, Function3 onFunction, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();

        TestTDS tds1 = RelationNativeImplementation.getTDS(rel1, es).sortForOuterJoin(true, _func, ps);
        TestTDS tds2 = RelationNativeImplementation.getTDS(rel2, es).sortForOuterJoin(false, _func, ps);

        TestTDS result = tds1.join(tds2).newEmptyTDS();
        for (int i = 0; i < tds1.getRowCount(); i++)
        {
            TestTDS oneRow = tds1.slice(i, i + 1);
            TestTDS exploded = oneRow.join(tds2);
            TestTDS res = filterTwoParam(exploded, matchFunction, es);
            res = onFunction == null ? res : filterTwoParam(res, onFunction, es);
            if (res.getRowCount() == 0)
            {
                result = result.concatenate(oneRow.join(tds2.newNullTDS()));
            }
            else
            {
                result = result.concatenate(res.slice(0, 1));
            }
        }
        return new TDSContainer((TestTDSCompiled) result, ps);
    }

    private static TestTDS filterTwoParam(TestTDS tds, Function3 matchFunction, ExecutionSupport es)
    {
        MutableIntSet list = new IntHashSet();
        for (int i = 0; i < tds.getRowCount(); i++)
        {
            RowContainer rc = new RowContainer((TestTDSCompiled) tds, i);
            if (!(boolean) matchFunction.value(rc, rc, es))
            {
                list.add(i);
            }
        }
        return tds.drop(list);
    }


    public abstract static class ColFuncSpecTrans
    {
        public String newColName;
        public FunctionType functionType;

        public ColFuncSpecTrans(String newColName, FunctionType functionType)
        {
            this.newColName = newColName;
            this.functionType = functionType;
        }

        public abstract Object eval(Object partition, Object frame, Object row, ExecutionSupport es);
    }

    public static class ColFuncSpecTrans1 extends ColFuncSpecTrans
    {
        public SharedPureFunction func;

        public ColFuncSpecTrans1(String newColName, SharedPureFunction func, FunctionType functionType)
        {
            super(newColName, functionType);
            this.func = func;
        }

        @Override
        public Object eval(Object partition, Object frame, Object row, ExecutionSupport es)
        {
            return func.execute(Lists.mutable.with(row), es);
        }
    }

    public static class ColFuncSpecTrans2 extends ColFuncSpecTrans
    {
        public SharedPureFunction func;

        public ColFuncSpecTrans2(String newColName, SharedPureFunction func, FunctionType functionType)
        {
            super(newColName, functionType);
            this.func = func;
        }

        @Override
        public Object eval(Object partition, Object frame, Object row, ExecutionSupport es)
        {
            return func.execute(Lists.mutable.with(partition, frame, row), es);
        }
    }

    // The whole group is the argument, so the lambda takes just the partition -- no current row, and no
    // window for it to sit in. Used by the groupBy/aggregate FuncColSpec overloads.
    public static class ColFuncSpecTransRel extends ColFuncSpecTrans
    {
        public SharedPureFunction func;

        public ColFuncSpecTransRel(String newColName, SharedPureFunction func, FunctionType functionType)
        {
            super(newColName, functionType);
            this.func = func;
        }

        @Override
        public Object eval(Object partition, Object frame, Object row, ExecutionSupport es)
        {
            return func.execute(Lists.mutable.with(partition), es);
        }
    }

    public static <T> Relation<? extends Object> projectExtend(Relation<? extends T> rel, MutableList<ColFuncSpecTrans1> colFuncSpecTrans, boolean includeExistingColumns, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        TestTDSCompiled tds = RelationNativeImplementation.getTDS(rel, es);
        TestTDSCompiled target = includeExistingColumns ? tds : (TestTDSCompiled) tds.removeColumns(tds.getColumnNames().toSet());

        return new TDSContainer((TestTDSCompiled) colFuncSpecTrans.injectInto((TestTDS) target, (accTDS, colFuncSpec) -> accTDS.addColumn(performExtend(new Window(), tds.wrapFullTDS(), colFuncSpec, es))), ps);
    }

    public static <T> Relation<?> extendAgg(Relation<? extends T> rel, MutableList<AggColSpecTrans1> aggColSpecTrans, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        TestTDSCompiled tds = RelationNativeImplementation.getTDS(rel, es);
        return new TDSContainer((TestTDSCompiled) aggregateTDS(null, Lists.fixedSize.empty(), tds.wrapFullTDS(), aggColSpecTrans, false, es).injectInto((TestTDS) tds, TestTDS::addColumn), ps);
    }

    public static <T> Relation<? extends T> extendWinFunc(Relation<? extends T> rel, Window window, MutableList<ColFuncSpecTrans2> colFunc, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        TestTDSCompiled tds = RelationNativeImplementation.getTDS(rel, es);

        Pair<TestTDS, MutableList<Pair<Integer, Integer>>> sortRes = window.getPartition().isEmpty() ? tds.wrapFullTDS() : tds.sort(window.getPartition().collect(part -> new SortInfo(part, SortDirection.ASC)).toList());
        MutableList<SortInfo> sortInfos = window.getSorts();
        final Pair<TestTDS, MutableList<Pair<Integer, Integer>>> sortedPartitions = TestTDS.sortPartitions(sortInfos, sortRes);

        return new TDSContainer((TestTDSCompiled) colFunc.injectInto(sortedPartitions.getOne(), (a, b) -> a.addColumn(performExtend(window, sortedPartitions, b, es))), ps);
    }

    public static <T> Relation<? extends T> extendWinAgg(Relation<? extends T> rel, Window window, MutableList<AggColSpecTrans2> aggColSpecTrans, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        TestTDSCompiled tds = RelationNativeImplementation.getTDS(rel, es);

        Pair<TestTDS, MutableList<Pair<Integer, Integer>>> sortRes = window.getPartition().isEmpty() ? tds.wrapFullTDS() : tds.sort(window.getPartition().collect(part -> new SortInfo(part, SortDirection.ASC)).toList());
        MutableList<SortInfo> sortInfos = window.getSorts();
        final Pair<TestTDS, MutableList<Pair<Integer, Integer>>> sortedPartitions = TestTDS.sortPartitions(sortInfos, sortRes);

        return new TDSContainer((TestTDSCompiled) aggregateTDS(window, sortInfos, sortedPartitions, aggColSpecTrans, false, es).injectInto(sortedPartitions.getOne(), TestTDS::addColumn), ps);
    }

    public static <T, U> U reduce(Relation<? extends T> rel, Window window, Object rc, Function map, Function reduce, ExecutionSupport es)
    {
        TestTDSCompiled tds = RelationNativeImplementation.getTDS(rel, es);
        int currentRow = ((RowContainer) rc).getRow();
        int partitionSize = (int) tds.getRowCount();

        SharedPureFunction pureMap = PureCompiledLambda.getPureFunction(map, es);
        Function2 pureReduce = (Function2) PureCompiledLambda.getPureFunction(reduce, es);

        // Wrap map/reduce lambdas in AggColSpecTrans1 to reuse performMapReduce
        AggColSpecTrans1 mapTrans = new AggColSpecTrans1(
                "_reduce",
                pureMap,
                pureReduce,
                null
        );

        // Single partition wrapping the entire TDS
        Pair<TestTDS, MutableList<Pair<Integer, Integer>>> sortRes =
                Tuples.pair(tds, Lists.mutable.with(Tuples.pair(0, partitionSize)));

        Object[] results = new Object[partitionSize];
        performMapReduce(window, window.getSorts(), mapTrans, mapTrans.reduce, es, sortRes, (j, o) -> results[j] = o, false);

        return (U) results[currentRow];
    }




    private static ColumnValue performExtend(Window window, Pair<TestTDS, MutableList<Pair<Integer, Integer>>> tds, ColFuncSpecTrans colFuncSpecTrans, ExecutionSupport es)
    {
        return performExtend(window, tds, colFuncSpecTrans, false, es);
    }

    // compress: one value per partition rather than per row, which is what groupBy needs.
    private static ColumnValue performExtend(Window window, Pair<TestTDS, MutableList<Pair<Integer, Integer>>> tds, ColFuncSpecTrans colFuncSpecTrans, boolean compress, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        long size = compress ? tds.getTwo().size() : tds.getOne().getRowCount();
        boolean[] nulls = new boolean[(int) size];

        Type type = colFuncSpecTrans.functionType._returnType()._rawType();
        if (ps.type_subTypeOf(type, _Package.getByUserPath(M3Paths.String, ps)))
        {
            MutableList<String> res = Lists.mutable.empty();
            extracted(tds, window, colFuncSpecTrans, compress, es,(i, val) -> res.add((String) val));
            return new ColumnValue(colFuncSpecTrans.newColName, colFuncSpecTrans.functionType._returnType(), colFuncSpecTrans.functionType._returnMultiplicity(), res.toArray(new String[0]));
        }
        else if (ps.type_subTypeOf(type, _Package.getByUserPath(M3Paths.Integer, ps)))
        {
            Long[] resultLong = new Long[(int) size];
            extracted(tds, window, colFuncSpecTrans, compress, es,(i, val) -> processWithNull(i, val, nulls, () -> resultLong[i] = (Long) val));
            return new ColumnValue(colFuncSpecTrans.newColName, colFuncSpecTrans.functionType._returnType(), colFuncSpecTrans.functionType._returnMultiplicity(), resultLong);
        }
        else if (ps.type_subTypeOf(type, _Package.getByUserPath(M3Paths.Float, ps)))
        {
            Double[] resultDouble = new Double[(int) size];
            extracted(tds, window, colFuncSpecTrans, compress, es,(i, val) -> processWithNull(i, val, nulls, () -> resultDouble[i] = (Double) val));
            return new ColumnValue(colFuncSpecTrans.newColName, colFuncSpecTrans.functionType._returnType(), colFuncSpecTrans.functionType._returnMultiplicity(), resultDouble);
        }
        else if (ps.type_subTypeOf(type, _Package.getByUserPath(M3Paths.Decimal, ps)))
        {
            BigDecimal[] resultDecimal = new BigDecimal[(int) size];
            extracted(tds, window, colFuncSpecTrans, compress, es,(i, val) -> processWithNull(i, val, nulls, () -> resultDecimal[i] = (BigDecimal) val));
            return new ColumnValue(colFuncSpecTrans.newColName, colFuncSpecTrans.functionType._returnType(), colFuncSpecTrans.functionType._returnMultiplicity(), resultDecimal);
        }
        else if (ps.type_subTypeOf(type, _Package.getByUserPath(M3Paths.Variant, ps)))
        {
            MutableList<Variant> variantRes = Lists.mutable.empty();
            extracted(tds, window, colFuncSpecTrans, compress, es,(i, val) -> variantRes.add((Variant) val));
            return new ColumnValue(colFuncSpecTrans.newColName, colFuncSpecTrans.functionType._returnType(), colFuncSpecTrans.functionType._returnMultiplicity(), variantRes.toArray(new Variant[0]));
        }
        else if (ps.type_subTypeOf(type, _Package.getByUserPath(M3Paths.Date, ps)))
        {
            MutableList<PureDate> pureDateRes = Lists.mutable.empty();
            extracted(tds, window, colFuncSpecTrans, compress, es,(i, val) ->
            {
                PureDate date = (PureDate) val;
                pureDateRes.add(DateFunctions.newPureDate(date.getYear(), date.getMonth(), date.getDay(), date.getHour(), date.getMinute(), date.getSecond(), date.getSubsecond().substring(0, 3)));
            });
            return new ColumnValue(colFuncSpecTrans.newColName, colFuncSpecTrans.functionType._returnType(), colFuncSpecTrans.functionType._returnMultiplicity(), pureDateRes.toArray(new PureDate[0]));
        }
        else if (ps.type_subTypeOf(type, _Package.getByUserPath(M3Paths.Boolean, ps)))
        {
            Boolean[] resultBoolean = new Boolean[(int) size];
            extracted(tds, window, colFuncSpecTrans, compress, es,(i, val) -> processWithNull(i, val, nulls, () -> resultBoolean[i] = (Boolean) val));
            return new ColumnValue(colFuncSpecTrans.newColName, colFuncSpecTrans.functionType._returnType(), colFuncSpecTrans.functionType._returnMultiplicity(), resultBoolean);
        }
        else if (ps.type_subTypeOf(type, _Package.getByUserPath(M3Paths.Number, ps)))
        {
            Double[] resultDouble = new Double[(int) size];
            extracted(tds, window, colFuncSpecTrans, compress, es,(i, val) -> processWithNull(i, val, nulls, () -> resultDouble[i] = ((Number) val).doubleValue()));
            return new ColumnValue(colFuncSpecTrans.newColName, colFuncSpecTrans.functionType._returnType(), colFuncSpecTrans.functionType._returnMultiplicity(), resultDouble);
        }
        throw new PureExecutionException("The type " + PackageableElement.getUserPathForPackageableElement(colFuncSpecTrans.functionType._returnType()._rawType()) + " is not supported yet!");
    }

    private static void processWithNull(Integer j, Object val, boolean[] nulls, Proc p)
    {
        {
            if (val == null)
            {
                nulls[j] = true;
            }
            else
            {
                p.invoke();
            }
        }
    }

    private interface Proc
    {
        void invoke();
    }

    private static void extracted(Pair<TestTDS, MutableList<Pair<Integer, Integer>>> tds, Window window, ColFuncSpecTrans colFuncSpecTrans, boolean compress, ExecutionSupport es, Procedure2<Integer, Object> func)
    {
        int size = tds.getTwo().size();
        int k = 0;
        Object frame = window.convert(((CompiledExecutionSupport) es).getProcessorSupport(), new CompiledPrimitiveHandler());
        for (int j = 0; j < size; j++)
        {
            Pair<Integer, Integer> r = tds.getTwo().get(j);
            TestTDSCompiled subTDS = (TestTDSCompiled) tds.getOne().slice(r.getOne(), r.getTwo());
            TDSContainer winTDS = new TDSContainer(subTDS, ((CompiledExecutionSupport) es).getProcessorSupport());
            if (compress)
            {
                // The row is passed for signature compatibility only; a compressed extraction is driven by
                // ColFuncSpecTransRel, which reads the partition and ignores it.
                func.value(k++, colFuncSpecTrans.eval(winTDS, frame, new RowContainer(subTDS, 0), es));
            }
            else
            {
                for (int i = 0; i < r.getTwo() - r.getOne(); i++)
                {
                    func.value(k++, colFuncSpecTrans.eval(winTDS, frame, new RowContainer(subTDS, i), es));
                }
            }
        }
    }


    public static <T, V> Relation<? extends Object> join(Relation<? extends T> rel1, Relation<? extends V> rel2, Enum joinKind, Function3 pureFunction, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();

        TestTDSCompiled tds1 = RelationNativeImplementation.getTDS(rel1, es);
        TestTDSCompiled tds2 = RelationNativeImplementation.getTDS(rel2, es);
        TestTDSCompiled tds = (TestTDSCompiled) tds1.join(tds2);

        MutableIntSet list = new IntHashSet();
        for (int i = 0; i < tds.getRowCount(); i++)
        {
            if (!(boolean) pureFunction.value(new RowContainer(tds, i), new RowContainer(tds, i), es))
            {
                list.add(i);
            }
        }
        TestTDSCompiled filtered = (TestTDSCompiled) tds.drop(list);
        if (joinKind.getName().equals("LEFT"))
        {
            filtered = (TestTDSCompiled) tds1.compensateLeft(filtered);
        }
        else if (joinKind.getName().equals("RIGHT"))
        {
            filtered = (TestTDSCompiled) tds2.compensateLeft(filtered);
        }
        else if (joinKind.getName().equals("FULL"))
        {
            filtered = (TestTDSCompiled) tds2.compensateLeft(tds1.compensateLeft(filtered));
        }

        return new TDSContainer(filtered, ps);
    }

    public static <T> Relation<? extends T> sort(Relation<? extends T> rel, RichIterable<Pair<Enum, Pair<Enum, String>>> collect, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        TestTDSCompiled tds1 = RelationNativeImplementation.getTDS(rel, es);
        return new TDSContainer((TestTDSCompiled) tds1.sort(collect.collect(c -> new SortInfo(c.getTwo().getTwo(), SortDirection.valueOf(c.getOne()._name()), c.getTwo().getOne() == null ? null : EmptyOrder.valueOf(c.getTwo().getOne()._name()))).toList()).getOne(), ps);
    }

    public abstract static class AggColSpecTrans
    {
        public String newColName;
        public Function2 reduce;
        public FunctionType reduceFunctionType;

        public AggColSpecTrans(String newColName, Function2 reduce, FunctionType reduceFunctionType)
        {
            this.newColName = newColName;
            this.reduce = reduce;
            this.reduceFunctionType = reduceFunctionType;
        }

        public abstract Object eval(Object partition, Object frame, Object row, ExecutionSupport es);
    }

    public static class AggColSpecTrans1 extends AggColSpecTrans
    {
        public SharedPureFunction map;
        public AggColSpec<?, ?, ?> aggColSpec = null;

        public AggColSpecTrans1(String newColName, SharedPureFunction map, Function2 reduce, FunctionType reduceFunctionType)
        {
            super(newColName, reduce, reduceFunctionType);
            this.map = map;
        }

        public AggColSpecTrans1(String newColName, SharedPureFunction map, Function2 reduce, FunctionType reduceFunctionType, AggColSpec<?, ?, ?> aggColSpec)
        {
            this(newColName, map, reduce, reduceFunctionType);
            this.aggColSpec = aggColSpec;
        }

        @Override
        public Object eval(Object partition, Object frame, Object row, ExecutionSupport es)
        {
            return map.execute(Lists.mutable.with(row), es);
        }
    }

    public static class AggColSpecTrans2 extends AggColSpecTrans
    {
        public SharedPureFunction map;

        public AggColSpecTrans2(String newColName, SharedPureFunction map, Function2 reduce, FunctionType reduceFunctionType)
        {
            super(newColName, reduce, reduceFunctionType);
            this.map = map;
        }

        @Override
        public Object eval(Object partition, Object frame, Object row, ExecutionSupport es)
        {
            return map.execute(Lists.mutable.with(partition, frame, row), es);
        }
    }

    public static <T> Relation<? extends Object> groupBy(Relation<? extends T> rel, MutableList<AggColSpecTrans1> aggColSpecTrans, ExecutionSupport es)
    {
        return groupBy(rel, Lists.mutable.empty(), aggColSpecTrans, es);
    }

    public static <T> Relation<? extends Object> groupBy(Relation<? extends T> rel, ColSpec<?> cols, MutableList<AggColSpecTrans1> aggColSpecTrans, ExecutionSupport es)
    {
        return groupBy(rel, Lists.mutable.with(cols._name()), aggColSpecTrans, es);
    }

    public static <T> Relation<? extends Object> groupBy(Relation<? extends T> rel, ColSpecArray<?> cols, MutableList<AggColSpecTrans1> aggColSpecTransAll, ExecutionSupport es)
    {
        return groupBy(rel, Lists.mutable.withAll(cols._names()), aggColSpecTransAll, es);
    }

    private static <T> Relation<? extends Object> groupBy(Relation<? extends T> rel, MutableList<String> cols, MutableList<AggColSpecTrans1> aggColSpecTransAll, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        TestTDSCompiled tds = RelationNativeImplementation.getTDS(rel, es);

        Pair<TestTDS, MutableList<Pair<Integer, Integer>>> sortRes = cols.isEmpty() ? tds.wrapFullTDS() : tds.sort(cols.collect(name -> new SortInfo(name, SortDirection.ASC)).toList());

        MutableSet<String> columnsToRemove = tds.getColumnNames().clone().toSet();
        columnsToRemove.removeAll(cols.toSet());
        TestTDS distinctTDS = sortRes.getOne()._distinct(sortRes.getTwo()).removeColumns(columnsToRemove);

        return new TDSContainer((TestTDSCompiled) aggregateTDS(null, Lists.fixedSize.empty(), sortRes, aggColSpecTransAll, true, es).injectInto(distinctTDS, TestTDS::addColumn), ps);
    }

    public static <T> Relation<? extends Object> groupByFunc(Relation<? extends T> rel, MutableList<ColFuncSpecTransRel> colFuncSpecTrans, ExecutionSupport es)
    {
        return groupByFunc(rel, Lists.mutable.empty(), colFuncSpecTrans, es);
    }

    public static <T> Relation<? extends Object> groupByFunc(Relation<? extends T> rel, ColSpec<?> cols, MutableList<ColFuncSpecTransRel> colFuncSpecTrans, ExecutionSupport es)
    {
        return groupByFunc(rel, Lists.mutable.with(cols._name()), colFuncSpecTrans, es);
    }

    public static <T> Relation<? extends Object> groupByFunc(Relation<? extends T> rel, ColSpecArray<?> cols, MutableList<ColFuncSpecTransRel> colFuncSpecTrans, ExecutionSupport es)
    {
        return groupByFunc(rel, Lists.mutable.withAll(cols._names()), colFuncSpecTrans, es);
    }

    // Mirrors groupBy above, but each new column is one lambda applied to the whole group rather than a
    // map/reduce pair, so the value comes from performExtend in compressed mode instead of aggregateTDS.
    private static <T> Relation<? extends Object> groupByFunc(Relation<? extends T> rel, MutableList<String> cols, MutableList<ColFuncSpecTransRel> colFuncSpecTrans, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        TestTDSCompiled tds = RelationNativeImplementation.getTDS(rel, es);

        Pair<TestTDS, MutableList<Pair<Integer, Integer>>> sortRes = cols.isEmpty() ? tds.wrapFullTDS() : tds.sort(cols.collect(name -> new SortInfo(name, SortDirection.ASC)).toList());

        MutableSet<String> columnsToRemove = tds.getColumnNames().clone().toSet();
        columnsToRemove.removeAll(cols.toSet());
        TestTDS distinctTDS = sortRes.getOne()._distinct(sortRes.getTwo()).removeColumns(columnsToRemove);

        MutableList<ColumnValue> columnValues = colFuncSpecTrans.collect(c -> performExtend(new Window(), sortRes, c, true, es));
        return new TDSContainer((TestTDSCompiled) columnValues.injectInto(distinctTDS, TestTDS::addColumn), ps);
    }

    public static <T> Relation<? extends Object> pivot(Relation<? extends T> rel, ColSpec<?> pivotCols, MutableList<AggColSpecTrans1> aggColSpecTrans, ExecutionSupport es)
    {
        return pivot(rel, Lists.mutable.with(pivotCols._name()), Lists.fixedSize.empty(), aggColSpecTrans, es);
    }

    public static <T> Relation<? extends Object> pivot(Relation<? extends T> rel, ColSpec<?> pivotCols, MutableList<? extends Object> staticPivotValues, MutableList<AggColSpecTrans1> aggColSpecTrans, ExecutionSupport es)
    {
        return pivot(rel, Lists.mutable.with(pivotCols._name()), staticPivotValues, aggColSpecTrans, es);
    }

    public static <T> Relation<? extends Object> pivot(Relation<? extends T> rel, ColSpecArray<?> pivotCols, MutableList<AggColSpecTrans1> aggColSpecTransAll, ExecutionSupport es)
    {
        return pivot(rel, Lists.mutable.withAll(pivotCols._names()), Lists.fixedSize.empty(), aggColSpecTransAll, es);
    }

    private static <T> Relation<? extends Object> pivot(Relation<? extends T> rel, MutableList<String> pivotCols, MutableList<? extends Object> staticPivotValues, MutableList<AggColSpecTrans1> aggColSpecTransAll, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        TestTDSCompiled tds = RelationNativeImplementation.getTDS(rel, es);

        if (staticPivotValues.notEmpty())
        {
            final String pivotColName = pivotCols.getOnly();
            MutableIntSet rowsToDrop = new IntHashSet();
            for (int i = 0; i < tds.getRowCount(); i++)
            {
                Object pivotValueCoreInstance = tds.getValueAsCoreInstance(pivotColName, i);
                boolean matches = staticPivotValues.anySatisfy(staticPivotValue -> CompiledSupport.compare(staticPivotValue, pivotValueCoreInstance) == 0);
                if (!matches)
                {
                    rowsToDrop.add(i);
                }
            }
            if (!rowsToDrop.isEmpty())
            {
                tds = (TestTDSCompiled) tds.drop(rowsToDrop);
            }
        }

        ListIterable<String> columnsUsedInAggregation = aggColSpecTransAll.flatCollect(col ->
        {
            LambdaFunction<?> lambdaFunction = (LambdaFunction<?>) col.aggColSpec._map();
            return getColumnsUsedInAggregation(lambdaFunction._expressionSequence());
        }).select(Objects::nonNull);

        // these are the columns not being aggregated on, which will be used for groupBy calculation before transposing
        ListIterable<String> groupByColumns = tds.getColumnNames().reject(c -> columnsUsedInAggregation.anySatisfy(a -> a.equals(c)) || pivotCols.anySatisfy(a -> a.equals(c))).withAll(pivotCols);

        // create the big group-by table by processing all aggregations
        Pair<TestTDS, MutableList<Pair<Integer, Integer>>> sorted = tds.sort(groupByColumns.collect(c -> new SortInfo(c, SortDirection.ASC)));
        TestTDSCompiled temp = (TestTDSCompiled) sorted.getOne()._distinct(sorted.getTwo());
        temp = aggColSpecTransAll.injectInto(temp, (existing, aggColSpecTrans) ->
        {
            int size = sorted.getTwo().size();
            Object[] finalRes = new Object[size];
            performMapReduce(null, Lists.fixedSize.empty(), aggColSpecTrans, aggColSpecTrans.reduce, es, sorted, (j, o) -> finalRes[j] = o, true);
            existing.addColumn(aggColSpecTrans.newColName, aggColSpecTrans.reduceFunctionType._returnType(), aggColSpecTrans.reduceFunctionType._returnMultiplicity(), finalRes);
            return existing;
        });

        // transposing the table to complete pivoting
        TestTDSCompiled result = (TestTDSCompiled) temp.applyPivot(groupByColumns.reject(pivotCols::contains), pivotCols, aggColSpecTransAll.collect(col -> col.newColName));

        return new TDSContainer(result, ps);
    }

    private static MutableList<String> getColumnsUsedInAggregation(RichIterable<? extends ValueSpecification> lambdas)
    {
        MutableList<String> columnsUsedInAggregation = org.eclipse.collections.impl.factory.Lists.mutable.empty();
        recursivelyCollectColumnsUsedInAggregation(lambdas, columnsUsedInAggregation);
        return columnsUsedInAggregation;
    }

    private static void recursivelyCollectColumnsUsedInAggregation(RichIterable<? extends ValueSpecification> lambdas, MutableList<String> columnsUsedInAggregation)
    {
        for (ValueSpecification lambda : lambdas)
        {
            if (lambda instanceof SimpleFunctionExpression)
            {
                SimpleFunctionExpression fe = (SimpleFunctionExpression) lambda;
                if (fe._func() instanceof Column)
                {
                    Column column = (Column) fe._func();
                    columnsUsedInAggregation.add(column._name());
                }

                else
                {
                    recursivelyCollectColumnsUsedInAggregation(fe._parametersValues(), columnsUsedInAggregation);
                }
            }

            else if (lambda instanceof InstanceValue)
            {
                InstanceValue instanceValue = (InstanceValue) lambda;
                RichIterable<? extends ValueSpecification> values = instanceValue._values().selectInstancesOf(ValueSpecification.class);
                recursivelyCollectColumnsUsedInAggregation(values, columnsUsedInAggregation);
            }
        }
    }

    public static <T> Relation<? extends Object> unpivot(Relation<? extends T> rel, ColSpecArray<?> measures, ColSpec<?> value, ColSpec<?> name, ExecutionSupport es)
    {
        return unpivot(rel, Lists.mutable.withAll(measures._names()), value._name(), name._name(), false, es);
    }

    public static <T> Relation<? extends Object> unpivot(Relation<? extends T> rel, ColSpecArray<?> measures, ColSpec<?> value, ColSpec<?> name, boolean includeNulls, ExecutionSupport es)
    {
        return unpivot(rel, Lists.mutable.withAll(measures._names()), value._name(), name._name(), includeNulls, es);
    }

    public static <T> Relation<? extends Object> unpivot(Relation<? extends T> rel, ColSpec<?> measure, ColSpec<?> value, ColSpec<?> name, ExecutionSupport es)
    {
        return unpivot(rel, Lists.mutable.with(measure._name()), value._name(), name._name(), false, es);
    }

    public static <T> Relation<? extends Object> unpivot(Relation<? extends T> rel, ColSpec<?> measure, ColSpec<?> value, ColSpec<?> name, boolean includeNulls, ExecutionSupport es)
    {
        return unpivot(rel, Lists.mutable.with(measure._name()), value._name(), name._name(), includeNulls, es);
    }

    private static <T> Relation<? extends Object> unpivot(Relation<? extends T> rel, MutableList<String> measureCols, String valueColName, String nameColName, boolean includeNulls, ExecutionSupport es)
    {
        // The Alloy compiler (ValueSpecificationBuilder.processColSpecArray) rejects an empty `~[]`
        // literal at compile time, but that guard is legend-engine-side only -- legend-pure's own M3
        // grammar (AntlrContextToM3CoreInstance) parses `~[]` into a zero-column colSpecArray() call with
        // no error, so a .pure source file compiled by M3 (PCT tests, the Pure IDE) can still reach this
        // native with an empty measureCols. Fail clearly here rather than leave `result` null below.
        if (measureCols.isEmpty())
        {
            throw new PureExecutionException("unpivot() requires at least one measure column");
        }

        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        TestTDSCompiled tds = RelationNativeImplementation.getTDS(rel, es);

        MutableList<String> passThroughColumns = tds.getColumnNames().reject(measureCols::contains);

        // Mirrors the compiler's own MostCommonType.mostCommon (Handlers.java's UnpivotReturnInference),
        // which widens across ALL measure columns, not just the first -- findBestCommonGenericType is the
        // shared legend-pure m3 utility that call delegates to, so this stays consistent with the
        // compile-time-advertised type without taking a dependency on the compiler module.
        MutableList<GenericType> measureColumnTypes = measureCols.collect(tds.getPureTypesByColumnName()::get);
        GenericType valueColumnType = (GenericType) org.finos.legend.pure.m3.navigation.generictype.GenericType.findBestCommonGenericType(measureColumnTypes.collect(t -> t), true, false, ps);
        org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.multiplicity.Multiplicity valueColumnMultiplicity = (org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.multiplicity.Multiplicity) Multiplicity.newMultiplicity(0, 1, ps);

        // Integer and Float/Decimal measures only unify at Number (they aren't subtypes of one another --
        // see m3.pure's primitive type hierarchy), so widening the declared type alone isn't enough: a
        // Number-typed column must also hold a uniform Java representation (Double, matching TestTDS's own
        // CSV-reading precedent for Number columns), or row-by-row comparisons downstream (e.g.
        // tdsEquivalent.pure) hit a raw Long where they expect a Double.
        boolean valueNeedsNumberWidening = valueColumnType._rawType() == _Package.getByUserPath(M3Paths.Number, ps);

        Column<?, ?> nameTypeColumn = _Column.getColumnInstance(nameColName, false, "String", (org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.multiplicity.Multiplicity) Multiplicity.newMultiplicity(1, 1, ps), null, ps);
        GenericType nameColumnType = _Column.getColumnType(nameTypeColumn);
        org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.multiplicity.Multiplicity nameColumnMultiplicity = _Column.getColumnMultiplicity(nameTypeColumn);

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

        return new TDSContainer((TestTDSCompiled) result, ps);
    }

    public static <T> Long write(Relation<? extends T> rel, RelationElementAccessor<? extends T> relationElementAccessor, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();
        TestTDSCompiled sourceTds = RelationNativeImplementation.getTDS(rel, es);
        if (!(relationElementAccessor instanceof TDSRelationAccessor))
        {
            throw new RuntimeException("Only source element of type meta::pure::metamodel::relation::TDSRelationAccessor is supported");
        }
        TestTDSCompiled targetTds = RelationNativeImplementation.getTDS(relationElementAccessor, es);
        TestTDSCompiled resultTds = (TestTDSCompiled) targetTds.concatenate(sourceTds);
        relationElementAccessor._sourceElement(new TDSContainer(resultTds, ps));
        return sourceTds.getRowCount();
    }

    private static MutableList<ColumnValue> aggregateTDS(Window window, MutableList<SortInfo> sortInfos, Pair<TestTDS, MutableList<Pair<Integer, Integer>>> sortRes, MutableList<? extends AggColSpecTrans> aggColSpecTransAll, boolean compress, ExecutionSupport es)
    {
        int size = compress ? sortRes.getTwo().size() : (int) sortRes.getOne().getRowCount();
        MutableList<ColumnValue> columnValues = Lists.mutable.empty();
        for (AggColSpecTrans aggColSpecTrans : aggColSpecTransAll)
        {
            Object[] finalRes = new Object[size];
            performMapReduce(window, sortInfos, aggColSpecTrans, aggColSpecTrans.reduce, es, sortRes, (j, o) -> finalRes[j] = o, compress);
            columnValues.add(new ColumnValue(aggColSpecTrans.newColName, aggColSpecTrans.reduceFunctionType._returnType(), aggColSpecTrans.reduceFunctionType._returnMultiplicity(), finalRes));
        }
        return columnValues;
    }

    private static void performMapReduce(Window window, MutableList<SortInfo> sortInfos, AggColSpecTrans map, Function2 reduce, ExecutionSupport es, Pair<TestTDS, MutableList<Pair<Integer, Integer>>> sortRes, Procedure2<Integer, Object> setter, boolean compress)
    {
        int cursor = 0;
        int size = sortRes.getTwo().size();
        CompiledPrimitiveHandler compiledPrimitiveHandler = new CompiledPrimitiveHandler();
        for (int j = 0; j < size; j++)
        {
            Pair<Integer, Integer> r = sortRes.getTwo().get(j);
            MutableList<Object> subList = Lists.mutable.empty();
            Integer partitionStartIndex = r.getOne();
            Integer partitionEndIndex = r.getTwo();
            int partitionSize = partitionEndIndex - partitionStartIndex;
            TestTDSCompiled sourceTDS = (TestTDSCompiled) sortRes.getOne().slice(partitionStartIndex, partitionEndIndex);
            TDSContainer winTDS = new TDSContainer(sourceTDS, ((CompiledExecutionSupport) es).getProcessorSupport());
            Object convertedFrame = window == null ? null : window.convert(((CompiledExecutionSupport) es).getProcessorSupport(), compiledPrimitiveHandler);
            Frame frame = window == null ? null : window.getFrame();
            if (window != null && (frame instanceof Range || frame instanceof RangeInterval))
            {
                if (sortInfos.size() != 1)
                {
                    throw new RuntimeException("There must be exactly one sort info for range frame, but found " + sortInfos.size());
                }
                SortInfo sortInfo = sortInfos.get(0);
                String orderByColumnName = sortInfo.getColumnName();
                SortDirection sortDirection = sortInfo.getDirection();
                Number offsetFrom = frame.getOffsetFrom();
                Number offsetTo = frame.getOffsetTo(0);
                Enum offsetFromDurationUnit = null;
                Enum offsetToDurationUnit = null;
                if (frame instanceof RangeInterval)
                {
                    RangeInterval rangeInterval = (RangeInterval) frame;
                    offsetFromDurationUnit = rangeInterval.getOffsetFromDurationUnit();
                    offsetToDurationUnit = rangeInterval.getOffsetToDurationUnit();
                }
                MutableList<Object> orderByValues = Lists.mutable.empty();
                for (int i = 0; i < partitionSize; i++)
                {
                    Object orderByRowValue = sourceTDS.getValueAsCoreInstance(orderByColumnName, i);
                    orderByValues.add(orderByRowValue);
                    Object res = map.eval(winTDS, convertedFrame, new RowContainer(winTDS.tds, i), es);
                    subList.add(res);
                }

                for (int i = 0; i < partitionSize; i++)
                {
                    MutableList<Object> aggregationValues = Lists.mutable.empty();
                    Object orderByCurrentRowValue = orderByValues.get(i);
                    for (int k = 0; k < partitionSize; k++)
                    {
                        Object currentPartitionValueAsObject = orderByValues.get(k);
                        Object aggregateValue = subList.get(k);
                        if (orderByCurrentRowValue == null)
                        {
                            if (currentPartitionValueAsObject == null) // Rows with NULL in the ORDER BY column are included in frame boundary only when the ORDER BY value of the current row is NULL.
                            {
                                aggregationValues.add(aggregateValue);
                            }
                        }
                        else if (orderByCurrentRowValue instanceof Number)
                        {
                            Number currentRowValue = (Number) orderByCurrentRowValue;
                            if (offsetFrom == null && offsetTo == null) // RANGE BETWEEN UNBOUNDED PRECEDING AND UNBOUNDED FOLLOWING
                            {
                                aggregationValues.add(aggregateValue);
                            }
                            else if (offsetFrom == null) // RANGE BETWEEN UNBOUNDED PRECEDING AND N PRECEDING/FOLLOWING
                            {
                                if (sortDirection == SortDirection.ASC)
                                {
                                    Number upperBound = compiledPrimitiveHandler.plus(currentRowValue, offsetTo);
                                    if (currentPartitionValueAsObject != null)
                                    {
                                        Number currentPartitionValue = (Number) currentPartitionValueAsObject;
                                        if (compiledPrimitiveHandler.lessThanEqual(currentPartitionValue, upperBound))
                                        {
                                            aggregationValues.add(aggregateValue);
                                        }
                                    }
                                }
                                else
                                {
                                    Number lowerBound = compiledPrimitiveHandler.minus(currentRowValue, offsetTo);
                                    if (currentPartitionValueAsObject == null) // When the ORDER BY clause specifies NULLS FIRST, which is default when sort order is DESC, rows with NULL in the ORDER BY column are included in UNBOUNDED PRECEDING frames.
                                    {
                                        aggregationValues.add(aggregateValue);
                                    }
                                    else
                                    {
                                        Number currentPartitionValue = (Number) currentPartitionValueAsObject;
                                        if (compiledPrimitiveHandler.lessThanEqual(lowerBound, currentPartitionValue))
                                        {
                                            aggregationValues.add(aggregateValue);
                                        }
                                    }
                                }
                            }
                            else if (offsetTo == null) // RANGE BETWEEN N PRECEDING/FOLLOWING AND UNBOUNDED FOLLOWING
                            {
                                if (sortDirection == SortDirection.ASC)
                                {
                                    Number lowerBound = compiledPrimitiveHandler.plus(currentRowValue, offsetFrom);
                                    if (currentPartitionValueAsObject == null) // When the ORDER BY clause specifies NULLS LAST, which is default when sort order is ASC, rows with NULL in the ORDER BY column are included in UNBOUNDED FOLLOWING frames.
                                    {
                                        aggregationValues.add(aggregateValue);
                                    }
                                    else
                                    {
                                        Number currentPartitionValue = (Number) currentPartitionValueAsObject;
                                        if (compiledPrimitiveHandler.lessThanEqual(lowerBound, currentPartitionValue))
                                        {
                                            aggregationValues.add(aggregateValue);
                                        }
                                    }
                                }
                                else
                                {
                                    Number upperBound = compiledPrimitiveHandler.minus(currentRowValue, offsetFrom);
                                    if (currentPartitionValueAsObject != null)
                                    {
                                        Number currentPartitionValue = (Number) currentPartitionValueAsObject;
                                        if (compiledPrimitiveHandler.lessThanEqual(currentPartitionValue, upperBound))
                                        {
                                            aggregationValues.add(aggregateValue);
                                        }
                                    }
                                }
                            }
                            else // RANGE BETWEEN N PRECEDING/FOLLOWING AND N PRECEDING/FOLLOWING
                            {
                                Number lowerBound = sortDirection == SortDirection.ASC ? compiledPrimitiveHandler.plus(currentRowValue, offsetFrom) : compiledPrimitiveHandler.minus(currentRowValue, offsetTo);
                                Number upperBound = sortDirection == SortDirection.ASC ? compiledPrimitiveHandler.plus(currentRowValue, offsetTo) : compiledPrimitiveHandler.minus(currentRowValue, offsetFrom);
                                if (currentPartitionValueAsObject != null)
                                {
                                    Number currentPartitionValue = (Number) currentPartitionValueAsObject;
                                    if (compiledPrimitiveHandler.lessThanEqual(lowerBound, currentPartitionValue) && compiledPrimitiveHandler.lessThanEqual(currentPartitionValue, upperBound))
                                    {
                                        aggregationValues.add(aggregateValue);
                                    }
                                }
                            }
                        }
                        else if (frame instanceof RangeInterval && orderByCurrentRowValue instanceof PureDate)
                        {
                            PureDate currentRowValue = (PureDate) orderByCurrentRowValue;
                            if (offsetFrom == null && offsetTo == null) // RANGE BETWEEN UNBOUNDED PRECEDING AND UNBOUNDED FOLLOWING
                            {
                                aggregationValues.add(aggregateValue);
                            }
                            else if (offsetFrom == null) // RANGE BETWEEN UNBOUNDED PRECEDING AND INTERVAL N PRECEDING/FOLLOWING
                            {
                                if (sortDirection == SortDirection.ASC)
                                {
                                    PureDate upperBound = CoreGen.adjustDate(currentRowValue, offsetTo.longValue(), offsetToDurationUnit);
                                    if (currentPartitionValueAsObject != null)
                                    {
                                        PureDate currentPartitionValue = (PureDate) currentPartitionValueAsObject;
                                        if (currentPartitionValue.compareTo(upperBound) <= 0)
                                        {
                                            aggregationValues.add(aggregateValue);
                                        }
                                    }
                                }
                                else
                                {
                                    PureDate lowerBound = CoreGen.adjustDate(currentRowValue, compiledPrimitiveHandler.minus(0, offsetTo).longValue(), offsetToDurationUnit);
                                    if (currentPartitionValueAsObject == null) // When the ORDER BY clause specifies NULLS FIRST, which is default when sort order is DESC, rows with NULL in the ORDER BY column are included in UNBOUNDED PRECEDING frames.
                                    {
                                        aggregationValues.add(aggregateValue);
                                    }
                                    else
                                    {
                                        PureDate currentPartitionValue = (PureDate) currentPartitionValueAsObject;
                                        if (lowerBound.compareTo(currentPartitionValue) <= 0)
                                        {
                                            aggregationValues.add(aggregateValue);
                                        }
                                    }
                                }
                            }
                            else if (offsetTo == null) // RANGE BETWEEN INTERVAL N PRECEDING/FOLLOWING AND UNBOUNDED FOLLOWING
                            {
                                if (sortDirection == SortDirection.ASC)
                                {
                                    PureDate lowerBound = CoreGen.adjustDate(currentRowValue, offsetFrom.longValue(), offsetFromDurationUnit);
                                    if (currentPartitionValueAsObject == null) // When the ORDER BY clause specifies NULLS LAST, which is default when sort order is ASC, rows with NULL in the ORDER BY column are included in UNBOUNDED FOLLOWING frames.
                                    {
                                        aggregationValues.add(aggregateValue);
                                    }
                                    else
                                    {
                                        PureDate currentPartitionValue = (PureDate) currentPartitionValueAsObject;
                                        if (lowerBound.compareTo(currentPartitionValue) <= 0)
                                        {
                                            aggregationValues.add(aggregateValue);
                                        }
                                    }
                                }
                                else
                                {
                                    PureDate upperBound = CoreGen.adjustDate(currentRowValue, compiledPrimitiveHandler.minus(0, offsetFrom).longValue(), offsetFromDurationUnit);
                                    if (currentPartitionValueAsObject != null)
                                    {
                                        PureDate currentPartitionValue = (PureDate) currentPartitionValueAsObject;
                                        if (currentPartitionValue.compareTo(upperBound) <= 0)
                                        {
                                            aggregationValues.add(aggregateValue);
                                        }
                                    }
                                }
                            }
                            else // RANGE BETWEEN INTERVAL N PRECEDING/FOLLOWING AND INTERVAL N PRECEDING/FOLLOWING
                            {
                                PureDate lowerBound = sortDirection == SortDirection.ASC ? CoreGen.adjustDate(currentRowValue, offsetFrom.longValue(), offsetFromDurationUnit)
                                        : CoreGen.adjustDate(currentRowValue, compiledPrimitiveHandler.minus(0, offsetTo).longValue(), offsetToDurationUnit);
                                PureDate upperBound = sortDirection == SortDirection.ASC ? CoreGen.adjustDate(currentRowValue, offsetTo.longValue(), offsetToDurationUnit)
                                        : CoreGen.adjustDate(currentRowValue, compiledPrimitiveHandler.minus(0, offsetFrom).longValue(), offsetFromDurationUnit);
                                if (currentPartitionValueAsObject != null)
                                {
                                    PureDate currentPartitionValue = (PureDate) currentPartitionValueAsObject;
                                    if (lowerBound.compareTo(currentPartitionValue) <= 0 && currentPartitionValue.compareTo(upperBound) <= 0)
                                    {
                                        aggregationValues.add(aggregateValue);
                                    }
                                }
                            }
                        }
                        else
                        {
                            throw new RuntimeException("Non-numeric values for order by column are not currently supported for range frame, but found: " + orderByCurrentRowValue.getClass());
                        }
                    }

                    aggregationValues.removeIf(Objects::isNull);
                    if (aggregationValues.isEmpty())
                    {
                        setter.value(cursor++, null);
                    }
                    else
                    {
                        Object result = reduce.value(aggregationValues, es);
                        setter.value(cursor++, result);
                    }
                }
            }
            else
            {
                for (int i = 0; i < partitionSize; i++)
                {
                    Object res = map.eval(winTDS, convertedFrame, new RowContainer(winTDS.tds, i), es);
                    subList.add(res);
                }

                // Write result
                if (compress)
                {
                    subList.removeIf(Objects::isNull);
                    Object result = (subList.isEmpty()) ? null : reduce.value(subList, es);
                    setter.value(cursor++, result);
                }
                else
                {
                    if (window == null)
                    {
                        subList.removeIf(Objects::isNull);
                        Object result = reduce.value(subList, es);
                        for (int i = 0; i < partitionSize; i++)
                        {
                            setter.value(cursor++, result);
                        }
                    }
                    else
                    {
                        for (int i = 0; i < partitionSize; i++)
                        {
                            Frame windowFrame = window.getFrame();
                            if (i + (Integer) windowFrame.getOffsetTo(subList.size()) < 0 || i + (Integer) windowFrame.getOffsetFrom() >= subList.size())
                            {
                                setter.value(cursor++, null);
                            }
                            else
                            {
                                MutableList<Object> framed = framedList(subList, windowFrame, i);
                                framed.removeIf(Objects::isNull);
                                Object result = reduce.value(framed, es);
                                setter.value(cursor++, result);
                            }
                        }
                    }
                }
            }
        }
    }

    protected static MutableList<Object> framedList(MutableList<Object> src, Frame frame, int currentRow)
    {
        MutableList<Object> copy = Lists.mutable.withAll(src);
        return copy.subList(frame.getLow(currentRow), frame.getHigh(currentRow, src.size()) + 1);
    }

    public static Relation<?> project(RichIterable<?> objects, RichIterable<? extends ColFuncSpecTrans1> colFuncs, ExecutionSupport es)
    {
        ProcessorSupport ps = ((CompiledExecutionSupport) es).getProcessorSupport();

        MutableList<? extends FunctionType> typesL = colFuncs.collect(c -> c.functionType).toList();
        MutableList<? extends String> namesL = colFuncs.collect(c -> c.newColName).toList();
        ListIterable<TestTDSCompiled> pre = objects.collect(o ->
        {
            int i = 0;
            MutableList<TestTDSCompiled> subList = Lists.mutable.empty();
            for (SharedPureFunction f : colFuncs.collect(c -> c.func))
            {
                TestTDSCompiled one = new TestTDSCompiled(ps);
                RichIterable<?> li = CompiledSupport.toPureCollection(f.execute(Lists.mutable.with(o), es));
                one.addColumn(namesL.get(i), typesL.get(i)._returnType(), typesL.get(i)._returnMultiplicity(), li.toArray(new Object[0]));
                if (li.isEmpty())
                {
                    one = (TestTDSCompiled) one.setNull();
                }
                subList.add(one);
                i++;
            }
            return subList.drop(1).injectInto(subList.get(0), (a, b) -> (TestTDSCompiled) a.join(b));
        }).toList();
        return new TDSContainer(pre.drop(1).injectInto(pre.get(0), (a, b) -> (TestTDSCompiled) a.concatenate(b)), ps);
    }

    public static long rowNumber(Relation<?> rel, Object rc, ExecutionSupport es)
    {
        return ((RowContainer) rc).getRow() + 1;
    }

    public static long rank(Relation<?> rel, Window w, Object rc, ExecutionSupport es)
    {
        return RelationNativeImplementation.getTDS(rel, es).rank(w.getSorts(), ((RowContainer) rc).getRow());
    }

    public static long denseRank(Relation<?> rel, Window w, Object rc, ExecutionSupport es)
    {
        return RelationNativeImplementation.getTDS(rel, es).denseRank(w.getSorts(), ((RowContainer) rc).getRow());
    }

    public static double percentRank(Relation<?> rel, Window w, Object rc, ExecutionSupport es)
    {
        return RelationNativeImplementation.getTDS(rel, es).percentRank(w.getSorts(), ((RowContainer) rc).getRow());
    }

    public static long ntile(Relation<?> rel, Object rc, long tiles, ExecutionSupport es)
    {
        return RelationNativeImplementation.getTDS(rel, es).ntile(((RowContainer) rc).getRow(), tiles);
    }

    public static double cumulativeDistribution(Relation<?> rel, Window w, Object rc, ExecutionSupport es)
    {
        return RelationNativeImplementation.getTDS(rel, es).cumulativeDistribution(w.getSorts(), ((RowContainer) rc).getRow());
    }

    public static RowContainer first(Relation<?> rel, Window w, Object _r, ExecutionSupport es)
    {
        return new RowContainer(RelationNativeImplementation.getTDS(rel, es), w.getFrame().getLow(((RowContainer) _r).getRow()));
    }

    public static RowContainer last(Relation<?> rel, Window w, Object _r, ExecutionSupport es)
    {
        TestTDSCompiled tds = RelationNativeImplementation.getTDS(rel, es);
        return new RowContainer(tds, w.getFrame().getHigh(((RowContainer) _r).getRow(), (int) tds.getRowCount()));
    }

    public static RowContainer nth(Relation<?> rel, Window w, Object rc, long l, ExecutionSupport es)
    {
        TestTDSCompiled tds = RelationNativeImplementation.getTDS(rel, es);
        int offset = tds.nth(((RowContainer) rc).getRow(), w, l);
        if (offset == -1)
        {
            return new NullRowContainer();
        }
        else
        {
            return new RowContainer(tds, offset);
        }
    }
}
