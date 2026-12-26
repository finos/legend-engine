// Copyright 2020 Goldman Sachs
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

package org.finos.legend.engine.language.pure.compiler.test.fromGrammar;

import org.eclipse.collections.api.RichIterable;
import org.eclipse.collections.api.factory.Lists;
import org.eclipse.collections.api.tuple.Pair;
import org.finos.legend.engine.language.pure.compiler.test.TestCompilationFromGrammar;
import org.finos.legend.engine.language.pure.compiler.toPureGraph.PureModel;
import org.finos.legend.engine.protocol.pure.v1.model.context.PureModelContextData;
import org.finos.legend.pure.m3.coreinstance.meta.external.store.model.PureInstanceSetImplementation;
import org.finos.legend.pure.m3.coreinstance.meta.pure.mapping.AssociationImplementation;
import org.finos.legend.pure.m3.coreinstance.meta.pure.mapping.modelJoin.ModelJoinAssociationImplementation;
import org.finos.legend.pure.m3.coreinstance.meta.pure.mapping.modelJoin.ModelJoinPropertyMapping;
import org.finos.legend.pure.m3.coreinstance.meta.pure.mapping.xStore.XStoreAssociationImplementation;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class TestMappingCompilationFromGrammar extends TestCompilationFromGrammar.TestCompilationFromGrammarTestSuite
{
    @Override
    public String getDuplicatedElementTestCode()
    {
        return "Class anything::class {}\n" +
                "###Mapping\n" +
                "Mapping anything::somethingelse ()\n" +
                "###Mapping\n" +
                "Mapping anything::class\n" +
                "(\n" +
                ")\n";
    }

    @Override
    public String getDuplicatedElementTestExpectedErrorMessage()
    {
        return "COMPILATION error at [5:1-7:1]: Duplicated element 'anything::class'";
    }

    @Test
    public void testCycleMappingInclude()
    {
        String models = "Class test::A extends test::B {\n" +
                "  prop1: String[1];\n" +
                "}\n" +
                "\n" +
                "Class test::S_A {\n" +
                "  prop1: String[1];\n" +
                "}\n" +
                "\n" +
                "Class test::B\n" +
                "{\n" +
                "  currency: String[*];\n" +
                "}\n" +
                "\n";
        test(models +
                "###Mapping\n" +
                "Mapping test::M1 (\n" +
                "   include test::M1\n" +
                "   test::A[1]: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")\n" +
                "\n", "COMPILATION error: Detected a circular dependency in element prerequisites graph!\nCycle: test::M1 -> test::M1");
        test(models +
                "###Mapping\n" +
                "Mapping test::M1 (\n" +
                "   include test::M2\n" +
                "   test::A[1]: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")\n" +
                "\n" +
                "Mapping test::M2 (\n" +
                "   include test::M1\n" +
                "   *test::A[2]: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")\n" +
                "\n", "COMPILATION error: Detected a circular dependency in element prerequisites graph!");
        test(models +
                "###Mapping\n" +
                "import test::*;\n" +
                "Mapping test::M1 (\n" +
                "   include test::M2\n" +
                "   test::A[1]: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")\n" +
                "\n" +
                "Mapping test::M2 (\n" +
                "   include test::M3\n" +
                "   *test::A[2]: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")\n" +
                "Mapping test::M3 (\n" +
                "   include M1\n" +
                "   include test::M2\n" +
                "   test::A: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")\n" +
                "\n", "COMPILATION error: Detected a circular dependency in element prerequisites graph!");
    }

    @Test
    public void testDuplicatedMappingInclude()
    {
        test("Class test::A extends test::B {\n" +
                "  prop1: String[1];\n" +
                "}\n" +
                "\n" +
                "Class test::S_A {\n" +
                "  prop1: String[1];\n" +
                "}\n" +
                "\n" +
                "Class test::B\n" +
                "{\n" +
                "  currency: String[*];\n" +
                "}\n" +
                "\n" +
                "###Mapping\n" +
                "import test::*;\n" +
                "Mapping test::M1 (\n" +
                "   test::A[1]: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")\n" +
                "\n" +
                "Mapping test::M2 (\n" +
                "   include M1\n" +
                "   include test::M1\n" +
                "   *test::A[2]: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")\n" +
                "\n", "COMPILATION error at [23:1-30:1]: Duplicated mapping include 'test::M1' in mapping " +
                "'test::M2'"
        );
    }

    @Test
    public void testPrimitiveTypeMapping()
    {
        test("Class test::A\n" +
                "{\n" +
                "  d : StrictDate[1];\n" +
                "}\n" +
                "###Mapping\n" +
                "Mapping test::PrimitiveMapping (\n" +
                "  test::A : Pure\n" +
                "  {\n" +
                "     ~src StrictDate\n" +
                "  }\n" +
                ")\n"
                );
    }

    @Test
    public void testFaultyMappingInclude()
    {
        test("###Mapping\n" +
                "Mapping test::MyMapping (\n" +
                "   include test::MissingMapping\n" +
                ")\n" +
                "\n", "COMPILATION error at [3:4-31]: Can't find mapping 'test::MissingMapping'");
    }

    @Test
    public void testMilestonedNestedProperty()
    {
        test("Class test::Firm\n" +
                "{\n" +
                "  id: Integer[1];\n" +
                "}\n" +
                "\n" +
                "Class <<meta::pure::profiles::temporal.businesstemporal>> test::Firm_milestoned\n" +
                "{\n" +
                "  id: Integer[1];\n" +
                "  legalOwner: test::Person[1];\n" +
                "}\n" +
                "\n" +
                "Class test::Person\n" +
                "{\n" +
                "}\n" +
                "\n" +
                "Association test::Firm_Person\n" +
                "{\n" +
                "  employees: test::Person[*];\n" +
                "  employer: test::Firm_milestoned[1];\n" +
                "}\n" +
                "\n" +
                "\n" +
                "###Mapping\n" +
                "Mapping reporting::mapping::referenceDataMapping\n" +
                "(\n" +
                "  *test::Firm: Pure\n" +
                "  {\n" +
                "    ~src test::Firm_milestoned\n" +
                "    id: $src.legalOwner.employer.id\n" +
                "  }\n" +
                ")\n", "COMPILATION error at [24:1-31:1]: Error in 'reporting::mapping::referenceDataMapping': The property 'employer' is milestoned with stereotypes: [ businesstemporal ] and requires date parameters: [ businessDate ]");
    }

    @Test
    public void testMappingExplosion()
    {
        test("Class test::Firm\n" +
                "{" +
                "   name : String[1];\n" +
                "   employees : test::Person[*];\n" +
                "}" +
                "Class test::Person\n" +
                "{\n" +
                "   fullName : String[1];\n" +
                "}\n" +
                "Class test::FirmEmployee\n" +
                "{\n" +
                "   \n" +
                "   firmName : String[1];\n" +
                "   fullName : String[1];\n" +
                "   \n" +
                "}\n" +
                "###Mapping\n" +
                "Mapping a::createInstancesModelMappingOneMany\n" +
                "(\n" +
                "   \n" +
                "   test::FirmEmployee : Pure\n" +
                "            {\n" +
                "               ~src test::Firm\n" +
                "               firmName : $src.name,\n" +
                "               fullName* : $src.employees.fullName\n" +
                "            }\n" +
                "   \n" +
                ")");
    }

    @Test
    public void testClassMappingsRootsCount()
    {
        String models = "Class test::A  {\n" +
                "  prop1: String[1];\n" +
                "}\n" +
                "\n" +
                "Class test::S_A {\n" +
                "  prop1: String[1];\n" +
                "}\n" +
                "\n" +
                "###Mapping\n" +
                "Mapping test::M1 (\n" +
                "   *test::A[1]: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")\n" +
                "Mapping test::M2 (\n" +
                "   *test::A[2]: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")\n" +
                "\n";
        test(models + "Mapping test::M3 (\n" +
                "   include test::M1\n" +
                "   include test::M2\n" +
                "   test::A: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                "   test::A[f]: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")", "COMPILATION error at [23:1-34:1]: Class 'test::A' is mapped by 2 set implementations and has 0 roots. There should be exactly one root set implementation for the class, and it should be marked with a '*'");
        test(models + "Mapping test::M3 (\n" +
                "   include test::M1\n" +
                "   include test::M2\n" +
                "   *test::A: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                "   *test::A[f]: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")", "COMPILATION error at [23:1-34:1]: Class 'test::A' is mapped by 2 set implementations and has 2 roots. There should be exactly one root set implementation for the class, and it should be marked with a '*'");
        test(models + "Mapping test::M3 (\n" +
                "   include test::M1\n" +
                "   include test::M2\n" +
                "   *test::A: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                "   test::A[f]: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")");
        test(models + "Mapping test::M3 (\n" +
                "   include test::M1\n" +
                "   include test::M2\n" +
                "   *test::A: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")");
    }

    @Test
    public void testDuplicatedClassMappingIds()
    {
        String models = "Class test::A  {\n" +
                "  prop1: String[1];\n" +
                "}\n" +
                "\n" +
                "Class test::S_A {\n" +
                "  prop1: String[1];\n" +
                "}\n" +
                "\n";
        // duplicated IDs within the same mapping
        test(models +
                "###Mapping\n" +
                "Mapping test::M1 (\n" +
                "   *test::A[1]: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")\n" +
                "Mapping test::M2 (\n" +
                "   *test::A[2]: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")\n" +
                "\n" +
                "Mapping test::M3 (\n" +
                "   include test::M1\n" +
                "   include test::M2\n" +
                "   test::A: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                "   test::A: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")", "COMPILATION error at [23:1-34:1]: Class 'test::A' is mapped by 2 set implementations and has 0 roots. There should be exactly one root set implementation for the class, and it should be marked with a '*'");
        // duplicated IDs within the included mappings
        test(models +
                "###Mapping\n" +
                "Mapping test::M1 (\n" +
                "   *test::A: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")\n" +
                "Mapping test::M2 (\n" +
                "   *test::A: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")\n" +
                "\n" +
                "Mapping test::M3 (\n" +
                "   include test::M1\n" +
                "   include test::M2\n" +
                "   test::A[1]: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                "   test::A[2]: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")", "COMPILATION error at [23:1-34:1]: Class 'test::A' is mapped by 2 set implementations and has 0 roots. There should be exactly one root set implementation for the class, and it should be marked with a '*'");
        // duplicated IDs in the included mappings and mapping
        test(models +
                "###Mapping\n" +
                "Mapping test::M1 (\n" +
                "   *test::A[1]: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")\n" +
                "Mapping test::M2 (\n" +
                "   *test::A[2]: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")\n" +
                "\n" +
                "Mapping test::M3 (\n" +
                "   include test::M1\n" +
                "   include test::M2\n" +
                "   test::A[2]: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                "   test::A: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")", "COMPILATION error at [23:1-34:1]: Class 'test::A' is mapped by 2 set implementations and has 0 roots. There should be exactly one root set implementation for the class, and it should be marked with a '*'");
        // duplicated IDs in nested included mappings
        test(models +
                "###Mapping\n" +
                "Mapping test::M1 (\n" +
                "   *test::A[1]: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")\n" +
                "Mapping test::M2 (\n" +
                "   include test::M1\n" +
                "   *test::A[2]: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")\n" +
                "\n" +
                "Mapping test::M3 (\n" +
                "   include test::M2\n" +
                "   test::A[1]: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                "   test::A: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")", "COMPILATION error at [24:1-34:1]: Class 'test::A' is mapped by 2 set implementations and has 0 roots. There should be exactly one root set implementation for the class, and it should be marked with a '*'");
        // duplicated IDs with a mapping included multiple times included mapping
        test(models +
                "###Mapping\n" +
                "Mapping test::M1 (\n" +
                "   *test::A[1]: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")\n" +
                "Mapping test::M2 (\n" +
                "   include test::M1\n" +
                "   *test::A[2]: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")\n" +
                "\n" +
                "Mapping test::M3 (\n" +
                "   include test::M1\n" +
                "   include test::M2\n" +
                "   test::A[1]: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                "   test::A: Pure {\n" +
                "      ~src test::S_A\n" +
                "      prop1: $src.prop1\n" +
                "   }\n" +
                ")", "COMPILATION error at [24:1-35:1]: Class 'test::A' is mapped by 2 set implementations and has 0 roots. There should be exactly one root set implementation for the class, and it should be marked with a '*'");
    }

    @Test
    public void testDuplicatedEnumerationMappingIds()
    {
        String models = "Enum test::B {\n" +
                "   a,b\n" +
                "}\n";
        // duplicated IDs within the same mapping
        test(models + "###Mapping\n" +
                "Mapping test::M1 (\n" +
                "   test::B: EnumerationMapping 1 {\n" +
                "      a : ['a'],\n" +
                "      b : ['b']\n" +
                "   }\n" +
                ")\n" +
                "Mapping test::M2 (\n" +
                "   test::B: EnumerationMapping 2 {\n" +
                "      a : 'a',\n" +
                "      b : 'b'\n" +
                "   }\n" +
                ")\n" +
                "\n" +
                "Mapping test::M3 (\n" +
                "   include test::M1\n" +
                "   include test::M2\n" +
                "   test::B: EnumerationMapping {\n" +
                "      a : ['a'],\n" +
                "      b : ['b']\n" +
                "   }\n" +
                "   test::B: EnumerationMapping {\n" +
                "      a : ['a'],\n" +
                "      b : ['b']\n" +
                "   }\n" +
                ")", "COMPILATION error at [18:1-29:1]: Duplicated enumeration mappings found with ID 'test_B' in mapping 'test::M3'");
        // duplicated IDs within the included mappings
        test(models + "###Mapping\n" +
                "Mapping test::M1 (\n" +
                "   test::B: EnumerationMapping {\n" +
                "      a : ['a'],\n" +
                "      b : ['b']\n" +
                "   }\n" +
                ")\n" +
                "Mapping test::M2 (\n" +
                "   test::B: EnumerationMapping {\n" +
                "      a : 'a',\n" +
                "      b : 'b'\n" +
                "   }\n" +
                ")\n" +
                "\n" +
                "Mapping test::M3 (\n" +
                "   include test::M1\n" +
                "   include test::M2\n" +
                "   test::B: EnumerationMapping 1 {\n" +
                "      a : ['a'],\n" +
                "      b : ['b']\n" +
                "   }\n" +
                "   test::B: EnumerationMapping 2 {\n" +
                "      a : ['a'],\n" +
                "      b : ['b']\n" +
                "   }\n" +
                ")", "COMPILATION error at [18:1-29:1]: Duplicated enumeration mappings found with ID 'test_B' in mapping 'test::M3'");
        // duplicated IDs in the included mappings and mapping
        test(models + "###Mapping\n" +
                "Mapping test::M1 (\n" +
                "   test::B: EnumerationMapping 1 {\n" +
                "      a : ['a'],\n" +
                "      b : ['b']\n" +
                "   }\n" +
                ")\n" +
                "Mapping test::M2 (\n" +
                "   test::B: EnumerationMapping 2 {\n" +
                "      a : 'a',\n" +
                "      b : 'b'\n" +
                "   }\n" +
                ")\n" +
                "\n" +
                "Mapping test::M3 (\n" +
                "   include test::M1\n" +
                "   include test::M2\n" +
                "   test::B: EnumerationMapping 2 {\n" +
                "      a : ['a'],\n" +
                "      b : ['b']\n" +
                "   }\n" +
                "   test::B: EnumerationMapping {\n" +
                "      a : ['a'],\n" +
                "      b : ['b']\n" +
                "   }\n" +
                ")", "COMPILATION error at [18:1-29:1]: Duplicated enumeration mappings found with ID '2' in mapping 'test::M3'");
        // duplicated IDs in nested included mappings
        test(models + "###Mapping\n" +
                "Mapping test::M1 (\n" +
                "   test::B: EnumerationMapping 1 {\n" +
                "      a : ['a'],\n" +
                "      b : ['b']\n" +
                "   }\n" +
                ")\n" +
                "Mapping test::M2 (\n" +
                "   include test::M1\n" +
                "   test::B: EnumerationMapping 2 {\n" +
                "      a : 'a',\n" +
                "      b : 'b'\n" +
                "   }\n" +
                ")\n" +
                "\n" +
                "Mapping test::M3 (\n" +
                "   include test::M2\n" +
                "   test::B: EnumerationMapping 1 {\n" +
                "      a : ['a'],\n" +
                "      b : ['b']\n" +
                "   }\n" +
                "   test::B: EnumerationMapping {\n" +
                "      a : ['a'],\n" +
                "      b : ['b']\n" +
                "   }\n" +
                ")", "COMPILATION error at [19:1-29:1]: Duplicated enumeration mappings found with ID '1' in mapping 'test::M3'");
        // duplicated IDs with a mapping included multiple times included mapping
        test(models + "###Mapping\n" +
                "Mapping test::M1 (\n" +
                "   test::B: EnumerationMapping 1 {\n" +
                "      a : ['a'],\n" +
                "      b : ['b']\n" +
                "   }\n" +
                ")\n" +
                "Mapping test::M2 (\n" +
                "   include test::M1\n" +
                "   test::B: EnumerationMapping 2 {\n" +
                "      a : 'a',\n" +
                "      b : 'b'\n" +
                "   }\n" +
                ")\n" +
                "\n" +
                "Mapping test::M3 (\n" +
                "   include test::M1\n" +
                "   include test::M2\n" +
                "   test::B: EnumerationMapping 1 {\n" +
                "      a : ['a'],\n" +
                "      b : ['b']\n" +
                "   }\n" +
                "   test::B: EnumerationMapping {\n" +
                "      a : ['a'],\n" +
                "      b : ['b']\n" +
                "   }\n" +
                ")", "COMPILATION error at [19:1-30:1]: Duplicated enumeration mappings found with ID '1' in mapping 'test::M3'");
    }

    @Test
    public void testMappingIncludes()
    {
        String shared = "Class model::Firm\n" +
                "{\n" +
                "  type: model::IncType[1];\n" +
                "  employees: model::Person[1];\n" +
                "}\n" +
                "\n" +
                "Class model::Person\n" +
                "{\n" +
                "}\n" +
                "\n" +
                "Class model::_Firm\n" +
                "{\n" +
                "  _type: String[1];\n" +
                "  em: model::_Person[1];\n" +
                "}\n" +
                "\n" +
                "Class model::_Person\n" +
                "{\n" +
                "}\n" +
                "\n" +
                "Enum model::IncType\n" +
                "{\n" +
                "  CORP\n" +
                "}\n" +
                "\n" +
                "\n" +
                "###Mapping\n" +
                "Mapping model::mapping2\n" +
                "(\n" +
                "  model::Person[model_Person_1]: Pure\n" +
                "  {\n" +
                "    ~src model::_Person\n" +
                "  }\n" +
                "\n" +
                "  model::IncType: EnumerationMapping model_IncType2\n" +
                "  {\n" +
                "    CORP: ['corporation']\n" +
                "  }\n" +
                ")\n";
        test(shared + "###Mapping\n" +
                "Mapping model::mapping1\n" +
                "(\n" +
                "  include model::mapping2\n" +
                "  *model::Firm: Pure\n" +
                "  {\n" +
                "    ~src model::_Firm\n" +
                "    employees[model_Person_1]: $src.em,\n" +
                "    type: EnumerationMapping model_IncType2: $src._type\n" +
                "  }\n" +
                ")\n" +
                "\n");
        test(shared + "###Mapping\n" +
                "Mapping model::mapping1\n" +
                "(\n" +
                "  *model::Firm: Pure\n" +
                "  {\n" +
                "    ~src model::_Firm\n" +
                "    type: EnumerationMapping model_IncType2: $src._type\n" +
                "  }\n" +
                ")\n" +
                "\n", "COMPILATION error at [46:5-55]: Can't find enumeration mapping 'model_IncType2'");
        test(shared + "###Mapping\n" +
                "Mapping model::mapping1\n" +
                "(\n" +
                "  *model::Firm: Pure\n" +
                "  {\n" +
                "    ~src model::_Firm\n" +
                "    employees[model_Person_1]: $src.em\n" +
                "  }\n" +
                ")\n" +
                "\n", "COMPILATION error at [46:5-38]: Can't find class mapping for property 'employees' of type 'model::Person' in mapping 'model::mapping1' or any included mapping");
    }

    // Resolve class-typed property mappings by class when the id is a synthetic default, and accept empty transforms on optional class properties.

    private static final String OPTIONAL_CLASS_PROPERTY_SHARED_MODEL =
            "Class test::Target { name: String[1]; }\n" +
            "Class test::TargetSrc { name: String[1]; }\n" +
            "Class test::Parent {\n" +
            "  label: String[1];\n" +
            "  opt: test::Target[0..1];\n" +
            "}\n" +
            "Class test::Parent2 {\n" +
            "  label: String[1];\n" +
            "  required: test::Target[1];\n" +
            "}\n" +
            "Class test::ParentSrc {\n" +
            "  label: String[1];\n" +
            "}\n";

    @Test
    public void testEmptyTransformOnOptionalClassPropertyWithIncludedIdMapping()
    {
        // Parent `include`s a child that maps Target under `[T]`; parent leaves optional property as `[]`.
        // Must compile — empty transform on an optional property needs no target mapping.
        test(OPTIONAL_CLASS_PROPERTY_SHARED_MODEL +
                "###Mapping\n" +
                "Mapping test::child (\n" +
                "  test::Target[T]: Pure {\n" +
                "    ~src test::TargetSrc\n" +
                "    name: $src.name\n" +
                "  }\n" +
                ")\n" +
                "Mapping test::parent (\n" +
                "  include test::child\n" +
                "  *test::Parent: Pure {\n" +
                "    ~src test::ParentSrc\n" +
                "    label: $src.label,\n" +
                "    opt: []\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testEmptyTransformOnOptionalClassPropertyUnmappedClass()
    {
        // No child mapping. Optional property left as `[]` on an unmapped class — must compile.
        test(OPTIONAL_CLASS_PROPERTY_SHARED_MODEL +
                "###Mapping\n" +
                "Mapping test::parent (\n" +
                "  *test::Parent: Pure {\n" +
                "    ~src test::ParentSrc\n" +
                "    label: $src.label,\n" +
                "    opt: []\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testEmptyTransformOnMandatoryClassPropertyStillFails()
    {
        // Guard: empty transform on a *mandatory* [1] class-typed property with no mapping must still fail.
        test(OPTIONAL_CLASS_PROPERTY_SHARED_MODEL +
                "###Mapping\n" +
                "Mapping test::parent2 (\n" +
                "  *test::Parent2: Pure {\n" +
                "    ~src test::ParentSrc\n" +
                "    label: $src.label,\n" +
                "    required: []\n" +
                "  }\n" +
                ")\n",
                "COMPILATION error at [19:5-16]: Can't find class mapping for property 'required' of type 'test::Target' in mapping 'test::parent2' or any included mapping");
    }

    private static final String PASS_THROUGH_CLASS_PROPERTY_SHARED_MODEL =
            "Class test::Target { name: String[1]; }\n" +
            "Class test::TargetSrc { name: String[1]; }\n" +
            "Class test::Holder {\n" +
            "  label: String[1];\n" +
            "  target: test::Target[1];\n" +
            "}\n" +
            "Class test::HolderSrc {\n" +
            "  label: String[1];\n" +
            "  target: test::Target[1];\n" +
            "}\n";

    @Test
    public void testPassThroughClassPropertyWithCollidingClassMappingInSameMapping()
    {
        // `target: $src.target` copies an already-built Target, so it needs no target mapping even though
        // the same mapping declares one for Target from an unrelated ~src. Must compile.
        test(PASS_THROUGH_CLASS_PROPERTY_SHARED_MODEL +
                "###Mapping\n" +
                "Mapping test::passThrough (\n" +
                "  test::Target[T]: Pure {\n" +
                "    ~src test::TargetSrc\n" +
                "    name: $src.name\n" +
                "  }\n" +
                "  *test::Holder: Pure {\n" +
                "    ~src test::HolderSrc\n" +
                "    label: $src.label,\n" +
                "    target: $src.target\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testPassThroughClassPropertyWithCollidingClassMappingViaInclude()
    {
        // Same pass-through, but the colliding Target mapping is reached through `include` —
        // classMappingByClass recurses into included mappings, so it is found there too.
        test(PASS_THROUGH_CLASS_PROPERTY_SHARED_MODEL +
                "###Mapping\n" +
                "Mapping test::child (\n" +
                "  test::Target[T]: Pure {\n" +
                "    ~src test::TargetSrc\n" +
                "    name: $src.name\n" +
                "  }\n" +
                ")\n" +
                "Mapping test::parentPassThrough (\n" +
                "  include test::child\n" +
                "  *test::Holder: Pure {\n" +
                "    ~src test::HolderSrc\n" +
                "    label: $src.label,\n" +
                "    target: $src.target\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testClassMappingIdCollisionParentOverridesInclude()
    {
        test("Class test::Target { name: String[1]; }\n" +
                "Class test::TargetSrcA { name: String[1]; }\n" +
                "Class test::TargetSrcB { name: String[1]; }\n" +
                "###Mapping\n" +
                "Mapping test::child (\n" +
                "  test::Target: Pure {\n" +
                "    ~src test::TargetSrcA\n" +
                "    name: $src.name\n" +
                "  }\n" +
                ")\n" +
                "Mapping test::parent (\n" +
                "  include test::child\n" +
                "  *test::Target: Pure {\n" +
                "    ~src test::TargetSrcB\n" +
                "    name: $src.name\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testClassMappingIdCollisionAmbiguousBetweenIncludesStillFails()
    {
        test("Class test::Target { name: String[1]; }\n" +
                "Class test::TargetSrcA { name: String[1]; }\n" +
                "Class test::TargetSrcB { name: String[1]; }\n" +
                "###Mapping\n" +
                "Mapping test::childA (\n" +
                "  test::Target: Pure {\n" +
                "    ~src test::TargetSrcA\n" +
                "    name: $src.name\n" +
                "  }\n" +
                ")\n" +
                "Mapping test::childB (\n" +
                "  test::Target: Pure {\n" +
                "    ~src test::TargetSrcB\n" +
                "    name: $src.name\n" +
                "  }\n" +
                ")\n" +
                "Mapping test::parent (\n" +
                "  include test::childA\n" +
                "  include test::childB\n" +
                ")\n",
                "COMPILATION error at [17:1-20:1]: Duplicated class mappings found with ID 'test_Target' for class 'test::Target' found across mappings 'test::childA' and 'test::childB'. Add an explicit [id] to one of the class mappings, or mark exactly one as the root class mapping with '*' in mapping 'test::parent'");
    }

    @Test
    public void mappingTestFaultyLambda()
    {
        test("Class model::domain::Source {}\n" +
                "###Mapping\n" +
                "Mapping meta::pure::mapping::modelToModel::test::simple::simpleModelMapping\n" +
                "(\n" +
                "   MappingTests\n" +
                "   [\n" +
                "      test2\n" +
                "      (\n" +
                // intentionally mess up the spacing so we can test if we send the full query string with white space to the M3 parser
                "         query: |model::domain::Target.all()-> graphFetchChecked(#{model::domain::Target{name}}#)-> serialize( #{model::domain::Target{name}}# );\n" +
                "         data: [" +
                "               <Object, JSON, model::domain::Source, '{\"oneName\":\"oneName 2\",\"anotherName\":\"anotherName 16\",\"oneDate\":\"2020-02-05\",\"anotherDate\":\"2020-04-13\",\"oneNumber\":24,\"anotherNumber\":29}'>" +
                "                   ];\n" +
                "         assert: '{\"defects\":[],\"value\":{\"name\":\"oneName 99\"},\"source\":{\"defects\":[],\"value\":{\"oneName\":\"oneName 99\"},\"source\":{\"number\":1,\"record\":\"{\\\"oneName\\\":\\\"oneName 99\\\",\\\"anotherName\\\":\\\"anotherName 17\\\",\\\"oneDate\\\":\\\"2020-04-13\\\",\\\"anotherDate\\\":\\\"2020-02-25\\\",\\\"oneNumber\\\":27,\\\"anotherNumber\\\":28}\"}}}';\n" +
                "      )\n" +
                "   ]" +
                "\n" +
                ")\n", "COMPILATION error at [9:18-38]: Can't find the packageable element 'model::domain::Target'");
    }

    @Test
    public void mappingTestFaultyGraphFetch()
    {
        // check faulty graph fetch (on the same line - check column offset processing)
        test("Class model::domain::Source {}" +
                "Class model::domain::Target\n" +
                "{\n" +
                "    name : String[1];\n" +
                "    date : StrictDate[0..1];\n" +
                "    number : Integer[0..1];\n" +
                "}\n" +
                "\n" +
                "###Mapping\n" +
                "Mapping model::mapping::SourceToTargetM2M\n" +
                "(\n" +
                "   MappingTests\n" +
                "   [\n" +
                "      defaultTest\n" +
                "      (\n" +
                // intentionally mess up the spacing to check walker source information processing (single line so we can test column offset)
                "         query:      |  model::domain::Target.all()->graphFetchChecked(#{       ClassNotHere {name}}#)->serialize(#{model::domain::Target{name}}#);\n" +
                "         data: [" +
                "               <Object, XML, model::domain::Source, '{\"oneName\":\"oneName 2\",\"anotherName\":\"anotherName 16\",\"oneDate\":\"2020-02-05\",\"anotherDate\":\"2020-04-13\",\"oneNumber\":24,\"anotherNumber\":29}'>" +
                "                   ];\n" +
                "         assert: '{\"defects\":[],\"value\":{\"name\":\"oneName 2\"},\"source\":{\"defects\":[],\"value\":{\"oneName\":\"oneName 2\"},\"source\":{\"number\":1,\"record\":\"{\"oneName\":\"oneName 2\",\"anotherName\":\"anotherName 16\",\"oneDate\":\"2020-02-05\",\"anotherDate\":\"2020-04-13\",\"oneNumber\":24,\"anotherNumber\":29}\"}}}';\n" +
                "      )\n" +
                "   ]\n" +
                ")\n", "COMPILATION error at [15:81-92]: Can't find class 'ClassNotHere'");
        // check faulty graph fetch (on multiple lines - check column offset processing)
        test("Class model::domain::Source {}" +
                "Class model::domain::Target\n" +
                "{\n" +
                "    name : String[1];\n" +
                "    date : StrictDate[0..1];\n" +
                "    number : Integer[0..1];\n" +
                "}\n" +
                "\n" +
                "###Mapping\n" +
                "Mapping model::mapping::SourceToTargetM2M\n" +
                "(\n" +
                "   MappingTests\n" +
                "   [\n" +
                "      defaultTest\n" +
                "      (\n" +
                // intentionally mess up the spacing to check walker source information processing (multiple line)
                "         query: |  model::domain::Target.all()->graphFetchChecked(#{       \n" +
                "                                                                 ClassNotHere {name}}#)->serialize(#{model::domain::Target{name}}#);\n" +
                "         data: [" +
                "               <Object, XML, model::domain::Source, '{\"oneName\":\"oneName 2\",\"anotherName\":\"anotherName 16\",\"oneDate\":\"2020-02-05\",\"anotherDate\":\"2020-04-13\",\"oneNumber\":24,\"anotherNumber\":29}'>" +
                "                   ];\n" +
                "         assert: '{\"defects\":[],\"value\":{\"name\":\"oneName 2\"},\"source\":{\"defects\":[],\"value\":{\"oneName\":\"oneName 2\"},\"source\":{\"number\":1,\"record\":\"{\"oneName\":\"oneName 2\",\"anotherName\":\"anotherName 16\",\"oneDate\":\"2020-02-05\",\"anotherDate\":\"2020-04-13\",\"oneNumber\":24,\"anotherNumber\":29}\"}}}';\n" +
                "      )\n" +
                "   ]\n" +
                ")\n", "COMPILATION error at [16:66-77]: Can't find class 'ClassNotHere'");
    }

    @Test
    public void mappingTestObjectInputData()
    {
        // success
        test("Class model::domain::Target\n" +
                "{\n" +
                "}\n" +
                "###Mapping\n" +
                "Mapping model::mapping::SourceToTargetM2M\n" +
                "(\n" +
                "   MappingTests\n" +
                "   [\n" +
                "      defaultTest\n" +
                "      (\n" +
                "         query: |model::domain::Target.all();\n" +
                "         data: [\n" +
                "         <Object, JSON, model::domain::Target, '{\"oneName\":\"oneName 2\"}'>" +
                "                   ];\n" +
                "         assert: '{\"defects\":[],\"value\":{\"name\":\"oneName 2\"},\"source\":{\"defects\":[],\"value\":{\"oneName\":\"oneName 2\"},\"source\":{\"number\":1,\"record\":\"{\"oneName\":\"oneName 2\",\"anotherName\":\"anotherName 16\",\"oneDate\":\"2020-02-05\",\"anotherDate\":\"2020-04-13\",\"oneNumber\":24,\"anotherNumber\":29}\"}}}';\n" +
                "      )\n" +
                "   ]\n" +
                ")\n");
        // missing format type
        test("Class model::domain::Target\n" +
                "{\n" +
                "}\n" +
                "###Mapping\n" +
                "Mapping model::mapping::SourceToTargetM2M\n" +
                "(\n" +
                "   MappingTests\n" +
                "   [\n" +
                "      defaultTest\n" +
                "      (\n" +
                "         query: |model::domain::Target.all();\n" +
                "         data: [\n" +
                "         <Object, model::domain::Target, '{\"oneName\":\"oneName 2\"}'>" +
                "                   ];\n" +
                "         assert: '{\"defects\":[],\"value\":{\"name\":\"oneName 2\"},\"source\":{\"defects\":[],\"value\":{\"oneName\":\"oneName 2\"},\"source\":{\"number\":1,\"record\":\"{\"oneName\":\"oneName 2\",\"anotherName\":\"anotherName 16\",\"oneDate\":\"2020-02-05\",\"anotherDate\":\"2020-04-13\",\"oneNumber\":24,\"anotherNumber\":29}\"}}}';\n" +
                "      )\n" +
                "   ]\n" +
                ")\n", "PARSER error at [13:10-67]: Mapping test object 'input type' is missing. Possible values: JSON, XML");
        // missing class
        test("Class model::domain::Target\n" +
                "{\n" +
                "}\n" +
                "###Mapping\n" +
                "Mapping model::mapping::SourceToTargetM2M\n" +
                "(\n" +
                "   MappingTests\n" +
                "   [\n" +
                "      defaultTest\n" +
                "      (\n" +
                "         query: |model::domain::Target.all();\n" +
                "         data: [\n" +
                "         <Object, JSON, model::domain::Source, '{\"oneName\":\"oneName 2\"}'>" +
                "                   ];\n" +
                "         assert: '{\"defects\":[],\"value\":{\"name\":\"oneName 2\"},\"source\":{\"defects\":[],\"value\":{\"oneName\":\"oneName 2\"},\"source\":{\"number\":1,\"record\":\"{\"oneName\":\"oneName 2\",\"anotherName\":\"anotherName 16\",\"oneDate\":\"2020-02-05\",\"anotherDate\":\"2020-04-13\",\"oneNumber\":24,\"anotherNumber\":29}\"}}}';\n" +
                "      )\n" +
                "   ]\n" +
                ")\n", "COMPILATION error at [13:10-73]: Can't find class 'model::domain::Source'");
    }

    @Test
    public void testFaultyPureInstanceClassMapping()
    {
        // check target class
        test("###Mapping\n" +
                "Mapping model::mapping::SourceToTargetM2M\n" +
                "(\n" +
                "   *model::domain::Target[model_domain_Target] : Pure\n" +
                "    {\n" +
                "     ~src model::domain::Source\n" +
                "     name: $src.oneName,\n" +
                "     date: $src.anotherDate,\n" +
                "     number: $src.oneNumber\n" +
                "    }\n" +
                ")\n", "COMPILATION error at [4:4-10:5]: Can't find class 'model::domain::Target'");
        // check source class
        test("Class ui::Person\n" +
                "{\n" +
                "  name: String[1];\n" +
                "}\n" +
                "###Mapping\n" +
                "Mapping ui::a\n" +
                "(\n" +
                "  *ui::Person[ui_Person]: Pure\n" +
                "  {\n" +
                "    ~src ui::Person2\n" +
                "    name: 'aa'\n" +
                "  }\n" +
                ")\n", "COMPILATION error at [10:10-20]: Can't find type 'ui::Person2'");
        // check set implementation root resolution
        test("Class ui::Person\n" +
                        "{\n" +
                        "  name: String[1];\n" +
                        "  dog: ui::Dog[1];\n" +
                        "}\n" +
                        "\n" +
                        "Class ui::Dog\n" +
                        "{\n" +
                        "  name: String[1];\n" +
                        "  breed: String[1];\n" +
                        "}\n" +
                        "\n" +
                        "###Mapping\n" +
                        "Mapping ui::a\n" +
                        "(\n" +
                        "  *ui::Person[ui_Person]: Pure\n" +
                        "  {\n" +
                        "    ~src ui::Person\n" +
                        "    name: 'aa',\n" +
                        "    dog: $src.name\n" +
                        "  }\n" +
                        ")\n",
                "COMPILATION error at [20:5-18]: Can't find class mapping for property 'dog' of type 'ui::Dog' in mapping 'ui::a' or any included mapping");
    }

    @Test
    public void testMissingClassMappingId()
    {
        test("Class ui::Person\n" +
                        "{\n" +
                        "  name: String[1];\n" +
                        "  dog: ui::Dog[1];\n" +
                        "}\n" +
                        "\n" +
                        "Class ui::Dog\n" +
                        "{\n" +
                        "  name: String[1];\n" +
                        "  breed: String[1];\n" +
                        "}\n" +
                        "###Mapping\n" +
                        "Mapping ui::a\n" +
                        "(\n" +
                        "  *ui::Person[ui_Person]: Pure\n" +
                        "  {\n" +
                        "    ~src ui::Person\n" +
                        "    name: 'aa',\n" +
                        "    dog[imMissing]: $src.dog\n" +
                        "  }\n" +
                        "  *ui::Dog[ui_Dog]: Pure\n" +
                        "  {\n" +
                        "    ~src ui::Dog\n" +
                        "    name: 'dogName',\n" +
                        "    breed: 'dogBreed'\n" +
                        "  }\n" +
                        ")\n",
                "COMPILATION error at [19:5-28]: Can't find class mapping for property 'dog' of type 'ui::Dog' in mapping 'ui::a' or any included mapping"
        );
    }

    @Test
    public void testPureMappingPrimitiveNarrowing()
    {
        String model = "Class t::S { x: Number[1]; i: Integer[1]; }\n" +
                "Class t::A { n: Integer[1]; m: Number[1]; }\n" +
                "###Mapping\n" +
                "Mapping t::M\n" +
                "(\n" +
                "   *t::A: Pure\n" +
                "   {\n" +
                "      ~src t::S\n";
        // A Number cannot be put in an Integer property: the generated plan has no conversion for it
        test(model +
                "      n: $src.x,\n" +
                "      m: $src.x\n" +
                "   }\n" +
                ")", "COMPILATION error at [9:15]: Error in class mapping 't::M' for property 'n' - Type error: 'Number' is not a subtype of 'Integer' (use ->cast(@Integer) to narrow it explicitly)");
        // An explicit cast narrows it; widening needs nothing
        test(model +
                "      n: $src.x->cast(@Integer),\n" +
                "      m: $src.i\n" +
                "   }\n" +
                ")");
    }

    @Test
    public void testPureMappingClassNarrowing()
    {
        String classes = "Class t::SrcP { name: String[1]; }\n" +
                "Class t::SrcE extends t::SrcP { id: Integer[1]; }\n" +
                "Class t::SrcF extends t::SrcP { id: Integer[1]; }\n" +
                "Class t::Src { p: t::SrcP[1]; ps: t::SrcP[1..*]; }\n" +
                "Class t::E { id: Integer[1]; }\n";
        String mappingOfE = "   *t::E: Pure\n" +
                "   {\n" +
                "      ~src t::SrcE\n" +
                "      id: $src.id\n" +
                "   }\n" +
                ")";

        // A SrcP that is not a SrcE is dropped by the mapping of E, which would leave a required property empty
        test(classes +
                "Class t::T { e: t::E[1]; }\n" +
                "###Mapping\n" +
                "Mapping t::M\n" +
                "(\n" +
                "   *t::T: Pure\n" +
                "   {\n" +
                "      ~src t::Src\n" +
                "      e: $src.p\n" +
                "   }\n" +
                mappingOfE, "COMPILATION error at [13:15]: Error in class mapping 't::M' for property 'e' - Type error: 't::SrcP' is wider than the source class of its class mapping ('t::SrcE'): a value that is not an instance of it would be dropped, leaving the required property ([1]) empty. Cast it explicitly (->cast(@t::SrcE)) or make the property optional.");

        // An explicit cast makes the run-time check visible
        test(classes +
                "Class t::T { e: t::E[1]; }\n" +
                "###Mapping\n" +
                "Mapping t::M\n" +
                "(\n" +
                "   *t::T: Pure\n" +
                "   {\n" +
                "      ~src t::Src\n" +
                "      e: $src.p->cast(@t::SrcE)\n" +
                "   }\n" +
                mappingOfE);

        // An optional property may be left empty: selecting the SrcE values is what the mapping asks for
        test(classes +
                "Class t::T { e: t::E[0..1]; es: t::E[*]; }\n" +
                "###Mapping\n" +
                "Mapping t::M\n" +
                "(\n" +
                "   *t::T: Pure\n" +
                "   {\n" +
                "      ~src t::Src\n" +
                "      e: $src.p,\n" +
                "      es: $src.ps\n" +
                "   }\n" +
                mappingOfE);

        String unionHead = classes +
                "Class t::T { es: t::E[1..*]; }\n" +
                "###Mapping\n" +
                "Mapping t::M\n" +
                "(\n" +
                "   *t::T: Pure\n" +
                "   {\n" +
                "      ~src t::Src\n" +
                "      es[u]: $src.ps\n" +
                "   }\n";
        String mappingsOfSubtypes = "   t::E[e]: Pure\n" +
                "   {\n" +
                "      ~src t::SrcE\n" +
                "      id: $src.id\n" +
                "   }\n" +
                "   t::E[f]: Pure\n" +
                "   {\n" +
                "      ~src t::SrcF\n" +
                "      id: $src.id\n" +
                "   }\n";

        // A union of the subtypes' mappings still drops a SrcP that is neither a SrcE nor a SrcF
        test(unionHead +
                "   *t::E[u]: Operation\n" +
                "   {\n" +
                "      meta::pure::router::operations::union_OperationSetImplementation_1__SetImplementation_MANY_(e, f)\n" +
                "   }\n" +
                mappingsOfSubtypes +
                ")", "COMPILATION error at [13:19-20]: Error in class mapping 't::M' for property 'es' - Type error: 't::SrcP' is wider than the source class of its class mapping ('t::SrcE', 't::SrcF'): a value that is not an instance of one of them would be dropped, leaving the required property ([1..*]) empty. Make the property optional, or add a class mapping whose source class is 't::SrcP'.");

        // A union member whose source class is SrcP keeps every value
        test(unionHead +
                "   *t::E[u]: Operation\n" +
                "   {\n" +
                "      meta::pure::router::operations::union_OperationSetImplementation_1__SetImplementation_MANY_(e, f, p)\n" +
                "   }\n" +
                mappingsOfSubtypes +
                "   t::E[p]: Pure\n" +
                "   {\n" +
                "      ~src t::SrcP\n" +
                "      id: -1\n" +
                "   }\n" +
                ")");
    }

    @Test
    public void testCompileMapping()
    {
        // also check the same test with different spacing scheme for transform lambda to check walker source information processing
        test("Class test::Person{lastName:String[1];}\n" +
                "###Mapping\n" +
                "Mapping a::mapping\n" +
                "(\n" +
                "   test::Person : Pure\n" +
                "   {\n" +
                // intentionally mess up spacing to check walker source information processing
                "       lastName :          1\n" +
                "   }\n" +
                ")", "COMPILATION error at [7:28]: Error in class mapping 'a::mapping' for property 'lastName' - Type error: 'Integer' is not a subtype of 'String'");
        test("Class test::Person{lastName:String[1];}\n" +
                "###Mapping\n" +
                "Mapping a::mapping\n" +
                "(\n" +
                "   test::Person : Pure\n" +
                "   {\n" +
                // intentionally mess up spacing to check walker source information processing
                "       lastName :          \n" +
                "                       1\n" +
                "   }\n" +
                ")", "COMPILATION error at [8:24]: Error in class mapping 'a::mapping' for property 'lastName' - Type error: 'Integer' is not a subtype of 'String'");
        // check walker source information processing for mapping element
        test("Class test::Person{lastName:String[1];}\n" +
                "###Mapping\n" +
                "Mapping a::mapping\n" +
                "(\n" +
                "   test::Person : Pure\n" +
                // intentionally mess up spacing to check walker source information processing for mapping element
                "              {    lastName :              1 }\n" +
                ")", "COMPILATION error at [6:44]: Error in class mapping 'a::mapping' for property 'lastName' - Type error: 'Integer' is not a subtype of 'String'");
    }

    @Test
    public void testMappingWithMatch()
    {
        test("Class example::Report\n" +
                "{\n" +
                "   productSide:String[1];\n" +
                "   hasOption:Boolean[1];\n" +
                "}\n" +
                "\n" +
                "Class example::Trade\n" +
                "{\n" +
                "   product:example::Product[1];\n" +
                "   \n" +
                "}\n" +
                "Class  example::Product\n" +
                "{\n" +
                "   name:String[1];\n" +
                "   \n" +
                "}\n" +
                "Class example::Option extends example::Product\n" +
                "{\n" +
                "   side1:String[1];\n" +
                "   \n" +
                "}\n" +
                "\n" +
                "Class example::Swap extends example::Product\n" +
                "{\n" +
                "   side2:String[1];\n" +
                "   \n" +
                "}\n" +
                "\n" +
                "###Mapping\n" +
                "Mapping example::mappingWithMatch\n" +
                "(\n" +
                "   example::Report : Pure\n" +
                "            {\n" +
                "               ~src example::Trade\n" +
                "                  hasOption: $src.product->instanceOf(example::Option),\n" +
                "                  productSide: $src.product->match([p:example::Option[1]|$p.side1,\n" +
                "                                                    s:example::Swap[1]|$s.side2])\n" +
                "            }\n" +
                "\n" +
                ")\n");
    }

    @Test
    public void testSuperTypePropertyMapped()
    {
        test("Class ui::Person\n" +
                "{\n" +
                "  name: String[1];\n" +
                "}\n" +
                "\n" +
                "Class ui::Employee extends ui::Person\n" +
                "[\n" +
                "  a: $this.name == 'a'\n" +
                "]\n" +
                "{\n" +
                "  companyName: String[0..1];\n" +
                "}\n" +
                "\n" +
                "###Mapping\n" +
                "Mapping ui::myMapping\n" +
                "(\n" +
                "  *ui::Employee[ui_Employee]: Pure\n" +
                "  {\n" +
                "    name: 'test name'\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testCollectionCompileMappingError()
    {
        test("Class test::Person{lastName:String[1];}\n" +
                "###Mapping\n" +
                "Mapping a::mapping\n" +
                "(\n" +
                "   test::Person : Pure\n" +
                "   {\n" +
                "       lastName : [1, 2]\n" +
                "   }\n" +
                ")", "COMPILATION error at [7:19-24]: Error in class mapping 'a::mapping' for property 'lastName' - Type error: 'Integer' is not a subtype of 'String'");
    }

    @Test
    public void testCollection2CompileMappingError()
    {
        test("Class test::Person{lastName:String[1];}\n" +
                "###Mapping\n" +
                "Mapping a::mapping\n" +
                "(\n" +
                "   test::Person : Pure\n" +
                "   {\n" +
                "       lastName : ['1', '2']\n" +
                "   }\n" +
                ")", "COMPILATION error at [7:19-28]: Error in class mapping 'a::mapping' for property 'lastName' - Multiplicity error: [1] doesn't subsume [2]");
    }

    @Test
    public void testCompileSrcTypeMapping()
    {
        test("Class test::Person{lastName:String[1];} Class test::Firm{employees:test::Person[*];} Class test::SrcPerson{} Class test::SrcFirm{empl:test::SrcPerson[*];}\n" +
                "###Mapping\n" +
                "Mapping a::mapping" +
                "(" +
                "   test::Firm : Pure" +
                "   {" +
                "       ~src test::SrcFirm" +
                "       employees : $src.empl" +
                "   }" +
                "   test::Person : Pure" +
                "   {" +
                "       ~src test::SrcPerson" +
                "       lastName : '1'" +
                "   }" +
                ")");
    }

    @Test
    public void testCompileSrcTypeMappingError()
    {
        test("Class test::Person{lastName:String[1];} Class test::OtherPerson{lastName:String[1];} Class test::Firm{employees: test::Person[*];} Class test::SrcPerson{} Class test::SrcFirm{empl: test::SrcPerson[*];}\n" +
                "###Mapping\n" +
                "Mapping a::mapping\n" +
                "(\n" +
                "   test::Firm : Pure\n" +
                "   {\n" +
                "       ~src test::SrcFirm\n" +
                "       employees : $src.empl\n" +
                "   }\n" +
                "   test::Person : Pure\n" +
                "   {\n" +
                "       ~src test::OtherPerson\n" +
                "       lastName : '1'\n" +
                "   }\n" +
                ")", "COMPILATION error at [8:25-28]: Error in class mapping 'a::mapping' for property 'employees' - Type error: 'test::SrcPerson' is not in the class hierarchy of 'test::OtherPerson'");
    }

    @Test
    public void testEnumMappingInteger()
    {
        test("Class test::Firm{incType:test::IncType[1];} Enum test::IncType{CORP, LLC}\n" +
                "###Mapping\n" +
                "Mapping a::mapping" +
                "(" +
                "   test::Firm : Pure" +
                "   {" +
                "       incType : EnumerationMapping a : 1" +
                "   }" +
                "   test::IncType : EnumerationMapping a" +
                "   {" +
                "       CORP : [1]," +
                "       LLC : [2]" +
                "   }" +
                ")");
    }

    @Test
    public void testEnumMappingError()
    {
        test("Class test::Firm{incType:test::IncType[1];} Enum test::IncType{CORP, LLC}\n" +
                "###Mapping\n" +
                "Mapping a::mapping\n" +
                "(\n" +
                "   test::Firm : Pure\n" +
                "   {\n" +
                "       incType : EnumerationMapping a : '1'\n" +
                "   }\n" +
                "   test::IncType : EnumerationMapping a\n" +
                "   {\n" +
                "       CORP : [1],\n" +
                "       LLC : [2]\n" +
                "   }\n" +
                ")", "COMPILATION error at [7:41-43]: Error in class mapping 'a::mapping' for property 'incType' - Type error: 'String' is not in the class hierarchy of 'Integer'");
    }

    @Test
    public void testEnumMappingString()
    {
        test("Class test::Firm{incType:test::IncType[1];} Enum test::IncType{CORP, LLC}\n" +
                "###Mapping\n" +
                "Mapping a::mapping\n" +
                "(\n" +
                "   test::Firm : Pure\n" +
                "   {\n" +
                "       incType : EnumerationMapping a : '1'\n" +
                "   }\n" +
                "   test::IncType : EnumerationMapping a\n" +
                "   {" +
                "       CORP : ['1'],\n" +
                "       LLC : ['2', '3']\n" +
                "   }" +
                ")\n");
    }

    @Test
    public void testEnumMappingEnumError()
    {
        test("Class test::Firm{incType:test::IncType[1];} Enum test::IncType{CORP, LLC} Enum test::Other{bla}\n" +
                "###Mapping\n" +
                "Mapping a::mapping\n" +
                "(\n" +
                "   test::Firm : Pure\n" +
                "   {\n" +
                "       incType : EnumerationMapping a : '1'\n" +
                "   }\n" +
                "   test::IncType : EnumerationMapping a\n" +
                "   {\n" +
                "       CORP : [test::Other.bla],\n" +
                "       LLC : [test::Other.bla]\n" +
                "   }\n" +
                ")\n", "COMPILATION error at [7:41-43]: Error in class mapping 'a::mapping' for property 'incType' - Type error: 'String' is not in the class hierarchy of 'test::Other'");
    }

    @Test
    public void testEnumMappingEnumError2()
    {
        test("Class test::Firm{incType:test::IncType[1];} Enum test::IncType{CORP, LLC} Enum test::Other{bla}\n" +
                "###Mapping\n" +
                "Mapping a::mapping\n" +
                "(\n" +
                "   test::Firm : Pure\n" +
                "   {\n" +
                "       incType : EnumerationMapping a : test::IncType.CORP\n" +
                "   }\n" +
                "   test::IncType : EnumerationMapping a\n" +
                "   {\n" +
                "       CORP : [test::Other.bla],\n" +
                "       LLC : [test::Other.bla]\n" +
                "   }\n" +
                ")\n", "COMPILATION error at [7:55-58]: Error in class mapping 'a::mapping' for property 'incType' - Type error: 'test::IncType' is not in the class hierarchy of 'test::Other'");
    }

    @Test
    public void testEnumMappingEnum()
    {
        test("Class test::Firm{incType:test::IncType[1];} Enum test::IncType{CORP, LLC} Enum test::Other{bla}\n" +
                "###Mapping\n" +
                "Mapping a::mapping\n" +
                "(\n" +
                "   test::Firm : Pure\n" +
                "   {\n" +
                "       incType : EnumerationMapping a : test::Other.bla\n" +
                "   }\n" +
                "   test::IncType : EnumerationMapping a\n" +
                "   {\n" +
                "       CORP : [test::Other.bla],\n" +
                "       LLC : [test::Other.bla]\n" +
                "   }\n" +
                ")\n");
    }

    @Test
    public void testEnumerationMappingMixedSourceValueType()
    {
        test("Class test::Firm{incType:test::IncType[1];} Enum test::IncType{CORP, LLC, LLC2} Enum test::Other{bla}\n" +
                "###Mapping\n" +
                "Mapping a::mapping\n" +
                "(\n" +
                "   test::IncType : EnumerationMapping a\n" +
                "   {\n" +
                "       CORP : [test::Other.bla,test::Other.bla,test::Other.bla,test::Other.bla,test::Other.bla,test::Other.bla],\n" +
                "       LLC : [test::Other.bla],\n" +
                "       LLC2 : ['asd']\n" +
                "   }\n" +
                ")", "COMPILATION error at [5:4-10:4]: Only one type of source value (integer, string or an enum) is allowed for enumeration mapping");

        test("Class test::Firm{incType:test::IncType[1];} Enum test::IncType{CORP, LLC, LLC2} Enum test::Other{bla}\n" +
                "###Mapping\n" +
                "Mapping a::mapping\n" +
                "(\n" +
                "   test::IncType : EnumerationMapping a\n" +
                "   {\n" +
                "       CORP : ['4'],\n" +
                "       LLC : ['4', 4],\n" +
                "       LLC2 : ['123']\n" +
                "   }\n" +
                ")", "COMPILATION error at [5:4-10:4]: Only one type of source value (integer, string or an enum) is allowed for enumeration mapping");

        test("Class test::Firm{incType:test::IncType[1];} Enum test::IncType{CORP, LLC, LLC2} Enum test::Other{bla}\n" +
                "###Mapping\n" +
                "Mapping a::mapping\n" +
                "(\n" +
                "   test::IncType : EnumerationMapping a\n" +
                "   {\n" +
                "       CORP : [4],\n" +
                "       LLC : [7,7,7,7,7,test::Other.bla],\n" +
                "       LLC2 : [3]\n" +
                "   }\n" +
                ")", "COMPILATION error at [5:4-10:4]: Only one type of source value (integer, string or an enum) is allowed for enumeration mapping");
    }

    @Test
    public void testMappingWithFaultyOperationClassMapping()
    {
        test("Class anything::goes\n" +
                "{\n" +
                "  name: String[*];\n" +
                "}\n" +
                "\n\n" +
                "###Mapping\n" +
                "import anything::*;\n" +
                "import anything::else::*;\n" +
                "Mapping anything::A\n" +
                "(\n" +
                "  *goes[anything_goes]: Operation\n" +
                "  {\n" +
                "    meta::pure::router::operations::union_OperationSetImplementation_1__SetImplementation_MANY_(p1,p2)\n" +
                "  }\n" +
                ")\n", "COMPILATION error at [12:3-15:3]: Can't find class mapping 'p1' in mapping 'anything::A'");
    }

    @Test
    public void testMappingWithImport()
    {
        test("Class anything::goes\n" +
                "{\n" +
                "  fullName: String[1];\n" +
                "  name: String[*];\n" +
                "}\n" +
                "\n" +
                "Enum anything::else::goes2\n" +
                "{\n" +
                "  b\n" +
                "}\n" +
                "\n\n" +
                "###Mapping\n" +
                "import anything::*;\n" +
                "import anything::else::*;\n" +
                "Mapping anything::A\n" +
                "(\n" +
                "  *goes[tiec]: Operation\n" +
                "  {\n" +
                "    meta::pure::router::operations::union_OperationSetImplementation_1__SetImplementation_MANY_(tiec,tiec)\n" +
                "  }\n" +
                ")\n" +
                "Mapping meta::pure::mapping::modelToModel::test::simple::simpleModelMapping\n" +
                "(\n" +
                // Mapping Include mapping
                "  include A\n" +
                // OPERATION CLASS MAPPING
                // Operation Class mapping target class
                "  *goes[anything_goes]: Operation\n" +
                "  {\n" +
                "    meta::pure::router::operations::union_OperationSetImplementation_1__SetImplementation_MANY_(anything_goes,tiec)\n" +
                "  }\n" +
                // PURE INSTANCE CLASS MAPPING
                // Pure Instance Class mapping target class
                "  goes[cay]: Pure\n" +
                "  {\n" +
                // Pure Instance class mapping source class
                "    ~src goes\n" +
                "    fullName: $src.fullName->substring(0, $src.fullName->indexOf(' ')),\n" +
                // class mapping transform
                "    name: $src->cast(@goes).fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length())\n" +
                "  }\n" +
                "\n" +
                // ENUMERATION MAPPING
                // Enumeration mapping target enumeration
                "  goes2: EnumerationMapping TargetTradeTypeMapping2\n" +
                "  {\n" +
                // Enumeration mapping source value enumeration type
                "    b: [goes2.b]\n" +
                "  }\n" +
                "\n" +
                "  MappingTests\n" +
                "  [\n" +
                "    test2\n" +
                "    (\n" +
                // graph fetch tree target class
                "      query: |goes.all()->graphFetchChecked(#{goes{name}}#)->serialize(#{goes{name}}#);\n" +
                "      data:\n" +
                "      [\n" +
                // Object input data source class
                "        <Object, JSON, goes, '{\"oneName\":\"oneName 2\",\"anotherName\":\"anotherName 16\",\"oneDate\":\"2020-02-05\",\"anotherDate\":\"2020-04-13\",\"oneNumber\":24,\"anotherNumber\":29}'>,\n" +
                "        <Object, XML, goes, '{\"oneName\":\"oneName 2\",\"anotherName\":\"anotherName 16\",\"oneDate\":\"2020-02-05\",\"anotherDate\":\"2020-04-13\",\"oneNumber\":24,\"anotherNumber\":29}'>\n" +
                "      ];\n" +
                "      assert: '{\"defects\":[],\"value\":{\"name\":\"oneName 99\"},\"source\":{\"defects\":[],\"value\":{\"oneName\":\"oneName 99\"},\"source\":{\"number\":1,\"record\":\"{\\\"oneName\\\":\\\"oneName 99\\\",\\\"anotherName\\\":\\\"anotherName 17\\\",\\\"oneDate\\\":\\\"2020-04-13\\\",\\\"anotherDate\\\":\\\"2020-02-25\\\",\\\"oneNumber\\\":27,\\\"anotherNumber\\\":28}\"}}}';\n" +
                "    )\n" +
                "  ]" +
                ")\n");
    }

    @Test
    public void testModelToModelMappingWithUnitTypeProperties()
    {
        String models = "Measure test::Mass\n" +
                "{\n" +
                "   *Gram: x -> $x;\n" +
                "   Kilogram: x -> $x * 1000;\n" +
                "   Pound: x -> $x * 453.59;\n" +
                "}" +
                "Class test::Person\n" +
                "{\n" +
                "   weight : test::Mass~Kilogram[1];\n" +
                "}\n" +
                "Class test::_Person\n" +
                "{\n" +
                "   weightUnit : String[1];\n" +
                "   weightValue : Number[1];\n" +
                "}\n" +
                "Class test::PersonWithPound\n" +
                "{\n" +
                "   weight : test::Mass~Pound[1];\n" +
                "}\n";
        test(models +
                "###Mapping\n" +
                "Mapping test::decomposeMapping\n" +
                "(\n" +
                "  *test::_Person: Pure\n" +
                "  {\n" +
                "    ~src test::Person\n" +
                "    weightUnit: $src.weight->unitType(),\n" +
                "    weightValue: $src.weight->unitValue()\n" +
                "  }\n" +
                ")");
        test(models +
                "###Mapping\n" +
                "Mapping test::composeMapping\n" +
                "(\n" +
                "  *test::Person: Pure\n" +
                "  {\n" +
                "    ~src test::_Person\n" +
                "    weight: newUnit(test::Mass~Kilogram, $src.weightValue)->cast(@test::Mass~Kilogram)\n" +
                "  }\n" +
                ")");
        test(models +
                "###Mapping\n" +
                "Mapping test::convertMapping\n" +
                "(\n" +
                "  *test::PersonWithPound: Pure\n" +
                "  {\n" +
                "    ~src test::Person\n" +
                "    weight: $src.weight->convert(test::Mass~Pound)->cast(@test::Mass~Pound)\n" +
                "  }\n" +
                ")");
    }

    @Test
    public void testModelToModelMappingWithMilestonedProperties()
    {
        test("Class <<meta::pure::profiles::temporal.businesstemporal>> model::person\n" +
                "{\n" +
                "  name: String[1];\n" +
                "}\n" +
                "\n" +
                "Class model::firm\n" +
                "{\n" +
                "  legalName: String[1];\n" +
                "  employees: model::person[*];\n" +
                "}\n" +
                "\n" +
                "Class <<meta::pure::profiles::temporal.businesstemporal>> model::_person\n" +
                "{\n" +
                "  name: String[1];\n" +
                "}\n" +
                "\n" +
                "Class model::_firm\n" +
                "{\n" +
                "  legalName: String[1];\n" +
                "  employees: model::_person[*];\n" +
                "}\n" +
                "\n" +
                "\n" +
                "###Mapping\n" +
                "Mapping model::test\n" +
                "(\n" +
                "  *model::firm: Pure\n" +
                "  {\n" +
                "    ~src model::_firm\n" +
                "    legalName: $src.legalName,\n" +
                "    employees[model_person]: $src.employeesAllVersions\n" +
                "  }\n" +
                "  *model::person: Pure\n" +
                "  {\n" +
                "    ~src model::_person\n" +
                "    name: $src.name\n" +
                "  }\n" +
                ")");
    }

    @Test
    public void testPropertyMappingWithTargetId()
    {
        String models = "Class test::A {\n" +
                "  prop1: String[1];\n" +
                "  prop2: test::B[1];\n" +
                "}\n" +
                "\n" +
                "Class test::_A {\n" +
                "  prop1: String[1];\n" +
                "  prop2: test::_B[1];\n" +
                "}\n" +
                "\n" +
                "Class test::B\n" +
                "{\n" +
                "  prop: String[1];\n" +
                "}\n" +
                "Class test::_B\n" +
                "{\n" +
                "  prop: String[1];\n" +
                "}\n" +
                "\n";
        PureModel model = test(models +
                "###Mapping\n" +
                "Mapping test::M1 (\n" +
                "   test::A: Pure {\n" +
                "      ~src test::_A\n" +
                "      prop1: $src.prop1,\n" +
                "      prop2: $src.prop2\n" +
                "   }\n" +
                "   test::B: Pure {\n" +
                "      ~src test::_B\n" +
                "      prop: $src.prop\n" +
                "   }\n" +
                ")\n" +
                "\n" +
                "\n").getTwo();

        PureInstanceSetImplementation classA = (PureInstanceSetImplementation) model.getMapping("test::M1")._classMappings().getFirst();
        assertEquals("test_B", classA._propertyMappings().getLast()._targetSetImplementationId());
    }

    @Test
    public void testModelMappingWithLocalProperties()
    {
        test("Class test::Firm\n" +
                "{" +
                "   name : String[1];\n" +
                "}\n" +
                "###Mapping\n" +
                "Mapping a::localPropertyMapping\n" +
                "(\n" +
                "   \n" +
                "   test::Firm : Pure\n" +
                "   {\n" +
                "       ~src test::Firm\n" +
                "       +prop1: String[1]: $src.name,\n" +
                "       name : $src.name\n" +
                "   }\n" +
                ")");
    }

    @Test
    public void testCrossStoreMappingWithLocalProperties()
    {
        String mapping = "###Pure\n" +
                "Class test::Person\n" +
                "{\n" +
                "   name: String[1];\n" +
                "}\n" +
                "\n" +
                "Class test::Firm\n" +
                "{\n" +
                "   id: Integer[1];\n" +
                "   legalName: String[1];\n" +
                "}\n" +
                "\n" +
                "Association test::Firm_Person\n" +
                "{\n" +
                "   employees: test::Person[*];\n" +
                "   employer: test::Firm[1];\n" +
                "}\n\n\n" +
                "###Mapping\n" +
                "Mapping test::crossPropertyMappingWithLocalProperties\n" +
                "(\n" +
                "   test::Person[p]: Pure {\n" +
                "      ~src test::Person\n" +
                "      +firmId: Integer[1]: 1,\n" +
                "      name: $src.name\n" +
                "   }\n" +
                "   \n" +
                "   test::Firm[f]: Pure {\n" +
                "      ~src test::Firm\n" +
                "      id: $src.id,\n" +
                "      legalName: $src.legalName\n" +
                "   }\n\n" +
                "%s\n" +
                ")\n";

        test(
                String.format(
                        mapping,
                        "   test::Firm_Person: XStore {\n" +
                                "      employer[p1, f]: $this.firmId + $that.id\n" +
                                "   }"),
                "COMPILATION error at [36:7-46]: Can't find class mapping 'p1' in mapping 'test::crossPropertyMappingWithLocalProperties'"
        );

        test(
                String.format(
                        mapping,
                        "   test::Firm_Person: XStore {\n" +
                                "      employer[p, f1]: $this.firmId + $that.id\n" +
                                "   }"),
                "COMPILATION error at [36:7-46]: Can't find class mapping 'f1' in mapping 'test::crossPropertyMappingWithLocalProperties'"
        );

        test(
                String.format(
                        mapping,
                        "   test::Firm_Person: XStore {\n" +
                                "      employer[p, f]: $this.firmId + $that.id\n" +
                                "   }"),
                "COMPILATION error at [36:36-45]: XStore property mapping function should return 'Boolean[1]'"
        );

        test(
                String.format(
                        mapping,
                        "   test::Firm_Person: XStore {\n" +
                                "      employer[p, f]: [true, true]\n" +
                                "   }"),
                "COMPILATION error at [36:23-34]: XStore property mapping function should return 'Boolean[1]'"
        );

        test(
                String.format(
                        mapping,
                        "   test::Firm_Person: XStore {\n" +
                                "      employer[p, f]: $this.firmId == $that.id\n" +
                                "   }"),
                null,
                Lists.mutable.with("COMPILATION warning at [36:7-46]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model.")
        );

        test(
                String.format(
                        mapping,
                        "   test::Firm_Person: XStore {\n" +
                                "      employer[p, f]: $this.firmId == $that.id,\n" +
                                "      employees[f, p]: $this.id == $that.firmId\n" +
                                "   }"),
                null,
                Lists.mutable.with(
                        "COMPILATION warning at [36:7-46]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model.",
                        "COMPILATION warning at [37:7-47]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model."
                        )
        );

        test(
                String.format(
                        mapping,
                        "   test::Firm_Person: XStore {\n" +
                                "      employer: $this.firmId == $that.id\n" +
                                "   }")
        );

        test(
                String.format(
                        mapping,
                        "   test::Firm_Person: XStore {\n" +
                                "      employer: $this.firmId == $that.id,\n" +
                                "      employees: $this.id == $that.firmId\n" +
                                "   }")
        );
    }

    @Test
    public void testCrossStoreMappingWithMilestoning()
    {
        String mapping = "###Pure\n" +
                "Class %s test::Firm_Milestoned\n" +
                "{\n" +
                "  id: Integer[1];\n" +
                "  legalName: String[1];\n" +
                "}\n" +
                "\n" +
                "Class %s test::Person_Milestoned\n" +
                "{\n" +
                "  name: String[1];\n" +
                "}\n" +
                "\n" +
                "Association test::Firm_Person_Milestoned\n" +
                "{\n" +
                "  employees: test::Person_Milestoned[*];\n" +
                "  employer: test::Firm_Milestoned[1];\n" +
                "}\n" +
                "\n" +
                "\n" +
                "###Mapping\n" +
                "Mapping test::crossPropertyMappingWithLocalProperties_Milestoned\n" +
                "(\n" +
                "  test::Person_Milestoned[p]: Pure\n" +
                "  {\n" +
                "    ~src test::Person_Milestoned\n" +
                "    +firmId: Integer[1]: 1,\n" +
                "    name: $src.name\n" +
                "  }\n" +
                "  test::Firm_Milestoned[f]: Pure\n" +
                "  {\n" +
                "    ~src test::Firm_Milestoned\n" +
                "    id: $src.id,\n" +
                "    legalName: $src.legalName\n" +
                "  }\n" +
                "\n" +
                "%s\n" +
                ")";
        test(
                String.format(
                        mapping,
                        "<<temporal.businesstemporal>>",
                        "<<temporal.businesstemporal>>",
                        "  test::Firm_Person_Milestoned: XStore\n" +
                                "  {\n" +
                                "    employer[p, f]: $this.firmId == $that.id\n" +
                                "  }"),
                null,
                Lists.mutable.with("COMPILATION warning at [38:5-44]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model.")
        );
        test(
                String.format(
                        mapping,
                        "<<temporal.businesstemporal>>",
                        "<<temporal.businesstemporal>>",
                        "  test::Firm_Person_Milestoned: XStore\n" +
                                "  {\n" +
                                "    employer[p, f]: $this.firmId == $that.id,\n" +
                                "    employees[f, p]: $this.id == $that.firmId\n" +
                                "  }"),
                null,
                Lists.mutable.with(
                        "COMPILATION warning at [38:5-44]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model.",
                        "COMPILATION warning at [39:5-45]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model."
                        )
        );
        test(
                String.format(
                        mapping,
                        "<<temporal.businesstemporal>>",
                        "<<temporal.businesstemporal>>",
                        "  test::Firm_Person_Milestoned: XStore\n" +
                                "  {\n" +
                                "    employer: $this.firmId == $that.id\n" +
                                "  }")
        );
        test(
                String.format(
                        mapping,
                        "<<temporal.businesstemporal>>",
                        "<<temporal.businesstemporal>>",
                        "  test::Firm_Person_Milestoned: XStore\n" +
                                "  {\n" +
                                "    employees: $this.id == $that.firmId,\n" +
                                "    employer: $this.firmId == $that.id\n" +
                                "  }")
        );
        test(
                String.format(
                        mapping,
                        "<<temporal.processingtemporal>>",
                        "<<temporal.processingtemporal>>",
                        "  test::Firm_Person_Milestoned: XStore\n" +
                                "  {\n" +
                                "    employer[p, f]: $this.firmId == $that.id,\n" +
                                "    employees[f, p]: $this.id == $that.firmId\n" +
                                "  }"),
                null,
                Lists.mutable.with(
                        "COMPILATION warning at [38:5-44]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model.",
                        "COMPILATION warning at [39:5-45]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model."
                )
        );
        test(
                String.format(
                        mapping,
                        "<<temporal.processingtemporal>>",
                        "<<temporal.processingtemporal>>",
                        "  test::Firm_Person_Milestoned: XStore\n" +
                                "  {\n" +
                                "    employer: $this.firmId == $that.id,\n" +
                                "    employees: $this.id == $that.firmId\n" +
                                "  }")
        );
        test(
                String.format(
                        mapping,
                        "<<temporal.bitemporal>>",
                        "<<temporal.bitemporal>>",
                        "  test::Firm_Person_Milestoned: XStore\n" +
                                "  {\n" +
                                "    employer[p, f]: $this.firmId == $that.id,\n" +
                                "    employees[f, p]: $this.id == $that.firmId\n" +
                                "  }"),
                null,
                Lists.mutable.with(
                        "COMPILATION warning at [38:5-44]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model.",
                        "COMPILATION warning at [39:5-45]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model."
                        )
        );
        test(
                String.format(
                        mapping,
                        "<<temporal.bitemporal>>",
                        "<<temporal.bitemporal>>",
                        "  test::Firm_Person_Milestoned: XStore\n" +
                                "  {\n" +
                                "    employer: $this.firmId == $that.id,\n" +
                                "    employees: $this.id == $that.firmId\n" +
                                "  }")
        );
    }

    @Test
    public void testCrossStoreMultiMappingWithLocalProperties() throws IOException
    {
        String grammar = org.apache.commons.io.IOUtils.resourceToString("/localCrossStoreJoins.pure", StandardCharsets.UTF_8);
        String mapping =
                "   test::Firm[f]: Pure {\n" +
                "      ~src test::Firm\n" +
                "      name: $src.name,\n" +
                "      addressName: $src.addressName\n" +
                "   }\n" +
                "\n" +
                "   *test::Person[p]: Pure {\n" +
                "      ~src test::Person\n" +
                "      +firmName: String[0..1] : '',\n" +
                "      fullName: $src.fullName,\n" +
                "      addressName: $src.addressName\n" +
                "   }\n" +
                "\n" +
                "   test::Person[p2]: Pure {\n" +
                "      ~src test::Person\n" +
                "      fullName: $src.fullName,\n" +
                "      addressName: $src.addressName\n" +
                "   }\n" +
                "\n" +
                "   test::Person[p3]: Pure {\n" +
                "      ~src test::Person\n" +
                "      fullName: $src.fullName->substring(\n" +
                "        0,\n" +
                "        $src.fullName->indexOf(' ')\n" +
                "      ),\n" +
                "      addressName: $src.addressName\n" +
                "   }" +
                "\n%s\n";
        grammar = String.format(grammar, mapping);
        test(
                String.format(
                        grammar,
                        "   test::Firm_Person: XStore {\n" +
                                "      employer[p, f]: $this.firmName == $that.name\n" +
                                "   }"),
                null,
                Lists.mutable.with("COMPILATION warning at [95:7-50]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model.")
        );
        test(
                String.format(
                        grammar,
                        "   test::Firm_Person: XStore {\n" +
                                "      employer[p, f]: $this.firmName == $that.name,\n" +
                                "      employees[f, p]: $this.name == $that.firmName\n" +
                                "   }"),
                null,
                Lists.mutable.with(
                        "COMPILATION warning at [95:7-50]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model.",
                        "COMPILATION warning at [96:7-51]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model."
                        )
        );

        test(
                String.format(
                        grammar,
                        "   test::Firm_Person: XStore {\n" +
                                "      employer: $this.firmName == $that.name\n" +
                                "   }")
        );

        test(
                String.format(
                        grammar,
                        "   test::Firm_Person: XStore {\n" +
                                "      employer: $this.firmName == $that.name,\n" +
                                "      employees: $this.name == $that.firmName\n" +
                                "   }")
        );
    }

    @Test
    public void testCrossStoreMultiMappingWithDiffMilestoningTypes() throws IOException
    {
        String grammar = org.apache.commons.io.IOUtils.resourceToString("/localCrossStoreJoinsWMilestoning.pure", StandardCharsets.UTF_8);
        String mapping =
                "\n###Mapping\n" +
                "Mapping test::crossPropertyMappingWithLocalProperties\n" +
                "(\n" +
                    "test::Firm[f]: Pure {\n" +
                    "      ~src test::Firm\n" +
                    "      name: $src.name,\n" +
                    "      addressName: $src.addressName\n" +
                    "   }\n" +
                    "\n" +
                    "*test::Person[p]: Pure {\n" +
                    "      ~src test::Person\n" +
                    "      +firmName: String[0..1] : '',\n" +
                    "      fullName: $src.fullName,\n" +
                    "      addressName: $src.addressName\n" +
                    "   }\n" +
                    "\n" +
                    "test::Person[p2]: Pure {\n" +
                    "      ~src test::Person\n" +
                    "      fullName: $src.fullName,\n" +
                    "      addressName: $src.addressName\n" +
                    "   }\n" +
                    "\n" +
                    "test::Person[p3]: Pure {\n" +
                    "      ~src test::Person\n" +
                    "      fullName: $src.fullName->substring(\n" +
                    "        0,\n" +
                    "        $src.fullName->indexOf(' ')\n" +
                    "      ),\n" +
                    "      addressName: $src.addressName\n" +
                    "   }\n\n%s\n";
        for (String milestoneType : Lists.immutable.of("<<temporal.bitemporal>>", "<<temporal.processingtemporal>>", "<<temporal.businesstemporal>>"))
        {
            String grammar_milestoned = String.format(grammar,
                    milestoneType,
                    milestoneType,
                    milestoneType,
                    milestoneType
            );
            grammar_milestoned = grammar_milestoned + mapping;
            test(
                    String.format(
                            grammar_milestoned,
                            "   test::Firm_Person: XStore {\n" +
                                    "      employer[p, f]: $this.firmName == $that.name\n" +
                                    "   }\n)"),
                    null,
                    Lists.mutable.with("COMPILATION warning at [97:7-50]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model.")
            );
            test(
                    String.format(
                            grammar_milestoned,
                            "   test::Firm_Person: XStore {\n" +
                                    "      employer[p, f]: $this.firmName == $that.name,\n" +
                                    "      employees[f, p]: $this.name == $that.firmName\n" +
                                    "   }\n)"),
                    null,
                    Lists.mutable.with(
                            "COMPILATION warning at [97:7-50]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model.",
                            "COMPILATION warning at [98:7-51]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model."
                    )
            );
            test(
                    String.format(
                            grammar_milestoned,
                            "   test::Firm_Person: XStore {\n" +
                                    "      employer: $this.firmName == $that.name\n" +
                                    "   }\n)")
            );
            test(
                    String.format(
                            grammar_milestoned,
                            "   test::Firm_Person: XStore {\n" +
                                    "      employer: $this.firmName == $that.name,\n" +
                                    "      employees: $this.name == $that.firmName\n" +
                                    "   }\n)")
            );
        }
    }

    @Test
    public void testCrossStoreMultiAssociationWithLocalProperties() throws IOException
    {
        String grammar = org.apache.commons.io.IOUtils.resourceToString("/localCrossStoreJoins.pure", StandardCharsets.UTF_8);
        String mapping =
                "   test::Person[p]: Pure {\n" +
                "      ~src test::Person\n" +
                "      +firmName: String[0..1] : '',\n" +
                "      fullName: $src.fullName,\n" +
                "      addressName: $src.addressName\n" +
                "   }\n" +
                "\n" +
                "   test::Firm[f]: Pure {\n" +
                "      ~src test::Firm\n" +
                "      name: $src.name,\n" +
                "      addressName: $src.addressName\n" +
                "   }\n" +
                "\n" +
                "\n" +
                "   test::Street[s]: Pure {\n" +
                "       ~src test::Street\n" +
                "       streetId: $src.streetId,\n" +
                "       +address: String[*] : ''\n" +
                "   }\n" +
                "\n" +
                "   test::Address[a]: Pure {\n" +
                "      ~src test::Address\n" +
                "      name: $src.name,\n" +
                "      streetName: $src.streetName,\n" +
                "      +streetId: String[1] : 'id'\n" +
                "   }" +
                "\n%s\n";
        grammar = String.format(grammar, mapping);
        test(
                String.format(
                        grammar,
                        "   test::Address_Street: XStore {\n" +
                                "      street[a, s]: $this.streetName == $that.streetId\n" +
                                "   }"),
                null,
                Lists.mutable.with("COMPILATION warning at [94:7-54]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model.")
        );
        test(
                String.format(
                        grammar,
                        "   test::Person_Address: XStore {\n" +
                                "      address[p, a]: $this.addressName == $that.name,\n" +
                                "      persons[a, p]: $this.name == $that.addressName\n" +
                                "   }"),
                null,
                Lists.mutable.with(
                        "COMPILATION warning at [94:7-52]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model.",
                        "COMPILATION warning at [95:7-52]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model."
                )
        );
        test(
                String.format(
                        grammar,
                        "   test::Person_Address: XStore {\n" +
                                "      address: $this.addressName == $that.name\n" +
                                "   }")
        );
        test(
                String.format(
                        grammar,
                        "   test::Person_Address: XStore {\n" +
                                "      address: $this.addressName == $that.name,\n" +
                                "      persons: $this.name == $that.addressName\n" +
                                "   }")
        );
        test(
                String.format(
                        grammar,
                        "   test::Address_Street: XStore {\n" +
                                "      street[a, s]: $this.streetName == $that.streetId,\n" +
                                "      addresses[s, a]: $this.streetId == $that.streetName\n" +
                                "   }"),
                null,
                Lists.mutable.with(
                        "COMPILATION warning at [94:7-54]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model.",
                        "COMPILATION warning at [95:7-57]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model."
                        )
        );
        test(
                String.format(
                        grammar,
                        "   test::Address_Street: XStore {\n" +
                                "      street: $this.streetName == $that.streetId\n" +
                                "   }")
        );
        test(
                String.format(
                        grammar,
                        "   test::Address_Street: XStore {\n" +
                                "      street: $this.streetName == $that.streetId,\n" +
                                "      addresses: $this.streetId == $that.streetName\n" +
                                "   }")
        );
    }

    @Test
    public void testCrossStoreMultiAssociationWithDiffMilestoningTypes() throws IOException
    {
        String grammar = org.apache.commons.io.IOUtils.resourceToString("/localCrossStoreJoinsWMilestoning.pure", StandardCharsets.UTF_8);
        String mapping =
                "\n###Mapping\n" +
                "Mapping test::crossPropertyMappingWithLocalProperties\n" +
                "(\n" +
                "   test::Person[p]: Pure {\n" +
                "      ~src test::Person\n" +
                "      +firmName: String[0..1] : '',\n" +
                "      fullName: $src.fullName,\n" +
                "      addressName: $src.addressName\n" +
                "   }\n" +
                "\n" +
                "   test::Firm[f]: Pure {\n" +
                "      ~src test::Firm\n" +
                "      name: $src.name,\n" +
                "      addressName: $src.addressName\n" +
                "   }\n" +
                "\n" +
                "\n" +
                "   test::Street[s]: Pure {\n" +
                "       ~src test::Street\n" +
                "       streetId: $src.streetId,\n" +
                "       +address: String[*] : ''\n" +
                "   }\n" +
                "\n" +
                "   test::Address[a]: Pure {\n" +
                "      ~src test::Address\n" +
                "      name: $src.name,\n" +
                "      streetName: $src.streetName,\n" +
                "      +streetId: String[1] : 'id'\n" +
                "   }" +
                "\n%s\n)\n";

        for (String milestoneType : Lists.immutable.of("<<temporal.bitemporal>>", "<<temporal.processingtemporal>>", "<<temporal.businesstemporal>>"))
        {
            String grammar_milestoned = String.format(grammar,
                    milestoneType,
                    milestoneType,
                    milestoneType,
                    milestoneType
            );
            grammar_milestoned = grammar_milestoned + mapping;
            test(
                    String.format(
                            grammar_milestoned,
                            "   test::Person_Address: XStore {\n" +
                                    "      address[p, a]: $this.addressName == $that.name\n" +
                                    "   }"),
                    null,
                    Lists.mutable.with("COMPILATION warning at [95:7-52]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model.")
            );
            test(
                    String.format(
                            grammar_milestoned,
                            "   test::Person_Address: XStore {\n" +
                                    "      address[p, a]: $this.addressName == $that.name,\n" +
                                    "      persons[a, p]: $this.name == $that.addressName\n" +
                                    "   }"),
                    null,
                    Lists.mutable.with(
                            "COMPILATION warning at [95:7-52]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model.",
                            "COMPILATION warning at [96:7-52]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model."
                            )
            );
            test(
                    String.format(
                            grammar_milestoned,
                            "   test::Person_Address: XStore {\n" +
                                    "      address: $this.addressName == $that.name\n" +
                                    "   }")
            );
            test(
                    String.format(
                            grammar_milestoned,
                            "   test::Address_Street: XStore {\n" +
                                    "      street: $this.streetName == $that.streetId\n" +
                                    "   }")
            );
            test(
                    String.format(
                            grammar_milestoned,
                            "   test::Address_Street: XStore {\n" +
                                    "      street: $this.streetName == $that.streetId\n" +
                                    "   }")
            );
            test(
                    String.format(
                            grammar_milestoned,
                            "   test::Person_Address: XStore {\n" +
                                    "      address: $this.addressName == $that.name,\n" +
                                    "      persons: $this.name == $that.addressName\n" +
                                    "   }")
            );
            test(
                    String.format(
                            grammar_milestoned,
                            "   test::Address_Street: XStore {\n" +
                                    "      addresses: $this.streetId == $that.streetName,\n" +
                                    "      street: $this.streetName == $that.streetId\n" +
                                    "   }")
            );
            test(
                    String.format(
                            grammar_milestoned,
                            "   test::Address_Street: XStore {\n" +
                                    "      street: $this.streetName == $that.streetId,\n" +
                                    "      addresses: $this.streetId == $that.streetName\n" +
                                    "   }")
            );
        }
    }

    @Test
    public void testCrossStoreMultiMappingWithIncludedMapping()
    {
        String grammar = "###Pure\n" +
                "Class %s test::Person\n" +
                "{\n" +
                "  fullName: String[1];\n" +
                "  firmName : String[0..1];\n" +
                "  addressName : String[0..1];\n" +
                "}\n" +
                "\n" +
                "Class %s test::Firm\n" +
                "{\n" +
                "  name: String[1];\n" +
                "  addressName : String[0..1];\n" +
                "}\n" +
                "\n" +
                "Class %s test::Address\n" +
                "{\n" +
                "  name: String[1];\n" +
                "  streetName: String[0..1];\n" +
                "}\n" +
                "\n" +
                "Class %s test::Street\n" +
                "{\n" +
                "  streetId: String[1];\n" +
                "}\n" +
                "Association test::Person_Address\n" +
                "{\n" +
                "  persons: test::Person[*];\n" +
                "  address: test::Address[0..1];\n" +
                "}\n" +
                "Association test::Address_Street\n" +
                "{\n" +
                "  addresses: test::Address[*];\n" +
                "  street: test::Street[0..1];\n" +
                "}\n";
        String base_mapping =
                "\n###Mapping\n" +
                "Mapping test::crossPropertyMappingWithLocalProperties\n" +
                "(\n" +
                "   test::Address[a]: Pure {\n" +
                "      ~src test::Address\n" +
                "      name: $src.name,\n" +
                "      streetName: $src.streetName,\n" +
                "      +streetId: String[1] : 'id'\n" +
                "   }" +
                "\n" +
                "   test::Person[p]: Pure {\n" +
                "      ~src test::Person\n" +
                "      fullName: $src.fullName\n" +
                "   }\n" +
                ")\n";
        String second_mapping =
                "\n###Mapping\n" +
                "Mapping test::crossPropertyMappingIncludes\n" +
                "(\n" +
                "   include test::crossPropertyMappingWithLocalProperties\n" +
                "   test::Firm[f]: Pure {\n" +
                "      ~src test::Firm\n" +
                "      name: $src.name,\n" +
                "      addressName: $src.addressName\n" +
                "   }\n" +
                "\n" +
                "   *test::Person[p2]: Pure {\n" +
                "      ~src test::Person\n" +
                "      +firmName: String[0..1] : '',\n" +
                "      fullName: $src.fullName,\n" +
                "      addressName: $src.addressName\n" +
                "   }\n" +
                "\n" +
                "   test::Person[p3]: Pure {\n" +
                "      ~src test::Person\n" +
                "      fullName: $src.fullName->substring(\n" +
                "        0,\n" +
                "        $src.fullName->indexOf(' ')\n" +
                "      ),\n" +
                "      addressName: $src.addressName\n" +
                "   }" +
                "\n" +
                "   test::Street[s]: Pure {\n" +
                "       ~src test::Street\n" +
                "       streetId: $src.streetId,\n" +
                "       +address: String[*] : ''\n" +
                "   }\n";

        for (String milestoneType : Lists.immutable.of("", "<<temporal.bitemporal>>", "<<temporal.processingtemporal>>", "<<temporal.businesstemporal>>"))
        {
            String grammar_milestoned = String.format(grammar,
                    milestoneType,
                    milestoneType,
                    milestoneType,
                    milestoneType
            );
            grammar_milestoned = grammar_milestoned + base_mapping + second_mapping;

            test(grammar_milestoned +
                            "   test::Person_Address: XStore {\n" +
                            "      address[p, a]: $this.addressName == $that.name\n" +
                            "   }\n)\n",
                    null,
                    Lists.mutable.with("COMPILATION warning at [82:7-52]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model.")
            );
            test(grammar_milestoned +
                            "   test::Person_Address: XStore {\n" +
                                    "      address[p, a]: $this.addressName == $that.name,\n" +
                                    "      persons[a, p]: $this.name == $that.addressName\n" +
                                    "   }\n)\n",
                    null,
                    Lists.mutable.with(
                            "COMPILATION warning at [82:7-52]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model.",
                            "COMPILATION warning at [83:7-52]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model."
                            )
            );
            test(grammar_milestoned +
                            "   test::Person_Address: XStore {\n" +
                                    "      address: $this.addressName == $that.name\n" +
                                    "   }\n)\n"
            );
            test(grammar_milestoned +
                    "   test::Person_Address: XStore {\n" +
                    "      address: $this.addressName == $that.name,\n" +
                    "      persons: $this.name == $that.addressName\n" +
                    "   }\n)\n"
            );
            test(grammar_milestoned +
                            "   test::Address_Street: XStore {\n" +
                                    "      street[a, s]: $this.streetName == $that.streetId,\n" +
                                    "      addresses[s, a]: $this.streetId == $that.streetName\n" +
                                    "   }\n)\n",
                    null,
                    Lists.mutable.with(
                            "COMPILATION warning at [82:7-54]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model.",
                            "COMPILATION warning at [83:7-57]: XStore specified with reference to mapping IDs is discouraged; most use cases do not require to mapping IDs in XStore grammar. Specifying mapping ids can lead to unnecessary dependencies on physical data model."
                            )
            );
            test(grammar_milestoned +
                            "   test::Address_Street: XStore {\n" +
                                    "      street: $this.streetName == $that.streetId\n" +
                                    "   }\n)\n"
            );
            test(grammar_milestoned +
                    "   test::Address_Street: XStore {\n" +
                    "      street: $this.streetName == $that.streetId,\n" +
                    "      addresses: $this.streetId == $that.streetName\n" +
                    "   }\n)\n"
            );
        }
    }

    @Test
    public void testXStoreAssociationIds() throws IOException
    {
        String model = org.apache.commons.io.IOUtils.resourceToString("/localCrossStoreJoins.pure", StandardCharsets.UTF_8);
        String mapping =
                "   test::Firm[f]: Pure {\n" +
                "      ~src test::Firm\n" +
                "      name: $src.name,\n" +
                "      addressName: $src.addressName\n" +
                "   }\n" +
                "\n" +
                "   *test::Person[p]: Pure {\n" +
                "      ~src test::Person\n" +
                "      +firmName: String[0..1] : '',\n" +
                "      fullName: $src.fullName,\n" +
                "      addressName: $src.addressName\n" +
                "   }\n" +
                "\n%s\n";
        
        String modelAndMapping = String.format(model, mapping);
        String xStoreAssociation1 = 
                "   test::Firm_Person: XStore {\n" +
                "      employer: $this.firmName == $that.name\n" +
                "   }";
        Pair<PureModelContextData, PureModel> pmcdAndModel1 = test(String.format(modelAndMapping, xStoreAssociation1));
        RichIterable<? extends AssociationImplementation> m1 = pmcdAndModel1.getTwo().getMapping("test::crossPropertyMappingWithLocalProperties")._associationMappings();
        assertEquals(1, m1.size());
        assertTrue(m1.getOnly() instanceof XStoreAssociationImplementation);
        assertEquals("test_Firm_Person", m1.getOnly()._id());

        String xStoreAssociation2 = 
                "   test::Firm_Person[fp]: XStore {\n" +
                "      employer: $this.firmName == $that.name,\n" +
                "      employees: $this.name == $that.firmName\n" +
                "   }";
        Pair<PureModelContextData, PureModel> pmcdAndModel2 = test(String.format(modelAndMapping, xStoreAssociation2));
        RichIterable<? extends AssociationImplementation> m2 = pmcdAndModel2.getTwo().getMapping("test::crossPropertyMappingWithLocalProperties")._associationMappings();
        assertEquals(1, m2.size());
        assertTrue(m2.getOnly() instanceof XStoreAssociationImplementation);
        assertEquals("fp", m2.getOnly()._id());
    }

    @Test
    public void testOperationWithSubtype()
    {
        String model = "###Pure\n" +
                "Class example::Person\n" +
                "{\n" +
                "  firstName:String[0..1];\n" +
                "  lastName: String[0..1];\n" +
                "}\n" +
                "\n" +
                "Class example::_S_PersonA extends example::_S_Person\n" +
                "{\n" +
                "   aName    : String[1];\n" +
                "}\n" +
                "\n" +
                "Class example::_S_PersonB extends example::_S_Person\n" +
                "{\n" +
                "   bName    : String[1];\n" +
                "}\n" +
                "\n" +
                "\n" +
                "Class example::_S_Person\n" +
                "{\n" +
                "   fullName      : String[1];\n" +
                "}\n" +
                "\n" +
                "\n" +
                "Class example::_S_Cat\n" +
                "{\n" +
                "   fullName      : String[1];\n" +
                "}\n" +
                "\n" +
                "\n" +
                "Class example::_S_Firm\n" +
                "{\n" +
                "  name:String[1];\n" +
                "  sourceEmployees:example::_S_Person[*];\n" +
                "  sourceEmployeesA:example::_S_PersonA[*];\n" +

                "}\n" +
                "\n" +
                "Class example::Firm\n" +
                "{\n" +
                "\n" +
                "  legalName:String[1];\n" +
                "  employees:example::Person[*];\n" +
                "}\n";

        test(model + "\n###Mapping\n" +
                "Mapping example::MappingwithNill\n" +
                "   (\n" +
                " example::Firm : Pure\n" +
                "            {\n" +
                "               ~src example::_S_Firm\n" +
                "\n" +
                "               legalName        : $src.name,\n" +
                "               employees     : []\n" +
                "            }\n" +
                "\n" +
                "   example::Person  : Pure\n" +
                "   {\n" +
                "      ~src example::_S_PersonA\n" +
                "     ~filter $src.fullName  == 'A1 Person'\n" +
                "      firstName : $src.fullName->substring(0, $src.fullName->indexOf(' ')) + $src.aName,\n" +
                "      lastName : $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length())\n" +
                "\n" +
                "   }\n" +
                "\n" +

                "\n" +

                ")\n");

        test(model + "\n###Mapping\n" +
                "Mapping example::MappingwithSubtype\n" +
                "   (\n" +
                " example::Firm : Pure\n" +
                "            {\n" +
                "               ~src example::_S_Firm\n" +
                "\n" +
                "               legalName        : $src.name,\n" +
                "               employees     : $src.sourceEmployeesA\n" +
                "            }\n" +
                "\n" +

                "   example::Person  : Pure\n" +
                "   {\n" +
                "      ~src example::_S_Person\n" +
                "     ~filter $src.fullName  == 'A1 Person'\n" +
                "      firstName : $src.fullName->substring(0, $src.fullName->indexOf(' ')) + $src->cast(@example::_S_PersonA).aName,\n" +
                "      lastName : $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length())\n" +
                "\n" +
                "   }\n" +
                "\n" +

                "\n" +

                ")\n");

        test(model + "\n###Mapping\n" +
                "Mapping example::UnionOnSubTypeinclude\n" +
                "   (\n" +
                " example::Firm : Pure\n" +
                "            {\n" +
                "               ~src example::_S_Firm\n" +
                "\n" +
                "               legalName        : $src.name,\n" +
                "               employees[personUnion]     : $src.sourceEmployees\n" +
                "            }\n" +
                "\n" +
                "   *example::Person[personUnion] : Operation {\n" +
                "      meta::pure::router::operations::union_OperationSetImplementation_1__SetImplementation_MANY_(A1,Cat)\n" +
                "   }\n" +
                "   example::Person[A1]  : Pure\n" +
                "   {\n" +
                "      ~src example::_S_PersonA\n" +
                "     ~filter $src.fullName  == 'A1 Person'\n" +
                "      firstName : $src.fullName->substring(0, $src.fullName->indexOf(' ')) + $src.aName,\n" +
                "      lastName : $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length())\n" +
                "\n" +
                "   }\n" +
                "\n" +
                "\n" +
                "     example::Person[Cat]  : Pure\n" +
                "   {\n" +
                "      ~src example::_S_Cat\n" +
                "      firstName : $src.fullName->substring(0, $src.fullName->indexOf(' ')),\n" +
                "      lastName : $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length())\n" +
                "\n" +
                "   }\n" +
                "\n" +
                ")\n", "COMPILATION error at [53:50-64]: Error in class mapping 'example::UnionOnSubTypeinclude' for property 'employees' - Type error: 'example::_S_Person' is not in the class hierarchy of 'example::_S_Cat'");

        test(model +

                "\n###Mapping\n" +
                "Mapping example::UnionOnSubType\n" +
                "   (\n" +
                "include example::UnionOnSubTypeinclude " +
                "example::Firm : Pure\n" +
                "            {\n" +
                "               ~src example::_S_Firm\n" +
                "\n" +
                "               legalName        : $src.name,\n" +
                "               employees[personUnion]     : $src.sourceEmployees\n" +
                "            })\n" +


                "Mapping example::UnionOnSubTypeinclude\n" +
                "   (\n" +
                "   *example::Person[personUnion] : Operation {\n" +
                "      meta::pure::router::operations::union_OperationSetImplementation_1__SetImplementation_MANY_(A1,Cat)\n" +
                "   }\n" +
                "   example::Person[A1]  : Pure\n" +
                "   {\n" +
                "      ~src example::_S_PersonA\n" +
                "     ~filter $src.fullName  == 'A1 Person'\n" +
                "      firstName : $src.fullName->substring(0, $src.fullName->indexOf(' ')) + $src.aName,\n" +
                "      lastName : $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length())\n" +
                "\n" +
                "   }\n" +
                "\n" +
                "\n" +
                "     example::Person[Cat]  : Pure\n" +
                "   {\n" +
                "      ~src example::_S_Cat\n" +
                "      firstName : $src.fullName->substring(0, $src.fullName->indexOf(' ')),\n" +
                "      lastName : $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length())\n" +
                "\n" +
                "   }\n" +
                "\n" +
                ")\n", "COMPILATION error at [53:50-64]: Error in class mapping 'example::UnionOnSubType' for property 'employees' - Type error: 'example::_S_Person' is not in the class hierarchy of 'example::_S_Cat'");


        test(model + "\n###Mapping\n" +
                "Mapping example::UnionOnSubTypeinclude\n" +
                "   (\n" +
                " example::Firm : Pure\n" +
                "            {\n" +
                "               ~src example::_S_Firm\n" +
                "\n" +
                "               legalName        : $src.name,\n" +
                "               employees[personUnion]     : $src.sourceEmployees\n" +
                "            }\n" +
                "\n" +
                "   *example::Person[personUnion] : Operation {\n" +
                "      meta::pure::router::operations::union_OperationSetImplementation_1__SetImplementation_MANY_(R,A1,B)\n" +
                "   }\n" +
                "   example::Person[R]  : Pure\n" +
                "   {\n" +
                "      ~src example::_S_Person\n" +
                "      firstName : $src.fullName->substring(0, $src.fullName->indexOf(' '))+' Super',\n" +
                "      lastName : $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length())\n" +
                "\n" +
                "   }" +
                "   example::Person[A1]  : Pure\n" +
                "   {\n" +
                "      ~src example::_S_PersonA\n" +
                "     ~filter $src.fullName  == 'A1 Person'\n" +
                "      firstName : $src.fullName->substring(0, $src.fullName->indexOf(' ')) + $src.aName,\n" +
                "      lastName : $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length())\n" +
                "\n" +
                "   }\n" +
                "\n" +

                "\n" +
                "    example::Person[B]  : Pure\n" +
                "   {\n" +
                "      ~src example::_S_PersonB\n" +
                "      firstName : $src.fullName->substring(0, $src.fullName->indexOf(' ')) + $src.bName,\n" +
                "      lastName : $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length())\n" +
                "\n" +
                "   }\n" +
                ")\n");

        test(model + "\n###Mapping\n" +
                "Mapping example::UnionOnSubTypeinclude\n" +
                "   (\n" +
                "   *example::Person[personUnion] : Operation {\n" +
                "      meta::pure::router::operations::union_OperationSetImplementation_1__SetImplementation_MANY_(R,A1,B)\n" +
                "   }\n" +

                " example::Firm : Pure\n" +
                "            {\n" +
                "               ~src example::_S_Firm\n" +
                "\n" +
                "               legalName        : $src.name,\n" +
                "               employees[personUnion]     : $src.sourceEmployees\n" +
                "            }\n" +
                "\n" +
                "   example::Person[R]  : Pure\n" +
                "   {\n" +
                "      ~src example::_S_Person\n" +
                "      firstName : $src.fullName->substring(0, $src.fullName->indexOf(' '))+' Super',\n" +
                "      lastName : $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length())\n" +
                "\n" +
                "   }" +

                "   example::Person[A1]  : Pure\n" +
                "   {\n" +
                "      ~src example::_S_PersonA\n" +
                "     ~filter $src.fullName  == 'A1 Person'\n" +
                "      firstName : $src.fullName->substring(0, $src.fullName->indexOf(' ')) + $src.aName,\n" +
                "      lastName : $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length())\n" +
                "\n" +
                "   }\n" +
                "\n" +

                "\n" +
                "    example::Person[B]  : Pure\n" +
                "   {\n" +
                "      ~src example::_S_PersonB\n" +
                "      firstName : $src.fullName->substring(0, $src.fullName->indexOf(' ')) + $src.bName,\n" +
                "      lastName : $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length())\n" +
                "\n" +
                "   }\n" +
                ")\n");


        test(model + "\n###Mapping\n" +
                "Mapping example::UnionOnSubTypeinclude\n" +
                "   (\n" +
                "   *example::Person[personUnion] : Operation {\n" +
                "      meta::pure::router::operations::union_OperationSetImplementation_1__SetImplementation_MANY_(A1,Cat)\n" +
                "   }\n" +

                " example::Firm : Pure\n" +
                "            {\n" +
                "               ~src example::_S_Firm\n" +
                "\n" +
                "               legalName        : $src.name,\n" +
                "               employees[personUnion]     : $src.sourceEmployees\n" +
                "            }\n" +
                "\n" +

                "   example::Person[A1]  : Pure\n" +
                "   {\n" +
                "      ~src example::_S_PersonA\n" +
                "     ~filter $src.fullName  == 'A1 Person'\n" +
                "      firstName : $src.fullName->substring(0, $src.fullName->indexOf(' ')) + $src.aName,\n" +
                "      lastName : $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length())\n" +
                "\n" +
                "   }\n" +
                "\n" +
                "\n" +
                "     example::Person[Cat]  : Pure\n" +
                "   {\n" +
                "      ~src example::_S_Cat\n" +
                "      firstName : $src.fullName->substring(0, $src.fullName->indexOf(' ')) ,\n" +
                "      lastName : $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length())\n" +
                "\n" +
                "   }\n" +
                "\n" +
                ")\n", "COMPILATION error at [56:50-64]: Error in class mapping 'example::UnionOnSubTypeinclude' for property 'employees' - Type error: 'example::_S_Person' is not in the class hierarchy of 'example::_S_Cat'");
    }

    @Test
    public void testComplexPropertyMappedToComplexSourceWithoutClassMapping()
    {
        test("###Pure\n" +
                "Class test::dest::Person\n" +
                "{\n" +
                "   firstName: String[1];\n" +
                "   lastName: String[1];\n" +
                "   firm: test::shared::Firm[1];\n" +
                "}\n" +
                "Class test::src::Person\n" +
                "{\n" +
                "   fullName: String[1];\n" +
                "   firm: test::shared::Firm[1];\n" +
                "}\n" +
                "Class test::shared::Firm\n" +
                "{\n" +
                "   id: String[1];\n" +
                "}\n" +
                "\n" +
                "###Mapping\n" +
                "Mapping test::Mapping\n" +
                "(\n" +
                "  *test::dest::Person: Pure\n" +
                "  {\n" +
                "    ~src test::src::Person\n" +
                "    firstName: $src.fullName->substring(0, $src.fullName->indexOf(' ')),\n" +
                "    lastName: $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length()),\n" +
                "    firm: $src.firm\n" +
                "  }\n" +
                ")\n");

        test("###Pure\n" +
                "Class test::dest::Person\n" +
                "{\n" +
                "   firstName: String[1];\n" +
                "   lastName: String[1];\n" +
                "   firm: test::shared::Firm[1];\n" +
                "}\n" +
                "Class test::src::Person\n" +
                "{\n" +
                "   fullName: String[1];\n" +
                "   firm: test::shared::BigFirm[1];\n" +
                "}\n" +
                "Class test::shared::Firm\n" +
                "{\n" +
                "   id: String[1];\n" +
                "}\n" +
                "Class test::shared::BigFirm extends test::shared::Firm\n" +
                "{\n" +
                "   size: Integer[1];\n" +
                "}\n" +
                "\n" +
                "###Mapping\n" +
                "Mapping test::Mapping\n" +
                "(\n" +
                "  *test::dest::Person: Pure\n" +
                "  {\n" +
                "    ~src test::src::Person\n" +
                "    firstName: $src.fullName->substring(0, $src.fullName->indexOf(' ')),\n" +
                "    lastName: $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length()),\n" +
                "    firm: $src.firm\n" +
                "  }\n" +
                ")\n");

        test("###Pure\n" +
                "Class test::dest::Person\n" +
                "{\n" +
                "   firstName: String[1];\n" +
                "   lastName: String[1];\n" +
                "   firm: test::shared::Firm[1];\n" +
                "}\n" +
                "Class test::src::Person\n" +
                "{\n" +
                "   fullName: String[1];\n" +
                "   firm: test::shared::Corporation[1];\n" +
                "}\n" +
                "Class test::shared::Firm\n" +
                "{\n" +
                "   id: String[1];\n" +
                "}\n" +
                "Class test::shared::BigFirm extends test::shared::Firm\n" +
                "{\n" +
                "   size: Integer[1];\n" +
                "}\n" +
                "Class test::shared::Corporation extends test::shared::BigFirm\n" +
                "{\n" +
                "   legalName: Integer[1];\n" +
                "}\n" +
                "\n" +
                "###Mapping\n" +
                "Mapping test::Mapping\n" +
                "(\n" +
                "  *test::dest::Person: Pure\n" +
                "  {\n" +
                "    ~src test::src::Person\n" +
                "    firstName: $src.fullName->substring(0, $src.fullName->indexOf(' ')),\n" +
                "    lastName: $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length()),\n" +
                "    firm: $src.firm\n" +
                "  }\n" +
                ")\n");

        test("###Pure\n" +
                "Class test::dest::Person\n" +
                "{\n" +
                "   firstName: String[1];\n" +
                "   lastName: String[1];\n" +
                "   firm: test::shared::BigFirm[1];\n" +
                "}\n" +
                "Class test::src::Person\n" +
                "{\n" +
                "   fullName: String[1];\n" +
                "   firm: test::shared::Corporation[1];\n" +
                "}\n" +
                "Class test::shared::Firm\n" +
                "{\n" +
                "   id: String[1];\n" +
                "}\n" +
                "Class test::shared::BigFirm extends test::shared::Firm\n" +
                "{\n" +
                "   size: Integer[1];\n" +
                "}\n" +
                "Class test::shared::Corporation extends test::shared::BigFirm\n" +
                "{\n" +
                "   legalName: Integer[1];\n" +
                "}\n" +
                "\n" +
                "###Mapping\n" +
                "Mapping test::Mapping\n" +
                "(\n" +
                "  *test::dest::Person: Pure\n" +
                "  {\n" +
                "    ~src test::src::Person\n" +
                "    firstName: $src.fullName->substring(0, $src.fullName->indexOf(' ')),\n" +
                "    lastName: $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length()),\n" +
                "    firm: $src.firm\n" +
                "  }\n" +
                ")\n");

        test("###Pure\n" +
                "Class test::dest::Person\n" +
                "{\n" +
                "   firstName: String[1];\n" +
                "   lastName: String[1];\n" +
                "   firm: test::shared::Firm[1];\n" +
                "}\n" +
                "Class test::src::Person\n" +
                "{\n" +
                "   fullName: String[1];\n" +
                "   firm: test::shared::Firm[*];\n" +
                "}\n" +
                "Class test::shared::Firm\n" +
                "{\n" +
                "   id: String[1];\n" +
                "}\n" +
                "\n" +
                "###Mapping\n" +
                "Mapping test::Mapping\n" +
                "(\n" +
                "  *test::dest::Person: Pure\n" +
                "  {\n" +
                "    ~src test::src::Person\n" +
                "    firstName: $src.fullName->substring(0, $src.fullName->indexOf(' ')),\n" +
                "    lastName: $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length()),\n" +
                "    firm: $src.firm\n" +
                "  }\n" +
                ")\n", "COMPILATION error at [26:16-19]: Error in class mapping 'test::Mapping' for property 'firm' - Multiplicity error: [1] doesn't subsume [*]");

        test("###Pure\n" +
                "Class test::dest::Person\n" +
                "{\n" +
                "   firstName: String[1];\n" +
                "   lastName: String[1];\n" +
                "   firm: test::shared::Firm[*];\n" +
                "}\n" +
                "Class test::src::Person\n" +
                "{\n" +
                "   fullName: String[1];\n" +
                "   firm: test::shared::Firm[1];\n" +
                "}\n" +
                "Class test::shared::Firm\n" +
                "{\n" +
                "   id: String[1];\n" +
                "}\n" +
                "\n" +
                "###Mapping\n" +
                "Mapping test::Mapping\n" +
                "(\n" +
                "  *test::dest::Person: Pure\n" +
                "  {\n" +
                "    ~src test::src::Person\n" +
                "    firstName: $src.fullName->substring(0, $src.fullName->indexOf(' ')),\n" +
                "    lastName: $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length()),\n" +
                "    firm: $src.firm\n" +
                "  }\n" +
                ")\n");

        test("###Pure\n" +
                "Class test::dest::Person\n" +
                "{\n" +
                "   firstName: String[1];\n" +
                "   lastName: String[1];\n" +
                "   firm: test::shared::Firm[*];\n" +
                "}\n" +
                "Class test::src::Person\n" +
                "{\n" +
                "   fullName: String[1];\n" +
                "   firm: test::shared::Firm[*];\n" +
                "}\n" +
                "Class test::shared::Firm\n" +
                "{\n" +
                "   id: String[1];\n" +
                "}\n" +
                "\n" +
                "###Mapping\n" +
                "Mapping test::Mapping\n" +
                "(\n" +
                "  *test::dest::Person: Pure\n" +
                "  {\n" +
                "    ~src test::src::Person\n" +
                "    firstName: $src.fullName->substring(0, $src.fullName->indexOf(' ')),\n" +
                "    lastName: $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length()),\n" +
                "    firm: $src.firm\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testMappingTestSuite()
    {
        test("###Pure\n" +
                "Class test::model\n" +
                "{\n" +
                "    name: String[1];\n" +
                "    id: String[1];\n" +
                "}\n" +
                "\n" +
                "Class test::changedModel{    name: String[1];    id: Integer[1];}\n" +
                "###Data\n" +
                "Data test::data::MyData\n" +
                "{\n" +
                "  ExternalFormat\n" +
                "  #{\n" +
                "    contentType: 'application/json';\n" +
                "    data: '{\"name\":\"john doe\",\"id\":\"77\"}';\n" +
                "  }#\n" +
                "}\n" +
                "\n" +
                "###Mapping\n" +
                "Mapping test::modelToModelMapping\n" +
                "(\n" +
                "    *test::changedModel: Pure\n" +
                "{\n" +
                "    ~src test::model\n" +
                "    name: $src.name,\n" +
                "    id: $src.id->parseInteger()\n" +
                "}\n" +
                "  testSuites:\n" +
                "  [\n" +
                "    testSuite1:\n" +
                "    {\n" +
                "      function: |test::changedModel.all()->graphFetch(#{test::changedModel{id,name}}#)->serialize(#{test::changedModel{id,name}}#);\n" +
                "      tests:\n" +
                "      [\n" +
                "        test1:\n" +
                "        {\n" +
                "          data:\n" +
                "          [\n" +
                "            ModelStore: ModelStore\n" +
                "            #{\n" +
                "               test::model:\n" +
                "                Reference \n" +
                "                #{ \n" +
                "                  test::data::MyData\n" +
                "                }#\n" +
                "            }#\n" +
                "          ];\n" +
                "          asserts:\n" +
                "          [\n" +
                "            assert1:\n" +
                "              EqualToJson\n" +
                "              #{\n" +
                "                expected : \n" +
                "                  ExternalFormat\n" +
                "                  #{\n" +
                "                    contentType: 'application/json';\n" +
                "                    data: '{}';\n" +
                "                  }#;\n" +
                "              }#\n" +
                "          ];\n" +
                "        }\n" +
                "      ];\n" +
                "    }\n" +
                "  ]\n" +
                ")\n" +
                "\n");

        test("###Pure\n" +
                "Class test::model\n" +
                "{\n" +
                "    name: String[1];\n" +
                "    id: String[1];\n" +
                "}\n" +
                "\n" +
                "Class test::changedModel{    name: String[1];    id: Integer[1];}\n" +
                "###Data\n" +
                "Data test::data::MyData\n" +
                "{\n" +
                "  ExternalFormat\n" +
                "  #{\n" +
                "    contentType: 'application/json';\n" +
                "    data: '{\"name\":\"john doe\",\"id\":\"77\"}';\n" +
                "  }#\n" +
                "}\n" +
                "\n" +
                "###Mapping\n" +
                "Mapping test::modelToModelMapping\n" +
                "(\n" +
                "    *test::changedModel: Pure\n" +
                "{\n" +
                "    ~src test::model\n" +
                "    name: $src.name,\n" +
                "    id: $src.id->parseInteger()\n" +
                "}\n" +
                "  testSuites:\n" +
                "  [\n" +
                "    testSuite1:\n" +
                "    {\n" +
                "      function: |test::changedModel.all();\n" +
                "      tests:\n" +
                "      [];\n" +
                "    }\n" +
                "  ]\n" +
                ")\n" +
                "\n",
                "COMPILATION error at [30:5-35:5]: TestSuites should have at least 1 test");
        test("###Pure\n" +
                "Class test::model\n" +
                "{\n" +
                "    name: String[1];\n" +
                "    id: String[1];\n" +
                "}\n" +
                "\n" +
                "Class test::changedModel{    name: String[1];    id: Integer[1];}\n" +
                "###Data\n" +
                "Data test::data::MyData\n" +
                "{\n" +
                "  ExternalFormat\n" +
                "  #{\n" +
                "    contentType: 'application/json';\n" +
                "    data: '{\"name\":\"john doe\",\"id\":\"77\"}';\n" +
                "  }#\n" +
                "}\n" +
                "\n" +
                "###Mapping\n" +
                "Mapping test::modelToModelMapping\n" +
                "(\n" +
                "    *test::changedModel: Pure\n" +
                "{\n" +
                "    ~src test::model\n" +
                "    name: $src.name,\n" +
                "    id: $src.id->parseInteger()\n" +
                "}\n" +
                "  testSuites:\n" +
                "  [\n" +
                "    testSuite1:\n" +
                "    {\n" +
                "      function: |test::changedModel.all()->graphFetch(#{test::changedModel{id,name}}#)->serialize(#{test::changedModel{id,name}}#);\n" +
                "      tests:\n" +
                "      [\n" +
                "        test1:\n" +
                "        {\n" +
                "          data:\n" +
                "          [\n" +
                "            ModelStore: ModelStore\n" +
                "            #{\n" +
                "               test::model:\n" +
                "                Reference \n" +
                "                #{ \n" +
                "                  test::data::MyData\n" +
                "                }#\n" +
                "            }#\n" +
                "          ];\n" +
                "          asserts:\n" +
                "          [\n" +
                "            assert1:\n" +
                "              EqualToJson\n" +
                "              #{\n" +
                "                expected : \n" +
                "                  ExternalFormat\n" +
                "                  #{\n" +
                "                    contentType: 'application/json';\n" +
                "                    data: '{}';\n" +
                "                  }#;\n" +
                "              }#,\n" +
                "            assert2:\n" +
                "              EqualToJson\n" +
                "              #{\n" +
                "                expected : \n" +
                "                  ExternalFormat\n" +
                "                  #{\n" +
                "                    contentType: 'application/json';\n" +
                "                    data: '{}';\n" +
                "                  }#;\n" +
                "              }#\n" +
                "          ];\n" +
                "        }\n" +
                "      ];\n" +
                "    }\n" +
                "  ]\n" +
                ")\n" +
                "\n", "COMPILATION error at [35:9-71:9]: Mapping Tests can only have one assertion");

    }

    @Test
    public void testMappingSuiteDataReference()
    {
        test("###Data\n" +
                "Data model::PersonData\n" +
                "{\n" +
                "  ExternalFormat\n" +
                "  #{\n" +
                "    contentType: 'application/json';\n" +
                "    data: '';\n" +
                "  }#\n" +
                "}\n" +
                "\n" +
                "Data model::ModelStoreRef\n" +
                "{\n" +
                "  ModelStore\n" +
                "  #{\n" +
                "    model::Person:\n" +
                "      Reference\n" +
                "      #{\n" +
                "        model::PersonData\n" +
                "      }#\n" +
                "  }#\n" +
                "}\n" +
                "\n" +
                "\n" +
                "###Pure\n" +
                "Class model::Person\n" +
                "{\n" +
                "  firstName: String[1];\n" +
                "  lastName: String[1];\n" +
                "}\n" +
                "\n" +
                "Class model::TargetPerson\n" +
                "{\n" +
                "  fullName: String[1];\n" +
                "}\n" +
                "\n" +
                "\n" +
                "###Mapping\n" +
                "Mapping model::M2MSimpleMapping\n" +
                "(\n" +
                "  *model::TargetPerson: Pure\n" +
                "  {\n" +
                "    ~src model::Person\n" +
                "    fullName: $src.firstName + ' ' + $src.lastName\n" +
                "  }\n" +
                "\n" +
                "  testSuites:\n" +
                "  [\n" +
                "    graphFetchSuite:\n" +
                "    {\n" +
                "      function: |model::TargetPerson.all()->graphFetch(\n" +
                "  #{\n" +
                "    model::TargetPerson{\n" +
                "      fullName\n" +
                "    }\n" +
                "  }#\n" +
                ")->serialize(\n" +
                "  #{\n" +
                "    model::TargetPerson{\n" +
                "      fullName\n" +
                "    }\n" +
                "  }#\n" +
                ");\n" +
                "      tests:\n" +
                "      [\n" +
                "        dataReferenceOnPerson:\n" +
                "        {\n" +
                "          data:\n" +
                "          [\n" +
                "            ModelStore:\n" +
                "              ModelStore\n" +
                "              #{\n" +
                "                model::Person:\n" +
                "                  Reference\n" +
                "                  #{\n" +
                "                    model::PersonData\n" +
                "                  }#\n" +
                "              }#\n" +
                "          ];\n" +
                "          asserts:\n" +
                "          [\n" +
                "            expectedAssertion:\n" +
                "              EqualToJson\n" +
                "              #{\n" +
                "                expected:\n" +
                "                  ExternalFormat\n" +
                "                  #{\n" +
                "                    contentType: 'application/json';\n" +
                "                    data: '';\n" +
                "                  }#;\n" +
                "              }#\n" +
                "          ];\n" +
                "        },\n" +
                "        dataReference:\n" +
                "        {\n" +
                "          data:\n" +
                "          [\n" +
                "            ModelStore:\n" +
                "              Reference\n" +
                "              #{\n" +
                "                model::ModelStoreRef\n" +
                "              }#\n" +
                "          ];\n" +
                "          asserts:\n" +
                "          [\n" +
                "            expectedAssertion:\n" +
                "              EqualToJson\n" +
                "              #{\n" +
                "                expected:\n" +
                "                  ExternalFormat\n" +
                "                  #{\n" +
                "                    contentType: 'application/json';\n" +
                "                    data: '';\n" +
                "                  }#;\n" +
                "              }#\n" +
                "          ];\n" +
                "        }\n" +
                "      ];\n" +
                "    }\n" +
                "  ]\n" +
                ")\n");
    }

    public static final String RELATION_MAPPING_PURE_SOURCE = "###Pure\n" +
            "Class my::Person\n" +
            "{\n" +
            "  firstName: String[1];\n" +
            "  age: Integer[1];\n" +
            "  firmId: Integer[1];\n" +
            "  address: my::Address[1];\n" +
            "}\n" +
            "\n" +
            "Class my::Firm\n" +
            "{\n" +
            "  id: Integer[1];\n" +
            "  legalName: String[1];\n" +
            "  clientNames: String[*];\n" +
            "}\n" +
            "\n" +
            "Class my::Address\n" +
            "{\n" +
            "  city: String[1];\n" +
            "}\n" +
            "\n" +
            "Association my::Person_Firm\n" +
            "{\n" +
            "  employees: my::Person[*];\n" +
            "  firm: my::Firm[1];\n" +
            "}\n" +
            // Columns carry explicit `[1]` multiplicities — the post-RFPM validator
            // requires the property multiplicity to subsume the lambda body multiplicity,
            // and an unannotated column type defaults to `[0..1]`, which would clash with
            // the `[1]` properties above.  This mirrors legend-pure's RelationMappingShared.
            "function my::personFunction():meta::pure::metamodel::relation::Relation<Any>[1]\n" +
            "{\n" +
            "  1->cast(@meta::pure::metamodel::relation::Relation<(FIRSTNAME:String[1], AGE:Integer[1], FIRMID:Integer[1], CITY:String[1])>);\n" +
            "}\n";

    public void testRelationMapping(String grammar)
    {
        test(RELATION_MAPPING_PURE_SOURCE + grammar);
    }
    
    public void testRelationMapping(String grammar, String expectedErrorMsg)
    {
        test(RELATION_MAPPING_PURE_SOURCE + grammar, expectedErrorMsg);
    }

    @Test
    public void testValidRelationFunctionMapping()
    {
        testRelationMapping("###Mapping\n" +
                "Mapping my::testMapping\n" +
                "(\n" +
                "  my::Person: Relation \n" +
                "  {\n" +
                "    ~func my::personFunction():Relation<Any>[1]\n" +
                "    ~primaryKey: [FIRSTNAME, AGE]\n" +
                "    firstName: FIRSTNAME,\n" +
                "    age: AGE\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testValidRelationFunctionMappingWithLocalPropertyMapping()
    {
        testRelationMapping("###Mapping\n" +
                "Mapping my::testMapping\n" +
                "(\n" +
                "  my::Person: Relation \n" +
                "  {\n" +
                "    ~func my::personFunction():Relation<Any>[1]\n" +
                "    ~primaryKey: [FIRSTNAME, AGE]\n" +
                "    firstName: FIRSTNAME,\n" +
                "    age: AGE,\n" +
                "    +firmId: Integer[1]: FIRMID\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testValidRelationFunctionMappingWithQuotedRelationColumn()
    {
        testRelationMapping("###Pure\n" +
                "import meta::pure::metamodel::relation::*;\n" +
                "function my::personFunctionWithQuotedCol():meta::pure::metamodel::relation::Relation<Any>[1]\n" +
                "{\n" +
                "  1->cast(@meta::pure::metamodel::relation::Relation<(FIRSTNAME:String[1], AGE:Integer[1], 'FIRM ID':Integer[1], CITY:String[1])>);\n" +
                "}\n" +
                "###Mapping\n" +
                "Mapping my::testMapping\n" +
                "(\n" +
                "  *my::Person[person]: Relation\n" +
                "  {\n" +
                "    ~func my::personFunctionWithQuotedCol():Relation<Any>[1]\n" +
                "    ~primaryKey: [FIRSTNAME]\n" +
                "    firstName: FIRSTNAME," +
                "    firmId: 'FIRM ID'" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testRelationFunctionMappingWithInvalidFunctionPointer()
    {
        testRelationMapping("###Mapping\n" +
                "Mapping my::testMapping\n" +
                "(\n" +
                "  my::Person: Relation \n" +
                "  {\n" +
                "    ~func my::someRelationFunction():Relation<Any>[1]\n" +
                "    firstName: FIRSTNAME,\n" +
                "    age: AGE\n" +
                "  }\n" +
                ")\n", "COMPILATION error at [34:3-39:3]: Can't find the packageable element 'my::someRelationFunction__Relation_1_'");
    }

    @Test
    public void testRelationFunctionMappingWithNonRelationFunction()
    {
        testRelationMapping("###Pure\n" +
                "function my::integerFunction():Integer[1]\n" +
                "{\n" +
                "  1;\n" +
                "}\n" +
                "###Mapping\n" +
                "Mapping my::testMapping\n" +
                "(\n" +
                "  my::Person: Relation \n" +
                "  {\n" +
                "    ~func my::integerFunction():Integer[1]\n" +
                "    firstName: FIRSTNAME,\n" +
                "    age: AGE\n" +
                "  }\n" +
                ")\n", "COMPILATION error at [32:1-35:1]: Relation mapping function should return a Relation! Found a Integer instead.");

        testRelationMapping("###Pure\n" +
                "function my::relationFunction(): Any[1]\n" +
                "{\n" +
                "  1->cast(@meta::pure::metamodel::relation::Relation<(FIRSTNAME:String, AGE:Integer)>);\n" +
                "}\n" +
                "###Mapping\n" +
                "Mapping my::testMapping\n" +
                "(\n" +
                "  my::Person: Relation \n" +
                "  {\n" +
                "    ~func my::relationFunction():Any[1]\n" +
                "    firstName: FIRSTNAME,\n" +
                "    age: AGE\n" +
                "  }\n" +
                ")\n", "COMPILATION error at [32:1-35:1]: Relation mapping function should return a Relation! Found a Any instead.");
    }

    @Test
    public void testRelationFunctionMappingWithInvalidRelationColumn()
    {
        testRelationMapping("###Mapping\n" +
                "Mapping my::testMapping\n" +
                "(\n" +
                "  my::Person: Relation \n" +
                "  {\n" +
                "    ~func my::personFunction():Relation<Any>[1]\n" +
                "    firstName: FOO,\n" +
                "    age: AGE\n" +
                "  }\n" +
                ")\n", "COMPILATION error at [37:5-18]: The column 'FOO' can't be found in the relation");
    }

    @Test
    public void testRelationFunctionMappingWithMismatchingTypes()
    {
        testRelationMapping("###Mapping\n" +
                "Mapping my::testMapping\n" +
                "(\n" +
                "  my::Person: Relation \n" +
                "  {\n" +
                "    ~func my::personFunction():Relation<Any>[1]\n" +
                "    firstName: AGE,\n" +
                "    age: AGE\n" +
                "  }\n" +
                ")\n", "COMPILATION error at [37:5-18]: Mismatching property and relation expression types. Property 'firstName' is of type 'String', but the expression mapped to it is of type 'Integer'.");
    }

    @Test
    public void testRelationFunctionMappingWithInvalidMultiplicityProperty()
    {
        testRelationMapping("###Pure\n" +
                "Class my::Person1\n" +
                "{\n" +
                "  names: String[*];\n" +
                "  age: Integer[1];\n" +
                "}\n" +
                "\n" +
                "###Mapping\n" +
                "Mapping my::testMapping\n" +
                "(\n" +
                "  my::Person1: Relation \n" +
                "  {\n" +
                "    ~func my::personFunction():Relation<Any>[1]\n" +
                "    names: FIRSTNAME,\n" +
                "    age: AGE\n" +
                "  }\n" +
                ")\n");
    }
    
    @Test
    public void testRelationFunctionMappingWithArguments()
    {
        testRelationMapping("###Pure\n" +
                "function my::relationFunction(i:Integer[1]):meta::pure::metamodel::relation::Relation<Any>[1]\n" +
                "{\n" +
                "  1->cast(@meta::pure::metamodel::relation::Relation<(FIRSTNAME:String, AGE:Integer)>);\n" +
                "}\n" +
                "###Mapping\n" +
                "Mapping my::testMapping\n" +
                "(\n" +
                "  my::Person: Relation \n" +
                "  {\n" +
                "    ~func my::relationFunction(Integer[1]):Relation<Any>[1]\n" +
                "    firstName: FIRSTNAME,\n" +
                "    age: AGE\n" +
                "  }\n" +
                ")\n", "COMPILATION error at [32:1-35:1]: Relation mapping function expecting arguments is not supported!");
    }

    @Test
    public void testValidRelationFunctionMappingWithPrimaryKey()
    {
        testRelationMapping("###Mapping\n" +
                "Mapping my::testMapping\n" +
                "(\n" +
                "  my::Person: Relation \n" +
                "  {\n" +
                "    ~func my::personFunction():Relation<Any>[1]\n" +
                "    ~primaryKey: [FIRSTNAME, AGE]\n" +
                "    firstName: FIRSTNAME,\n" +
                "    age: AGE\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testRelationFunctionMappingWithUnknownPrimaryKeyColumn()
    {
        testRelationMapping("###Mapping\n" +
                "Mapping my::testMapping\n" +
                "(\n" +
                "  my::Person[person]: Relation \n" +
                "  {\n" +
                "    ~func my::personFunction():Relation<Any>[1]\n" +
                "    ~primaryKey: [FOO]\n" +
                "    firstName: FIRSTNAME,\n" +
                "    age: AGE\n" +
                "  }\n" +
                ")\n", "COMPILATION error at [34:3-40:3]: Primary key column 'FOO' declared in class mapping 'person' (mapping 'my::testMapping') is not part of the columns returned by the relation function. Available columns: [FIRSTNAME, AGE, FIRMID, CITY]. Use `~primaryKey: [col1, col2, ...]` referencing only columns from the relation function's output.");
    }

    @Test
    public void testRelationFunctionMappingNoPK()
    {
        // No explicit ~primaryKey — auto-inference deferred to runtime.
        testRelationMapping("###Mapping\n" +
                "Mapping my::testMapping\n" +
                "(\n" +
                "  my::Person[person]: Relation \n" +
                "  {\n" +
                "    ~func my::personFunction():Relation<Any>[1]\n" +
                "    firstName: FIRSTNAME,\n" +
                "    age: AGE\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testRelationFunctionMappingPKWithUnmappedColumn()
    {
        // PK columns must exist in the function output but need not be mapped to a property.
        testRelationMapping("###Mapping\n" +
                "Mapping my::testMapping\n" +
                "(\n" +
                "  my::Person: Relation \n" +
                "  {\n" +
                "    ~func my::personFunction():Relation<Any>[1]\n" +
                "    ~primaryKey: [FIRMID]\n" +
                "    firstName: FIRSTNAME,\n" +
                "    age: AGE\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testRelationFunctionEmbeddedMappingCompiles()
    {
        test("###Pure\n" +
                "Class my::PersonWithAddress\n" +
                "{\n" +
                "  firstName: String[1];\n" +
                "  age: Integer[1];\n" +
                "  address: my::FullAddress[1];\n" +
                "}\n" +
                "\n" +
                "Class my::FullAddress\n" +
                "{\n" +
                "  street: String[1];\n" +
                "  city: String[1];\n" +
                "}\n" +
                "\n" +
                "function my::personWithAddressFunction():meta::pure::metamodel::relation::Relation<Any>[1]\n" +
                "{\n" +
                "  1->cast(@meta::pure::metamodel::relation::Relation<(FIRSTNAME:String[1], AGE:Integer[1], STREET:String[1], CITY:String[1])>);\n" +
                "}\n" +
                "###Mapping\n" +
                "Mapping my::testMapping\n" +
                "(\n" +
                "  *my::PersonWithAddress[personWithAddr]: Relation\n" +
                "  {\n" +
                "    ~func my::personWithAddressFunction():Relation<Any>[1]\n" +
                "    firstName: FIRSTNAME,\n" +
                "    age: AGE,\n" +
                "    address\n" +
                "    (\n" +
                "      street: STREET,\n" +
                "      city: CITY\n" +
                "    )\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testRelationFunctionInlineEmbeddedMappingCompiles()
    {
        test("###Pure\n" +
                "Class my::PersonWithAddress\n" +
                "{\n" +
                "  firstName: String[1];\n" +
                "  age: Integer[1];\n" +
                "  address: my::FullAddress[1];\n" +
                "}\n" +
                "\n" +
                "Class my::FullAddress\n" +
                "{\n" +
                "  street: String[1];\n" +
                "  city: String[1];\n" +
                "}\n" +
                "\n" +
                "function my::personWithAddressFunction():meta::pure::metamodel::relation::Relation<Any>[1]\n" +
                "{\n" +
                "  1->cast(@meta::pure::metamodel::relation::Relation<(FIRSTNAME:String[1], AGE:Integer[1], STREET:String[1], CITY:String[1])>);\n" +
                "}\n" +
                "###Mapping\n" +
                "Mapping my::testMapping\n" +
                "(\n" +
                "  *my::PersonWithAddress[personWithAddr]: Relation\n" +
                "  {\n" +
                "    ~func my::personWithAddressFunction():Relation<Any>[1]\n" +
                "    firstName: FIRSTNAME,\n" +
                "    age: AGE,\n" +
                "    address () Inline [addressSet]\n" +
                "  }\n" +
                "\n" +
                "  *my::FullAddress[addressSet]: Relation\n" +
                "  {\n" +
                "    ~func my::personWithAddressFunction():Relation<Any>[1]\n" +
                "    street: STREET,\n" +
                "    city: CITY\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testRelationFunctionNestedEmbeddedMappingSourceId()
    {
        test("###Pure\n" +
                "Class my::PersonWithAddress\n" +
                "{\n" +
                "  firstName: String[1];\n" +
                "  age: Integer[1];\n" +
                "  address: my::FullAddress[1];\n" +
                "}\n" +
                "\n" +
                "Class my::FullAddress\n" +
                "{\n" +
                "  street: String[1];\n" +
                "  city: String[1];\n" +
                "}\n" +
                "\n" +
                "function my::personWithAddressFunction():meta::pure::metamodel::relation::Relation<Any>[1]\n" +
                "{\n" +
                "  1->cast(@meta::pure::metamodel::relation::Relation<(FIRSTNAME:String[1], AGE:Integer[1], STREET:String[1], CITY:String[1])>);\n" +
                "}\n" +
                "###Mapping\n" +
                "Mapping my::testMapping\n" +
                "(\n" +
                "  *my::PersonWithAddress[personWithAddr]: Relation\n" +
                "  {\n" +
                "    ~func my::personWithAddressFunction():Relation<Any>[1]\n" +
                "    ~primaryKey: [FIRSTNAME]\n" +
                "    firstName: FIRSTNAME,\n" +
                "    age: AGE,\n" +
                "    address\n" +
                "    (\n" +
                "      street: STREET,\n" +
                "      city: CITY\n" +
                "    )\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testRelationFunctionUnionMappingCompiles()
    {
        testRelationMapping("###Mapping\n" +
                "Mapping my::testMapping\n" +
                "(\n" +
                "  *my::Person: Operation\n" +
                "  {\n" +
                "    meta::pure::router::operations::union_OperationSetImplementation_1__SetImplementation_MANY_(p1, p2)\n" +
                "  }\n" +
                "  my::Person[p1]: Relation\n" +
                "  {\n" +
                "    ~func my::personFunction():Relation<Any>[1]\n" +
                "    ~primaryKey: [FIRSTNAME]\n" +
                "    firstName: FIRSTNAME,\n" +
                "    age: AGE\n" +
                "  }\n" +
                "  my::Person[p2]: Relation\n" +
                "  {\n" +
                "    ~func my::personFunction():Relation<Any>[1]\n" +
                "    ~primaryKey: [FIRSTNAME]\n" +
                "    firstName: FIRSTNAME,\n" +
                "    age: AGE\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testRelationFunctionMappingWithIncludedMappingCompiles()
    {
        testRelationMapping("###Mapping\n" +
                "Mapping my::baseMapping\n" +
                "(\n" +
                "  *my::Person[person]: Relation\n" +
                "  {\n" +
                "    ~func my::personFunction():Relation<Any>[1]\n" +
                "    ~primaryKey: [FIRSTNAME]\n" +
                "    firstName: FIRSTNAME,\n" +
                "    age: AGE\n" +
                "  }\n" +
                ")\n" +
                "###Mapping\n" +
                "Mapping my::testMapping\n" +
                "(\n" +
                "  include my::baseMapping\n" +
                ")\n");
    }

    @Test
    public void testModelJoinAssociationMapping()
    {
        String mapping = "###Pure\n" +
                "Class test::Person\n" +
                "{\n" +
                "   name: String[1];\n" +
                "}\n" +
                "\n" +
                "Class test::Firm\n" +
                "{\n" +
                "   id: Integer[1];\n" +
                "   legalName: String[1];\n" +
                "}\n" +
                "\n" +
                "Association test::Firm_Person\n" +
                "{\n" +
                "   employees: test::Person[*];\n" +
                "   employer: test::Firm[1];\n" +
                "}\n\n\n" +
                "###Mapping\n" +
                "Mapping test::modelJoinMapping\n" +
                "(\n" +
                "   test::Person[p]: Pure {\n" +
                "      ~src test::Person\n" +
                "      +firmId: Integer[1]: 1,\n" +
                "      name: $src.name\n" +
                "   }\n" +
                "   \n" +
                "   test::Firm[f]: Pure {\n" +
                "      ~src test::Firm\n" +
                "      id: $src.id,\n" +
                "      legalName: $src.legalName\n" +
                "   }\n\n" +
                "%s\n" +
                ")\n";

        // Valid ModelJoin — explicit typed lambda
        test(String.format(mapping,
                "   test::Firm_Person: ModelJoin {\n" +
                "      {employer:test::Firm[1], employees:test::Person[1]|$employer.id == $employees.firmId}\n" +
                "   }"));

        // Invalid: syntactic sugar (no params) — rejected by the parser, since the join condition
        // must parse as a lambda.
        test(String.format(mapping,
                "   test::Firm_Person: ModelJoin {\n" +
                "      employer.id == employees.firmId\n" +
                "   }"),
                "PARSER error at [36:7-37]: ModelJoin association mapping requires a lambda join condition of the form '{src: SrcClass[1], tgt: TgtClass[1] | <boolean expression>}'");

        // Invalid: non-boolean return type
        test(String.format(mapping,
                "   test::Firm_Person: ModelJoin {\n" +
                "      {employer:test::Firm[1], employees:test::Person[1]|$employer.id + $employees.firmId}\n" +
                "   }"),
                "COMPILATION error at [36:71-89]: ModelJoin property mapping function should return 'Boolean[1]'");

        // Valid: untyped lambda — param names match association property names, so the
        // name-matching fallback in resolveExplicitLambdaParamNames pairs them correctly.
        test(String.format(mapping,
                "   test::Firm_Person: ModelJoin {\n" +
                "      {employer, employees|$employer.id == $employees.firmId}\n" +
                "   }"));

        // Invalid: untyped lambda whose param names don't match either association property —
        // type info is unavailable (untyped) and name fallback can't pair them, so resolution must fail.
        test(String.format(mapping,
                "   test::Firm_Person: ModelJoin {\n" +
                "      {a, b|$a.id == $b.firmId}\n" +
                "   }"),
                "COMPILATION error at [36:12-30]: Cannot pair ModelJoin lambda parameters 'a' and 'b' with association properties 'employer' and 'employees'. Either type the parameters explicitly (e.g. {a:Firm[1], b:Person[1] | ...}) or rename the parameters to match the association property names ('employer' and 'employees').");

        // Invalid: typed lambda whose param types don't match association property types —
        // both params declared as Person while the association is Firm <-> Person, so neither
        // ordering pairs up and resolution must fail with a type-mismatch error.
        test(String.format(mapping,
                "   test::Firm_Person: ModelJoin {\n" +
                "      {a:test::Person[1], b:test::Person[1]|$a.name == $b.name}\n" +
                "   }"),
                "COMPILATION error at [36:44-62]: ModelJoin lambda parameter types do not match association property types: expected one parameter of type 'Firm' and one of type 'Person', got 'a:test::Person' and 'b:test::Person'");
    }

    @Test
    public void testModelJoinAssociationMappingProducesAssociationImplementation()
    {
        Pair<PureModelContextData, PureModel> result = test("###Pure\n" +
                "Class test::Person\n" +
                "{\n" +
                "   name: String[1];\n" +
                "}\n" +
                "\n" +
                "Class test::Firm\n" +
                "{\n" +
                "   id: Integer[1];\n" +
                "   legalName: String[1];\n" +
                "}\n" +
                "\n" +
                "Association test::Firm_Person\n" +
                "{\n" +
                "   employees: test::Person[*];\n" +
                "   employer: test::Firm[1];\n" +
                "}\n\n\n" +
                "###Mapping\n" +
                "Mapping test::modelJoinMapping\n" +
                "(\n" +
                "   test::Person[p]: Pure {\n" +
                "      ~src test::Person\n" +
                "      +firmId: Integer[1]: 1,\n" +
                "      name: $src.name\n" +
                "   }\n" +
                "   \n" +
                "   test::Firm[f]: Pure {\n" +
                "      ~src test::Firm\n" +
                "      id: $src.id,\n" +
                "      legalName: $src.legalName\n" +
                "   }\n\n" +
                "   test::Firm_Person: ModelJoin {\n" +
                "      {employer:test::Firm[1], employees:test::Person[1]|$employer.id == $employees.firmId}\n" +
                "   }\n" +
                ")\n");

        PureModel pureModel = result.getTwo();
        org.finos.legend.pure.m3.coreinstance.meta.pure.mapping.Mapping compiledMapping = pureModel.getMapping("test::modelJoinMapping");

        // Should produce an association implementation with two property mappings (both directions)
        RichIterable<? extends AssociationImplementation> associationImpls = compiledMapping._associationMappings();
        assertEquals(1, associationImpls.size());

        AssociationImplementation assocImpl = associationImpls.toList().get(0);
        assertTrue(assocImpl instanceof ModelJoinAssociationImplementation);

        // Two property mappings — one per direction
        assertEquals(2, assocImpl._propertyMappings().size());
        assocImpl._propertyMappings().forEach(
                propertyMapping -> assertTrue(propertyMapping instanceof ModelJoinPropertyMapping)
        );
    }

    @Test
    public void testModelJoinAssociationMappingWithOneSideMilestoned()
    {
        // Only Firm is milestoned (businesstemporal), Person is not.
        // Using explicit typed lambda avoids edge-point property name issues.
        test("###Pure\n" +
                "Class test::Person\n" +
                "{\n" +
                "   name: String[1];\n" +
                "}\n" +
                "\n" +
                "Class <<temporal.businesstemporal>> test::Firm\n" +
                "{\n" +
                "   id: Integer[1];\n" +
                "   legalName: String[1];\n" +
                "}\n" +
                "\n" +
                "Association test::Firm_Person\n" +
                "{\n" +
                "   employees: test::Person[*];\n" +
                "   employer: test::Firm[1];\n" +
                "}\n\n" +
                "###Mapping\n" +
                "Mapping test::modelJoinMapping\n" +
                "(\n" +
                "   test::Person[p]: Pure {\n" +
                "      ~src test::Person\n" +
                "      +firmId: Integer[1]: 1,\n" +
                "      name: $src.name\n" +
                "   }\n" +
                "   \n" +
                "   test::Firm[f]: Pure {\n" +
                "      ~src test::Firm\n" +
                "      id: $src.id,\n" +
                "      legalName: $src.legalName\n" +
                "   }\n\n" +
                "   test::Firm_Person: ModelJoin {\n" +
                "      {firm:test::Firm[1], person:test::Person[1]|$firm.id == $person.firmId}\n" +
                "   }\n" +
                ")\n");

        // Only Person is milestoned (processingtemporal), Firm is not.
        test("###Pure\n" +
                "Class <<temporal.processingtemporal>> test::Person2\n" +
                "{\n" +
                "   name: String[1];\n" +
                "}\n" +
                "\n" +
                "Class test::Firm2\n" +
                "{\n" +
                "   id: Integer[1];\n" +
                "   legalName: String[1];\n" +
                "}\n" +
                "\n" +
                "Association test::Firm_Person2\n" +
                "{\n" +
                "   employees: test::Person2[*];\n" +
                "   employer: test::Firm2[1];\n" +
                "}\n\n" +
                "###Mapping\n" +
                "Mapping test::modelJoinMapping2\n" +
                "(\n" +
                "   test::Person2[p]: Pure {\n" +
                "      ~src test::Person2\n" +
                "      +firmId: Integer[1]: 1,\n" +
                "      name: $src.name\n" +
                "   }\n" +
                "   \n" +
                "   test::Firm2[f]: Pure {\n" +
                "      ~src test::Firm2\n" +
                "      id: $src.id,\n" +
                "      legalName: $src.legalName\n" +
                "   }\n\n" +
                "   test::Firm_Person2: ModelJoin {\n" +
                "      {firm:test::Firm2[1], person:test::Person2[1]|$firm.id == $person.firmId}\n" +
                "   }\n" +
                ")\n");
    }

    @Test
    public void testModelJoinAssociationMappingWithClassHierarchy()
    {
        // Test: explicit typed lambda uses a parent class type for param, association targets a subclass
        test("###Pure\n" +
                "Class test::BaseEntity\n" +
                "{\n" +
                "   id: Integer[1];\n" +
                "}\n\n" +
                "Class test::SpecificEntity extends test::BaseEntity\n" +
                "{\n" +
                "   name: String[1];\n" +
                "}\n\n" +
                "Class test::Order\n" +
                "{\n" +
                "   entityId: Integer[1];\n" +
                "   description: String[1];\n" +
                "}\n\n" +
                "Association test::EntityOrder\n" +
                "{\n" +
                "   entity: test::SpecificEntity[1];\n" +
                "   orders: test::Order[*];\n" +
                "}\n\n" +
                "###Mapping\n" +
                "Mapping test::hierarchyMapping\n" +
                "(\n" +
                "   test::SpecificEntity[e]: Pure {\n" +
                "      ~src test::SpecificEntity\n" +
                "      id: $src.id,\n" +
                "      name: $src.name\n" +
                "   }\n" +
                "   \n" +
                "   test::Order[o]: Pure {\n" +
                "      ~src test::Order\n" +
                "      entityId: $src.entityId,\n" +
                "      description: $src.description\n" +
                "   }\n\n" +
                "   test::EntityOrder: ModelJoin {\n" +
                "      {base:test::BaseEntity[1], ord:test::Order[1]|$base.id == $ord.entityId}\n" +
                "   }\n" +
                ")\n");
    }

    @Test
    public void testModelJoinSelfAssociation()
    {
        String model = "###Pure\n" +
                "Class test::Employee\n" +
                "{\n" +
                "   id: Integer[1];\n" +
                "   managerId: Integer[0..1];\n" +
                "   name: String[1];\n" +
                "}\n\n" +
                "Association test::Employee_Manager\n" +
                "{\n" +
                "   reports: test::Employee[*];\n" +
                "   manager: test::Employee[0..1];\n" +
                "}\n\n" +
                "###Mapping\n" +
                "Mapping test::selfJoinMapping\n" +
                "(\n" +
                "   test::Employee[e]: Pure {\n" +
                "      ~src test::Employee\n" +
                "      id: $src.id,\n" +
                "      managerId: $src.managerId,\n" +
                "      name: $src.name\n" +
                "   }\n\n" +
                "%s\n" +
                ")\n";

        // Valid: param names match association property names
        test(String.format(model,
                "   test::Employee_Manager: ModelJoin {\n" +
                "      {manager:test::Employee[1], reports:test::Employee[1]|$reports.managerId == $manager.id}\n" +
                "   }"));

        // Invalid: param names don't match association property names for self-association
        test(String.format(model,
                "   test::Employee_Manager: ModelJoin {\n" +
                "      {a:test::Employee[1], b:test::Employee[1]|$b.managerId == $a.id}\n" +
                "   }"),
                "COMPILATION error at [26:48-69]: Self-association ModelJoin requires lambda parameter names to match the association property names ('manager' and 'reports'), got 'a' and 'b'");
    }

    @Test
    public void testXStoreAssociationMappingWithClassHierarchy()
    {
        // Test: XStore mapping maps a subclass, but association is on a parent class
        test("###Pure\n" +
                "Class test::BaseEntity\n" +
                "{\n" +
                "   id: Integer[1];\n" +
                "}\n\n" +
                "Class test::SpecificEntity extends test::BaseEntity\n" +
                "{\n" +
                "   name: String[1];\n" +
                "}\n\n" +
                "Class test::Order\n" +
                "{\n" +
                "   entityId: Integer[1];\n" +
                "   description: String[1];\n" +
                "}\n\n" +
                "Association test::EntityOrder\n" +
                "{\n" +
                "   entity: test::SpecificEntity[1];\n" +
                "   orders: test::Order[*];\n" +
                "}\n\n" +
                "###Mapping\n" +
                "Mapping test::hierarchyXStoreMapping\n" +
                "(\n" +
                "   test::SpecificEntity[e]: Pure {\n" +
                "      ~src test::SpecificEntity\n" +
                "      id: $src.id,\n" +
                "      name: $src.name\n" +
                "   }\n" +
                "   \n" +
                "   test::Order[o]: Pure {\n" +
                "      ~src test::Order\n" +
                "      entityId: $src.entityId,\n" +
                "      description: $src.description\n" +
                "   }\n\n" +
                "   test::EntityOrder: XStore {\n" +
                "      entity: $this.entityId == $that.id,\n" +
                "      orders: $this.id == $that.entityId\n" +
                "   }\n" +
                ")\n");
    }

    @Test
    public void testModelJoinAssociationMappingWithAssociationOnBaseClass()
    {
        // Association is between BaseEntity and Order, but mapping maps SpecificEntity (subclass)
        test("###Pure\n" +
                "Class test::BaseEntity\n" +
                "{\n" +
                "   id: Integer[1];\n" +
                "}\n\n" +
                "Class test::SpecificEntity extends test::BaseEntity\n" +
                "{\n" +
                "   name: String[1];\n" +
                "}\n\n" +
                "Class test::Order\n" +
                "{\n" +
                "   entityId: Integer[1];\n" +
                "   description: String[1];\n" +
                "}\n\n" +
                "Association test::BaseEntityOrder\n" +
                "{\n" +
                "   entity: test::BaseEntity[1];\n" +
                "   orders: test::Order[*];\n" +
                "}\n\n" +
                "###Mapping\n" +
                "Mapping test::hierarchyMapping\n" +
                "(\n" +
                "   test::SpecificEntity[e]: Pure {\n" +
                "      ~src test::SpecificEntity\n" +
                "      id: $src.id,\n" +
                "      name: $src.name\n" +
                "   }\n" +
                "   \n" +
                "   test::Order[o]: Pure {\n" +
                "      ~src test::Order\n" +
                "      entityId: $src.entityId,\n" +
                "      description: $src.description\n" +
                "   }\n\n" +
                "   test::BaseEntityOrder: ModelJoin {\n" +
                "      {e:test::BaseEntity[1], o:test::Order[1]|$e.id == $o.entityId}\n" +
                "   }\n" +
                ")\n");
    }

    @Test
    public void testModelJoinAssociationMappingWithUnionSets()
    {
        // Test: ModelJoin where one side has Operation (union) set implementations
        // Should create 2 property mappings per direction (one per union member), total 4
        Pair<PureModelContextData, PureModel> result = test("###Pure\n" +
                "Class test::Person\n" +
                "{\n" +
                "   name: String[1];\n" +
                "}\n\n" +
                "Class test::Firm\n" +
                "{\n" +
                "   legalName: String[1];\n" +
                "}\n\n" +
                "Association test::Firm_Person\n" +
                "{\n" +
                "   employees: test::Person[*];\n" +
                "   employer: test::Firm[1];\n" +
                "}\n\n" +
                "###Mapping\n" +
                "Mapping test::unionModelJoinMapping\n" +
                "(\n" +
                "   test::Person[p1]: Pure {\n" +
                "      ~src test::Person\n" +
                "      name: $src.name\n" +
                "   }\n" +
                "   test::Person[p2]: Pure {\n" +
                "      ~src test::Person\n" +
                "      name: $src.name\n" +
                "   }\n" +
                "   *test::Person: Operation {\n" +
                "      meta::pure::router::operations::union_OperationSetImplementation_1__SetImplementation_MANY_(p1, p2)\n" +
                "   }\n" +
                "   *test::Firm[f]: Pure {\n" +
                "      ~src test::Firm\n" +
                "      legalName: $src.legalName\n" +
                "   }\n\n" +
                "   test::Firm_Person: ModelJoin {\n" +
                "      {employees:test::Person[1], employer:test::Firm[1]|$employees.name == $employer.legalName}\n" +
                "   }\n" +
                ")\n");

        PureModel pureModel = result.getTwo();
        org.finos.legend.pure.m3.coreinstance.meta.pure.mapping.Mapping mapping = pureModel.getMapping("test::unionModelJoinMapping");
        org.finos.legend.pure.m3.coreinstance.meta.pure.mapping.AssociationImplementation assocImpl = mapping._associationMappings().getFirst();
        // With union on Person side (2 members), we get 2 property mappings per direction = 4 total
        org.junit.Assert.assertEquals(4, assocImpl._propertyMappings().size());
    }

    @Test
    public void testModelJoinAssociationMappingWithIfThenElseLambdaBranches()
    {
        test("###Pure\n" +
                "Class test::Person\n" +
                "{\n" +
                "   firstName: String[1];\n" +
                "   tag: String[1];\n" +
                "}\n" +
                "\n" +
                "Class test::Firm\n" +
                "{\n" +
                "   id: String[1];\n" +
                "}\n" +
                "\n" +
                "Association test::Firm_Person\n" +
                "{\n" +
                "   employees: test::Person[*];\n" +
                "   employer: test::Firm[1];\n" +
                "}\n\n" +
                "###Mapping\n" +
                "Mapping test::modelJoinIfMapping\n" +
                "(\n" +
                "   test::Person[p]: Pure {\n" +
                "      ~src test::Person\n" +
                "      firstName: $src.firstName,\n" +
                "      tag: $src.tag\n" +
                "   }\n" +
                "   test::Firm[f]: Pure {\n" +
                "      ~src test::Firm\n" +
                "      id: $src.id\n" +
                "   }\n\n" +
                "   test::Firm_Person: ModelJoin {\n" +
                "      {p:test::Person[1], f:test::Firm[1]|\n" +
                "         if($p.tag == 'X', |$p.firstName, |$p.tag) == $f.id}\n" +
                "   }\n" +
                ")\n");
    }

    @Test
    public void testModelJoinAssociationMappingWithInnerLambdaShadowingOuterParam()
    {
        test("###Pure\n" +
                "Class test::Person\n" +
                "{\n" +
                "   name: String[1];\n" +
                "   tags: String[*];\n" +
                "}\n" +
                "\n" +
                "Class test::Firm\n" +
                "{\n" +
                "   id: String[1];\n" +
                "}\n" +
                "\n" +
                "Association test::Firm_Person\n" +
                "{\n" +
                "   employees: test::Person[*];\n" +
                "   employer: test::Firm[1];\n" +
                "}\n\n" +
                "###Mapping\n" +
                "Mapping test::modelJoinShadowingMapping\n" +
                "(\n" +
                "   test::Person[p]: Pure {\n" +
                "      ~src test::Person\n" +
                "      name: $src.name,\n" +
                "      tags: $src.tags\n" +
                "   }\n" +
                "   test::Firm[f]: Pure {\n" +
                "      ~src test::Firm\n" +
                "      id: $src.id\n" +
                "   }\n\n" +
                "   test::Firm_Person: ModelJoin {\n" +
                "      {p:test::Person[1], f:test::Firm[1]|\n" +
                "         $p.tags->filter(p|$p == $f.id)->size() > 0}\n" +
                "   }\n" +
                ")\n");
    }

}
